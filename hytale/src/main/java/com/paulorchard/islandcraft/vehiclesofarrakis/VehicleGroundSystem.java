package com.paulorchard.islandcraft.vehiclesofarrakis;

import com.hypixel.hytale.builtin.mounts.NPCMountComponent;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.BlockMaterial;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.protocol.FlyMode;
import com.hypixel.hytale.protocol.MovementSettings;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.SavedMovementStates;
import com.hypixel.hytale.protocol.packets.entities.ChangeVelocity;
import com.hypixel.hytale.protocol.packets.player.SetMovementStates;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.interaction.BlockHarvestUtils;
import com.hypixel.hytale.server.core.modules.physics.util.PhysicsMath;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.accessor.SectionReader;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.joml.Vector3d;
import org.joml.Vector3i;

import java.util.List;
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
 * <p><b>Flight.</b> A jump takes a flying vehicle off. How it then stays up is being tried out in game, so there are
 * three ways, chosen with {@code /vehiclefly}: see {@link FlightMode}.
 *
 * <p><b>Small things in the way.</b> A vehicle that drives breaks the plants and rubble it runs into, as the game
 * breaks a block that loses its support (so they drop what they would then).
 *
 * <p><b>No sprint.</b> A rider's sprint is cancelled, so that it does not use up their stamina.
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
    /** In {@link FlightMode#LIFT}: blocks a second up or down when the rider looks straight up or down. */
    private static final float CLIMB_SPEED = 14f;

    /** How a flying vehicle is kept in the air once a jump has taken it off. */
    enum FlightMode {
        /** The rider's client is told it is flying, as when a Creative player starts to fly. */
        STATE,
        /** As STATE, and the rider's movement settings say that flying is forced rather than allowed. */
        FORCED,
        /** The game's flying is not used: the server pushes the vehicle up or down to follow where the rider looks. */
        LIFT,
        /**
         * Neither flying nor pushes: only the rider's movement settings change, which the client is known to obey for a
         * mount. Gravity is turned upside down to climb, and the drag raised to hover or sink slowly, by where the rider looks.
         */
        GRAVITY
    }

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    /** In {@link FlightMode#GRAVITY}: the speed over the ground while in the air, blocks a second. */
    private static final float AIR_SPEED = 24f;
    /** In {@link FlightMode#GRAVITY}: how much more drag than the rider's own, hovering and climbing or sinking. */
    private static final float HOVER_DRAG = 200f, MOVE_DRAG = 6f;

    private final Map<String, VehicleSpec> specs;
    private final List<String> breakable;
    private final Map<Ref<EntityStore>, State> states = new ConcurrentHashMap<>();
    private volatile FlightMode flightMode = FlightMode.GRAVITY;
    private float sinceSweep;

    /**
     * @param specs     the NPC roles that are vehicles
     * @param breakable a driving vehicle breaks the blocks whose id starts with one of these
     */
    VehicleGroundSystem(Map<String, VehicleSpec> specs, List<String> breakable) {
        this.specs = specs;
        this.breakable = breakable;
    }

    void setFlightMode(FlightMode mode) {
        flightMode = mode;
    }

    private static final class State {
        float pitch, roll, lift;
        int pitchPose = -1, rollPose = -1, liftPose = -1;
        float sinceSent;
        PlayerRef rider;
        boolean airborne;
        FlightMode airborneBy;
        float flightWait, climb, push;
        double lastX = Double.NaN, lastY, lastZ;
        float stamina = Float.NaN;
        int phase; // GRAVITY: 1 climbing, 0 hovering, -1 sinking
        float sinceLog;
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
                stopFlying(e.getValue(), null);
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

        PlayerRef rider = mount == null ? null : mount.getOwnerPlayerRef();
        Ref<EntityStore> riderRef = rider == null || !rider.isValid() ? null : rider.getReference();
        boolean first = Double.isNaN(state.lastX);
        double moved = first ? 0 : Math.hypot(at.x - state.lastX, at.z - state.lastZ);
        float climb = first || dt <= 0f ? 0f : (float) ((at.y - state.lastY) / dt);
        state.climb += (climb - state.climb) * 0.5f;
        state.lastX = at.x;
        state.lastY = at.y;
        state.lastZ = at.z;

        if (spec.flies()) {
            fly(state, rider, riderRef, now, blocks, at, dt, store);
        }
        lean(state, spec, ref, transform, now, blocks, at, dt, commands);
        if (moved > 0.01 && moved < 8) { // driving, not carried to another place
            clear(spec, transform, blocks, at, store, commands);
        }
        if (riderRef != null) {
            noSprint(state, riderRef, store);
        }
    }

    // ---- no sprint

    /** Sprinting costs stamina on the server by the rider's own movement states, so it is taken out of them and the stamina put back. */
    private static void noSprint(State state, Ref<EntityStore> riderRef, Store<EntityStore> store) {
        MovementStatesComponent moving = store.getComponent(riderRef, MovementStatesComponent.getComponentType());
        EntityStatMap stats = store.getComponent(riderRef, EntityStatMap.getComponentType());
        EntityStatValue stamina = stats == null ? null : stats.get(DefaultEntityStatTypes.getStamina());
        boolean sprinting = moving != null && moving.getMovementStates() != null && moving.getMovementStates().sprinting;
        if (sprinting) {
            moving.getMovementStates().sprinting = false;
            if (stamina != null && !Float.isNaN(state.stamina) && stamina.get() < state.stamina) {
                stats.setStatValue(DefaultEntityStatTypes.getStamina(), state.stamina);
            }
        } else if (stamina != null) {
            state.stamina = stamina.get();
        }
    }

    // ---- small things in the way

    /** Breaks the plants and rubble under and just ahead of a driving vehicle. */
    private void clear(VehicleSpec spec, TransformComponent transform, SectionReader blocks, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> commands) {
        float yaw = transform.getRotation().yaw();
        double reach = spec.half() + 0.75, cx = at.x + PhysicsMath.headingX(yaw) * 0.75, cz = at.z + PhysicsMath.headingZ(yaw) * 0.75;
        int y0 = (int) Math.floor(at.y + 0.01);
        for (int x = (int) Math.floor(cx - reach); x <= (int) Math.floor(cx + reach); x++) {
            for (int z = (int) Math.floor(cz - reach); z <= (int) Math.floor(cz + reach); z++) {
                for (int y = y0; y <= y0 + 1; y++) {
                    int id = blocks.getBlock(x, y, z);
                    BlockType type = id == 0 ? null : BlockType.getAssetMap().getAsset(id);
                    if (type == null || !isBreakable(type.getId())) {
                        continue;
                    }
                    var section = blocks.sectionAt(x, y, z);
                    if (section != null && section.isValid()) {
                        BlockHarvestUtils.naturallyRemoveBlockByPhysics(new Vector3i(x, y, z), type, blocks.getFiller(x, y, z), 0, section,
                                commands, store.getExternalData().getWorld().getChunkStore().getStore());
                    }
                }
            }
        }
    }

    private boolean isBreakable(String id) {
        if (id == null) {
            return false;
        }
        for (String prefix : breakable) {
            if (id.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    // ---- flight

    private void fly(State state, PlayerRef rider, Ref<EntityStore> riderRef, MovementStates now, SectionReader blocks, Vector3d at, float dt, Store<EntityStore> store) {
        if (state.rider != rider) { // the rider got off, or another got on
            stopFlying(state, store);
            state.rider = rider;
            state.flightWait = 0.5f;
        }
        state.flightWait -= dt;
        if (rider == null || riderRef == null || now == null) {
            return;
        }
        boolean low = solid(blocks, at.x, at.y - LANDING_HEIGHT, at.z);
        MovementStatesComponent riderMoving = store.getComponent(riderRef, MovementStatesComponent.getComponentType());
        MovementStates riderNow = riderMoving == null ? null : riderMoving.getMovementStates();
        HeadRotation riderHead = store.getComponent(riderRef, HeadRotation.getComponentType());
        float riderLook = riderHead == null ? 0f : PhysicsMath.pitchY(riderHead.getRotation().pitch());
        state.sinceLog += dt;
        if (state.sinceLog >= 0.5f) { // while flight is being worked out: what the client really reports
            state.sinceLog = 0f;
            LOGGER.atInfo().log("flight %s airborne=%s phase=%d y=%.2f climb=%.2f look=%.2f low=%s | vehicle %s | rider %s",
                    flightMode, state.airborne, state.phase, at.y, state.climb, riderLook, low, flags(now), flags(riderNow));
        }
        if (state.airborne && state.airborneBy == FlightMode.GRAVITY) {
            int phase = state.flightWait > 0f || riderLook > 0.12f ? 1 : riderLook < -0.12f ? -1 : 0;
            if (phase != state.phase) {
                gravity(rider, riderRef, phase, store);
                state.phase = phase;
            }
            if (state.flightWait <= 0f && phase != 1 && now.onGround) {
                stopFlying(state, store);
                state.flightWait = 0.5f;
                rider.sendMessage(Message.raw("Ornithopter: landed"));
            }
            return;
        }
        boolean jump = now.jumping || (riderNow != null && riderNow.jumping);
        if (!state.airborne) {
            // A jump, or leaving the ground upwards if the jump itself was not seen.
            if (state.flightWait <= 0f && (jump || (!now.onGround && state.climb > 2f))) {
                state.airborne = true;
                state.airborneBy = flightMode;
                state.flightWait = 1f; // time to climb away before it may land again
                state.push = 0f;
                switch (state.airborneBy) {
                    case STATE -> setFlying(rider, true);
                    case FORCED -> {
                        setFlyMode(rider, riderRef, FlyMode.Forced, store);
                        setFlying(rider, true);
                    }
                    case LIFT -> push(rider, 8f);
                    case GRAVITY -> {
                        state.phase = 1;
                        gravity(rider, riderRef, 1, store);
                    }
                }
                LOGGER.atInfo().log("flight take-off by %s at y=%.2f", state.airborneBy, at.y);
                rider.sendMessage(Message.raw("Ornithopter: taking off (flight " + state.airborneBy.name().toLowerCase() + ")"));
            }
            return;
        }
        if (state.airborneBy == FlightMode.LIFT) {
            // Hold the height, or climb and sink with where the rider looks; the push also has to carry the vehicle's weight.
            HeadRotation head = store.getComponent(riderRef, HeadRotation.getComponentType());
            float look = head == null ? 0f : PhysicsMath.pitchY(head.getRotation().pitch());
            float wanted = Math.abs(look) < 0.12f ? 0f : look * CLIMB_SPEED, error = wanted - state.climb;
            state.push = Math.max(0f, Math.min(3f, state.push + error * 0.15f));
            push(rider, Math.max(-3f, Math.min(4f, error * 0.6f + state.push)));
        }
        boolean down = state.airborneBy == FlightMode.LIFT ? now.onGround : low && !now.jumping;
        if (state.flightWait <= 0f && down) {
            stopFlying(state, store);
            state.flightWait = 0.5f;
            rider.sendMessage(Message.raw("Ornithopter: landed"));
        }
    }

    /** Ends a flight we started, also for a rider who got off in the air: they must not keep flying on foot. */
    private static void stopFlying(State state, Store<EntityStore> store) {
        PlayerRef rider = state.rider;
        if (state.airborne && rider != null && rider.isValid() && state.airborneBy == FlightMode.GRAVITY) {
            Ref<EntityStore> riderRef = rider.getReference();
            Store<EntityStore> in = store != null ? store : riderRef == null ? null : riderRef.getStore();
            MovementManager movement = in == null || riderRef == null ? null : in.getComponent(riderRef, MovementManager.getComponentType());
            if (movement != null) {
                movement.applyDefaultSettings();
                movement.update(rider.getPacketHandler());
            }
            LOGGER.atInfo().log("flight ended");
        } else if (state.airborne && rider != null && rider.isValid() && state.airborneBy != FlightMode.LIFT) {
            if (state.airborneBy == FlightMode.FORCED && rider.getReference() != null && store != null) {
                setFlyMode(rider, rider.getReference(), FlyMode.Allowed, store);
            }
            setFlying(rider, false);
        }
        state.airborne = false;
    }

    private static void setFlying(PlayerRef player, boolean flying) {
        player.getPacketHandler().writeNoCache(new SetMovementStates(new SavedMovementStates(flying)));
    }

    private static void setFlyMode(PlayerRef player, Ref<EntityStore> playerRef, FlyMode mode, Store<EntityStore> store) {
        MovementManager movement = store.getComponent(playerRef, MovementManager.getComponentType());
        if (movement != null && movement.getSettings() != null) {
            movement.getSettings().fly = mode;
            movement.update(player.getPacketHandler());
        }
    }

    /** Sets the rider's movement settings for climbing (1), hovering (0) or sinking (-1), from the settings they ride with. */
    private static void gravity(PlayerRef player, Ref<EntityStore> playerRef, int phase, Store<EntityStore> store) {
        MovementManager movement = store.getComponent(playerRef, MovementManager.getComponentType());
        MovementSettings base = movement == null ? null : movement.getDefaultSettings(), now = movement == null ? null : movement.getSettings();
        if (base == null || now == null) {
            return;
        }
        now.invertedGravity = phase > 0 != base.invertedGravity;
        now.dragCoefficient = base.dragCoefficient * (phase == 0 ? HOVER_DRAG : MOVE_DRAG);
        now.baseSpeed = AIR_SPEED;
        movement.update(player.getPacketHandler());
        LOGGER.atInfo().log("flight phase %d: invertedGravity=%s drag=%.4f (rider's own %.4f) mass=%.2f speed=%.1f",
                phase, now.invertedGravity, now.dragCoefficient, base.dragCoefficient, now.mass, now.baseSpeed);
    }

    private static String flags(MovementStates m) {
        return m == null ? "none" : (m.jumping ? "jumping " : "") + (m.onGround ? "onGround " : "") + (m.falling ? "falling " : "")
                + (m.flying ? "flying " : "") + (m.gliding ? "gliding " : "") + (m.mounting ? "mounting " : "") + (m.idle ? "idle" : "moving");
    }

    /** Adds upward speed, in blocks a second, to what the rider's client is moving. */
    private static void push(PlayerRef player, float up) {
        player.getPacketHandler().writeNoCache(new ChangeVelocity(0f, up, 0f, ChangeVelocityType.Add, null));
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
