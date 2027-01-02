package game;

import java.util.Set;
import java.util.EnumSet;

import config.GunType;
import config.GunSettings;
import config.MatchConfig;
import config.AccessoryType;

// Gun of a player: decides when it can shoot
class Gun {
	private final MatchConfig config;
	private final GunSettings settings;
	private final Set<AccessoryType> accessories = EnumSet.noneOf(AccessoryType.class);

	private int magazine;
	private int ammo;
	// Seconds before the next shot is possible
	private double cooldown = 0;
	// Seconds before the end of the reload, 0 when not reloading
	private double reloadLeft = 0;
	// Degrees added to the spread
	private double recoil = 0;
	private boolean wasTriggerHeld = false;
	private double lastSpread = 0;

	Gun(MatchConfig config, GunType type) {
		this.config = config;
		this.settings = config.getGun(type);
		this.magazine = this.settings.magazine.get();
		this.ammo = this.settings.startingAmmo.get();
	}

// ======================================================================================================================================================

	// Returns true if the gun shoots
	boolean tick(double elapsedSecond, boolean isTriggerHeld, boolean isReloadAsked) {
		this.rest(elapsedSecond);
		if(this.reloadLeft > 0) {
			this.reloadLeft = Timer.countDown(this.reloadLeft, elapsedSecond);
			if(this.reloadLeft == 0) {
				this.fillMagazine();
			}
		}

		boolean isTriggerPulled = isTriggerHeld && (this.settings.holdToFire.get() || !this.wasTriggerHeld);
		this.wasTriggerHeld = isTriggerHeld;
		boolean isShooting = isTriggerPulled && this.cooldown == 0 && this.reloadLeft == 0 && this.magazine > 0;
		if(isShooting) {
			this.magazine--;
			this.cooldown = 1 / this.settings.fireRate.get();
			// The first bullet does not have its own recoil
			this.lastSpread = this.getSpread();
			double kept = 1 - this.getStrength(AccessoryType.STABILITY);
			this.recoil = Math.min(this.settings.maximumRecoil.get() * kept, this.recoil + this.getRecoil());
		}
		if(isReloadAsked || this.config.autoReload.get() && this.magazine == 0) {
			this.startReload();
		}
		return isShooting;
	}

	// For a gun that is held, but not selected
	void rest(double elapsedSecond) {
		this.cooldown = Timer.countDown(this.cooldown, elapsedSecond);
		this.recoil = Math.max(0, this.recoil - this.settings.recoilRecovery.get() * elapsedSecond);
	}

	void setTriggerHeld(boolean isTriggerHeld) {
		this.wasTriggerHeld = isTriggerHeld;
	}

	// It must start again from the beginning
	void stopReload() {
		this.reloadLeft = 0;
	}

	// Bullets that are not in the magazine
	int getAmmo() {
		return this.ammo;
	}

	void setAmmo(int nbBullets) {
		this.ammo = nbBullets;
	}

	void addAmmo(int nbBullets) {
		this.ammo += nbBullets;
	}

	// Returns what is left: nothing (null), the same one if the gun cannot have it or already has one,
	// or its old scope if this one is stronger
	AccessoryType addAccessory(AccessoryType type) {
		if(!this.config.getAccessory(type).isFor(this.settings.type) || this.accessories.contains(type)) {
			return type;
		}
		AccessoryType oldScope = type.isScope() ? this.getScope() : null;
		if(oldScope != null && oldScope.compareTo(type) > 0) {
			return type;
		}
		this.accessories.remove(oldScope);
		this.accessories.add(type);
		return oldScope;
	}

	// The bullets that do not fit in the magazine anymore are not lost
	void removeAccessories() {
		this.accessories.clear();
		this.emptyExcess();
	}

	// For the bag. old and added: null for nothing. The reload stops: it may not be as long anymore.
	void changeAccessory(AccessoryType old, AccessoryType added) {
		this.accessories.remove(old);
		if(added != null) {
			this.accessories.add(added);
		}
		this.stopReload();
		this.emptyExcess();
	}

	private void emptyExcess() {
		int excess = Math.max(0, this.magazine - this.getMagazineSize());
		this.magazine -= excess;
		this.ammo += excess;
	}

	private void startReload() {
		if(this.reloadLeft > 0 || this.ammo == 0 || this.magazine >= this.getMagazineSize()) {
			return;
		}
		this.reloadLeft = this.getReloadTime();
		if(this.reloadLeft == 0) {
			this.fillMagazine();
		}
	}

	private void fillMagazine() {
		int nbBullets = Math.min(this.ammo, this.getMagazineSize() - this.magazine);
		this.magazine += nbBullets;
		this.ammo -= nbBullets;
	}

// ======================================================================================================================================================

	GunState getState() {
		return new GunState(this.settings.type, this.magazine, this.ammo, this.cooldown, this.reloadLeft, this.recoil, this.wasTriggerHeld, this.accessories);
	}

	// For a respawn: without accessories. The trigger must be released first: a button still held from before the death does not shoot.
	GunState createNewState() {
		return new GunState(this.settings.type, this.settings.magazine.get(), this.settings.startingAmmo.get(), 0, 0, 0, true);
	}

	// With all its ammo and accessories. The cooldown stays: dropping a gun is not a way to shoot sooner.
	GunState createDroppedState() {
		return new GunState(this.settings.type, this.magazine, this.ammo, this.cooldown, 0, this.recoil, true, this.accessories);
	}

	// Of the same category
	void setState(GunState state) {
		this.magazine = state.magazine;
		this.ammo = state.ammo;
		this.cooldown = state.cooldown;
		this.reloadLeft = state.reloadLeft;
		this.recoil = state.recoil;
		this.wasTriggerHeld = state.wasTriggerHeld;
		this.accessories.clear();
		this.accessories.addAll(state.accessories);
	}

	// From 0 to 1 for 100 %. 0 without this accessory
	private double getStrength(AccessoryType type) {
		return this.accessories.contains(type) ? this.config.getAccessory(type).strength.get() / 100 : 0;
	}

	// Null without any
	private AccessoryType getScope() {
		return this.accessories.stream().filter(AccessoryType::isScope).findFirst().orElse(null);
	}

	// 1 without a scope, 2 to show and see twice as far
	double getMaximumZoom() {
		AccessoryType scope = this.getScope();
		return scope == null ? 1 : 1 + this.getStrength(scope);
	}

	// In seconds
	double getReloadTime() {
		return this.settings.reloadTime.get() * (1 - this.getStrength(AccessoryType.FAST_RELOAD));
	}

	// From 0 to 1. -1 when it is not reloading
	double getReloadProgress() {
		return this.reloadLeft == 0 ? -1 : Math.max(0, 1 - this.reloadLeft / this.getReloadTime());
	}

	// Degrees added by each shot
	double getRecoil() {
		return this.settings.recoil.get() * (1 - this.getStrength(AccessoryType.STABILITY));
	}

	int getMagazineSize() {
		return (int) Math.ceil(this.settings.magazine.get() * (1 + this.getStrength(AccessoryType.BIG_MAGAZINE)));
	}

	// In degrees, if it shoots now
	double getSpread() {
		return Math.min(90, this.settings.spread.get() + this.recoil);
	}

	// Of the last shot
	double getLastSpread() {
		return this.lastSpread;
	}

	GunSettings getSettings() {
		return this.settings;
	}
}
