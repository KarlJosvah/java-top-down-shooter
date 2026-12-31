# Version 0.7.0

Practice alone before the next match: the training ground has every item of the game, and targets to try them on.

## What is new

- **Training ground:** a new choice in the lobby menu. You play alone on a large map, without a time limit. Nobody can see or join you.
- **Equipment area:** the green zone next to your spawn point. Press B inside it to take any item, as often as you want.
- **Targets:** four kinds, one color for each behavior. See the list below.
- **Bag:** press B to see everything you carry, with its details. It works in every game, matches too.
- **Damage numbers:** each hit shows its damage above the target. Only you see the damage that you make.

## Targets

| Color | Behavior |
|---|---|
| White | Stands still |
| Blue | Moves left and right, up and down, or in a circle |
| Orange | Moves at random |
| Purple | Appears and disappears |

A target has 200 HP, with a bar above it. Once broken, it comes back after 3 seconds. Guns, Grenade, Ricochet, Mine, Slow Motion, Freeze and Poison work on it. The Flashbang and the other effects do nothing.

## Bag

- Drag an item out of the bag to drop it on the ground.
- Drag an accessory to your other gun to move it. If this gun already has a scope, the two scopes are swapped.
- In the equipment area, a second panel opens on the right. Drag an item to your bag, or click it to put it in the first free slot.
- The game does not stop while the bag is open: you can walk and dodge, but not shoot or throw.

## New controls

| Key | Action |
|---|---|
| B | Open or close the bag |
| Esc | Close the bag if it is open |

## New settings

In `config/match.properties`. The values of the host apply to everyone. In the training ground, your own values apply.

| Settings | Effect |
|---|---|
| `training.…` | Targets: HP, speed, times and colors |
| `inventory.bag` | Players can open their bag |
| `inventory.bag-moves-accessories` | Players can move an accessory to their other gun |
| `match.damage-numbers` | Players see the damage that they make |
| `match.attack-during-immunity` | Players can attack just after a spawn |
| `map.wall-length-…`, `map.corner-wall-chance` | Shape of the walls |
| `player.shield-regeneration-…` | How much shield comes back, and how often |
| `guns.auto-reload`, `guns.bullet-size` | Automatic reload of an empty gun, size of the bullets |
| `effects.…`, `throwables.…` | More rules: poison and the shield, attacks while frozen, blasts through walls, and others |

In `config/player.properties`, only for you: `display.damage-number-duration` is how long a damage number stays on the screen.

## Which file to download

- **`.exe`:** installer for Windows. Java is included. It replaces the version that is already installed. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v0.7.0.jar`.

## Good to know

- **Everyone must update:** this release uses protocol 27, and cannot play with version 0.6.3 (protocol 22). The protocol is shown at the bottom left of the menus.
- To host a match, allow the game in the Windows firewall for private networks.
