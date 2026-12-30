package game;

import config.GunType;

// Everything that changes in a gun
public class GunState {
	public final GunType type;
	public final int magazine;
	public final int ammo;
	public final double cooldown;
	public final double reloadLeft;
	// Degrees added to the spread
	public final double recoil;
	public final boolean wasTriggerHeld;

	// ammo: bullets that are not in the magazine
	public GunState(GunType type, int magazine, int ammo, double cooldown, double reloadLeft, double recoil, boolean wasTriggerHeld) {
		this.type = type;
		this.magazine = magazine;
		this.ammo = ammo;
		this.cooldown = cooldown;
		this.reloadLeft = reloadLeft;
		this.recoil = recoil;
		this.wasTriggerHeld = wasTriggerHeld;
	}

	GunState withoutAmmo() {
		return new GunState(this.type, 0, 0, this.cooldown, 0, this.recoil, true);
	}
}
