# IslandCraft - Vehicles of Arrakis: decisions

Every design decision for this mod, whichever edition it came from, with what it means for Minecraft and for Hytale. Newest first. How to add one: `..\PARITY.md`.

Status words: `todo`, `doing`, `done`, `n/a` (give the reason), `differs` (built in both, deliberately different; say how).

| # | Decision | Minecraft | Hytale |
|---|---|---|---|
| D-004 | The camera is held in third person while riding any vehicle, and given back afterwards | todo | done, not yet checked in game |
| D-003 | Four first vehicles: trike, quadcar, tank and a flying ornithopter, with first speeds, health and sizes | todo | done, not yet checked in game |
| D-002 | A vehicle is an item that places it; using it gets the player in, the way the game's own mounts work | todo | done, not yet checked in game |
| D-001 | Start both editions fresh | todo | todo |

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
