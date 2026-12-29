# Version 0.3.4

First release: a full match can be played on a local network, from the lobby to the final scoreboard.

## What is in the game

- **Local network matches** for up to 10 players, free-for-all. Servers are found automatically, or joined by IP address. Players can also join after the start.
- **Random maps** in several sizes, and a match duration chosen by the host.
- **Movement:** walk, aim with the mouse, and dodge with 3 charges.
- **Pistol:** magazine, manual and automatic reload, and bullets that travel and stop at walls.
- **Combat:** HP and shield, knockback, red flash, and an arrow towards the shooter.
- **Death:** respawn after 5 seconds, far from the other players, with 2 seconds of immunity.
- **Scores:** kills, deaths and damage, with a match timer and a scoreboard at the end.
- **Settings** in the `config` folder, created at the first launch. The rules of the host apply to everyone.

## Controls

| Key | Action |
|---|---|
| WASD or arrows | Move |
| Mouse | Aim |
| Left click | Shoot |
| R | Reload |
| Space | Dodge |
| Esc | Leave the match |

## Which file to download

- **`.exe`:** installer for Windows. Java is included. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v0.3.4.jar`.

## Good to know

- Everyone must have the same protocol version, shown at the bottom left of the menus. This release uses protocol 9.
- To host a match, allow the game in the Windows firewall for private networks.
