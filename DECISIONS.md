# IslandCraft - Vehicles of Arrakis: decisions

Every design decision for this mod, whichever edition it came from, with what it means for Minecraft and for Hytale. Newest first. How to add one: `..\PARITY.md`.

Status words: `todo`, `doing`, `done`, `n/a` (give the reason), `differs` (built in both, deliberately different; say how).

| # | Decision | Minecraft | Hytale |
|---|---|---|---|
| D-010 | The ornithopter flies by where the rider looks: up climbs, ahead hovers, down sinks | todo | done, flight checked in game by the owner |
| D-009 | Vehicles have no sprint; they drive at what was their sprint speed | todo | done, not yet checked in game |
| D-008 | A driving vehicle breaks the small plants and rubble it runs into | todo | done, not yet checked in game |
| D-007 | The ornithopter takes off when the rider jumps, and lands by itself at the ground | todo | 0.2.0 did not fly in game; see D-010 |
| D-006 | The tank's tracks run round with the distance driven | todo | done, checked in game by the owner |
| D-005 | A vehicle leans to the ground under its wheels instead of standing upright on one block | todo | done, checked in game by the owner |
| D-004 | The camera is held in third person while riding any vehicle, and given back afterwards | todo | done, not yet checked in game |
| D-003 | Four first vehicles: trike, quadcar, tank and a flying ornithopter, with first speeds, health and sizes | todo | done, not yet checked in game |
| D-002 | A vehicle is an item that places it; using it gets the player in, the way the game's own mounts work | todo | done, not yet checked in game |
| D-001 | Start both editions fresh | todo | todo |

## D-010: Three ways to stay in the air, to try in game (2026-12-22)

- **Decision:** a jump still takes the ornithopter off (D-007). How it then stays up is not settled: the edition offers three ways and the owner tries them in game. The one that works stays and the others are removed. A short message tells the rider when it takes off and lands, while this is being tried.
- **Why:** the owner, on 0.2.0: "flying is not working at all sadly, the jump gives it a little hop and that is all."
- **Minecraft:** not needed; the ridden entity is moved by the mod's own code. Status: todo (nothing to do until the Hytale way is chosen).
- **Hytale:** `/vehiclefly state|forced|lift`, applied at the next take-off. `state` tells the rider's client it is flying (the 0.2.0 way). `forced` (the default) also sets the rider's fly mode to forced. `lift` does not use the game's flying: the server pushes the rider's client up or down to follow where the rider looks, level when looking ahead. Status: done in 0.3.0; none of the three flew in game ("none fly"), so the rider's client appears to ignore flying and pushes while it rides.
- **Hytale, 0.4.0:** a fourth way, `gravity`, now the default. It changes only the rider's movement settings, which the client does obey for a mount (the speeds work): gravity is turned upside down to climb, and the drag raised to hover or to sink slowly. A jump takes off and climbs for a second; after that looking up climbs, looking ahead hovers, looking down sinks, and it lands when it touches the ground while not climbing. In the air it moves at 24 blocks a second. The server logs what the client reports twice a second while an ornithopter is ridden, to settle this. Status: checked in game by the owner on 0.4.0 ("tested and working great"). The log showed it climbs and sinks at 9.8 blocks a second and sinks at 1.7 while hovering.
- **Hytale, 0.4.1:** the three ways that did not fly, `/vehiclefly`, the take-off and landing messages and the logging are removed. Status: done, checked headless.
- **Minecraft, from this:** up climbs, ahead hovers, down sinks, by where the rider looks; a jump takes off. Status: todo.
- **From:** owner, 2026-12-22.

## D-009: No sprint (2026-12-22)

- **Decision:** vehicles have one driving speed, which is what their sprint speed was: trike 22.5, quadcar 16.8, tank 7.8, ornithopter on the ground 9.1 blocks a second. The sprint key does nothing and uses no stamina.
- **Why:** the owner: "Pressing shift makes the vehicles move faster but uses the sprint bar we should disable that completely BUT I like the speed they travel at when sprinting".
- **Minecraft:** one speed per vehicle; no sprint. Status: todo.
- **Hytale:** the sprint multiplier is 1 and the base speed is raised. The server also takes "sprinting" out of a rider's movement states and puts back any stamina lost while riding. Status: done in 0.3.0, not checked in game.
- **From:** owner, 2026-12-22.

## D-008: Vehicles break small things in the way (2026-12-22)

- **Decision:** a vehicle that is driving breaks the small plants (grass, ferns, flowers, bushes, brambles) and rubble under it and just ahead. They break as if they had lost their support, so they drop what they would then. A parked vehicle breaks nothing.
- **Why:** the owner: "grass and rubble break when driven on as the rubble actually interacts with the vehicles". Rubble is a solid block, so a vehicle climbed it.
- **Minecraft:** the same, for the matching plants and any small decoration blocks. Status: todo.
- **Hytale:** by block id prefix (`Rubble_`, `Plant_Grass`, `Plant_Bush`, `Plant_Bramble`, `Plant_Fern`, `Plant_Flower`), in `VehicleGroundSystem`. Status: done in 0.3.0, not checked in game.
- **From:** owner, 2026-12-22.

## D-007: Jump to take off (2026-12-22)

- **Decision:** on the ornithopter, jumping starts flight. Once flying it is steered with the game's own flying controls. It stops flying by itself when it is back within about half a block of solid ground and the rider is not climbing. A rider who gets off, or whose ornithopter is destroyed, stops flying.
- **Why:** the owner: "it flaps with jump but doesn't leave the ground". Allowing flight was not enough, since nothing in Adventure mode switches it on.
- **Minecraft:** the jump key starts flight for the ridden entity; landing the same way. Status: todo.
- **Hytale:** the server watches the ridden vehicle's movement states and sends the rider the game's "flying" state. Status: 0.2.0 did not fly in game (a small hop only); see D-010.
- **From:** owner, 2026-12-22.

## D-006: Tank tracks move (2026-12-22)

- **Decision:** the pads of both tracks travel round their loop at the speed the tank drives, backwards when it reverses. Both tracks run at the same speed, also in a turn. The drums and rollers do not turn yet.
- **Why:** the owner: "can the treads on the tank move with the movement?"
- **Minecraft:** the same, as an animated entity model. Status: todo.
- **Hytale:** the pads are nodes of the base model, each moving one pad's distance along the loop and starting again; the tank's body became an attachment to make room for them. Status: done in 0.2.0, not checked in game.
- **From:** owner, 2026-12-22.

## D-005: Vehicles lean to the ground (2026-12-22)

- **Decision:** a vehicle on the ground takes the slope of the ground under its wheels: nose up or down, leaning to a side, and raised or lowered so that it rests on them. It applies parked and ridden, and the rider leans with it. In the air it is level.
  - The lean is at most 30 degrees each way and follows the ground within about a quarter of a second.
  - Where each vehicle's wheels touch the ground is in the table in `DESIGN.md`.
- **Why:** the owner: the vehicles "pop to the height of the block"; they should "seem like independent wheels that rotate the vehicle based on the block height difference".
- **Minecraft:** the entity renderer leans the model by the ground heights at the wheels. Status: todo.
- **Hytale:** the game moves the vehicle as one upright box, so only the model leans: the server reads the ground at four points and plays one of a set of pose animations for pitch, roll and height. Status: done in 0.2.0, not checked in game.
- **From:** owner, 2026-12-22.

## D-004: Third person while riding (2026-12-22)

- **Decision:** when a player gets on a vehicle of any kind, the camera goes to third person and stays there until they get off; then they get their own view back.
  - It covers our vehicles and the game's own boats and minecarts. Animals, chairs and beds keep the player's own view.
  - The camera stays behind the rider by a distance set per vehicle (table in `DESIGN.md`), closer when a wall is in the way.
- **Why:** the owner: "the better way of doin git is forcing them into third person when they mount a vehicle of any kind", rather than changing the designs so that players can see out of them.
- **Minecraft:** the client sets the camera type to third person back on mounting, blocks the view key while riding, and restores the earlier type on dismounting. Status: todo.
- **Hytale:** the server sends a locked camera with our distance, and vanilla's reset on dismounting. Status: done in 0.1.0; server side only, not checked in game.
- **From:** owner, 2026-12-22. Leaving animals out is our reading of "vehicle".

## D-003: The first four vehicles (2026-12-22)

- **Decision:** a fast light trike, a sturdier quadcar, a slow heavy tank and an ornithopter that flies, with the numbers in `DESIGN.md`. The tank's turret and guns follow the rider's look. Wheels roll and wings beat; the tank's tracks do not move yet, and no gun fires.
- **Why:** the owner approved these designs ("Looks right") and asked to ride them. The numbers are first guesses to tune in play.
- **Art:** our own, made by script, in the look of the crashed ornithopters (Dunes of Arrakis D-029).
- **Minecraft:** the same shapes and numbers, as entity models. Status: todo.
- **Hytale:** a base model and one attachment per part, to stay under 255 nodes a file. Status: done in 0.1.0, not checked in game.
- **From:** owner, 2026-12-22.

## D-002: Vehicles work like the game's own mounts (2026-12-22)

- **Decision:** a vehicle is carried as an item, placed on the ground, and entered by using it. It stands still when nobody drives it, is not pushed by hits, and drops its item when destroyed.
- **Why:** players know it from horses and boats, and each game's own mount code gives smooth driving without lag.
- **Minecraft:** an entity ridden and steered by its first passenger. Status: todo.
- **Hytale:** a motionless NPC with vanilla's `Mount` action and a movement config per vehicle. Status: done in 0.1.0, not checked in game.
- **From:** Hytale edition, 2026-12-22.

## D-001: Start both editions fresh (2026-12-18)

- **Decision:** both editions are new code and new assets, built to `DESIGN.md`. Earlier projects, where they exist, are read for what worked and what failed, and never copied.
- **Why:** a clean start, so that each decision is made once and carried over to both games.
- **Minecraft:** a new NeoForge 26.1.2 project in `mc\`. Status: todo.
- **Hytale:** a new Hytale server 0.8.3 plugin in `hytale\`. Status: todo.
- **From:** owner, 2026-12-18.
