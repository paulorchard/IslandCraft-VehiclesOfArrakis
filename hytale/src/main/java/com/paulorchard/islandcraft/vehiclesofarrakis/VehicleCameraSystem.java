package com.paulorchard.islandcraft.vehiclesofarrakis;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.builtin.mounts.NPCMountComponent;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.ClientCameraView;
import com.hypixel.hytale.protocol.PositionDistanceOffsetType;
import com.hypixel.hytale.protocol.ServerCameraSettings;
import com.hypixel.hytale.protocol.packets.camera.SetServerCamera;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds a player's camera in third person while they ride a vehicle, and gives it back when they get off, however that
 * happens (the dismount key, death, the vehicle destroyed, another world). It looks at what each player is riding every
 * tick and tells the client only when that changes, since the server has several ways on and off a mount and no one
 * event for them all. Vehicles are the given NPC roles, boats and minecarts; animals and seats are left alone.
 */
final class VehicleCameraSystem extends EntityTickingSystem<EntityStore> {

    /** The camera distance for vanilla's boats and minecarts, in blocks. */
    static final float SMALL_VEHICLE = 6f;
    /** As a distance: the game's own third-person view. */
    static final float PLAIN = 0f;

    private final Map<String, Float> distances;
    private final Map<UUID, Float> held = new ConcurrentHashMap<>();
    private volatile Float override;

    /** @param distances the NPC roles that are vehicles, with each one's camera distance in blocks */
    VehicleCameraSystem(Map<String, Float> distances) {
        this.distances = distances;
    }

    /** Uses one distance for every vehicle; null goes back to each vehicle's own. */
    void setOverride(Float distance) {
        override = distance;
    }

    void forget(PlayerRef player) {
        held.remove(player.getUuid());
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(Player.getComponentType(), PlayerRef.getComponentType());
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> commands) {
        PlayerRef player = chunk.getComponent(index, PlayerRef.getComponentType());
        Float distance = distanceFor(chunk.getComponent(index, Player.getComponentType()),
                chunk.getComponent(index, MountedComponent.getComponentType()), store);
        Float before = distance == null ? held.remove(player.getUuid()) : held.put(player.getUuid(), distance);
        if (distance == null ? before != null : !distance.equals(before)) {
            player.getPacketHandler().writeNoCache(distance == null ? release() : thirdPerson(distance));
        }
    }

    /** @return the camera distance for what the player rides, or null when that is nothing or no vehicle */
    private Float distanceFor(Player player, MountedComponent mounted, Store<EntityStore> store) {
        Float own = null;
        if (mounted != null) {
            own = switch (mounted.getMovementControllerType()) {
                case Boat, Minecart, Passenger -> SMALL_VEHICLE;
                default -> null;
            };
        } else if (player.getMountEntityId() != 0) {
            Ref<EntityStore> mount = store.getExternalData().getRefFromNetworkId(player.getMountEntityId());
            NPCMountComponent npc = mount == null || !mount.isValid() ? null : store.getComponent(mount, NPCMountComponent.getComponentType());
            // The NPC has vanilla's empty role while it is ridden; the mount component keeps its real one.
            own = npc == null || npc.getOriginalRoleName() == null ? null : distances.get(npc.getOriginalRoleName());
        }
        Float forced = override;
        return own == null || forced == null ? own : forced;
    }

    static SetServerCamera thirdPerson(float distance) {
        if (distance <= PLAIN) {
            return new SetServerCamera(ClientCameraView.ThirdPerson, true, null);
        }
        ServerCameraSettings settings = new ServerCameraSettings();
        settings.isFirstPerson = false;
        settings.distance = distance;
        settings.positionDistanceOffsetType = PositionDistanceOffsetType.DistanceOffsetRaycast; // closer when a wall is in the way
        settings.eyeOffset = true;
        settings.allowPitchControls = true;
        settings.displayReticle = true;
        settings.positionLerpSpeed = 0.4f;
        return new SetServerCamera(ClientCameraView.Custom, true, settings);
    }

    /** The same packet as vanilla's CameraManager.resetCamera. */
    static SetServerCamera release() {
        return new SetServerCamera(ClientCameraView.Custom, false, null);
    }
}
