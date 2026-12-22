package com.paulorchard.islandcraft.vehiclesofarrakis;

import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * IslandCraft - Vehicles of Arrakis: vehicles that are ridden the way vanilla horses are (the assets do that part),
 * a camera held in third person for as long as a player rides any vehicle, and vehicles that lean to the ground
 * they stand on and take off when they can fly.
 */
public class VehiclesOfArrakisPlugin extends JavaPlugin {

    /**
     * Our vehicles' NPC roles. The camera stays far enough behind the rider to see past the vehicle; the other
     * distances are where its wheels or tracks touch the ground (the models are 32 units to a block).
     */
    static final Map<String, VehicleSpec> VEHICLES = Map.of(
            "Arrakis_Trike", new VehicleSpec(9f, 3.3, -2.05, 1.9, false),
            "Arrakis_Quadcar", new VehicleSpec(10f, 2.0, -2.0, 2.25, false),
            "Arrakis_Tank", new VehicleSpec(14f, 3.2, -3.2, 2.25, false),
            "Arrakis_Ornithopter", new VehicleSpec(13f, 2.5, -2.5, 1.5, true));

    public VehiclesOfArrakisPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        VehicleCameraSystem camera = new VehicleCameraSystem(VEHICLES.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> e.getValue().camera())));
        getEntityStoreRegistry().registerSystem(camera);
        getEntityStoreRegistry().registerSystem(new VehicleGroundSystem(VEHICLES));
        getEventRegistry().register(PlayerDisconnectEvent.class, event -> camera.forget(event.getPlayerRef()));
        getCommandRegistry().registerCommand(new VehicleCameraCommand(camera));
    }
}
