# Changelog: IslandCraft - Vehicles of Arrakis

Newest first. One section per edition and version; each deployed version has a git tag (`hytale-vX.Y.Z`, `mc-vX.Y.Z`). Decision ids refer to `DECISIONS.md`.

## Hytale 0.4.1 (2026-12-22)

- Flight by gravity and drag was checked in game by the owner on 0.4.0 and is kept (D-010). The three ways that did not fly, `/vehiclefly`, the take-off and landing chat messages and the flight logging are removed.
- Checked headless: all four load, spawn and stand. The cleaned-up flight code itself is not yet checked in game.

## Hytale 0.4.0 (2026-12-22)

- None of the three ways to fly in 0.3.0 worked in game. A fourth, `/vehiclefly gravity`, is the default: jump to take off, look up to climb, ahead to hover, down to sink (D-010).
- While an ornithopter is ridden the server logs what the client reports, twice a second, so the next test shows what happens.
- Checked headless: all four load, spawn and stand.

Not yet checked in game: flight, block breaking (D-008), the sprint change (D-009).

## Hytale 0.3.0 (2026-12-22)

- Flight did not work in 0.2.0 (a small hop only). There are now three ways to keep the ornithopter up, chosen with `/vehiclefly state|forced|lift`; the default is `forced`. A message shows on take-off and landing (D-010).
- A driving vehicle breaks the small plants and rubble it runs into (D-008).
- No sprint: each vehicle drives at what was its sprint speed, and riding uses no stamina (D-009).
- Checked in game by the owner on 0.2.0: the lean and the tank's tracks.
- Checked headless: all four load, spawn and stand; no asset warnings.

Not yet checked in game: flight, block breaking, the sprint change.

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
