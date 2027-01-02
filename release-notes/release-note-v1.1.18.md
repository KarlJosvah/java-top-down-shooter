# Version 1.1.18

The first step towards version 2. Your settings now survive the updates, and many small things of a match are easier to follow.

## Before you update from 1.0.0

With the Windows installer, this update **deletes the settings of 1.0.0**. To keep them, copy them **before** you install it:

1. Close the game.
2. Press Windows + R, type `%LOCALAPPDATA%\java-top-down-shooter`, and press Enter.
3. Copy the `config` folder that is there.
4. Press Windows + R again, type `%APPDATA%`, and press Enter.
5. Create a folder named `java-top-down-shooter` there, and paste `config` into it.
6. Install the new version.

If you have not changed anything, there is nothing to do. With the `.jar`, put the new file next to the old one and start it from there: the settings are copied by themselves.

This is the last time: from now on, the settings stay in `%APPDATA%\java-top-down-shooter\config`, and no update touches them.

## Settings

- Only what you changed is active in the files. The other lines start with `#` and follow the game, so you also get the new values when the balance changes.
- The movement keys follow your keyboard: WASD on QWERTY, ZQSD on AZERTY. The keys that you chose do not change.

- **Match settings**, in the lobby: save your match rules with a name, and load them back when you want. Each one is a file of `config\matches`, that you can give to a friend.

## Matches

- **Unlimited duration**, and a **kill goal** from 10 to 50, when you create a server.
- **Waiting room:** everyone sees the players who are there and the rules of the match.
- **AFK:** a player who does nothing for 5 minutes is removed, after a warning. Never the host.
- **Reset of the statistics** in the pause menu: your own, and also everyone's for the host.
- **Kill messages** show the colors of the players, and what was used.
- Players who only have a pistol find more guns in the boxes.
- The host can allow two guns of the same category. They share their reserve of ammo. Off by default.

## On the screen

- The zoom goes to its maximum by itself when you take a gun with a scope.
- The name of what you select is shown for a moment.
- A cross on the minimap shows where you died, for one minute.
- You still see yourself during the white screen of a flashbang.

## Menus

- All the menus also work with the mouse. When you create a server, a click changes a value, and a right click goes back to the previous one. The back button of the mouse does the same as **< Back**.

## Training ground

- An arrow shows where the equipment area is.
- Dropped items disappear at once. Each kind has its own setting.

Almost all of this can be changed or turned off in the settings.

## Good to know

- This release uses **protocol 29**: it cannot play with 1.0.0. Everyone needs the new version.
- **`.exe`:** installer for Windows, Java is included. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later.
