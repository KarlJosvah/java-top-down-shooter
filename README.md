# java-top-down-shooter

A 2D top-down shooter for up to 10 players on the same local network. Made in plain Java, without any engine or library.

You only see what is in front of you or very close, and walls hide the rest. Start with a pistol, break boxes, and find guns, accessories, throwables and bonuses. The player with the most kills at the end of the match wins.

## Install

Download the last version from the [releases](https://github.com/KarlJosvah/java-top-down-shooter/releases):

- **`.exe`:** installer for Windows, Java is included.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar` followed by its name.

Everyone needs the same protocol number, shown at the bottom left of the menus. The easiest way is to have the same version.

## Host a match

1. Choose **Create server**, then a name, a duration, a kill goal and a map size. Without a time limit, the match ends with the kill goal, or when you leave.
2. Allow the game in the Windows firewall for **private networks**, if Windows asks.
3. Wait for the others, then start the match. Players can still join after the start.

The match ends for everyone when the host leaves. The rules of the host apply to everyone. Players who do nothing for 5 minutes are removed, but never the host.

## Join a match

1. Connect to the same network as the host.
2. Choose **Join server**, then the server in the list.
3. If it is not in the list, choose **Not in the list? Type its IP address**, and type the address shown on the screen of the host.

If this does not work either, check that the firewall of the host allows the game, and that its network is set as private. The game uses the ports 46250 to 46259, on TCP and UDP.

To practice alone, choose **Training ground**: every item of the game is there, with targets.

## Controls

| Key | Action |
|---|---|
| WASD or arrows | Move (ZQSD on an AZERTY keyboard) |
| Mouse | Look and aim |
| Left click | Shoot, or throw |
| Space | Dodge |
| R | Reload |
| Scroll | Switch gun |
| Ctrl + scroll | Zoom, with a scope |
| F | Pick up a gun |
| Right click | Next gun to pick up |
| Ctrl + Q | Drop what is selected |
| G, middle click | Throwables 1 and 2 |
| 1 to 6 | Stored bonuses and maluses |
| B | Bag |
| Tab (hold) | Scoreboard |
| L | Game log |
| / | Command line: it has no command yet |
| Esc | Pause menu |

The menus work with the mouse, or with the arrows, Enter and Esc.

## Settings

The game creates two files at its first start. They are read when the game starts, and each setting has its description. They are in your own folder, so an update keeps them:

- **Windows:** `%APPDATA%\java-top-down-shooter\config`
- **Other systems:** `~/.java-top-down-shooter/config`

- **`player.properties`:** your name, your color, your keys, the window and other preferences. Only for you.
- **`match.properties`:** the rules: guns, damage, map, drops and more. Those of the host are used by everyone.

A line that starts with `#` uses the value of the game. To change a setting, remove the `#` and write your value.

All of them can also be changed in the game: choose **Options** in the lobby, or in the pause menu for your own preferences. Type a word to search.

To keep several sets of match rules, choose **Match settings** in the lobby: it saves the current ones with a name, and loads them back. Each one is a file of `config/matches`, that you can give to a friend or delete.

To use another folder, like for a second window on the same computer, start the game with `--folder=` followed by its path.

## Build from the sources

You need a JDK, version 11 or later. On Windows:

- Run the game: `.vscode\run.bat`
- Run the tests: `.vscode\test.bat`

The rules of the game are in [the specification](docs/v1/lan-shooter-spec.md). What comes next is in [the specification of V2](docs/v2/top-down-v2-spec.md) and [its roadmap](docs/v2/top-down-v2-roadmap.md).
