# Changelog: IslandCraft - Vehicles of Arrakis

Newest first. One section per edition and version; each deployed version has a git tag (`hytale-vX.Y.Z`, `mc-vX.Y.Z`). Decision ids refer to `DECISIONS.md`.

## Hytale 0.2.0 (2026-12-22)

- Vehicles lean to the ground under their wheels, parked or ridden, instead of standing upright on one block (D-005).
- The tank's track pads run round as it drives (D-006).
- The ornithopter takes off when the rider jumps and lands by itself at the ground (D-007).
- Found in game: vehicles can be mounted in Adventure mode. In Creative the game hides players from NPCs, so no mount prompt shows unless the Creative setting for NPC detection is on.
- The probe's stand-in player check is off by default: it stopped the world thread.
- Checked headless: all four load, spawn and stand with the new system running; no asset warnings.

Not yet checked in game: the lean, the tracks, take-off and landing.

## Hytale 0.1.0 (2026-12-22)

The first vehicles, as the owner asked: "lets get them so that we can ride them".

- A trike, a quadcar, a tank and a six-winged ornithopter, each an item that places the vehicle (D-002, D-003).
- The camera is held in third person while riding any vehicle, vanilla's boats and minecarts included, and given back on getting off (D-004).
- `/vehiclecamera <blocks>` tries other camera distances, for testing.
- Checked headless: all four load, spawn, stand on the ground and have the right size; no asset warnings.

Not yet checked in game: riding, flying, the camera, the seat, the models' looks and the animations need a game client.
