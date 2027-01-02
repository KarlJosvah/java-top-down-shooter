# LAN Top-Down 2D Shooter: V2 Specification

What V2 adds to the game and changes in it. Everything that is not mentioned here stays as in the [V1 specification](../v1/lan-shooter-spec.md). Where the two differ, this document wins.

- Made from `top-down-v2-plan-draft.txt`. The order of the work is in `top-down-v2-roadmap.md`.
- **Every number here is a first proposal**, and a default in the config. None are hardcoded.
- **Every value, state and behavior is a setting**, also for what is added later. Section 10 lists them.
- The decisions taken are in section 12.

## 1. Overview

V1 is the base: moving, shooting, looting and dying all work. V2 makes it feel alive, and gives reasons to play again.

| Goal | What it brings |
|---|---|
| Feel what happens around you | Sounds, traces of activity in the dark, memory of what was seen, guns on the players, animations, effects on the screen |
| More ways to build a player | Accessory levels, piercing bullets, skills, kill combos |
| A map that moves the players | Death zone, ultimate bonus, bonus spots |
| More ways to play | Teams, gun game, matches without a time limit |
| Easier to use | Options in the menu, gallery, new HUD, clearer kill messages, settings that survive an update |

**What does not change:** plain Java without any engine or runtime library, up to 10 players on a local network, and the host decides everything. Chat, voice, emoji and background music stay excluded.

**What changes from V1:**

| V1 | V2 |
|---|---|
| No sound, except the flashbang | Sound effects (see 3.3) |
| Only the cone in front of the player is seen | Also a small circle around the player, and a short memory (see 3.1 and 3.2) |
| Only its owner sees the red line of an accessory | Everyone sees it (see 3.4) |
| The red line stops at the range of the gun | It goes on to the first obstacle (see 3.4) |
| An area gives its effect once per player | It gives it again while the player stays inside (see 5.4) |
| A bullet stops at the first player | It can go through some of them (see 5.5) |
| HP only come back with items | They also come back slowly outside of combat (see 5.2) |
| One kind of match, always with an end | Several modes, and an unlimited duration (see 8) |
| Settings are only changed in files | Also in the menu (see 9.2) |
| A kill message only has names | It also shows the colors and what was used (see 9.8) |
| The flashbang hides everything | The player still sees themself (see 4.6) |
| Two guns of the same category are impossible | The host can allow them (see 6.8) |

## 2. Starting and Joining

### 2.1 Settings That Survive an Update
**The problem:** the installed game keeps `config` inside its own install folder (`%LOCALAPPDATA%\java-top-down-shooter`), and an update replaces this folder.

**The rule:** the settings and the logs are in a folder of the user, never in the one of the game:
- Windows: `%APPDATA%\java-top-down-shooter`
- Other systems: `~/.java-top-down-shooter`

The installed game, the `.jar` and the sources all use it. To try several windows on one computer, another folder can be given when the game starts, with `--folder=`.

**First start:** if this folder is empty and there is a `config` folder where the game starts, its files are copied. The old ones are not deleted.

**New default values:** today, the files contain every value, so an old file would keep the balance of V1 forever. From now on:
- Only the values that the player changed are active in the file. The others are there as comments, with their description.
- A value of an old file that is the same as its V1 default counts as not changed.
- An unknown key is ignored and kept.

### 2.2 Keyboard
The default movement keys follow the keyboard: **WASD** on QWERTY, **ZQSD** on AZERTY.
- It is found at each start, from the keyboard language of the system. The arrows always work.
- It only changes the defaults: keys that the player chose are never touched.
- `controls.keyboard` can force it: `AUTO` (default), `QWERTY` or `AZERTY`.
- The stored bonuses must work with the number row of both keyboards, without Shift.

### 2.3 Waiting Room
The players who wait for the start now see the same list as the host: names, colors, and teams if there are any (see 8.2). They also see the mode, the duration and the map size. The list changes at once when someone joins or leaves.

### 2.4 AFK Players
A player who does nothing for **5 minutes** during a match is removed.
- Doing something means: moving the mouse, using one of its buttons or its wheel, or pressing any key, also in the pause menu.
- A message warns them 30 seconds before.
- They go back to the lobby, with the reason. The others see it in the game log.
- The host is never removed. There is no AFK rule in the waiting room or in the training ground.

## 3. Seeing and Hearing

### 3.1 Circle Around the Player
In addition to the cone, a player sees everything within a small circle around them (**90 pixels**). Walls and destructibles still hide what is behind them. Blindness makes this circle smaller too, and a flashbang hides it. A scope does not change it, and a flashbang that lands behind a player still does not blind them. The host sends what is in the circle, and a bit farther (30 pixels), because it knows late where the player walks. Smoke hides what is in it (see 6.7).

### 3.2 Memory
What leaves the field of view stays visible in the dark for a moment (**1.5 s**), then fades out (0.5 s more). It is translucent (50 %), to never look like something that is really seen.
- The center must have been seen: a small part at the corner of a wall is not remembered.
- A player who dies is forgotten at once, and the memory is empty after a respawn.
- It is a picture of the last moment: it does not move, turn or change.
- It works for players, items, throwables that wait and areas. Not for bullets.
- Seeing the same thing again removes its picture, and so does seeing the place where it was.
- An item that someone takes in the meantime stays in the memory: the player cannot know it.
- It happens only on the screen of the player. The host sends nothing more.

### 3.3 Sounds and Traces of Activity
Everything that makes noise has a **sound** and a **loudness**: how far it is heard.

| Activity | Loudness (pixels) |
|---|---|
| Shot | Per gun: pistol and SMG 700, assault rifle 1000, shotgun 1100, machine gun 1200, marksman rifle 1300, sniper 1600 |
| Blast | 1600 |
| Destructible that breaks | 700 |
| Dodge | 350 |
| Reload, gun switch | 300 |
| Steps | 0: silent. Can be turned on in the config, one for each 100 pixels walked. |

The host decides who hears what. A dead player hears nothing. A player in front of a white screen still does.

**Sound:** weaker with the distance, and on the left or right side according to its direction. Walls do not stop it, but make it weaker (55 % of its volume). When it is nearly too far to be heard, 8 % is left. The side and the distance of a hidden noise are those of its red area, with the same error: the sound does not tell more than the area. Hits, kills, pickups, menus and the player's own actions also have a sound, only for this player.

**Trace:** a noise that is heard but not seen leaves a translucent **red area** in the dark, which fades out in 1 second.
- It has the same color everywhere, with a soft border: its center is not a better guess than the rest.
- Only the part in the dark is drawn, under the memory. A dead player has none.
- It tells roughly where it was: its center is moved at random, more with the distance (up to 150 pixels). It always contains the real place.
- Its size is always the same (160 pixels of radius): a size that changes would tell the distance.
- While a hidden player stays around the same place, the error of their noises stays the same. With a new one for each shot, the average of a few shots would give the real place. It changes when they move by more than the radius of the area, or after they were seen.
- Several noises of the same player in a short time make one area, which is refreshed.
- The hidden blasts of the player's own throwables have one too, and the hidden destructibles that the player breaks. The host can turn this off: the player then only hears them.
- There is none for what is in the field of view, for a highlighted player, nor for what the player itself does (shot, dodge, reload...).
- The host chooses the wrong center and sends only this one. The real place is added only when the player is told it anyway: in view, or nearly (see `network.view-margin`). It never tells who makes a hidden noise.
- A hidden noise is heard late, by up to 0.1 s: with its exact time, a bullet in view would tell how far the shooter is. The delay stays the same as long as the error of the place does, so the shots of a gun keep their rhythm.

**Volumes:** all sounds, and separately the guns, the blasts, the other actions, the interface and the flashbang. They are in each player's own settings.

**Where they come from:** made by the code for now, like the tone of the flashbang. A single class gives every sound by its name, with its volume and its place. The rest of the game never knows how a sound is made, so recorded files can replace them later by changing only this class. The sound of the menus is already a file.

### 3.4 Red Aiming Line
- It goes up to the first wall or destructible, as far as the map allows. If the destructibles do not stop the bullets, they do not stop the line either.
- Beyond the range of the gun, it is much fainter (25 %): the line still tells how far the bullets go. The host can stop it at the range, like in V1.
- **Everyone sees it.** The part that crosses the field of view of a player is shown, even if the one who holds the gun is not in it.
- Smoke stops it, like a wall (see 6.7).
- The host only sends the part that can be seen.
- The line of a throw stays private.

## 4. Players on the Screen

### 4.1 Guns in Hand
Each player shows the gun they hold: its shape and the color of its category. Its accessories are visible on it: barrel, magazine, scope, line. A selected throwable or stored bonus is held in the same way, without a gun.

For the others, the host only sends this for the players who are seen.

### 4.2 Animations

| Action | Visual |
|---|---|
| Shot | Flash at the end of the barrel, and the gun goes back according to its recoil |
| Reload | The magazine leaves and comes back, for the real duration of the reload |
| Switch | The old item goes away, the new one arrives |
| Dodge | Short trail behind the player |
| Hit | The player becomes white for a moment |

They are only visual: they never delay an action, and bullets leave from the same place as in V1.

### 4.3 Switching
- During the cooldown of a switch, a small circle fills up around the reticle, and the selected slot fills up too.
- The name of the new item appears for a moment near the bottom center: `Sniper`, `Grenade`, `Poison II`. It is not in the game log. Its duration is a setting (1.5 s, 0 for never).

### 4.4 Death
The dropped items pop out of the player in all directions and land in a small area (**70 pixels**), with a circular pulse on the ground.
- They never land in or behind a wall.
- They can be taken as soon as they land (0.3 s).
- The pulse can be seen by everyone who sees the place.

### 4.5 Effects on the Screen
An active effect is also shown on the screen of the player who has it. The center always stays clear.

| Effect | On the screen |
|---|---|
| Freeze | Icy border that grows from the corners, and a cold blue tint |
| Ice Beacon (see 6.4) | Same, with a white pulse |
| Poison | Purple border that beats with each loss of HP |
| Slow motion | Dark border, and short trails behind what moves |
| Blindness | Black border that closes in |
| Highlight | White line around the screen |
| Speed | Thin lines on the sides while walking |
| Health boost, regeneration | Soft green border |
| Power up | Orange border |
| Bullet speed | Pink border |
| 360° view | White circle that opens once, at the start |
| Invulnerability | White border |
| Overdrive (see 7.3) | Gold border that moves |

- With several effects, maluses are shown before bonuses, and two borders at most at the same time.
- A player can choose their strength, from 0 (none) to 100 %.

### 4.6 Flashbang
During the white screen, the player still sees **their own pentagon**, with the gun in hand. Everything else stays white: map, enemies, items and reticle. As in V1, the host sends nothing about the others meanwhile.

## 5. Combat Rules

### 5.1 Combat State
A player is **in combat** for **5 seconds** after taking damage from another player or doing damage to one.
- Each new damage starts the time again. Poison does it at each loss of HP, for the one who has it and the one who threw it.
- Damage from oneself, the death zone or the targets of the training ground does not count.
- A death ends it.
- **HUD:** crossed swords next to the HP bar, with the time left.

### 5.2 Natural Regeneration
After **8 seconds** out of combat, a player gets back **1 HP every second**, up to the maximum.
- On by default. The delay, the amount and the interval are in the config.
- The shield is not concerned: it keeps its own V1 setting, off by default.
- It is not the regeneration bonus: both can work together.

### 5.3 Kill Combo
Killing several players in a short time gives a small, short power up.

| Kills, with less than 6 s between two | Damage | Duration |
|---|---|---|
| 2 | +10 % | 4 s |
| 3 | +15 % | 4 s |
| 4 and more | +20 % | 4 s |

- It adds to the power up bonus.
- **HUD:** `x2`, `x3`... near the center, with the time left for the next kill.
- Killing oneself or a teammate never counts. A death ends the combo.

### 5.4 Areas
The area of a thrown bonus or malus gives its effect again every **0.5 s** to everyone inside it. So the normal duration starts when the player leaves the area, or when the area ends.
- If this is off in the config, the V1 rule applies: once per player and per area.
- The health boost gives its HP only once per area.

### 5.5 Piercing
A bullet can go through players and destructibles, and loses damage each time. Never through a wall.
- **Number:** how many it can go through. 0 by default, for every gun.
- **Loss:** 40 % of its current damage each time.
- The numbers from the gun, an accessory, a bonus and a skill are added together, up to 5.
- A bullet never hits the same target twice.
- For a shotgun, each pellet counts alone.
- Being protected does not stop a bullet that can pierce.

### 5.6 Better Guns for Those Who Have None
When a player who only has pistols, or no gun, breaks a destructible, the weight of the guns is multiplied by **2.5** for this drop. The player who breaks it is the one who counts, not the one who takes the gun.

## 6. Equipment

### 6.1 Levels
Accessories, bonuses and maluses have three levels: **I**, **II** and **III**. Level II is the V1 value.

- The level is in the name everywhere: `Fast Reload III`.
- On the ground and in the slots, one, two or three dots show it.
- **Chances:** I 60 %, II 30 %, III 10 %. Each level has its weight in the config.

### 6.2 Accessories

| Accessory | I | II | III |
|---|---|---|---|
| Fast Reload (time saved) | 20 % | 35 % | 50 % |
| Big Magazine (more bullets) | 25 % | 50 % | 100 % |
| Stabilizer (less recoil) | 20 % | 40 % | 60 % |
| **Barrel**, new (more range) | 10 % | 20 % | 30 % |
| **Piercing Rounds**, new (see 5.5) | 1 | 2 | 3 |
| Scope (more of the map) | 25 % | 50 % | 80 % |
| Aiming Line | One level only | | |

- The three V1 scopes become the three levels of one accessory. Nothing else changes for them.
- **Taking a better one:** walking on a higher level of an accessory that the gun already has replaces it, and the old one falls on the ground. A lower or equal level stays there.
- In the bag, two levels of the same accessory can be swapped between the guns.
- **Barrel:** every gun. The bullets go farther, and so does the full part of the red line. The speed, the damage and the spread do not change.
- **Piercing Rounds:** every gun except the shotgun and the SMG.

**Scope:** the zoom goes to its maximum by itself when the selected gun gets a scope, and when switching to a gun that has one. Each player can turn it off in their own settings. Ctrl + scroll still works. With a scope, a white line above the life, as long as it, shows the zoom: a big dot moves from the left (no zoom) to the right (maximum of the scope). The part on its right is grey. The small dots between them (5) are only visual. It can be hidden (`display.zoom-indicator`, `display.zoom-indicator-steps`).

### 6.3 Levels of the Bonuses and Maluses

| Effect | I | II | III |
|---|---|---|---|
| Speed | 20 % | 30 % | 45 % |
| Health boost | 30 HP | 50 HP | 80 HP |
| Regeneration | 3 HP/s | 5 HP/s | 8 HP/s |
| Power up | 20 % | 30 % | 45 % |
| Bullet speed | 30 % | 50 % | 80 % |
| **Piercing**, new bonus | 1 | 2 | 3 |
| Slow motion | 25 % | 40 % | 55 % |
| Poison | 3 HP/s | 5 HP/s | 8 HP/s |
| Blindness | 60 % | 75 % | 85 % |
| 360° view, highlight | 7 s | 10 s | 14 s |
| Invulnerability | 3 s | 4 s | 5 s |
| Freeze | 1.5 s | 2 s | 2.5 s |
| **Ice Beacon**, new malus | 1.5 s | 2 s | 2.5 s |

**Getting an effect that is already active:** a higher level replaces it. The same level starts its time again. A lower level does nothing.

### 6.4 Ice Beacon
A new malus that is a freeze and a highlight together: the player cannot walk or dodge, and everyone sees where they are.
- The highlight lasts **3 seconds more** than the freeze.
- It follows the rules of both. Its icon is an ice-blue cross in a white circle.
- It is rarer than the other maluses.

### 6.5 Using Stored Bonuses Quickly
- **Quick use key (X):** selects the first filled slot, from 1 to 6, and throws it toward the cursor. Held, it goes on with the next ones, one after the other.
- The switching cooldown still applies, but only once: between two throws of a series, it is shorter (**0.15 s**).
- At the end, the player gets back what they held before.
- **Order:** in the bag, a stored bonus or malus can be dragged on another slot. The two are swapped. An empty slot is possible too.

### 6.6 Gallery
A new screen of the lobby menu that shows everything in the game, one tab for each kind: guns, accessories, throwables, bonuses, maluses, pickups and skills.
- Each item has its drawing, a short text and its values, for each level.
- **Guns** list the accessories they can have, and **accessories** list their guns. A click on one goes to its page.
- The values are those of the player's own match rules, never written by hand in the screen.

### 6.7 Smoke Grenade
A new throwable. It makes a **light grey area** that hides everything.

| | |
|---|---|
| Throw range | 600 pixels |
| Opens | 1 s after the throw |
| Radius | 160 pixels, reached in 0.5 s |
| Duration | 12 s, then 2 s to fade |
| Damage | None |

**What it hides:** it is drawn over everything: players, items, bullets, areas, red lines, memory and traces. It blocks the view like a wall, so what is **behind** it is hidden too.
- The host does not send what the smoke hides, except the highlighted players.
- **A highlighted player stays visible**, inside or behind it.
- **Inside it**, a player sees only themself and what is within 40 pixels.
- Blindness, 360° view and Wall Sight do not change this. It also protects from a flashbang on the other side.

**What it does not stop:** players, bullets, throws and blasts. Noises are still heard.

**Red aiming line:** it stops at the border of the smoke, for everyone, its owner too. From the inside, there is no line. Bullets go on as usual.

**Walls** stop the smoke. **The HUD and the minimap** are not hidden.

**Shape:** a fixed circle, decided by the host and the same for everyone. Its animated border is only a drawing: it gives no advantage to anyone (see 11).

### 6.8 Two Guns of the Same Category
The host can allow a player to hold the same category in both slots. Off by default, as in V1. When it is on:
- **F** picks up the gun like any other one, instead of taking only its ammo.
- Each gun has its own magazine and its own accessories. The reserve is shared.
- The reserve is only lost with the last gun of its category.

## 7. The Map Comes Alive

### 7.1 Bonus Spots
From time to time, a throwable bonus appears at a random place on the map, for everyone to fight for.
- Every **45 to 90 s**, one at a time. It stays until someone takes it.
- Level II at least.
- It is on everyone's minimap, as an icon that pulses. On the ground, a circle shows it.
- Never in the death zone, in a team area, or close to a player.

### 7.2 Death Zone
A circular area where explosions never stop. It moves across the map and pushes the players out of their hiding places.
- **Size:** **4 %** of the surface of the map.
- **Movement:** in a straight line, over the walls, from one random point to the next, at **60 pixels per second**. It waits **10 s** before it leaves again. The next point is chosen as soon as it arrives.
- **Explosions:** one every **0.15 s** at a random place inside it, each with 30 damage in 80 pixels. Walls do not protect from them.
- It breaks the destructibles, without any loot.
- It appears **60 s** after the start. It can be turned off when the server is created.

**On the ground:** a red circle with a translucent fill, seen by everyone, in the dark too.

**On the minimap:** the zone in red, its next point, and the way between them with arrows that flow in its direction.

**Spawning:** nobody spawns in the zone, nor where it will pass during the next 10 s.

**Deaths:** the zone is not a player, so nobody gets the kill. But if another player hit the victim in the last 5 seconds, the last one gets it, as for a respawn from the menu.

### 7.3 Overdrive, the Ultimate Bonus
A very rare bonus that never comes from destructibles. It appears **inside the death zone**, at a random place, every **60 to 120 s**.

For **10 seconds**:
- The magazine does not go down, and no reload is needed
- Range +50 %
- Spread −50 %
- Fire rate +40 %

- There is one at a time. It moves with the zone, and disappears after 20 s.
- It works at once and cannot be stored. It has no level, and ends with a death.
- Everyone is told when it appears, and a gold icon shows it on the minimap.
- The player who has it has a gold outline.
- Without a death zone, there is no Overdrive.

### 7.4 Last Death
The place of the player's own last death is shown on their minimap by a small cross, for **60 s**, or until they come back there. Nobody else sees it.

### 7.5 Training Ground
- **Direction:** when the equipment area is out of the screen, a teal arrow at the border points at it, like for a highlighted player.
- **Dropped items:** they disappear at once instead of staying on the map. Each kind has its own setting: guns, ammo, accessories, throwables, bonuses and maluses. 0 second means at once.
- **Death zone, bonus spots and Overdrive:** off. All of them can be turned on.
- The equipment panel has every new item, with its levels. The skills can be changed there (see 8.4).

## 8. Game Modes and Skills

### 8.1 Creating a Server
New choices, in addition to the name and the map size:

| Choice | Values |
|---|---|
| Mode | Free for all, Team deathmatch |
| Teams | 2, 3 or 4, only with teams |
| Gun game | Off, **Everyone** or **Individual** (see 8.3): works with every mode |
| Duration | 5, 10, 15, 20, 30 minutes, or **Unlimited** |
| Kill goal | **None**, 10, 15, 20, 25, 30, 35, 40, 45 or 50 |
| Death zone | On, Off |

**Kill goal:** the match ends as soon as a player has this number of kills, or a team with teams. With a duration too, the first one reached ends the match. The goal is shown next to the timer.

**Unlimited duration:** the match ends with the kill goal, or when the host quits. The time since the start is shown instead of the time left. The last scores are shown at the end, as usual.

The list of servers shows the mode too.

### 8.2 Team Deathmatch
Two to four teams. The team with the most kills at the end wins.

- **Choosing:** in the waiting room, each player can change team. New players go to the smallest one. The difference is never more than one player at the start.
- **Joining later:** always in the smallest team.
- **Colors:** red, blue, green and yellow. The players have the color of their team, and keep their own on the border.
- **Spawn area:** each team has its own, as far as possible from the others. Its players spawn inside. If the death zone covers it, they spawn at the closest safe place.
- Enemies who enter it get no penalty. The spawn immunity protects from waiting there.
- **Friendly fire:** off. A teammate stops a bullet without damage. Blasts and areas of maluses do nothing to teammates, and still work on the thrower.
- **Teammates:** their name is always shown. The minimap shows where they are and **which way they face**, with a small arrow in the color of the team. Their field of view is not shared.
- **Score:** kills of the team at the top of the screen. The scoreboard is grouped by team. Killing a teammate, with friendly fire on, takes one point.
- A team without any player stays in the match, and can be joined.

### 8.3 Gun Game
An option for every mode. Everyone starts with the pistol, and the guns change with the kills. The host chooses how:

| Choice | When | Who goes to the next gun |
|---|---|---|
| **Everyone** | Every **3 kills**, by anyone | All the players together |
| **Individual** | At **each kill** | Only the player who made it |

- **Order:** Pistol, SMG, Shotgun, Assault Rifle, Machine Gun, Marksman Rifle, Sniper, then again from the start. The order is in the config.
- Killing oneself or a teammate does not count. A death does not change the gun.
- Joining later: with the current gun of everyone, or with the pistol in the individual one.
- The change is at once, with a full magazine. A message and a sound announce it, and the HUD shows the next gun and how many kills are left.
- The match ends as usual, with the duration or the kill goal.
- Guns and ammo are never found or dropped, and the reserve is unlimited. Everything else is still found.
- Accessories go to the new gun if it can have them. The others are kept, and come back with the next gun that can have them.

### 8.4 Skills
Before a match, each player chooses **1 active** and **4 passive** skills, in their own screen of the lobby menu.
- All of them are available from the start: there is nothing to unlock.
- The choice is saved with the player's own settings. It is sent when joining, and the host checks it.
- It cannot change during a match, except in the training ground.
- An empty place is possible.
- The host can turn the skills off.

**Active skill (E):** works for a set time, then needs its cooldown. It starts ready, and its time goes on during a death.

**Icons:** each skill has its own colored icon, in a square with rounded corners. The square is **filled** for an active skill, and has **only a border** for a passive one. So they are not mistaken for the bonuses and maluses. Yellow stays reserved for the accessories.
- They are shown in the skills screen, the HUD, the bag, the gallery and the kill messages.
- During the cooldown, the icon is grey and its color comes back from the bottom.

**HUD:** the active skill is next to the dodge charges, with the time left, then the cooldown. The passive ones are in the bag.

Skills that help teammates also work without teams, but then only on their owner. "Nearby" never goes through a wall.

| Active skill | Icon | Effect | Duration | Cooldown |
|---|---|---|---|---|
| Wall Sight | White eye behind a grey wall | Sees the players within 500 pixels through the walls | 4 s | 30 s |
| Frost Bullets | Ice-blue bullet | Each hit gives a slow motion I of 1.5 s | 5 s | 30 s |
| Venom Bullets | Purple bullet | Each hit gives a poison I of 3 s | 5 s | 30 s |
| Marker Bullets | White bullet in a ring | Each hit highlights for 3 s | 6 s | 25 s |
| Jammer Bullets | Orange bullet with a cross | Each hit gives **Jam**, a new malus: cannot reload or switch, for 2 s | 5 s | 35 s |
| Barrier | Cyan curved wall | A wall of light in front of the player stops the bullets, up to 150 damage | 4 s | 35 s |
| Ghost | Pale violet ghost | Makes no noise, and leaves no trace or memory | 6 s | 30 s |
| Survivor | Mint cross with a circular arrow | Removes all the maluses at once. Can be used without any. | At once | 30 s |
| Healer | Green plus with waves | Gives 40 HP at once to the player and the teammates within 250 pixels | At once | 35 s |
| Vampire | Dark red drop with two fangs | 25 % of the damage done to others comes back as HP | 6 s | 35 s |
| Teleport | Magenta ring with an arrow to its center | Puts a mark on the ground, then goes back to it (see below) | At once | 30 s |
| Kamikaze | Bright red burst | A wide explosion that kills its user. Only with critical HP (see below). | At once | 60 s |

| Passive skill | Icon | Effect |
|---|---|---|
| Thick Skin | Green heart with a thick border | Maximum HP +20 |
| Light Feet | Cyan boot | Walks 6 % faster |
| Quick Hands | Blue hand with two lines | Reloads and switches 15 % faster |
| Sharpshooter | Red crosshair | Spread −15 % |
| Piercer | Pink arrow through a bar | +1 piercing |
| Acrobat | Teal curved arrow | The dodge charges come back 20 % faster |
| Bomb Suit | Brown shield with a burst | 25 % less damage from blasts |
| Good Ears | Light blue ear | Hears 30 % farther, and the traces are 30 % more exact |
| Long Memory | Lavender hourglass | The memory lasts twice as long |
| Scavenger | Brown open crate | 15 % chance of one more item from a destructible |
| Cold Blood | Ice-blue drop | The maluses last 20 % less |
| Second Wind | Light green spiral | The natural regeneration starts 3 s earlier |
| Wrestler | Orange fist | A dodge does 10 damage to the enemies within 60 pixels, and pushes them away. Once per enemy and per dodge. |
| Medics | Green plus on a bullet | Their hits on a teammate give 3 HP instead of any damage, even with friendly fire on |
| Thief | Grey mask | The players they kill drop one more stored bonus / malus, if they have one |
| Bomber | Dark orange bomb with a plus | Throws the throwables 20 % farther, and can hold one more in total (6 instead of 5) |

**Survivor** can be used while frozen or jammed. The white screen of a flashbang is not a malus, so it stays.

**Vampire** counts the HP and shield really taken, by bullets, blasts and poison. The target loses the full damage. It never goes above the maximum HP.

**Teleport:**
- The first use puts the mark where the player is. The second one brings them back to it, if it is at most **900 pixels** away. Farther, a message tells it and nothing is used.
- The cooldown starts when the player teleports, or when the mark is destroyed.
- Everyone who looks at the mark sees it. Only its owner has it on the minimap, with a circle on the HUD that tells if it is close enough.
- It has **50 HP**. The bullets and blasts of enemies can destroy it, and its owner is then told.
- It disappears when its owner dies, and the skill is ready again.
- A frozen player cannot teleport.

**Kamikaze:**
- It only works at **25 % of the maximum HP or less**. The button of the HUD is grey above that. It never starts by itself.
- The explosion has a radius of **300 pixels** and does 200 damage at its center. It follows the rules of the other blasts: walls stop it, and friendly fire applies.
- Its user always dies, and it counts as a death. **The kill goes to the last player who hit them**, if they are still in combat (see 5.1). Otherwise nobody gets it.
- The players killed by the explosion count as kills of its user.
- It cannot be used during an invulnerability or a spawn immunity.

Each passive skill is small on purpose: four of them together must not beat a better gun. Teammates can have the same skills, and their effects on one player are not added together.

## 9. Interface

### 9.1 New Look
The HUD follows the mock-up [In-game@1x.png](../v1/In-game@1x.png): dark boxes with **rounded corners**, a thin border and a **margin** between them and around the screen.
- The bag, the equipment panel, the game log, the scoreboard, the menus and the new screens use the same boxes.
- **Minimap:** the field of view has smooth sides instead of pixels. The old look stays possible in the player's own settings (`display.smooth-minimap`).
- It must stay readable from 640 × 360 pixels. The HUD, the panels and the pause menu grow with the window: the sizes of the mock-up are for 1280 × 720.
- The player can change it (`display` settings): size of the HUD (100 %), margin (16), opacity of the boxes (85 %) and radius of their corners (6, 0 for square ones).
- Where the mock-up differs from this document, this document wins.

**Minimap, full list:** walls, own position and view, equipment area, death zone with its way, bonus spots, Overdrive, last death, teammates and team areas.

### 9.2 Options
A new screen of the lobby menu with two tabs. The pause menu also has it, with only the first one.

| Tab | Content |
|---|---|
| **Player** | Profile, controls, display, sounds |
| **Match** | All the rules that the player uses as a host and in the training ground |

- Every setting of the files is there, in the same groups, with its description and its limits. A new setting appears by itself: no screen is written by hand for it.
- Yes / no: a switch. Numbers: a field with its limits. Choices: a list. Colors: a picker. Keys: press the new key.
- A new key replaces the old ones. Insert or a right click adds one more.
- A key that is already used is shown at once, with the action that has it. It is not taken: the player frees it first, or presses another one.
- A value that is not valid is refused, with the reason. It is the same for two rules that do not go together, like a minimum above its maximum.
- A search field, because there are more than 200 match rules. It looks for all the words in the names, the groups and the descriptions of the open tab.
- Values that are not the default are marked. One can be reset alone, or a whole group.
- What can be applied at once is applied at once, like the volumes and the keys. Otherwise the screen tells that it needs a restart (mode and size of the window) or the next match (name and color).
- The match rules cannot change during a match.
- The files still work, and give the same result.

**Saved match settings:** a screen of the lobby menu keeps the current match rules with a name, and loads them back.

- A name is used only once, and capital letters do not count: `Snipers` and `snipers` are the same. Saving with a name that exists asks before replacing it.
- Loading changes `match.properties` and applies at once, for the next servers and the training ground. It asks first if the current rules are not the default ones and are not saved.
- The `network` settings are not part of it: they stay those of the computer.
- Each one is a file of `config/matches`, like `match.properties`. Putting a file there adds it to the list, and deleting it removes it.

### 9.3 New Controls

| Input | Action |
|---|---|
| E | Active skill |
| X | Quick use of the stored bonuses, can be held |

Both can be changed, like all the others.

### 9.4 All Controls
The defaults of V2, old and new ones. All of them can be changed, except those of the last table.

**The controller is not part of V2 for now** (see 9.5). Its column only keeps the planned buttons, with the names of an Xbox controller. **LB +** means: while LB is held, like Ctrl on the keyboard.

| Action | Keyboard and mouse | Controller |
|---|---|---|
| Move up, left, down, right | WASD (ZQSD on AZERTY), or the arrows | Left stick |
| Look and aim | Mouse | Right stick |
| Turn around at once (see 9.5) | | LT + right stick |
| Shoot, or throw (can be held) | Left button | RT |
| Dodge | Space | A |
| Reload | R | X |
| Switch gun | Scroll | Y |
| Zoom in, with a scope | Ctrl + scroll up | LB + D-pad up |
| Zoom out, with a scope | Ctrl + scroll down | LB + D-pad down |
| Pick up a gun | F | B |
| Next gun to pick up | Right button | LB + B |
| Drop what is selected | Ctrl + Q (Ctrl + A on AZERTY) | LB + X |
| Throwable 1 | G | D-pad left |
| Throwable 2 | Middle button | D-pad right |
| Stored bonus / malus 1 to 6 | 1 to 6, also on the number pad | D-pad up and down: previous and next one |
| Quick use of the stored ones (can be held) | X | LB + Y |
| Active skill | E | RB |
| Bag | B | LB + A |
| Scoreboard (hold) | Tab | View |
| Game log | L | LB + View |
| Command line (see 9.6) | / | |

**In the bag and the equipment panel:**

| Action | Keyboard and mouse | Controller |
|---|---|---|
| Move the cursor | Mouse | Right stick |
| Drag an item | Left button, held | RT, held |
| Put an item of the equipment panel in the first free slot | Left click | RT |
| Scroll the game log | Scroll | D-pad up and down |

**These never change:**

| Action | Keyboard and mouse | Controller |
|---|---|---|
| Pause menu, close what is open | Esc | Menu |
| Move in a menu | Arrows, or mouse | D-pad or left stick |
| Confirm in a menu | Enter, or left click | A |
| Back | Esc, or on the screens with a **< Back** button: this button, or the back button of the mouse | B |
| Debug keys, for the development | F1, F2, F3 | |

Ctrl + Q becomes Ctrl + A on AZERTY because Q is used to move there.

### 9.5 Controller (Waiting)
**Not planned in the roadmap.** It waits for the game to move to **Java 22 or newer**: the game stays on Java 11, which cannot read a controller without an external library (see 11). What follows is kept for that day.

- It can be plugged in or removed at any time. The game uses the keyboard and the mouse, or the controller, whichever was used last. The prompts show its keys or its buttons.
- If it is removed during a match, the player stops, and a message tells it.
- **Right stick:** moves the reticle like a mouse, faster when the stick is pushed farther. The reticle follows the player when they walk.
- **Turning around at once:** with **LT** held, the player faces the direction of the right stick immediately, and the reticle keeps the **same distance**. Releasing LT goes back to the normal aim, from there.
- No aim assist.
- The speed of the reticle, the dead zone of each stick and the pressure needed on the triggers are in the player's own settings.
- Names and addresses are still typed on the keyboard.

### 9.6 Command Line
A text line that opens with **/**, in the menus and during a match. **For now, only the interface exists: there is no command yet.**
- It opens at the bottom of the screen, above the life and the guns during a match, with `/` already written.
- It stays open if the screen changes, like when the host starts the match. Clicks and the wheel do nothing while it is open.
- **Enter** sends the line and closes it. **Esc** closes it without sending, and so does deleting the `/`.
- **Up** and **Down** bring back the previous lines, until the game is closed.
- Left, Right, Home, End, Backspace, Delete and Ctrl + V work as in every text field. Only the first line of a longer text is pasted. The longest line has 100 characters.
- Any line gives the answer `Unknown command: /...` above the field for a few seconds, or at its place once it is closed. An empty line only closes it.
- During a match, the game goes on. The player stands still and cannot shoot, as with the pause menu.
- It does not open while a name or an address is being typed.
- The key is found from the typed character, since `/` is not at the same place on every keyboard (Shift + : on AZERTY). The player can choose another sign, but not a letter or a number. In a match, a key that already has an action does not open it.
- It is not a chat: nothing is sent to the other players.

The commands will be added later in one place, each with its name, its help and who can use it.

### 9.7 Resetting the Statistics
New lines of the pause menu:

| Who | Line | What goes back to 0 |
|---|---|---|
| Host only | **Reset everyone's stats** | Kills, deaths, K/D and damage of all the players, and the scores of the teams |
| Every player, the host too | **Reset my stats** | Their own kills, deaths, K/D and damage |

- It asks for a confirmation: choosing the line a second time. The game log tells everyone.
- The host can forbid it to the other players, never to themself.
- It restarts the way to the kill goal. The guns of the gun game do not change.
- The reset of a single player does not change the score of their team.

### 9.8 Kill Messages
A kill message shows who, whom, and with what:

> 🟦 Player_1 killed 🟥 Player_2 with a 🔫 Pistol

- **Color:** a small square in the color of the player, left of each name. With teams, it has the color of the team, and the player's own one on its border.
- **Visual:** the drawing of what was used, the same as on the ground or in the slots, in its own color.
- All of it is drawn by the game, not with emoji.
- It is the same in the notifications and in the full game log (L).

| Killed by | Visual | Text |
|---|---|---|
| Gun | Its shape, in the color of its category | `with a Pistol`, `with an SMG` |
| Grenade, ricochet, mine | Its diamond | `with a Grenade` |
| Poison, also from Venom Bullets | Purple orb | `with Poison` |
| Kamikaze | Icon of the skill | `with Kamikaze` |
| Wrestler | Icon of the skill | `with Wrestler` |

- It is what did the damage, even if the killer holds something else since then.
- When the kill goes to the **last player who hit** the victim (death zone, respawn from the menu, user of Kamikaze), it is what this player hit them with.
- **Without a killer:** `🟥 Player_2 killed themself with a Grenade`, `🟥 Player_2 died in the death zone`, `🟥 Player_2 died from Poison`, `🟥 Player_2 died with Kamikaze`.
- The host sends what was used with the kill. It can be hidden in the config.

## 10. New Settings

**Match rules (host):**

| Section | Settings |
|---|---|
| `match` | AFK delay (5 min, 0 for never) and warning (30 s), unlimited duration in the choices (on), choices of the kill goal, players can reset their own statistics (on), what was used in the kill messages (on) |
| `view` | Longest memory (1.5 s) and its fade (0.5 s). Radius of the circle around the player (90 pixels), and how much farther the host sends (30 pixels, in `network`) |
| `noise` | On, loudness of a blast (1600), a destructible (700), a dodge (350), a reload (300), a switch (300) and the steps (0), length of a step (100 pixels), error of the place (150 pixels) and of the time (0.1 s), radius (160 pixels) and duration (1 s) of the areas, areas for the player's own hidden blasts (on), volume of a noise nearly too far to be heard (8 %) and of one behind a wall (55 %) |
| `combat` | Duration of the combat state (5 s), natural regeneration: on, delay (8 s), amount (1 HP), interval (1 s) |
| `combo` | On, time between two kills (6 s), damage for 2, 3 and 4 kills, duration (4 s) |
| `guns` | Piercing of each gun (0), damage lost each time (40 %), highest total (5), loudness of each gun |
| `accessories` | Strength for each level, weights of the levels, line beyond the range (on), line seen by everyone (on) |
| `effects` | Strength or duration for each level, weights of the levels, areas that repeat (on) and their interval (0.5 s) |
| `drops` | Gun weight for a player without a good gun (× 2.5), radius of the items of a death (70 pixels) |
| `zone` | On, size (4 %), speed, pause, first appearance, explosions: interval, damage, radius, loot (off), safe time for the spawns (10 s) |
| `overdrive` | On, interval (60–120 s), duration (10 s), time on the ground (20 s), each of its four strengths |
| `spots` | On, interval (45–90 s), lowest level (II) |
| `teams` | Friendly fire (off), teammates on the minimap (on), their direction (on), size of the spawn areas, colors |
| `gun-game` | Order of the guns, kills for each step: everyone (3) and individual (1) |
| `inventory` | Two guns of the same category (off) |
| `throwables` (smoke) | Radius, time to open, duration, fade, view from the inside (40 pixels), hides what is behind (on), stops the red line (on), hides the highlighted players (off), stopped by walls (on), color, and what every throwable has: range, flight speed, drop weight |
| `throwables` (flashbang) | The player sees themself during the white screen (on) |
| `skills` | On, number of passive skills (4) |
| `skills` (each one) | Allowed (on), color of its icon, and every value of 8.4: duration, cooldown, strength, radius |
| `skills` (special rules) | Healer: through walls (off). Vampire: counts bullets, blasts and poison (on, each). Teleport: longest distance, HP of the mark, ready again after a death (on), while frozen (off). Kamikaze: critical HP, damage, knockback, falloff, kill for the last player who hit (on). Wrestler: damage, radius, knockback. Medics: HP for each hit, also with blasts (on). Thief: number of items. Bomber: range, more throwables. |
| `training` | Arrow towards the equipment area (on), lifetime of each kind of dropped item (0 s), zone, spots and Overdrive (off) |
| `switching` | Cooldown between two quick uses (0.15 s) |

**Player preferences:**

| Section | Settings |
|---|---|
| `controls` | Keyboard (`AUTO`), active skill, quick use, command line |
| `controller` (waiting, see 9.5) | On, button of each action, speed of the reticle, dead zones, pressure of the triggers |
| `command` | Number of lines kept (50), time that an answer stays (4 s) |
| `display` | Duration of the memory (1.5 s) and its opacity (50 %), color and opacity (35 %) of the areas of the noises, opacity of the red line beyond the range (25 %), strength of the effects on the screen, smooth minimap (on), zoom by itself (on), time of the name of the selected item (1.5 s), time of the last death on the minimap (60 s) and distance that hides it (80 pixels), animated smoke (on), colors and visuals in the kill messages (on) |
| `sound` | Volume of all sounds, guns, blasts, other actions, interface (100 % each) and flashbang (25 %), strength of the sides (85 %), delay of the sound card (0.05 s) |
| `skills` | The chosen active skill and passive skills |

**Fairness:** the memory and the traces help a player to see more. So the host sets the longest memory that is allowed (**1.5 s**), and the player can only make it shorter.

## 11. Technical Notes

**Question of the draft: should the client predict its own bullets and throws?** Yes, and V1 already does it. A player's own bullets, grenades and other throws start at once on their screen, without waiting for the host. Only the host decides the hits, the damage and the explosions. V2 must keep this, so these new things must be calculated in the same way on both sides:
- Piercing, which continues after a hit that only the host confirms
- Range, spread and fire rate of Overdrive, and its unlimited magazine
- Range of the Barrel, and of the throws of a Bomber
- Levels of the accessories, and skills that change the guns
- Quick use, which throws several items in a row

**Network:**
- V2 cannot play with V1: the protocol number changes at each phase that needs it.
- A snapshot has at most 1200 bytes. The biggest one of a V1 match with 10 players was about 490, so there is room for the guns in hand, the levels and the traces. This must be measured again in each phase.
- The accessories are sent as one bit each today. The levels need more.
- What a player must not know is never sent: real place of a noise, whole red line, skills of the others.
- Of the bullets of the others, the host only sends the part of the flight that is in view. It does not tell where, when and by whom they were shot, nor where they stop before it happens. What the screen shows still tells something: the direction of a bullet, the end of its range, and the pellets of a shotgun, which all come from the same place.
- The flights have their own packet: 56 bullets at most, and nothing when there are none.

**Host:** a tick with 10 players takes about 2 ms of the 10 that are available. The death zone (about 7 blasts per second) and the traces must stay well inside this.

**Question: is a procedural noise a good idea for the smoke, or too expensive?** A good idea, if the noise is calculated **once** and not at each frame. Measured on the development computer, in 1920 × 1080, for one smoke (a frame has 16.7 ms at 60 FPS):

| Way to draw it | Time per frame |
|---|---|
| Plain grey circle | About 1 ms |
| **Grey circle, with small ready-made noise images that drift on its border** | **About 1 to 2 ms** |
| Large ready-made noise images that rotate | About 15 ms |
| Noise calculated at each frame, half size | About 16 ms |
| Noise calculated at each frame, full size | About 60 ms |

So the second one is chosen: 4 small images are made when the game starts (about 0.1 s), and they only move, without being rotated or resized during the match. The center stays plain grey, so nobody sees through it. A player with a slow computer can turn the animation off and keep the plain circle.

**Controller (waiting):** Java has nothing to read one. On Windows, the system can (`XInput`), but Java 11 cannot call it without an external library. Since Java 22, it can, with the standard library alone. The game stays on Java 11 for now (see D9).

**Keyboard:** the number row (1 to 6) was checked on a real AZERTY keyboard, and works.

## 12. Decisions

| | Question | Answer |
|---|---|---|
| **D1** | Where do the sounds come from? | Made by the code for now, behind a single class, to change it easily later |
| **D2** | Is the red line seen when its holder is hidden? | Yes |
| **D3** | Whose last death is on the minimap? | Only the player's own |
| **D4** | Do teammates share what they see? | No |
| **D5** | In the gun game, who changes gun? | Both ways exist, and the host chooses: everyone every 3 kills, or only the killer at each kill |
| **D6** | Which skills? | All those of 8.4 |
| **D7** | Names of the new items | Ice Beacon, Overdrive and Jam |
| **D8** | Is there a goal in kills? | Yes, chosen when creating the server |
| **D9** | Move to a newer Java for the controller? | No: the game stays on Java 11, and the controller waits for Java 22 or newer |
| **D10** | The kill goal was asked with both "None" and "Unlimited". Are both kept? | No: both mean that kills never end the match, so only **None** is kept |
| **D11** | Does Vampire reduce the damage of the target? | No: the target takes everything, and a part also comes back as HP |
| **D12** | For Kamikaze, which kill goes to the last player who hit its user? | The death of the user. The players killed by the explosion are kills of the user |
