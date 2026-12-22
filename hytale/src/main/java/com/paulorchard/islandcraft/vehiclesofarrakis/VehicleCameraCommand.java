package com.paulorchard.islandcraft.vehiclesofarrakis;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;

/** {@code /vehiclecamera <blocks>}: tries out a camera distance while riding. For testing; it is not saved. */
final class VehicleCameraCommand extends CommandBase {

    private static final String TEXT = "server.commands.vehiclecamera.";

    private final VehicleCameraSystem camera;
    private final RequiredArg<Float> distance = withRequiredArg("distance", TEXT + "distance", ArgTypes.FLOAT);

    VehicleCameraCommand(VehicleCameraSystem camera) {
        super("vehiclecamera", TEXT + "desc");
        this.camera = camera;
        setPermissionGroups("hytale:WorldEditor"); // the group creative players are in
    }

    @Override
    protected void executeSync(CommandContext context) {
        float blocks = Math.min(context.get(distance), 40f);
        camera.setOverride(blocks < 0 ? null : blocks);
        context.sendMessage(Message.translation(TEXT + "set").param("distance", blocks));
    }
}
