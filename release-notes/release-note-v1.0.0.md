# Version 1.0.0

The first full release! A 2D top-down shooter for up to 10 players on the same local network, everyone against everyone.

You only see what is in front of you, and walls hide the rest. Everyone starts with a pistol: break boxes, find better equipment, and get the most kills before the end of the match.

## What is in the game

- **7 guns:** Pistol, SMG, Assault Rifle, Shotgun, Machine Gun, Marksman Rifle and Sniper. You carry two of them.
- **Accessories:** Aiming Line, Fast Reload, Big Magazine, Stabilizer and three scopes. Each one works on some of the guns.
- **4 throwables:** Grenade, Flashbang, Mine, and Ricochet, which bounces off the walls.
- **7 bonuses:** Speed, Health Boost, Regeneration, Power Up, Bullet Speed, 360° View and Invulnerability.
- **5 maluses:** Slow Motion, Freeze, Poison, Blindness and Highlight. Some work as soon as you walk on them, like the bonuses. Others are stored: throw them where you want, on the other players or at your own feet.
- **Dodge:** a quick move to escape, with 3 charges that come back.
- **Random maps:** a new one for each match, in three sizes, with boxes to break.
- **Training ground:** play alone, take any item and try it on targets.

## Play together

1. **The host:** choose **Create server**, then a name, a duration and a map size. Start the match when the others are there.
2. **The others:** choose **Join server**, then the server in the list. If it is not there, type the IP address shown on the screen of the host.

Players can also join after the start. The match ends for everyone when the host leaves.

## Main controls

| Key | Action |
|---|---|
| WASD or arrows | Move |
| Mouse, left click | Aim, shoot or throw |
| Space | Dodge |
| R | Reload |
| Scroll | Switch gun |
| F | Pick up a gun |
| G, middle click | Throwables |
| 1 to 6 | Stored bonuses and maluses |
| B | Bag |
| Tab (hold) | Scoreboard |
| Esc | Pause menu, with all the controls |

## Make it yours

The game creates two files in its `config` folder. They are read when it starts.

- **`player.properties`:** your name, color, keys and window. Only for you.
- **`match.properties`:** the rules of the match, from the damage of the guns to the shape of the map. Those of the host apply to everyone.

The guns and the items still have their first values. If something feels too strong, too weak or too slow, tell it, or try other values.

## Which file to download

- **`.exe`:** installer for Windows. Java is included. It replaces the version that is already installed. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v1.0.0.jar`.

## Good to know

- To host a match, allow the game in the Windows firewall for private networks.
- Everyone needs the same protocol number, shown at the bottom left of the menus. This release uses protocol 28, like the test versions 0.8.3 and 0.9.0. Older ones cannot join.
