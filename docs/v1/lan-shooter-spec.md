# LAN Top-Down 2D Shooter: Game Specification

## 1. Overview

- **Language:** Java, using only the standard library (JDK)
- **Genre:** Top-down 2D shooter, played over LAN
- **Art style:** Basic low-poly shapes only
- **Max players:** 10
- **Modes:** free-for-all on a server, and a solo training ground (see 2.4). Players can damage themselves.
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
| Training ground | Starts a solo game at once, with nothing to choose. See 2.4. |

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
  - A set number of random stored bonuses / maluses (default 1, configurable from 0 to 6)
- Throwables are not dropped (config option to drop them).
- The player respawns with a fresh pistol. Everything not dropped is lost.
- Killing yourself counts as a death, and no one is credited with a kill.
- Using **Respawn** from the pause menu drops the usual loot. It does not count as a death, unless another player hit you in the last 5 seconds: it then counts as a death, and the last player who hit you gets the kill. Only hits that took HP or shield count, poison included. In both cases, the respawn takes the usual 5 seconds, so it is not a way to escape.

### 2.4 Training Ground
A place to try the equipment alone, chosen in the lobby menu.
- **Solo:** it is not on the network, so nobody can see or join it.
- **Same rules as a match**, with the match rules of the player's own config, except for what follows.
- **Map:** always the same one, read from a file (see 3.1). It is large, with fewer walls than a generated map.
- **No destructibles**, so nothing is found on the map. All the equipment comes from the equipment area.
- **No time limit:** the match timer and the ping are hidden. Leaving goes back to the lobby, without a scoreboard.
- A dead player respawns as usual, at one of the spawn points of the map.

**Equipment area:** a marked zone on the ground, next to the spawn points.
- Inside it, a prompt appears next to the player: `B Equipment`.
- Opening the bag there (see 8.5) also opens an equipment panel on the right side. It lists every item: guns, ammo, accessories, throwables, stored bonuses / maluses, heal and shields.
- Items are dragged from this panel into the bag. A click puts one in the first slot that can have it without replacing anything; without such a slot, a short message tells it. The supply is unlimited.
- With a full slot, the new item replaces the one it is dragged on. The old one disappears instead of falling on the ground.
- A gun comes with a full magazine and its starting ammo. It takes the accessories of the gun that it replaces, those that it can have.
- Heal, shields and ammo work at once, released anywhere in the bag. Ammo gives a batch for each gun of the player.
- The usual limits still apply: number of slots, compatible accessories, one gun per category.
- Leaving the area closes the equipment panel, but not the bag.

**Targets:** round shapes with rings, so they do not look like players. Their color tells how they behave:

| Color | Behavior |
|---|---|
| White | Stands still |
| Blue | Moves in a defined way: left and right, up and down, or in a circle |
| Orange | Moves in random directions, and changes at random moments |
| Purple | Stands still, but appears and disappears at regular intervals |

- The map file gives the place and the behavior of each target (see 3.1). They never leave the floor: a wall makes them turn back.
- They have the size and the HP of a player, without a shield. A bar above them shows the HP left.
- Each hit shows its damage as a number, as in every game (see 5.5).
- At 0 HP, a target breaks. It comes back at its first place after 3 seconds, with all its HP.
- Guns, blasts, the ricochet, mines, slow motion, freeze and poison work on them as on a player. Hits do not push them. The other effects and the flashbang do nothing.
- An outline shows the last malus on a target, as on a player.
- While a purple target is hidden, nothing can hit it, the poison takes nothing and bullets pass through. It fades for a short moment before it disappears.
- They follow the field of view like enemies: hidden behind walls and outside the cone.
- They do not attack, do not block the player, and do not count as kills.

## 3. Map

- Finite grid, generated at the start of each game. Only the training ground uses a map from a file (see 3.1).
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

### 3.1 Map Files
A predefined map is a plain text file, delivered with the game in `assets/maps`. One character is one tile, and one line is one row:

| Character | Tile |
|---|---|
| `#` | Wall |
| `.` | Floor |
| `S` | Floor, where a player can spawn |
| `E` | Floor of the equipment area |
| `T` | Floor, with a target that stands still |
| `-` | Floor, with a target that moves left and right |
| `\|` | Floor, with a target that moves up and down |
| `O` | Floor, with a target that moves in a circle around this tile |
| `R` | Floor, with a target that moves at random |
| `H` | Floor, with a target that appears and disappears |

A tiny example (the real one is 80 × 60 tiles, like a large generated map):

```
################
#........T...H.#
#..EEE....##...#
#..EEE....#..|.#
#.......-......#
#..S..S.....#..#
#........R..#..#
################
```

- All the lines have the same length, and the border is made only of walls.
- There is at least one `S`, and every floor tile can be reached. As on the generated maps, gaps between walls are at least 2 tiles wide.
- The circle of an `O` target must not touch a wall. It depends on the circle radius of the config (`training`).
- A wrong file is refused, with a message that gives the line and the problem. The training ground then does not start, and the lobby shows this message.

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
| B | Open / close the bag (see 8.5) |
| Tab (hold) | Scoreboard |
| L | Full game log |
| Esc | Pause menu |

**Custom keys:** this table gives the defaults. Each player can change them in the `controls` section of their own file (see 9.2). They are read when the game starts.
- Each action has one or more keys, mouse buttons or wheel directions, separated by commas, alone or with Ctrl: `controls.dodge = SPACE, MOUSE_4`, `controls.drop = CTRL+Q`.
- The wheel cannot be used for what is held: moving, shooting and the scoreboard.
- Something without Ctrl also works while Ctrl is held, unless this combination does something else.
- The same key cannot do two things: both actions then go back to their defaults, with a warning in the log. So does an action with an unknown key.
- Esc, the keys of the menus, F1 to F3 and the left click inside the bag never change.
- The prompts, the slots, the panels and the controls list show the keys of the player.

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

**Moving:** in the bag (see 8.5), accessories can be moved from one gun to the other, swapped, or dropped.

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

**Damage numbers:** in every kind of game (match, training ground, and any later one), each hit shows its damage as a number above the target. It rises and fades out.
- Only the player who made the damage sees it.
- It is the HP and shield really taken, as in the scoreboard (see 8.2). It is 0, in grey, for a protected target.
- The pellets of one shot are added together. A blast shows one number for each target.
- Poison shows a number each second, for the player who threw it. What is left when it ends or kills is shown at once.
- It is only shown for a target in the field of view, so a blast behind a wall does not tell that someone is there. A highlighted target counts as seen.
- Several numbers of the same target are side by side, to stay readable. They all disappear when the player who made the damage dies.
- Damage to oneself and to destructibles shows no number.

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
| Training target | Circle with rings, one color per behavior (see 2.4) |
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
| Gun slots (2) | Bottom center, horizontal | Pistol by default, second slot empty. Gun silhouettes, each showing its ammo and accessories. During a reload, a bar fills up under the gun, and a circle around the reticle. |
| HP bar | Above gun slots, same total width | White for remaining HP, translucent grey otherwise. |
| Shield bar | Small bar above HP bar | Blue for remaining shield, translucent grey otherwise. Light blue for the time left of an unbreakable shield. |
| Throwable slots (2) | Left of gun slots, vertical, same height | Up to 2 kinds, 5 throwables in total. |
| Dodge charges | Right of gun slots, vertical, same height | One circle for each charge. A used one fills up again until it is ready. |
| Throwable bonus / malus inventory (6) | Bottom left, vertical | Keys 1–6. Hidden while the bag or the game log is open. |
| Active effects | Top center, horizontal | Current bonuses and maluses. Maluses have a red border. A translucent grey pie over each icon shows the remaining duration and depletes as time runs out. |
| Notifications | Top center, below active effects | Temporary floating text. |
| Kill and death counters | Top right, above the match timer | Two sections: blue for kills, red for deaths. |
| Match timer | Top right, between the counters and the minimap | Remaining match time. Hidden in the training ground. |
| Minimap | Top right, below the match timer | See 8.1. Hidden while the equipment panel of the training ground is open. |
| Ping | Top left | The player's own one. Hidden in the training ground. |
| Bag | Left side, only while it is open | See 8.5. |

### 8.1 Minimap
Pixel-style display matching the grid. It shows **only**:
- Walls
- The player's position
- The player's FOV
- The equipment area of the training ground, in the same color as on the ground (see 2.4)

Each tile is a square of whole pixels, bigger on a bigger screen. The counters and the timer have the same width. A dead player does not see the minimap.

### 8.2 Scoreboard (hold Tab)
Shown over the match, which goes on. It also works for a dead player.

For every player: kills, deaths, K/D ratio, damage and ping. The best player is first: most kills, then fewest deaths, then most damage. Without a death, the K/D ratio is the number of kills. Damage is the HP and shield really taken from other players: what exceeds the remaining HP does not count. A player who leaves loses their score.

### 8.3 Game Log
- Events: join, quit, spawn, kill. Only respawns are shown as spawns, since entering the match is already shown as a join.
- Shown as temporary notifications.
- Press **L** for the full log with timestamps (time since the start of the match). It opens on the left side, and **L** or **Esc** closes it. The game goes on, but the mouse scroll moves the log instead of switching guns.
- The log starts when the player enters the match. Opening the bag closes it, and the opposite.

### 8.4 Pause Menu (Esc)
- Resume
- Respawn (see 2.3), not for a dead player
- Controls list
- Quit: ends the match for everyone if it is the host, and goes back to the lobby from the training ground

The game does not stop, even in the training ground. Meanwhile, the player stands still, keeps looking in the same direction and cannot shoot. The menu works with the arrow keys and Enter, or with the mouse. **Esc** closes it. With the bag or the game log open, **Esc** closes them first.

### 8.5 Bag (B)
A panel on the left side of the screen, available in every kind of game: match, training ground, and any later one.

**Opening:**
- **B** opens and closes it. **Esc** also closes it. It closes by itself when the player dies or when the match ends.
- The game does not stop. The player can still walk, dodge and be hit.
- The mouse only controls the bag: the player keeps looking in the same direction, and cannot shoot or throw. The reticle becomes a normal cursor.
- The panel covers the left part of the screen, so the bonus / malus slots of the HUD are hidden meanwhile.
- In a low window (less than 560 pixels), the throwables and stored bonuses / maluses are beside the guns instead of under them, to keep the text readable. With the equipment panel open, they stay under the guns, and both panels are smaller.

**Content:** every equipment slot, also the empty ones, each with its icon, name and details as text:

| Slot | Details |
|---|---|
| Guns (2) | Damage, fire rate, range, magazine, reload time, spread and recoil, with the accessories counted. Ammo in the magazine and in reserve. |
| Accessories, under each gun | What it improves and by how much. One place for each kind that this gun can have, and one for the scope. |
| Throwables (2) | Number held, damage, blast radius and range |
| Stored bonuses / maluses (6) | Key, effect, strength, duration and radius of the area |

**Dropping:** anything dragged out of the panel falls on the ground, next to the player.
- It follows the same rules as Ctrl + Q (see 4.4): the same cooldown, one throwable at a time, and a gun keeps its accessories.
- An accessory can also be dropped alone. A player cannot take back what they dropped before moving away from it.
- Ammo is not dragged: it follows its gun.

**Accessories:**
- Dragged on the other gun, an accessory moves to it. If this gun already has one of the same kind (or a scope, for a scope), the two are swapped. Two identical accessories stay where they are: a swap would change nothing.
- During the drag, the places that can take it are highlighted. A swap is only possible if both guns can have what they receive.
- Bullets that no longer fit in a smaller magazine go back to the reserve of this gun.
- Moving an accessory stops the reload of both guns, and has the same cooldown as switching guns. Dropping one also stops the reload of its gun.

Released anywhere else in the panel, an item goes back to its place. The host checks every action: if the item is no longer there, nothing happens.

## 9. Configuration

All values and rule toggles live in one central, editable config file, organized into the sections below. None are hardcoded. Numbers and rules stated in this document are the **defaults**.

Three kinds of values stay in the code on purpose: the technical limits of the network and of the simulation, the sizes and shapes of the drawings, and the limits that come from the keys (2 throwables, 6 stored bonuses / maluses).

The **host's config governs the match** and is sent to players when they join. Only controls and display preferences are read from each player's own file.

### 9.1 Match rules (host)

| Section | Settings |
|---|---|
| `match` | Player limit (10), duration choices, respawn delay (5 s), spawn immunity (2 s), spawn distance weighting (others vs. death location), self-damage (on), shooting and throwing during the spawn immunity (on), damage numbers (on), damage numbers only in the field of view (on), time between two poison numbers (1 s) |
| `map` | Size presets, random size range, wall density, wall length range (3–5 tiles), chance of an L-shaped wall (25%), grid tile size |
| `training` | Map file (`training-ground`). Targets: HP (200), time before they come back (3 s), movement speed, circle radius, time range between two random directions, time shown, time hidden and fade, affected by slow motion, freeze and poison (on), color of each behavior |
| `destructibles` | HP, starting and maximum percentage of the map, spawn interval range, spawn amount range, distance from players, only next to walls (off), block vision (on), block bullets (on) |
| `player` | HP (200), starting shield (20), maximum shield (50), shield regeneration (off), shield regeneration amount (5) and time interval (5 s), used when regeneration is on, movement speed, collision size, knockback duration |
| `dodge` | Charges (3), cooldown (3 s), distance, duration, invulnerability (off) |
| `view` | FOV angle and distance, darkness level, hide enemies, projectiles and items outside FOV (on), size of the visible area, camera limits (the zoom of each scope is its strength in `accessories`) |
| `guns` (per gun) | Range, fire rate, bullet speed, damage, knockback, proximity falloff, magazine, reload time, spread, recoil, maximum recoil, recoil recovery, pellet count, hold to fire, starting ammo, color, drop weight, amount per ammo batch |
| `guns` (all) | Bullet size (8 pixels), automatic reload on an empty magazine (on) |
| `switching` | Gun switch cooldown (0.3 s), pickup distance (60 pixels) |
| `accessories` (per accessory) | Strength, compatible gun categories, drop weight |
| `ammo` | Categories per batch (2–3), auto-collect distance (40 pixels) |
| `drops` | Items per destructible (1–2), weight for every item type and variant (the guns, accessories, bonuses, maluses and throwables have theirs in their own sections), dropped-item lifetime, heal amount (40 HP), unbreakable shield duration (5 s), collect distance of heals, shields, bonuses, maluses, accessories and throwables (40 pixels) |
| `death` | Drop guns (on), include accessories (off), ammo percentage (50%), bonus / malus count (0–6, default 1), drop throwables (off), recent hit window that makes a menu respawn count as a death (5 s) |
| `inventory` | Starting gun (pistol), gun slots (2), throwable slots (2), total throwables (5), bonus / malus slots (6), bag (on), moving accessories between guns in the bag (on) |
| `throwables` (per item) | Damage, blast radius, proximity falloff, knockback, throw range, flight speed, duration (fuse or lifetime), drop weight |
| `throwables` (all) | Size in flight (14 pixels, at most the size of a player), also for the thrown bonuses / maluses. Blasts through walls and everything else (off), blasts through destructibles (on), damage to destructibles (100%) |
| `throwables` (mine and ricochet) | Triggered by their thrower (on), trigger distance, arming delay. Ricochet: bounce count, reflected aim line length |
| `throwables` (flashbang) | Flash duration, fade, tone pitch and length |
| `effects` (per bonus / malus) | Strength, duration, area radius and duration, cleared on death (on), on-player visual (on, except 360° FOV), drop weight of the instant ones and of the throwable ones |
| `effects` (all the throwable ones) | Throw range (250 pixels), flight speed, areas through walls (off), areas on their thrower (on) |
| `effects` (special rules) | Poison goes through the shield (on), poison can kill (on), shooting and throwing while frozen (on), and while invulnerable (off) |
| `network` | Port, tick rate, smoothing delay (how late the other players are shown, for smooth movement), how much is sent around the field of view (degrees, and seconds in advance), connection timeout, only this computer (off, to test with several windows) |

### 9.2 Player preferences (each player's own file)

| Section | Settings |
|---|---|
| `profile` | Name, color |
| `controls` (per action) | Keys, mouse buttons and wheel directions (see 4.3) |
| `display` | Window mode (fullscreen, borderless or windowed), window size, white aim line opacity (78 %, 0 for no line; the red lines do not change), effect timer pie opacity, notification duration, hit flash strength, hit arrow duration, damage number duration (0.9 s) |
| `sound` | Volume of the flashbang tone |
| `debug` | Log level |
