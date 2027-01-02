# LAN Top-Down 2D Shooter: V2 Roadmap

Companion to `top-down-v2-spec.md`. Finish each phase's **Done when** check before starting the next. Each phase can be released alone: 1.1, 1.2... then 2.0.

## Guiding Rules

Those of V1 still apply: the host decides everything, simulation and rendering stay separate, no hardcoded numbers, and a test with two windows after every phase. In addition:

- **The 10 bots play every phase.** They learn to use each new thing, so that `TenPlayersTest` also checks it.
- **Measure at the end of each phase:** time of a host tick with 10 players (about 2 ms today, 10 ms at most) and the biggest snapshot (about 490 bytes today, 1200 at most).
- **Own bullets and throws stay predicted** by the client, as in V1.
- **New rules can be turned off** in the config, and every value, state or behavior is a setting.
- **A default value that changes** reaches the files of 1.1 and later by itself. For a file of V1, its V1 value must still count as not changed.
- **Each new action gets its key** when it is written, and its line in section 9.4 of the spec.
- **Training ground first:** every new item can be tried there as soon as it exists.

## Why This Order

1. What annoys today is fixed first, starting with the lost settings: every later update needs it.
2. The new look and the options come before the new screens, which then use them at once.
3. Levels come before the gallery, the map events and the skills, which all show or use them.
4. Modes and skills come last: they combine everything else.

## Phase 1: Solid Base (1.1)

- [x] Settings and logs in the folder of the user, with a copy of the old ones at the first start
- [x] Only the changed values are active in the files, so that new defaults reach everyone
- [x] Movement keys that follow the keyboard (QWERTY, AZERTY)
- [x] Number row checked on a real AZERTY keyboard
- [x] List of the players in the waiting room, for everyone
- [x] AFK players removed after 5 minutes, with a warning, except the host
- [x] Unlimited duration, and kill goal
- [x] Statistics reset in the pause menu: their own for every player, and everyone's for the host
- [x] Mouse in all the menus, not only in the pause menu
- [x] Match settings saved and loaded with a name
- [x] Option for two guns of the same category
- [x] Own player visible during the white screen of the flashbang
- [x] More guns from destructibles for players who only have a pistol
- [x] Zoom that goes to its maximum by itself
- [x] Name of the selected item on the screen
- [x] Last death on the minimap
- [x] Kill messages with the colors of the players and what was used: guns, throwables, poison
- [x] Training ground: arrow towards the equipment area, lifetime of the dropped items for each kind
- [x] Release note: how to save the settings of 1.0.0 by hand before the update

**Done when:** an installed 1.1 is updated to a newer build, and keeps its settings.

## Phase 2: New Look and Options (1.2)

- [x] Drawing of the rounded boxes, shared by the HUD, the panels and the menus
- [x] HUD like the mock-up, with margins
- [x] Zoom indicator above the life, with a scope
- [x] Minimap with a smooth field of view
- [x] Bag, equipment panel, game log, scoreboard and pause menu in the same style
- [x] Options screen made from the list of settings: player tab and match tab
- [x] Key capture, color picker, search, reset
- [x] Values that are applied at once, and message for those that need a restart
- [x] Command line, interface only: opening, typing, history, answer

**Done when:** every setting of both files can be changed in the menu, and the match is readable from 640 × 360 to full screen.

## Phase 3: Seeing and Hearing (1.3)

- [ ] Small circle of view around the player, on the screen and for what the host sends
- [ ] Memory of what has just been seen
- [ ] Noises decided by the host, with a place that is already wrong when it is sent
- [ ] Red areas in the dark
- [ ] One class that gives every sound by its name, the only one that knows how they are made
- [ ] Sounds made by the code, distance and side, volumes
- [ ] Red line up to the first obstacle, fainter beyond the range
- [ ] Red line of the others, limited to the part in view

**Done when:** with closed eyes, a player can tell from which side a shot comes, and nothing that is sent gives the exact place of a hidden player.

## Phase 4: Living Players (1.4)

- [ ] Gun in hand and accessories sent for the players in view
- [ ] Guns, accessories, throwables and stored bonuses drawn on the players
- [ ] Animations: shot, reload, switch, dodge, hit
- [ ] Switching cooldown around the reticle and in the slot
- [ ] Items that pop out on death, with the pulse
- [ ] Effects on the screen for each bonus and malus, with their strength setting

**Done when:** in a fight, a player can tell which gun the other one holds and when they reload.

## Phase 5: Deeper Combat (1.5)

- [ ] Combat state and its sign on the HUD
- [ ] Natural regeneration out of combat
- [ ] Kill combo, with its display
- [ ] Areas that give their effect again
- [ ] Piercing bullets, on the host and in the client's own prediction
- [ ] Stored bonuses moved in the bag
- [ ] Quick use key

**Done when:** a bullet that goes through two players looks the same for the shooter, the targets and the others.

## Phase 6: Equipment Levels (1.6)

- [ ] Levels of the accessories, and the three scopes as one accessory
- [ ] Barrel (more range) and Piercing Rounds
- [ ] Levels of the bonuses and maluses, and which one wins
- [ ] Piercing bonus
- [ ] Ice Beacon
- [ ] Smoke grenade: what it hides on the screen and for what the host sends, red line, highlighted players
- [ ] Smoke drawing with ready-made noise images, measured with several smokes at the same time
- [ ] Weights of the levels, dots and names everywhere
- [ ] Levels in the equipment panel of the training ground
- [ ] Gallery, with links between guns and accessories

**Done when:** every item of the game and each of its levels can be read in the gallery and tried in the training ground, and nothing that is sent tells who is in a smoke.

## Phase 7: Living Map (1.7)

- [ ] Bonus spots, on the ground and on the minimap
- [ ] Death zone: movement, explosions, destructibles, kill messages
- [ ] Zone on the ground and on the minimap, with its way
- [ ] Spawns far from the zone and from its way
- [ ] Overdrive, on the host and in the client's own prediction
- [ ] Death zone choice when creating a server

**Done when:** 10 bots play a full match with the zone, nobody spawns in it, and the host tick stays below 10 ms.

## Phase 8: Game Modes (1.8)

- [ ] Mode, teams and gun game choices when creating a server, and in the list of servers
- [ ] Teams in the waiting room, and for those who join later
- [ ] Spawn areas of the teams
- [ ] Friendly fire, and everything that depends on it: bullets, blasts, areas, combo, scores
- [ ] Teammates: names, colors, place and direction on the minimap
- [ ] Team scores during and after the match, kill goal and statistics reset with teams
- [ ] Gun game for everyone (every 3 kills) and individual (each kill), accessories that are kept, display
- [ ] Gun game with free for all and with teams

**Done when:** a 3-team match with the gun game runs from the waiting room to the results, with players who join and leave.

## Phase 9: Skills (1.9)

- [ ] Colored icon of each skill, filled for the active ones and with a border for the passive ones
- [ ] Skills screen, saved with the player's settings
- [ ] Choice sent when joining, and checked by the host
- [ ] Active skill: key, duration, cooldown, HUD
- [ ] Survivor, Healer and Vampire
- [ ] Teleport, with its mark that can be destroyed
- [ ] Kamikaze, and who gets each kill
- [ ] Kamikaze and Wrestler in the kill messages
- [ ] Passive skills that change a value
- [ ] Wrestler, Medics, Thief and Bomber
- [ ] Jam, and the bullets that give a malus
- [ ] Skills in the bag, in the gallery and in the training ground

**Done when:** every skill works alone and with any other one, and a modified client cannot have more skills than allowed.

## Phase 10: Balance and Release (2.0)

- [ ] Full matches of 10 bots in every mode, on every map size
- [ ] Matches with real people on several computers, in every mode
- [ ] Balance: levels, skills, zone, combos
- [ ] README and pictures of the real game
- [ ] Update from 1.0 and from 1.9, with the settings

**Done when:** a group of players plays several modes in a row, and asks for another match.

## Where Each Idea of the Draft Went

| Idea of the draft | Spec | Phase |
|---|---|---|
| Sounds, and red areas for the activity in the dark | 3.3 | 3 |
| Remember what was just seen | 3.2 | 3 |
| Small circular view around the player | 3.1 | 3 |
| Kick AFK players, except the host | 2.4 | 1 |
| Guns and accessories on the player, animations, cooldown | 4.1, 4.2, 4.3 | 4 |
| Red line seen by everyone | 3.4 | 3 |
| Items that pop on death | 4.4 | 4 |
| Gallery, with the compatibilities | 6.6 | 6 |
| More guns when having only a pistol | 5.6 | 1 |
| Longer aiming line | 3.4 | 3 |
| 1 active and 4 passive skills, in their own screen | 8.4 | 9 |
| Piercing: accessory, bonus, skill | 5.5, 6.2, 6.3, 8.4 | 5, 6, 9 |
| Effects on the screen | 4.5 | 4 |
| QWERTY / AZERTY | 2.2 | 1 |
| List of the players for those who wait | 2.3 | 1 |
| Name of the selected item | 4.3 | 1 |
| Training ground: direction, dropped items | 7.5 | 1 |
| Barrel, for more range (corrected) | 6.2 | 6 |
| Levels of accessories, bonuses and maluses | 6.1, 6.2, 6.3 | 6 |
| Freeze and highlight together | 6.4 | 6 |
| Death zone, on the map and the minimap, and the spawns | 7.2 | 7 |
| Rare ultimate bonus in the death zone | 7.3 | 7 |
| Unlimited duration | 8.1 | 1 |
| Team deathmatch, 2 to 4 teams | 8.2 | 8 |
| Gun game option | 8.3 | 8 |
| Spam bonuses in order, and move them in the bag | 6.5 | 5 |
| Zoom at its maximum by itself | 6.2 | 1 |
| Combat state, its duration and its sign | 5.1 | 5 |
| Slow regeneration out of combat | 5.2 | 5 |
| Spots for throwable bonuses | 7.1 | 7 |
| Last death on the minimap | 7.4 | 1 |
| Kill combo | 5.3 | 5 |
| Areas that apply again every 0.5 s | 5.4 | 5 |
| HUD like the mock-up, smooth view on the minimap | 9.1 | 2 |
| Settings lost after an update | 2.1 | 1 |
| Options in the menu, player and match | 9.2 | 2 |
| Question: predict bullets and throws on the client? | 11 | Already done in V1, kept in every phase |

### Ideas Added Later

| Idea | Spec | Phase |
|---|---|---|
| Kill messages with colors and what was used | 9.8 | 1, 7, 9 |
| Colored icons of the skills | 8.4 | 9 |
| Own player visible during the flashbang | 4.6 | 1 |
| Statistics reset in the pause menu | 9.7 | 1 |
| Direction of the teammates on the minimap | 8.2 | 8 |
| Command line with `/`, interface only | 9.6 | 2 |
| List of all the controls | 9.4 | 2 |
| Smoke grenade | 6.7 | 6 |
| Two guns of the same category | 6.8 | 1 |
| Kill goal | 8.1 | 1 |
| Gun game for everyone or individual | 8.3 | 8 |
| Survivor, Healer, Vampire, Teleport, Kamikaze | 8.4 | 9 |
| Wrestler, Medics, Thief, Bomber | 8.4 | 9 |
| Question: noise effect for the smoke? | 11 | 6 |
