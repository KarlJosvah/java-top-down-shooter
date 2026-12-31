# Version 0.8.3

A real screen for the match: a minimap, a scoreboard, a game log and a pause menu. You can also choose your own keys.

## What is new

- **Minimap:** at the top right, with the walls, your position and what you see. In the training ground, it also shows the equipment area in green.
- **Scoreboard:** hold Tab during a match to see the scores of everyone.
- **Game log:** press L to read all the messages since you entered the match, with their time.
- **Pause menu:** press Esc to resume, respawn, see the controls or quit.
- **Your own keys:** change any key or mouse button of the match. See below.
- **Reload and dodge:** a bar under the gun and a circle around the reticle show the reload. Circles next to the guns show your dodge charges.

## Pause menu

- The match does not stop while the menu is open: you stand still, and the others can still shoot you.
- **Respawn** drops your loot, and takes the usual 5 seconds. If another player hit you in the last 5 seconds, it counts as a death, and this player gets the kill.
- **Quit** ends the match for everyone if you are the host.

## New controls

| Key | Action |
|---|---|
| Tab (hold) | Scoreboard |
| L | Open or close the game log |
| Esc | Pause menu. It no longer leaves the match at once. If the bag or the game log is open, it closes it first. |

## Choose your keys

Start the game once, close it, then open `config/player.properties`. Each action has its own line, like these:

```
controls.move-up = Z, UP
controls.dodge = SPACE, MOUSE_4
controls.drop = CTRL+Q
```

- Separate the keys with commas. Mouse buttons, the mouse wheel and Ctrl with a key work too.
- The changes apply the next time you start the game. The game then shows your keys everywhere.
- A key can only do one thing. If two actions share a key, both go back to their default keys.
- Esc and the keys of the menus cannot be changed.

## New settings

In `config/player.properties`, only for you.

| Settings | Effect |
|---|---|
| `controls.…` | Keys and mouse buttons |
| `display.aim-line-opacity` | Opacity of the white aim line, 0 for no line |
| `display.effect-timer-opacity` | Opacity of the grey pie that shows the time left of an effect |

## Which file to download

- **`.exe`:** installer for Windows. Java is included. It replaces the version that is already installed. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v0.8.3.jar`.

## Good to know

- **Everyone must update:** this release uses protocol 28, and cannot play with version 0.7.6 (protocol 27). The protocol is shown at the bottom left of the menus.
- To host a match, allow the game in the Windows firewall for private networks.
