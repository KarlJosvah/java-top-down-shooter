# Version 0.9.0

Ready for bigger matches: hosting 10 players is now much lighter for the computer of the host. There is nothing new in the game itself.

## What is better

- **Lighter to host:** with 10 players on the largest map, the computer of the host does less than half of the work it did before. What the players see does not change.
- **Tested with 10 players:** full matches of 10 computer-controlled players now run without a crash or a lost connection, also when players join, leave or quit in the middle of a fight. They all ran on one computer: a match with 10 people on several computers is still to be tried.
- **README:** the page of the project now explains how to install the game, host, join and change the settings.

## Help to balance the game

The guns, the throwables and the bonuses still have their first values. After a match, tell what feels too strong, too weak or too slow. The host can also try other values in `config/match.properties`: they apply to everyone in the match.

## Which file to download

- **`.exe`:** installer for Windows. Java is included. It replaces the version that is already installed. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v0.9.0.jar`.

## Good to know

- **Works with version 0.8.3:** both use protocol 28, so they can play together. The host should update first, because the improvement is on its side. Older versions cannot join.
- To host a match, allow the game in the Windows firewall for private networks.
