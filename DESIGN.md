# IslandCraft - Vehicles of Arrakis: design

The game-neutral description of this mod. The Minecraft edition (`mc\`) and the Hytale edition (`hytale\`) are both built to it. It changes only through `DECISIONS.md` (rules in `..\PARITY.md`).

Status: started 2026-12-22 with four rideable vehicles. Sections are filled in as the rewrite settles them.

## Purpose

Vehicles to ride across Arrakis, in the look of the crashed ornithopters of Dunes of Arrakis.

## Owns

- The trike, the quadcar, the tank and the ornithopter: their looks, how they drive and their items.
- The camera while riding a vehicle.

## Never touches

*Not written yet.*

## Links to other mods

Links are optional: the mod must still work on its own.

*Not written yet.*

## How it plays

- A vehicle is an item. Placing it puts the vehicle on the ground; using the vehicle gets the player in (D-002).
- Ground vehicles drive where the rider looks and can hop over obstacles. The ornithopter also flies: jumping takes it off, and it lands by itself when it comes down to the ground (D-003, D-007).
- A vehicle on the ground leans to the slope under its wheels (D-005). The tank's tracks run round as it drives (D-006).
- While riding any vehicle the player sees it from behind, in third person, and cannot switch to first person. Getting off gives the old view back (D-004).
- A vehicle that is destroyed drops its item.

## Rules and numbers

Gameplay numbers in game-neutral units (blocks, seconds, points). Both editions use them unless a decision says otherwise.

First values, to be tuned in play (D-003, D-004). Vehicles have no sprint (D-009), and a driving vehicle breaks the small plants and rubble it runs into (D-008):

| Vehicle | Speed (blocks a second) | Health (points) | Hitbox (wide x high, blocks) | Camera behind the rider (blocks) |
|---|---|---|---|---|
| Trike | 22.5 | 80 | 2 x 2.4 | 9 |
| Quadcar | 16.8 | 140 | 2.6 x 2.8 | 10 |
| Tank | 7.8 | 400 | 3.4 x 3.6 | 14 |
| Ornithopter | 9.1 on the ground, 24 flying | 120 | 2.6 x 3 | 13 |

The game's own boats and minecarts: camera 6 blocks behind the rider.

Where the wheels touch the ground, from the vehicle's middle, for the lean (D-005):

| Vehicle | Front (blocks) | Rear (blocks) | To each side (blocks) |
|---|---|---|---|
| Trike | 3.3 | 2.05 | 1.9 |
| Quadcar | 2 | 2 | 2.25 |
| Tank | 3.2 | 3.2 | 2.25 |
| Ornithopter | 2.5 | 2.5 | 1.5 |

## Done for 1.0

*Not written yet.*

## Open questions

- The earlier scope has no "done for 1.0" line yet.
- How players get vehicles in survival (no recipes yet).
- Whether the guns fire. They are only for show now.
- Seats for passengers, fuel, engine sounds.

## Earlier work to observe (read only, never copied)

Minecraft:
- None.

Hytale:
- A probe prompt only (far-terrain view for flyers).

Planning and prompts:
- Hytale prompts: `C:\Apps\Arrakis\prompts\vehicles-of-arrakis`
- Scope: `C:\Apps\Arrakis\project\SCOPE.md` section 12
