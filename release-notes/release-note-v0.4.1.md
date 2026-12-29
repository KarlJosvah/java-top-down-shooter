# Version 0.4.1

You no longer see everything: enemies can now hide behind walls, or behind your back.

## What is new

- **Field of view:** you only see in front of you, 100° wide and 900 pixels far. Walls block the view, and everything outside it is darkened.
- **Hidden enemies and bullets:** they only appear when they are in your view. An enemy partly behind a wall is partly drawn.
- **Protection against cheaters:** the host no longer sends the position of every enemy, only of those in your view or just about to enter it.

The red arrow still shows where a hit came from, even if the shooter is hidden.

## New settings

In `config/match.properties`. The values of the host apply to everyone.

| Setting | Default | Effect |
|---|---|---|
| `view.fov-angle` | 100 | Width of the view in degrees, 360 to see all around |
| `view.fov-distance` | 900 | How far you see, in pixels |
| `view.darkness` | 60 | How dark it is outside the view, 100 for black |
| `view.hide-outside-fov` | true | Existed before, now has an effect: false to always show the enemies and bullets |
| `network.view-margin` | 30 | Degrees around the view where the enemies are already sent, but not shown |
| `network.view-lead` | 0.1 | Seconds in advance to send what a moving player will see |

## Which file to download

- **`.exe`:** installer for Windows. Java is included. It replaces the version that is already installed. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v0.4.1.jar`.

## Good to know

- **Everyone must update:** this release uses protocol 11, and cannot play with version 0.3.4 (protocol 9). The protocol is shown at the bottom left of the menus.
- The field of view takes more work to draw, so a slow computer may show fewer images per second. A smaller window helps.
- To host a match, allow the game in the Windows firewall for private networks.
