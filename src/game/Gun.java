package game;

import config.GunSettings;

// Gun of a player: decides when it can shoot
class Gun {
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;

	private final GunSettings settings;

	private int magazine;
	private int ammo;
	// Seconds before the next shot is possible
	private double cooldown = 0;
	// Seconds before the end of the reload, 0 when not reloading
	private double reloadLeft = 0;
	private boolean wasTriggerHeld = false;

	Gun(GunSettings settings) {
		this.settings = settings;
		this.magazine = settings.magazine.get();
		this.ammo = settings.startingAmmo.get();
	}

// ======================================================================================================================================================

	// Returns true if a bullet leaves the gun
	boolean tick(double elapsedSecond, boolean isTriggerHeld, boolean isReloadAsked) {
		this.cooldown = Gun.countDown(this.cooldown, elapsedSecond);
		if(this.reloadLeft > 0) {
			this.reloadLeft = Gun.countDown(this.reloadLeft, elapsedSecond);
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
		}
		if(isReloadAsked || this.magazine == 0) {
			this.startReload();
		}
		return isShooting;
	}

	private static double countDown(double seconds, double elapsedSecond) {
		double result = seconds - elapsedSecond;
		return result < Gun.EPSILON ? 0 : result;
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
		return new GunState(this.magazine, this.ammo, this.cooldown, this.reloadLeft, this.wasTriggerHeld);
	}

	void setState(GunState state) {
		this.magazine = state.magazine;
		this.ammo = state.ammo;
		this.cooldown = state.cooldown;
		this.reloadLeft = state.reloadLeft;
		this.wasTriggerHeld = state.wasTriggerHeld;
	}

	GunSettings getSettings() {
		return this.settings;
	}
}
