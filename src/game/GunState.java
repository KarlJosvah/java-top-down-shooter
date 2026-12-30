package game;

import java.util.Set;
import java.util.EnumSet;
import java.util.Collection;
import java.util.Collections;

import config.GunType;
import config.AccessoryType;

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
	public final Set<AccessoryType> accessories;

	// Without accessories
	public GunState(GunType type, int magazine, int ammo, double cooldown, double reloadLeft, double recoil, boolean wasTriggerHeld) {
		this(type, magazine, ammo, cooldown, reloadLeft, recoil, wasTriggerHeld, Collections.emptySet());
	}

	// ammo: bullets that are not in the magazine
	public GunState(GunType type, int magazine, int ammo, double cooldown, double reloadLeft, double recoil, boolean wasTriggerHeld, Collection<AccessoryType> accessories) {
		this.type = type;
		this.magazine = magazine;
		this.ammo = ammo;
		this.cooldown = cooldown;
		this.reloadLeft = reloadLeft;
		this.recoil = recoil;
		this.wasTriggerHeld = wasTriggerHeld;
		// Always in the same order
		Set<AccessoryType> copy = EnumSet.noneOf(AccessoryType.class);
		copy.addAll(accessories);
		this.accessories = Collections.unmodifiableSet(copy);
	}

	GunState withoutAmmo() {
		return new GunState(this.type, 0, 0, this.cooldown, 0, this.recoil, true, this.accessories);
	}

	GunState withAccessories(Collection<AccessoryType> newAccessories) {
		return new GunState(this.type, this.magazine, this.ammo, this.cooldown, this.reloadLeft, this.recoil, this.wasTriggerHeld, newAccessories);
	}
}
