# Version 0.5.9

Break boxes, find better guns, and improve them: a match is no longer only about pistols.

## What is new

- **Seven guns:** Pistol, Assault Rifle, SMG, Marksman Rifle, Sniper, Shotgun and Machine Gun. Each has its own shape, color, range, damage, precision and recoil.
- **Two gun slots:** you start with the Pistol, and can carry a second gun. With both slots full, a new gun replaces the one in your hands.
- **Destructibles:** boxes that block the way, the bullets and the view. Shoot them to find 1 or 2 items. New ones appear during the match.
- **Ammo:** each batch is for 2 or 3 kinds of guns. Walk over it to take the ammo of the guns you hold. The rest stays for the others.
- **Heals and shields:** a heal gives 40 HP, and a shield refills yours. The unbreakable shield blocks all damage for 5 seconds.
- **Accessories:** walk over one to put it on your gun. See the list below.
- **Loot:** a dead player drops their guns, and half of their ammo.

## Accessories

Each one only goes on some guns. When you replace a gun, the new one keeps those that fit.

| Accessory | Effect |
|---|---|
| Aiming Line | Red line that shows where your bullets go |
| Fast Reload | 35% less reload time |
| Big Magazine | 50% more bullets in the magazine |
| Stabilizer | 40% less recoil |
| Small, Medium or Large Scope | See 25%, 50% or 80% farther, and zoom out |

## New controls

| Key | Action |
|---|---|
| Mouse wheel | Switch gun |
| Ctrl + mouse wheel | Zoom, with a scope |
| F | Pick up a gun |
| Right click | Choose another gun, when several are near |
| Ctrl + Q | Drop your gun |

If you already hold the same kind of gun, F takes the ammo and the accessories that yours is missing.

## New settings

In `config/match.properties`. The values of the host apply to everyone.

| Settings | Effect |
|---|---|
| `guns.…` | Everything about each gun: damage, range, fire rate, recoil, how often it is found |
| `accessories.…` | Strength of each accessory, the guns that can have it, how often it is found |
| `destructibles.…` | HP and number of the boxes, and if they block the view and the bullets |
| `drops.…`, `ammo.…` | What the boxes contain |
| `death.…` | What a dead player drops |
| `switching.…` | Time to switch, and distance to pick up a gun |
| `inventory.starting-gun` | The gun of every player after a spawn |

## Which file to download

- **`.exe`:** installer for Windows. Java is included. It replaces the version that is already installed. Windows may warn that the publisher is unknown, because the file is not signed.
- **`.jar`:** for any computer with Java 11 or later. Double-click it, or run `java -jar java-top-down-shooter-v0.5.9.jar`.

## Good to know

- **Everyone must update:** this release uses protocol 18, and cannot play with version 0.4.1 (protocol 11). The protocol is shown at the bottom left of the menus.
- Players are a bit smaller, so that they fit through the gaps between boxes and walls.
- To host a match, allow the game in the Windows firewall for private networks.
