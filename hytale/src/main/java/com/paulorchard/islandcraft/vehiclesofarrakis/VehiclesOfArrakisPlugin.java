package com.paulorchard.islandcraft.vehiclesofarrakis;

import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

import java.util.Map;

/**
 * IslandCraft - Vehicles of Arrakis: vehicles that are ridden the way vanilla horses are (the assets do that part),
 * and a camera held in third person for as long as a player rides any vehicle.
 */
public class VehiclesOfArrakisPlugin extends JavaPlugin {

    /** Our vehicles' NPC roles, and how many blocks behind the rider the camera stays: enough to see past the vehicle. */
    static final Map<String, Float> VEHICLES = Map.of(
            "Arrakis_Trike", 9f,
            "Arrakis_Quadcar", 10f,
            "Arrakis_Tank", 14f,
            "Arrakis_Ornithopter", 13f);

    public VehiclesOfArrakisPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        VehicleCameraSystem camera = new VehicleCameraSystem(VEHICLES);
        getEntityStoreRegistry().registerSystem(camera);
        getEventRegistry().register(PlayerDisconnectEvent.class, event -> camera.forget(event.getPlayerRef()));
        getCommandRegistry().registerCommand(new VehicleCameraCommand(camera));
    }
}
