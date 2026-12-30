package game;

// Everything that changes in a gun
public class GunState {
	public final int magazine;
	public final int ammo;
	public final double cooldown;
	public final double reloadLeft;
	// Degrees added to the spread
	public final double recoil;
	public final boolean wasTriggerHeld;

	// ammo: bullets that are not in the magazine
	public GunState(int magazine, int ammo, double cooldown, double reloadLeft, double recoil, boolean wasTriggerHeld) {
		this.magazine = magazine;
		this.ammo = ammo;
		this.cooldown = cooldown;
		this.reloadLeft = reloadLeft;
		this.recoil = recoil;
		this.wasTriggerHeld = wasTriggerHeld;
	}
}
