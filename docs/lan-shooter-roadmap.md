# LAN Top-Down 2D Shooter: Build Roadmap

Companion to `lan-shooter-spec.md`. Finish each phase's **Done when** check before starting the next.

## Guiding Rules

- **The host decides everything.** Clients send input; the host simulates and sends back state. This applies from the first line of gameplay code.
- **Keep simulation and rendering separate**, so the game logic can be tested without a window.
- **No hardcoded numbers.** Every value goes in the config file when the feature is written.
- **Test with two clients** after every phase from Phase 2 onward.

## Suggested Technical Choices

These are proposals, not spec requirements. Confirm them in Phase 0.

| Area                                     | Choice                                                                                  |
| ---------------------------------------- | --------------------------------------------------------------------------------------- |
| Window                                   | Swing `JFrame` with an AWT `Canvas`                                                     |
| Game loop                                | Dedicated thread, fixed time step, timed with `System.nanoTime()`                       |
| Screens (name, lobby, match, results)    | Own small screen manager                                                                |
| Input                                    | AWT key, mouse, mouse motion and mouse wheel listeners, queued for the game loop thread |
| Rendering                                | Java2D (`Graphics2D`) with a `BufferStrategy`                                           |
| Reliable messages (join, events, scores) | TCP (`java.net.Socket`)                                                                 |
| Frequent messages (input, positions)     | UDP (`java.net.DatagramSocket`)                                                         |
| Server discovery                         | UDP broadcast                                                                           |
| Sound (flashbang only)                   | `javax.sound.sampled`                                                                   |
| Config file                              | `.properties` file (`java.util.Properties`), with section names as key prefixes         |
| Logging                                  | `java.util.logging`                                                                     |
| Unit tests                               | JUnit (development only, not shipped with the game)                                     |

## Phase 0: Foundation

- [x] Set up the project and build scripts (`run.bat` and `test.bat`), with no runtime dependencies beyond the JDK
- [x] Set up version control
- [x] Define packages: keep `root`, `root.gamestate`, `root.listener` and `tools`, and add `net`, `render`, `ui`, `config` and `game` (match logic, without drawing)
- [x] Create the window, with fullscreen, borderless and windowed modes (windowed lets two clients run on one PC)
- [x] Build the game loop: fixed-rate simulation ticks, with rendering at its own rate
- [x] Build input handling: keys, mouse buttons, movement and wheel, with Ctrl combinations
- [x] Make Tab reach the game (disable focus traversal), and release all held keys when the window loses focus
- [x] Create the config loader, with the sections from the spec, defaults and validation
- [x] Separate host match rules from each player's controls and display preferences
- [x] Build the screen manager and screen flow: name, lobby, match, results
- [x] Shut down cleanly on every exit path, so sockets close and other players are notified
- [x] Set up debug logging and a unit test framework

**Done when:** a window opens, runs a fixed-rate loop, reads input and loads the config.

## Phase 1: Movement and Map

- [x] Generate the grid map with walls, ensuring all open areas are connected
- [x] Map size presets, random by default, with a solid outer boundary
- [x] Draw the pentagon player
- [x] Normalized 8-direction movement and wall collision
- [x] Mouse aiming and reticle cursor
- [x] Faint fading white aim line
- [x] Camera driven by player position, cursor and gun range (use a placeholder range from the config until guns arrive in Phase 3)
- [x] Dodge: Space, 3 charges, cooldowns
- [x] Run the simulation at a fixed tick rate, independent of rendering

**Done when:** one player can move, aim and dodge around a generated map.

## Phase 2: LAN Multiplayer

- [x] First-launch name and color screen
- [x] Define the message protocol, including a version check
- [x] Hand network messages safely to the game loop thread
- [x] LAN server discovery and the server list
- [x] Join by IP address, for networks that block discovery
- [x] Create server screen (name, duration, map size)
- [x] Host start, mid-match join, 10-player limit
- [x] Run the host's own player through the same path as other clients
- [x] Send the host's match config to each player on join
- [x] Handle server full, failed joins and duplicate names
- [x] Sync map, input and player state
- [x] Client smoothing (interpolation, then prediction of own movement)
- [x] Ping measurement, disconnects and host quit
- [x] Join and quit events
- [x] Test with simulated delay and packet loss, and with the firewall enabled

**Done when:** two computers on the same network move smoothly in one match.

## Phase 3: Combat and Match Loop

- [x] Pistol: shooting, magazine, reload (R and automatic)
- [x] Left mouse firing, with per-gun hold or single-shot behavior
- [x] Travelling projectiles with per-gun bullet speed, and host-side hit detection that fast bullets cannot skip past
- [x] Spawn placement far from other players; on respawn, also far from the player's death location
- [x] HP and shield, with shield absorbing first
- [x] Knockback, hit flash and red direction arrow
- [x] Death, 5-second red screen, respawn, 2-second immunity
- [x] Kill, death and damage tracking (killing yourself counts as a death, with no kill for anyone)
- [x] Kill and spawn events
- [x] Match timer, end scoreboard, return to lobby

**Done when:** a full match can be played from lobby to scoreboard with pistols.

## Phase 4: Field of View

- [x] Vision cone blocked by walls
- [x] Make cone angle and range configurable, ready for scopes and 360° FOV
- [x] Dim everything outside it and hide enemies, projectiles and items there
- [x] Have the host send each client only what that player can see

**Done when:** enemies behind walls or outside the cone are never shown.

## Phase 5: Destructibles, Guns and Ammo

- [x] Destructibles: initial placement, respawning, limit, blocking and damage
- [x] Never spawn destructibles on players, or in a way that seals off areas
- [x] Never spawn destructibles on items
- [x] Make destructibles block the field of view until destroyed
- [x] Weighted drop tables (1–2 drops per destructible) and dropped-item lifetime
- [x] All gun categories with their own shapes and colors
- [x] Precision (spread), stability (recoil) and knockback by power and proximity
- [x] Shotgun multiple pellets
- [x] Two gun slots, scroll to switch, F to pick up, discard rules, no duplicate categories, unarmed state
- [x] One selected gun at a time, with a switch cooldown
- [x] Ctrl + Q to drop the selected gun
- [x] Pickup prompt `F {gun_name}` next to the player, with a vertical list and RMB cycling for several guns
- [x] Have the host also send the nearby guns outside the field of view, for this prompt
- [x] Ammo batches and automatic collection, leaving the categories that do not match
- [x] Item visuals for guns, ammo, heal, shield and accessories
- [x] Heal and both shield pickups
- [x] Accessories: aiming line, reload, bigger magazine, stability
- [x] Scopes: several levels, zoom with Ctrl + scroll
- [x] Accessory compatibility per gun category, from the config
- [x] When replacing a gun, carry over compatible accessories and drop incompatible ones
- [x] Death drops: guns and a configured percentage of ammo
- [x] Accessories in the death drops, only if enabled

**Done when:** players can loot, swap and upgrade guns, and all clients see the same items.

## Phase 6: Throwables and Effects

- [x] Two throwable slots (G, middle mouse), 5 in total
- [x] Single selected object: a gun or a throwable
- [x] Ctrl + Q also drops the selected throwable
- [x] Select with G or middle mouse; throw with left mouse
- [x] The same for a stored bonus / malus, selected with 1–6
- [x] Red throw line, maximum range per item, landing circle with wave animation
- [x] Ricochet: aim line with one fading reflection, bounce limit, proximity trigger and arming delay
- [x] Add the instant bonuses and maluses to the drop tables
- [x] Add the throwables to the drop tables
- [x] Add the throwable bonuses and maluses to the drop tables
- [x] Visuals of the throwables: diamonds, balls in flight and explosions
- [x] Visuals of the throwable bonuses / maluses: circled icons, balls in flight and area circles
- [x] Grenade, flashbang with tone, ricochet projectile, proximity mine
- [x] One shared system for timed effects
- [x] Instant bonuses and maluses
- [x] Throwable bonuses and maluses with areas of effect
- [x] Bullet speed bonus (percentage from config, pink double up-arrow)
- [x] Invulnerability: no damage, no guns, white hexagon, translucent player with white outline
- [x] No throwing during the invulnerability
- [x] Six inventory slots (keys 1–6)
- [x] Full-slot rule for the throwables: they stay on the map
- [x] Full-slot rule for the bonuses / maluses
- [x] Add the configured number of random bonuses / maluses to death drops
- [x] Effect rules: refresh duration on repeat, expiry (including HP capped when Health boost ends) and clearing on death
- [x] Player outlines (most recent effect wins)
- [x] Self-damage
- [x] Per-effect config option for the on-player visual (off by default for 360° FOV)

**Done when:** every item in the spec works and expires correctly for all players.

## Phase 7: Training Ground, Bag and Damage Numbers

**Missing match settings** (rules and values that are still fixed in the code):

- [x] Shield regeneration: make the existing setting work, and add its amount and interval
- [x] Walls: minimum and maximum length, chance of an L shape
- [x] Size of the bullets and of the thrown items
- [x] Shooting and throwing during the spawn immunity, automatic reload
- [x] Blasts: through walls, through destructibles, damage to destructibles; mines and ricochets triggered by their thrower
- [x] Effects: areas through walls, areas on their thrower, poison through the shield, deadly poison, shooting while frozen, attacking while invulnerable
- [x] Allow 0 stored bonuses / maluses dropped on death

**Bag** (before the training ground, because the equipment area uses it):

- [x] Open and close the bag with B, in a match, without pausing the game
- [x] Left side panel with every equipment slot: guns and their accessories, ammo, throwables, stored bonuses / maluses
- [x] Text details of every item, from the values of the config
- [x] While it is open, the mouse only controls the bag: no aiming, shooting or throwing
- [x] Drag anything out of the panel to drop it on the ground
- [x] Drag an accessory to the other gun, or swap it with the one of the same kind
- [x] Show which slots can take the dragged accessory, using the compatibility rules of the config
- [x] Have the host check and apply every bag action, and test it with delay and packet loss

**Damage numbers** (before the training ground, because the targets use them):

- [x] Show the damage of each hit to the player who made it, in every kind of game: guns, blasts and poison
- [x] Have the host send the real damage, only to that player, and only for a target in their field of view
- [x] Settings to turn them off, and to show them outside the field of view
- [x] Add the pellets of one shot together, and test it with delay and packet loss

**Training ground:**

- [x] Load a map from a text grid file, and refuse a wrong one with a clear message (size, border, unknown character, closed area)
- [x] Draw the training map: large, few walls, no destructibles
- [x] "Training ground" in the lobby menu, which starts a solo game without opening a server on the network
- [x] No time limit and no scoreboard at the end: leaving goes back to the lobby
- [x] Equipment area: visible on the ground, with its prompt
- [x] The bag also works in the training ground
- [x] Equipment panel on the right side of the bag, with every item of the game, to drag into the slots
- [x] Targets placed by the map file, with one color per behavior: still, defined movement, random movement, show / hide. Refuse a map where a circle touches a wall
- [x] HP bar of the targets, which break and come back after a delay
- [x] Make guns, blasts, the ricochet, mines, slow motion, freeze and poison work on the targets
- [x] Unit tests for the map file, the bag actions, the equipment area and the targets

**Done when:** a player can enter the training ground from the menu, take any equipment and try it on every kind of target, and the bag and the damage numbers work the same way in a match between two computers.

## Phase 8: HUD and Menus

- [x] Gun silhouettes, ammo, HP and shield bars
- [x] Reload indicator
- [x] Dodge charges
- [x] Throwable, inventory and active-effect displays
- [x] Depleting grey pie over each active effect icon
- [x] Blue kill and red death counters, then the match timer, above the minimap
- [x] Minimap showing only walls, own position and own FOV
- [x] Tab scoreboard
- [x] Notifications and full log (L)
- [x] Pause menu: resume, respawn, controls, quit
- [x] Menu respawn drops the usual loot, and counts as a death with a kill for the attacker only after a recent hit
- [x] Custom key bindings in each player's own file, shown wherever a key is written
- [x] Opacity of the white aim line in each player's own file

Build a plain version of each element earlier if a phase needs it for testing.

**Done when:** all information is visible on screen without debug output.

## Phase 9: Testing and Release

- [x] Full match of 10 bots on the largest map, through the network of one computer
- [ ] Play with 10 people, on several computers
- [x] Unit tests for damage, shield, inventory and drop rules
- [x] Check performance and network traffic on the largest map
- [x] Test disconnects, late joins and host quit
- [ ] Balance values through the config
- [x] Package a runnable JAR with the default config (GitHub workflow on each version tag, also makes a Windows installer)
- [x] Write a short README: how to run, host and join

**Done when:** a full 10-player match runs without crashes or desyncs.
