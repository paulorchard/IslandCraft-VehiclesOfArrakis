package com.paulorchard.islandcraft.vehiclesofarrakis;

import com.hypixel.hytale.builtin.mounts.NPCMountComponent;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.protocol.BlockMaterial;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.SavedMovementStates;
import com.hypixel.hytale.protocol.packets.player.SetMovementStates;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.physics.util.PhysicsMath;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.joml.Vector3d;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes a vehicle sit on the ground it is on, and lets the ones that fly take off.
 *
 * <p><b>The lean.</b> The game moves a ridden vehicle as one upright box that pops up a block at a time. Every tick
 * this looks at the height of the ground where the vehicle's wheels are and leans the model to it: nose up or down,
 * to one side, and up or down so that it rests on its wheels. The model has three nodes for that (Tilt-Lift, Tilt-Pitch,
 * Tilt-Roll) and one pose animation for each step of each (written by the exporter); this picks the nearest pose of
 * each kind, and the client blends from one to the next.
 *
 * <p><b>Flight.</b> The rider's client flies the vehicle, with the game's own flying. The server only switches it on
 * when the rider jumps, and off when the vehicle is back down at the ground.
 */
final class VehicleGroundSystem extends EntityTickingSystem<EntityStore> {

    /** The pose steps: this many degrees, this many blocks, and how many steps each way. They match the exporter. */
    private static final float DEGREES = 5f;
    private static final float LIFT = 0.25f;
    private static final int LEAN_STEPS = 6;
    private static final int LIFT_STEPS = 4;
    /** How fast the lean follows the ground: higher is quicker. */
    private static final float FOLLOW = 12f;
    /** Poses are sent again this often, for players who have just come near. */
    private static final float RESEND_SECONDS = 2f;
    /** A flier this close above solid ground lands. */
    private static final double LANDING_HEIGHT = 0.6;

    private final Map<String, VehicleSpec> specs;
    private final Map<Ref<EntityStore>, State> states = new ConcurrentHashMap<>();
    private float sinceSweep;

    VehicleGroundSystem(Map<String, VehicleSpec> specs) {
        this.specs = specs;
    }

    private static final class State {
        float pitch, roll, lift;
        int pitchPose = -1, rollPose = -1, liftPose = -1;
        float sinceSent;
        PlayerRef rider;
        boolean flyingByUs;
        float flightWait;
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(NPCComponent.getComponentType(), TransformComponent.getComponentType());
    }

    @Override
    public void tick(float dt, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> commands) {
        super.tick(dt, chunk, store, commands);
        sinceSweep += dt;
        if (sinceSweep > 10f) { // forget vehicles that are gone
            sinceSweep = 0f;
            states.entrySet().removeIf(e -> {
                if (e.getKey().isValid()) {
                    return false;
                }
                stopFlying(e.getValue());
                return true;
            });
        }
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> commands) {
        NPCComponent npc = chunk.getComponent(index, NPCComponent.getComponentType());
        NPCMountComponent mount = chunk.getComponent(index, NPCMountComponent.getComponentType());
        // A ridden NPC has vanilla's empty role; the mount component keeps its real one.
        String role = mount != null && mount.getOriginalRoleName() != null ? mount.getOriginalRoleName() : npc.getRoleName();
        VehicleSpec spec = role == null ? null : specs.get(role);
        if (spec == null) {
            return;
        }
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        State state = states.computeIfAbsent(ref, r -> new State());
        TransformComponent transform = chunk.getComponent(index, TransformComponent.getComponentType());
        MovementStatesComponent moving = chunk.getComponent(index, MovementStatesComponent.getComponentType());
        MovementStates now = moving == null ? null : moving.getMovementStates();
        Vector3d at = transform.getPosition();
        SectionReader blocks = new SectionReader(store.getExternalData().getWorld().getChunkStore());

        if (spec.flies()) {
            fly(state, mount == null ? null : mount.getOwnerPlayerRef(), now, blocks, at, dt);
        }
        lean(state, spec, ref, transform, now, blocks, at, dt, commands);
    }

    // ---- flight

    private static void fly(State state, PlayerRef rider, MovementStates now, SectionReader blocks, Vector3d at, float dt) {
        if (state.rider != rider) { // the rider got off, or another got on
            stopFlying(state);
            state.rider = rider;
            state.flightWait = 0.5f;
        }
        state.flightWait -= dt;
        if (rider == null || now == null || state.flightWait > 0f) {
            return;
        }
        if (!now.flying && now.jumping) {
            setFlying(rider, true);
            state.flyingByUs = true;
            state.flightWait = 1f; // time to climb away before it may land again
        } else if (now.flying && !now.jumping && solid(blocks, at.x, at.y - LANDING_HEIGHT, at.z)) {
            setFlying(rider, false);
            state.flyingByUs = false;
            state.flightWait = 0.5f;
        }
    }

    /** A rider we sent into the air must not keep flying on foot. */
    private static void stopFlying(State state) {
        if (state.flyingByUs && state.rider != null && state.rider.isValid()) {
            setFlying(state.rider, false);
        }
        state.flyingByUs = false;
    }

    private static void setFlying(PlayerRef player, boolean flying) {
        player.getPacketHandler().writeNoCache(new SetMovementStates(new SavedMovementStates(flying)));
    }

    // ---- the lean to the ground

    private static void lean(State state, VehicleSpec spec, Ref<EntityStore> ref, TransformComponent transform, MovementStates now,
                             SectionReader blocks, Vector3d at, float dt, CommandBuffer<EntityStore> commands) {
        float pitch = 0f, roll = 0f, lift = 0f;
        boolean onGround = now == null || (now.onGround && !now.flying);
        if (onGround) {
            float yaw = transform.getRotation().yaw();
            double fx = PhysicsMath.headingX(yaw), fz = PhysicsMath.headingZ(yaw); // forwards
            double lx = fz, lz = -fx;                                              // to the left
            double front = ground(blocks, at.x + fx * spec.front(), at.y, at.z + fz * spec.front());
            double rear = ground(blocks, at.x + fx * spec.rear(), at.y, at.z + fz * spec.rear());
            double left = ground(blocks, at.x + lx * spec.half(), at.y, at.z + lz * spec.half());
            double right = ground(blocks, at.x - lx * spec.half(), at.y, at.z - lz * spec.half());
            double length = spec.front() - spec.rear();
            pitch = (float) Math.toDegrees(Math.atan2(front - rear, length));
            roll = (float) Math.toDegrees(Math.atan2(left - right, 2 * spec.half()));
            // Where the line from the rear wheels to the front ones passes the middle, against where the game holds the vehicle.
            lift = (float) (rear + (front - rear) * (-spec.rear() / length) - at.y);
        }
        float follow = 1f - (float) Math.exp(-dt * FOLLOW);
        state.pitch += (pitch - state.pitch) * follow;
        state.roll += (roll - state.roll) * follow;
        state.lift += (lift - state.lift) * follow;

        int pitchPose = pose(state.pitch / DEGREES, LEAN_STEPS), rollPose = pose(state.roll / DEGREES, LEAN_STEPS), liftPose = pose(state.lift / LIFT, LIFT_STEPS);
        state.sinceSent += dt;
        boolean again = state.sinceSent > RESEND_SECONDS;
        if (again) {
            state.sinceSent = 0f;
        }
        if (again || pitchPose != state.pitchPose) {
            AnimationUtils.playAnimation(ref, AnimationSlot.Face, "TiltPitch" + pitchPose, commands);
            state.pitchPose = pitchPose;
        }
        if (again || rollPose != state.rollPose) {
            AnimationUtils.playAnimation(ref, AnimationSlot.ServerAction, "TiltRoll" + rollPose, commands);
            state.rollPose = rollPose;
        }
        if (again || liftPose != state.liftPose) {
            AnimationUtils.playAnimation(ref, AnimationSlot.Status, "TiltLift" + liftPose, commands);
            state.liftPose = liftPose;
        }
    }

    /** @return the pose number for a value in steps: 0 is the most negative, {@code steps} is level */
    private static int pose(float value, int steps) {
        return Math.max(-steps, Math.min(steps, Math.round(value))) + steps;
    }

    /**
     * The height of the ground at a spot near a vehicle standing at height y: the top of the first solid block from a
     * block above y down to two below it. A block at the top of that range is a wall rather than a step, and no block
     * at all is a drop; both give y, so that the vehicle stays level there.
     */
    private static double ground(SectionReader blocks, double x, double y, double z) {
        int top = (int) Math.floor(y) + 1;
        if (solid(blocks, x, top, z)) {
            return y;
        }
        for (int by = top - 1; by >= top - 3; by--) {
            if (solid(blocks, x, by, z)) {
                return Math.max(y - 1.5, Math.min(y + 1.5, by + 1));
            }
        }
        return y;
    }

    private static boolean solid(SectionReader blocks, double x, double y, double z) {
        int id = blocks.getBlock((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        if (id == 0) {
            return false;
        }
        BlockType type = BlockType.getAssetMap().getAsset(id);
        return type != null && type.getMaterial() == BlockMaterial.Solid;
    }
}
