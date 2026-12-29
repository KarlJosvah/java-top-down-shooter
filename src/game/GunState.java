package game;

// Everything that changes in a gun
public class GunState {
	public final int magazine;
	public final int ammo;
	public final double cooldown;
	public final double reloadLeft;
	public final boolean wasTriggerHeld;

	// ammo: bullets that are not in the magazine
	public GunState(int magazine, int ammo, double cooldown, double reloadLeft, boolean wasTriggerHeld) {
		this.magazine = magazine;
		this.ammo = ammo;
		this.cooldown = cooldown;
		this.reloadLeft = reloadLeft;
		this.wasTriggerHeld = wasTriggerHeld;
	}
}
