package game;

import config.GunSettings;

// Gun of a player: decides when it can shoot
class Gun {
	private final GunSettings settings;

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

	Gun(GunSettings settings) {
		this.settings = settings;
		this.magazine = settings.magazine.get();
		this.ammo = settings.startingAmmo.get();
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
			this.recoil = Math.min(this.settings.maximumRecoil.get(), this.recoil + this.settings.recoil.get());
		}
		if(isReloadAsked || this.magazine == 0) {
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

	void addAmmo(int nbBullets) {
		this.ammo += nbBullets;
	}

	private void startReload() {
		if(this.reloadLeft > 0 || this.ammo == 0 || this.magazine >= this.settings.magazine.get()) {
			return;
		}
		this.reloadLeft = this.settings.reloadTime.get();
		if(this.reloadLeft == 0) {
			this.fillMagazine();
		}
	}

	private void fillMagazine() {
		int nbBullets = Math.min(this.ammo, this.settings.magazine.get() - this.magazine);
		this.magazine += nbBullets;
		this.ammo -= nbBullets;
	}

// ======================================================================================================================================================

	GunState getState() {
		return new GunState(this.settings.type, this.magazine, this.ammo, this.cooldown, this.reloadLeft, this.recoil, this.wasTriggerHeld);
	}

	// For a respawn. The trigger must be released first: a button still held from before the death does not shoot.
	GunState createNewState() {
		return new GunState(this.settings.type, this.settings.magazine.get(), this.settings.startingAmmo.get(), 0, 0, 0, true);
	}

	// With all its ammo. The cooldown stays: dropping a gun is not a way to shoot sooner.
	GunState createDroppedState() {
		return new GunState(this.settings.type, this.magazine, this.ammo, this.cooldown, 0, this.recoil, true);
	}

	// Of the same category
	void setState(GunState state) {
		this.magazine = state.magazine;
		this.ammo = state.ammo;
		this.cooldown = state.cooldown;
		this.reloadLeft = state.reloadLeft;
		this.recoil = state.recoil;
		this.wasTriggerHeld = state.wasTriggerHeld;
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
