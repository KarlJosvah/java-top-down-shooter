# Version 0.6.3

Throw grenades, lay mines, freeze your enemies: there is now much more than guns in the boxes.

## What is new

- **Throwables:** Grenade, Flashbang, Ricochet and Mine. You can carry two kinds, and five in total.
- **Bonuses and maluses:** short effects that help or harm a player. See the list below.
- **Two ways to get them:** an icon alone works at once for the player who walks on it. An icon inside a circle is stored, to throw it later.
- **Areas:** a stored bonus or malus makes a colored area where it lands. Everyone who enters it gets the effect, you and your enemies too.
- **Six more slots:** for the stored bonuses and maluses. A dead player drops one of theirs.
- **Throw line:** a red line and a circle show where your throw lands. For the Ricochet, the line shows its first bounce.

## Throwables

| Throwable | Effect |
|---|---|
| Grenade | Explodes 1.5 seconds after the throw |
| Flashbang | White screen and a high-pitched sound for those who look at it. Turn away to avoid it |
| Ricochet | Bounces up to 4 times, and explodes near a player |
| Mine | Explodes when a player comes near, from 1.5 seconds after the throw. Disappears after 60 seconds |

Walls stop the blasts, but boxes do not. Your own throwables can hurt you too.

## Bonuses

| Bonus | Effect |
|---|---|
| Speed | Walk 30% faster |
| Health Boost | 50 more HP |
| Regeneration | 5 HP back per second |
| Power Up | Bullets do 30% more damage |
| Bullet Speed | Bullets fly 50% faster |
| 360° View | See all around you |
| Invulnerability | No damage, but you cannot shoot or throw |

## Maluses

| Malus | Effect |
|---|---|
| Slow Motion | Walk 40% slower |
| Freeze | Cannot walk or dodge |
| Poison | Lose 5 HP per second |
| Blindness | See much less far |
| Highlight | Everyone sees you, even through walls |

## New controls

| Key | Action |
|---|---|
| G, middle click | Select a throwable |
| 1 to 6 | Select a stored bonus or malus |
| Left click | Throw what is selected |
| Same key again, mouse wheel | Go back to the gun |
| Ctrl + Q | Now also drops the selected throwable, bonus or malus |

## New settings

In `config/match.properties`. The values of the host apply to everyone.

| Settings | Effect |
|---|---|
| `throwables.…` | Everything about each throwable: damage, blast, range, how often it is found |
| `effects.…` | Strength and duration of each bonus and malus, size of its area, how often it is found |

In `config/player.properties`, only for you: `sound.flashbang-volume` is the volume of the flashbang sound, 0 to turn it off.

## Which file to download

- **`.exe`:** installer for Windows. Java is included. It replaces the version that is already installed. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v0.6.3.jar`.

## Good to know

- **Everyone must update:** this release uses protocol 22, and cannot play with version 0.5.9 (protocol 18). The protocol is shown at the bottom left of the menus.
- To host a match, allow the game in the Windows firewall for private networks.
