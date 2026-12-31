# LAN Top-Down 2D Shooter: Game Specification

## 1. Overview

- **Language:** Java, using only the standard library (JDK)
- **Genre:** Top-down 2D shooter, played over LAN
- **Art style:** Basic low-poly shapes only
- **Max players:** 10
- **Mode:** free-for-all only. Players can damage themselves.
- **Excluded:** text chat, voice chat (including proximity), emoji, background music
- **Sound:** no sound effects for now, except the flashbang's high-pitched tone

### Technical Notes
Everything is built from scratch as part of the game: window, game loop, screen handling, input, rendering, sound and LAN networking. No game engine or external runtime library is used.

The mockup `In-game@1x.png` is a layout guide only. Where it differs from this document, this document wins.

## 2. Game Flow

### 2.1 First Launch
Prompt the player only for:
- Name (up to 16 characters: letters, numbers, spaces and _ - . ')
- Color (applied to their pentagon), from 10 choices

### 2.2 Lobby
| Action | Details |
|---|---|
| Create server | Enter a server name (up to 24 characters) and select the match duration. Map size is selectable (random by default). |
| Join server | Lists all existing servers on the LAN. The host's IP address can also be typed in, for networks that block discovery. The host sees it on the waiting screen, with the port if it is not the usual one (`192.168.1.20:46251`). |

- The host can start the game at any time.
- Players can join after the start, up to the limit of 10.
- If a name is already used on the server, the new player gets a number: the second `Bob` becomes `Bob 2`.
- The selected time is the match duration. When it ends, the server closes, the scoreboard is shown, and players are prompted to return to the lobby.
- If the host quits, the match ends and the same scoreboard is shown with a message that the host quit. A player who leaves, or loses the connection, sees the last scores they received. There is no host transfer.

### 2.3 Spawning and Death
- Players spawn far from other players. The exact place is chosen at random among the farthest ones, so it cannot be guessed.
- On respawn, the player's death location is also factored in: the spawn point should be far from both it and other players.
- Spawn immunity lasts 2 seconds. The player is translucent during this time, and can already shoot.
- On reaching 0 HP, the player respawns after 5 seconds.
- There is no spectator mode, only a red screen with a countdown, which hides the match. A dead player is not on the map: bullets pass through.
- On death, the player drops:
  - Their guns, without accessories (config option to include them)
  - A set percentage of their ammo (default 50%), magazines included. It falls as one ammo batch, so the guns themselves are empty.
  - A set number of random stored bonuses / maluses (default 1, configurable from 1 to 6)
- Throwables are not dropped (config option to drop them).
- The player respawns with a fresh pistol. Everything not dropped is lost.
- Killing yourself counts as a death, and no one is credited with a kill.
- Using **Respawn** from the pause menu drops the usual loot. It does not count as a death, unless another player hit you in the last 5 seconds: it then counts as a death, and the last player who hit you gets the kill.

## 3. Map

- Finite grid, generated at the start of each game.
- The outer boundary is solid. Gaps between walls are at least 2 tiles wide, so a player can reach every open area.
- **Walls:** permanent obstacles that block vision and bullets.
- **Destructibles:**
  - Fill one tile. Block players, vision and bullets until destroyed. Bullets can destroy them: 75 HP by default, with more cracks as they are damaged.
  - Everyone always sees where they are, even outside the FOV.
  - Generated at the start, and more spawn over time.
  - The number at the start and the maximum are percentages of the map (3 % and 4 % by default), so they depend on its size.
  - They never appear on or right beside a player, and never close a passage. A player fits through a gap of one tile.
  - Optional: they only appear against walls (off by default).
  - Spawn frequency and amount are random but never exceed the limit.

## 4. Player

### 4.1 Appearance
A pentagon: essentially a square plus a triangular point showing the facing direction.

### 4.2 Stats

| Stat | Value |
|---|---|
| HP | 200 |
| Shield | Starts at 20, maximum 50. Absorbs damage before HP and does not regenerate. |
| Dodge charges | 3, each returning after a 3-second cooldown |

**Dodge:** a quick dash in the movement direction, with no invulnerability. The direction cannot change during a dodge. Standing still, Space does nothing and uses no charge.

### 4.3 Movement and Controls
2D movement including diagonals (normalized, so diagonals are not faster). No sprint, no jump, limited dodge.

| Input | Action |
|---|---|
| WASD / Arrow keys | Move |
| Mouse | Look and aim (cursor replaced by a reticle) |
| Left mouse button | Shoot the selected gun (can be held, depending on the gun) or throw the selected item |
| Space | Dodge |
| R | Reload (also automatic on an empty magazine) |
| Mouse scroll | Select / switch gun |
| Ctrl + Q | Drop the selected object |
| Ctrl + mouse scroll | Zoom in / out (with a scope) |
| F | Pick up gun |
| Right mouse button | Cycle through nearby guns |
| G | Select throwable slot 1 |
| Middle mouse button | Select throwable slot 2 |
| 1–6 | Select stored (throwable) bonus / malus |
| Tab (hold) | Scoreboard |
| L | Full game log |
| Esc | Pause menu |

### 4.4 Selected Object and Aiming

**Selected object:** only one thing is selected at a time.
- The pistol is selected by default, and scrolling switches guns.
- G, middle mouse or 1–6 selects that item instead.
- The selected object is the one used for aiming and the one dropped with Ctrl + Q.
- Switching has a short cooldown (0.3 s by default), during which the player cannot shoot or throw. Dropping something, pressing F or throwing starts it too.
- With one of these items selected, pressing its key again or scrolling goes back to the gun. So does using the last one.
- One click throws one item. The button must be released before the next throw, or before the gun shoots again.
- A scope does not work while one of these items is selected.
- These items are dropped one at a time. A player cannot take back what they dropped before moving away from it.
- Scrolling skips an empty slot. Switching stops a reload, which starts again from the beginning.

**Gun aim hint:** a very thin, faint white line that fades out from the player toward the mouse. It only hints at direction and is not a bullet guide.

**Throw aim:** with a throwable or bonus / malus selected:
- The white line becomes a solid red line from the player toward the cursor, capped at the item's maximum range.
- A red circle at the end marks where the item may land. It is never behind a wall or a destructible.
- The circle has a wave animation that moves back and forth (not a pulse).

### 4.5 Camera
- The player is not always at the screen center.
- Every screen shows the same part of the map (1280 × 720 pixels by default), so a bigger one is not an advantage. Only a scope shows more (see 5.2).
- Camera movement is limited by:
  - Player position
  - Mouse cursor position
  - Range of the active gun

### 4.6 Field of View
- Players see only in the direction they are facing: 100° wide and 900 pixels far by default, and farther with a scope (see 5.2). Walls hide what is behind them.
- Everything else is darkened: visibility is greatly reduced, but not fully black.
- Enemies, projectiles and items outside the FOV are hidden. Only the dimmed map (walls and destructibles) is visible.
- An enemy partly behind a wall is partly drawn.
- The host sends each player only what is in their FOV, plus a small margin so that nothing appears late when they turn or move. A bullet in view also tells where it was shot from.
- The gun pickup prompt (see 5.3) depends on distance only, so it also lists nearby guns outside the FOV.

## 5. Combat

### 5.1 Guns
Only one gun exists per category.

Categories: Pistol (default), Assault Rifle, SMG, Marksman Rifle, Sniper, Shotgun, Machine Gun, and possibly more.

Bullets are travelling projectiles, not instant hits. They stop at the first wall or player on their way, or at the range of the gun.

Each gun has its own values for:
- Range
- Fire rate
- Bullet speed
- Power (damage + knockback)
- Magazine size
- Precision (spread): how far from the aim a bullet can go, in degrees
- Stability (recoil): each shot widens the spread for a while, up to a maximum
- Pellets: a shotgun shot is several bullets, spread evenly, each with its own damage and knockback

The circle of the reticle shows the current spread at the distance of the cursor.

### 5.2 Gun Accessories
Accessories improve a gun's specs:
- Red aiming line: up to the first wall or destructible, at most as far as the range of the gun. It replaces the white line, and only the player sees it.
- Faster reload
- Bigger magazine
- Better handling stability: less recoil
- Scope (several levels), which lets the player zoom the top-down view in and out with Ctrl + scroll

**Scopes:** there are three levels. By default they show 25%, 50% or 80% more of the map in each direction, and the player sees farther by the same percentage, zoomed out or not. The angle of the view and the range of the gun do not change.
- Only the scope of the selected gun counts. The chosen zoom is kept when switching guns, as far as the other scope allows.
- A gun has one scope at most. A stronger one replaces it, and the old one is left on the ground.

**Collecting:** walking on an accessory puts it on the selected gun, or else on the other one. It stays on the ground if neither can have it. A gun can only have one of each kind, and only one scope.

**Dropping:** a gun dropped by its player keeps its accessories. Pressing **F** on a gun of a category the player already holds also takes the accessories that are missing on theirs.

**Compatibility:** some accessories only work on certain gun categories. These restrictions are set in the config file.

**Replacing a gun:** accessories carry over to the new gun if it supports them. The others, incompatible or already on the new gun, are dropped on the ground. Bullets that no longer fit in the old magazine stay with the old gun.

### 5.3 Switching and Pickup
- Replacing a gun discards the old gun **and all ammo of its category**, dropping it for others to collect.
- With an empty slot, a picked-up gun simply fills it. The selected gun does not change, unless the player was unarmed.
- To pick up a gun, approach it and press **F**.
- When near a gun, a prompt appears next to the player on screen: `F {gun_name}`.
- When near several guns, they are all shown in a vertical list. **RMB** moves the highlight through the list, wrapping around, and **F** picks up the highlighted gun.
- The closest gun is highlighted until the player presses **RMB**. The chosen gun then stays highlighted while it is near, even if another one is closer.
- The order of the list does not change while the player moves.
- The pistol can be dropped or replaced like any other gun.
- The last gun can be dropped too. The player is then unarmed until they pick up another gun or respawn.
- A gun of a category the player already holds cannot be picked up. Pressing **F** on it takes its ammo instead, and the gun stays on the ground.
- With both slots full, picking up a gun discards the active one and replaces it.

### 5.4 Ammo
- No carry limit.
- Collected automatically. Supply is limited naturally, since all ammo originally comes from destructibles and starting guns. Deaths and discarded guns only put existing ammo back on the map.
- Only ammo matching a held gun can be collected. From a batch, the player takes the matching categories and the rest stays on the ground.
- When several players are close enough, the closest one is served first.
- A batch only contains categories whose gun can be found on the map, plus the starting gun's.

### 5.5 Damage Feedback
- Screen hit flash
- Small knockback on the target, based on hit direction, gun power and proximity. Walls stop it, and a protected player (such as during spawn immunity) is not pushed.
- Red arrow around the hit player pointing to the source of the hit. Only the hit player sees it, and it fades out.

## 6. Items (Destructible Drops)

When throwable or bonus / malus slots are full, matching items cannot be collected and stay on the map.

| Item | Effect |
|---|---|
| Gun | Drop rate differs by category. |
| Heal | Small, instant heal. |
| Ammo | A batch for 2–3 gun categories at once. Amount depends on category (e.g. less for Sniper, 30 for SMG). |
| Shield | Either refills shield to the maximum of 50, or grants a temporary unbreakable shield. When that expires, the previous shield value returns. |
| Throwable | See 6.1. |
| Gun accessory | See 5.2. |
| Bonus / Malus | See 6.2. |

Dropped items are removed after a set time.

**Heal and shields:**
- Used at once by walking on them. When several players are close enough, the closest one who needs it gets it.
- A heal stays on the map for a player with full HP, and so does a shield refill for a full shield.
- An unbreakable shield absorbs every hit completely: no HP or shield is lost, and the shooter gets no damage. The hit still pushes the player and shows its arrow.
- Taking another unbreakable shield starts its time again, without adding to it.

**Destructible drops:**
- Each destroyed destructible drops 1–2 things.
- An ammo batch (2–3 gun categories) counts as one thing.
- Every drop has a **weight** in the config: guns, ammo, accessories, bonuses, maluses, heal, shield and throwables. A drop's chance is its weight divided by the total of all weights.

### 6.1 Throwables
- **Grenade**
- **Flashbang:** the target's screen goes completely white, with a high-pitched tone
- **Ricochet projectile**
- **Proximity mine**

Thrown toward the cursor, up to a maximum range that depends on the item:

| Item | Range |
|---|---|
| Bonus / malus | Short |
| Proximity mine | Medium |
| Grenade | Long |

The flashbang range is set in the config, like all the others.

**Blast:**
- Weaker far from its center, and it pushes the players away.
- Walls stop it. A destructible does not: it is damaged, and what is behind it too.
- It also hurts its thrower, unless self-damage is off in the config.
- A thrown item passes over the players, except the ricochet, which explodes near them.

**Grenade:** explodes 1.5 s after the throw.

**Flashbang:**
- It blinds everyone near it who looks at it, the thrower included. Turning away or hiding behind a wall or a destructible protects. So does the spawn immunity, but not the invulnerability.
- The closer it is, the longer it lasts. The white screen then fades out.
- It does no damage. During the white screen, the host sends nothing about the other players.
- Only the blinded players hear the tone. Its volume is in each player's own file.

**Proximity mine:**
- Everyone who looks at it can see it. It has a red light, unlike the one to pick up.
- 1.5 s after the throw, it explodes when a player comes near, the thrower included, but not through a wall.
- After 60 s, it disappears without exploding.

**Ricochet projectile:**
- **Aim line:** the solid red line runs from the player to the first wall in the aimed direction, then reflects **once only**. The reflected part fades out, and its length is configurable. There is no landing circle.
- **Flight:** it bounces a configurable number of times (4 by default) on the walls and the destructibles before exploding. It also explodes after 4 s.
- **Proximity trigger:** it also explodes when a player is within a configurable distance.
- **Arming delay:** for a short, configurable time after the throw, the proximity trigger is off, so it does not blow up on the sender immediately. After that it can damage anyone, including the sender.

### 6.2 Bonuses and Maluses
All are temporary and come in two types:
- **Instant:** takes effect immediately and is never stored.
- **Throwable:** stored in the inventory. When thrown, it deploys a short-lived area of effect that affects anyone inside it.

**Throwable ones:**
- They are collected by walking on them, one per slot, and do nothing until they are thrown. The other slots keep their keys when one is used.
- They fly at most 250 pixels, over the players, and stop in front of walls and destructibles.
- The area appears where they land, for 3 to 5 seconds. Its radius is 80 to 120 pixels.
- The effect starts once per player and per area, for its normal duration, even if the player leaves the area at once.
- It works for everyone, the thrower included. A bonus also helps an enemy who enters its area.
- Walls stop the area, destructibles do not.
- A player who just spawned gets nothing until their immunity ends.

| Bonuses | Maluses |
|---|---|
| Speed | Slow motion |
| Health boost (maximum HP +20 to +50) | Freeze |
| Regeneration | Poison |
| Power up | Blindness (greatly reduced visibility) |
| 360° FOV | Highlight (target shown on everyone's screen, bypassing FOV) |
| Bullet speed (increased by a set percentage) | |
| Invulnerability (see below) | |

**Bonus rules:**
- Speed only changes the walk, not the dodge.
- The health boost also gives its HP at once.
- Power up and bullet speed count for the bullets shot while they are active, even if they end during the flight. Power up also damages the destructibles more.
- An instant bonus is always taken by the closest player, even if it is already active or useless at that moment.
- The host counts the time, so a player who sends nothing does not keep a bonus longer.

**Malus rules:**
- An instant malus affects the player who walks on it, so it is better to go around it.
- Slow motion only changes the walk, not the dodge.
- A frozen player cannot walk or dodge, but can still aim, shoot and be pushed by hits.
- Poison takes HP directly, without the normal shield, and can kill. The player who threw it gets the damage and the kill. For an instant one or their own, nobody gets the kill, but it counts as a death. With self-damage off in the config, their own poison does nothing to them. It does nothing during an invulnerability, a spawn immunity or an unbreakable shield.
- Blindness makes the field of view shorter. The host then also sends less.
- A highlighted player is seen by everyone, through walls and outside the field of view. When they are off screen, an arrow in their color at the border of the screen points at them. Only their bullets stay hidden as usual.

**Stacking:** getting an effect that is already active refreshes its duration without adding strength.

**Health boost ending:** the maximum HP returns to normal, and any HP above it is lost.

**Invulnerability:** for a short, set time, affected players cannot take damage, but also cannot use guns or throwables (including thrown bonuses / maluses). Hits do not push them either. They can still reload, switch and pick up guns.

## 7. Visual Design

### 7.1 World Objects

| Object | Visual |
|---|---|
| Gun | Low-poly shape, distinct color per category |
| Heal | Green orb |
| Ammo | Rectangle in the color of its gun category |
| Shield | Blue hexagon, with a second one around it for the unbreakable shield |
| Throwable | Diamond, distinct color per type |
| Gun accessory | Basic low-poly shape in yellow (yellow is reserved for accessories) |
| Instant bonus / malus | Its icon from 7.2 |
| Throwable bonus / malus | Its icon from 7.2, inside a circle |

### 7.2 Bonus and Malus Icons

| Effect | Icon |
|---|---|
| Speed | Cyan double up-arrow |
| Health boost | Green plus with a small up-arrow |
| Regeneration | Green plus with a small plus |
| Power up | Orange double up-arrow |
| Bullet speed | Pink double up-arrow |
| Invulnerability | White hexagon |
| 360° FOV | White eye |
| Slow motion | Black double down-arrow |
| Freeze | Ice-blue cross (×) |
| Poison | Purple orb |
| Blindness | Dark orb |
| Highlight | White orb |

### 7.3 Thrown Effects
- **In flight:** small ball in the bonus / malus color.
- **Area of effect:** circle on the ground with a solid colored border and a translucent fill of the same color.
- **On a player:** colored outline for an active bonus, malus or unbreakable shield.
- **Several effects at once:** the outline shows the most recent one that has an on-player visual. The HUD shows them all.
- **Invulnerable player:** white outline, with the player rendered translucent.
- **360° FOV:** no visual effect on the player by default, so a white outline on an opaque player means highlighted.
- **Config option:** each effect can have its on-player visual turned on or off.

## 8. HUD and Inventory

| Element | Position | Details |
|---|---|---|
| Gun slots (2) | Bottom center, horizontal | Pistol by default, second slot empty. Gun silhouettes, each showing its ammo and accessories. |
| HP bar | Above gun slots, same total width | White for remaining HP, translucent grey otherwise. |
| Shield bar | Small bar above HP bar | Blue for remaining shield, translucent grey otherwise. Light blue for the time left of an unbreakable shield. |
| Throwable slots (2) | Left of gun slots, vertical, same height | Up to 2 kinds, 5 throwables in total. |
| Throwable bonus / malus inventory (6) | Bottom left, vertical | Keys 1–6. |
| Active effects | Top center, horizontal | Current bonuses and maluses. Maluses have a red border. A translucent grey pie over each icon shows the remaining duration and depletes as time runs out. |
| Notifications | Top center, below active effects | Temporary floating text. |
| Kill and death counters | Top right, above the match timer | Two sections: blue for kills, red for deaths. |
| Match timer | Top right, between the counters and the minimap | Remaining match time. |
| Minimap | Top right, below the match timer | See 8.1. |

### 8.1 Minimap
Pixel-style display matching the grid. It shows **only**:
- Walls
- The player's position
- The player's FOV

### 8.2 Scoreboard (hold Tab)
For every player: kills, deaths, K/D ratio, damage and ping. The best player is first: most kills, then fewest deaths, then most damage. Without a death, the K/D ratio is the number of kills. Damage is the HP and shield really taken from other players: what exceeds the remaining HP does not count. A player who leaves loses their score.

### 8.3 Game Log
- Events: join, quit, spawn, kill. Only respawns are shown as spawns, since entering the match is already shown as a join.
- Shown as temporary notifications.
- Press **L** for the full log with timestamps.

### 8.4 Pause Menu (Esc)
- Resume
- Respawn
- Controls list
- Quit

## 9. Configuration

All values and rule toggles live in one central, editable config file, organized into the sections below. None are hardcoded. Numbers and rules stated in this document are the **defaults**.

The **host's config governs the match** and is sent to players when they join. Only controls and display preferences are read from each player's own file.

### 9.1 Match rules (host)

| Section | Settings |
|---|---|
| `match` | Player limit (10), duration choices, respawn delay (5 s), spawn immunity (2 s), spawn distance weighting (others vs. death location), self-damage (on) |
| `map` | Size presets, random size range, wall density, grid tile size |
| `destructibles` | HP, starting and maximum percentage of the map, spawn interval range, spawn amount range, distance from players, only next to walls (off), block vision (on), block bullets (on) |
| `player` | HP (200), starting shield (20), maximum shield (50), shield regeneration (off), shield regeneration amount and time interval (used when regeneration is on), movement speed, collision size, knockback duration |
| `dodge` | Charges (3), cooldown (3 s), distance, duration, invulnerability (off) |
| `view` | FOV angle and distance, darkness level, hide enemies, projectiles and items outside FOV (on), size of the visible area, camera limits (the zoom of each scope is its strength in `accessories`) |
| `guns` (per gun) | Range, fire rate, bullet speed, damage, knockback, proximity falloff, magazine, reload time, spread, recoil, maximum recoil, recoil recovery, pellet count, hold to fire, starting ammo, color, drop weight, amount per ammo batch |
| `switching` | Gun switch cooldown (0.3 s), pickup distance (60 pixels) |
| `accessories` (per accessory) | Strength, compatible gun categories, drop weight |
| `ammo` | Categories per batch (2–3), auto-collect distance (40 pixels) |
| `drops` | Items per destructible (1–2), weight for every item type and variant (the guns, accessories, bonuses, maluses and throwables have theirs in their own sections), dropped-item lifetime, heal amount (40 HP), unbreakable shield duration (5 s), collect distance of heals, shields, bonuses, maluses, accessories and throwables (40 pixels) |
| `death` | Drop guns (on), include accessories (off), ammo percentage (50%), bonus / malus count (1–6, default 1), drop throwables (off), recent hit window that makes a menu respawn count as a death (5 s) |
| `inventory` | Starting gun (pistol), gun slots (2), throwable slots (2), total throwables (5), bonus / malus slots (6) |
| `throwables` (per item) | Damage, blast radius, proximity falloff, knockback, throw range, flight speed, duration (fuse or lifetime), drop weight |
| `throwables` (mine and ricochet) | Trigger distance, arming delay. Ricochet: bounce count, reflected aim line length |
| `throwables` (flashbang) | Flash duration, fade, tone pitch and length |
| `effects` (per bonus / malus) | Strength, duration, area radius and duration, cleared on death (on), on-player visual (on, except 360° FOV), drop weight of the instant ones and of the throwable ones |
| `effects` (all the throwable ones) | Throw range (250 pixels), flight speed |
| `network` | Port, tick rate, smoothing delay (how late the other players are shown, for smooth movement), connection timeout, only this computer (off, to test with several windows) |

### 9.2 Player preferences (each player's own file)

| Section | Settings |
|---|---|
| `profile` | Name, color |
| `controls` | Key and mouse bindings |
| `display` | Window mode (fullscreen, borderless or windowed), window size, aim line opacity, effect timer pie opacity, notification duration, hit flash strength, hit arrow duration |
| `sound` | Volume of the flashbang tone |
| `debug` | Log level |
