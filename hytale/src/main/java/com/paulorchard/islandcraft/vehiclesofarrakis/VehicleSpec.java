package com.paulorchard.islandcraft.vehiclesofarrakis;

/**
 * What the server needs to know about one kind of vehicle. Distances are in blocks.
 *
 * @param camera how far behind the rider the camera stays
 * @param front  how far ahead of the vehicle's middle its front wheels (or the front of its tracks) touch the ground
 * @param rear   the same for the rear, as a negative number
 * @param half   how far to each side of the middle its wheels touch the ground
 * @param flies  whether jumping takes it into the air
 */
record VehicleSpec(float camera, double front, double rear, double half, boolean flies) {
}
