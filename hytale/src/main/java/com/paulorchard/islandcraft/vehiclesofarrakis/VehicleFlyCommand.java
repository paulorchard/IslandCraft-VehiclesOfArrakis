package com.paulorchard.islandcraft.vehiclesofarrakis;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;

import java.util.Locale;

/** {@code /vehiclefly <gravity|state|forced|lift>}: chooses how flying vehicles stay in the air. For testing; it is not saved. */
final class VehicleFlyCommand extends CommandBase {

    private static final String TEXT = "server.commands.vehiclefly.";

    private final VehicleGroundSystem ground;
    private final RequiredArg<String> mode = withRequiredArg("mode", TEXT + "mode", ArgTypes.STRING);

    VehicleFlyCommand(VehicleGroundSystem ground) {
        super("vehiclefly", TEXT + "desc");
        this.ground = ground;
    }

    @Override
    protected void executeSync(CommandContext context) {
        String name = context.get(mode).toUpperCase(Locale.ROOT);
        for (VehicleGroundSystem.FlightMode m : VehicleGroundSystem.FlightMode.values()) {
            if (m.name().equals(name)) {
                ground.setFlightMode(m);
                context.sendMessage(Message.translation(TEXT + "set").param("mode", m.name().toLowerCase(Locale.ROOT)));
                return;
            }
        }
        context.sendMessage(Message.translation(TEXT + "unknown"));
    }
}
