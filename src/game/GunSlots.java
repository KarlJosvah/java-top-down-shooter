package game;

import config.GunType;
import config.MatchConfig;

// The guns that a player holds: at most one of each category. Without any, the player is unarmed.
class GunSlots {
	private final MatchConfig config;
	// Null for an empty slot
	private final Gun[] guns;
	private int selected = 0;
	// Seconds before the player can shoot or switch again
	private double switchLeft = 0;
	// By the last tick, or null
	private GunState droppedGun = null;

	GunSlots(MatchConfig config) {
		this.config = config;
		this.guns = new Gun[config.gunSlots.get()];
		this.guns[0] = this.createGun(config.startingGun.get());
	}

	private Gun createGun(GunType type) {
		return new Gun(this.config.getGun(type));
	}

	private Gun createGun(GunState state) {
		Gun result = this.createGun(state.type);
		result.setState(state);
		return result;
	}

// ======================================================================================================================================================

	// Returns true if the selected gun shoots
	boolean tick(double elapsedSecond, PlayerInput input) {
		this.switchLeft = Timer.countDown(this.switchLeft, elapsedSecond);
		this.droppedGun = null;
		if(input.isDropping()) {
			this.dropSelected();
		} else if(input.isSwitching() && this.switchLeft == 0) {
			this.selectNext();
		}
		if(input.getPickedGun() != 0) {
			// Only the host knows if it works. The player waits for its answer before shooting: the gun may have changed.
			this.switchLeft = this.config.switchCooldown.get();
		}
		boolean isShooting = false;
		for(int i = 0; i < this.guns.length; i++) {
			if(this.guns[i] == null) {
				continue;
			}
			if(i == this.selected) {
				isShooting = this.guns[i].tick(elapsedSecond, input.isFiring() && this.switchLeft == 0, input.isReloading());
			} else {
				this.guns[i].rest(elapsedSecond);
			}
			// A button that is still held does not shoot with the next gun, unless it can be held
			this.guns[i].setTriggerHeld(input.isFiring());
		}
		return isShooting;
	}

	private void dropSelected() {
		if(this.guns[this.selected] != null) {
			this.droppedGun = this.guns[this.selected].createDroppedState();
			this.guns[this.selected] = null;
			this.switchLeft = this.config.switchCooldown.get();
			this.selectNext();
		}
	}

	// The empty slots are skipped
	private void selectNext() {
		for(int i = 1; i < this.guns.length; i++) {
			int next = (this.selected + i) % this.guns.length;
			if(this.guns[next] != null) {
				if(this.guns[this.selected] != null) {
					this.guns[this.selected].stopReload();
				}
				this.selected = next;
				this.switchLeft = this.config.switchCooldown.get();
				return;
			}
		}
	}

	// Only the host calls it. Returns false if the player does not hold a gun of this category
	boolean addAmmo(GunType type, int nbBullets) {
		for(Gun gun: this.guns) {
			if(gun != null && gun.getSettings().type == type) {
				gun.addAmmo(nbBullets);
				return true;
			}
		}
		return false;
	}

	// Only the host calls it. Returns what stays on the ground: the same gun without its ammo if the player already has one,
	// nothing (null) if there was an empty slot, else the selected gun, which is replaced.
	GunState pickUp(GunState found) {
		if(this.addAmmo(found.type, found.magazine + found.ammo)) {
			return found.withoutAmmo();
		}
		for(int i = 0; i < this.guns.length; i++) {
			if(this.guns[i] == null) {
				this.guns[i] = this.createGun(found);
				if(this.guns[this.selected] == null) {
					this.selected = i;
				}
				return null;
			}
		}
		GunState result = this.guns[this.selected].createDroppedState();
		this.guns[this.selected] = this.createGun(found);
		return result;
	}

// ======================================================================================================================================================

	GunSlotsState getState() {
		GunState[] states = new GunState[this.guns.length];
		for(int i = 0; i < states.length; i++) {
			states[i] = this.guns[i] == null ? null : this.guns[i].getState();
		}
		return new GunSlotsState(states, this.selected, this.switchLeft);
	}

	// For a respawn: only the starting gun
	GunSlotsState createNewState() {
		GunState[] states = new GunState[this.guns.length];
		states[0] = this.createGun(this.config.startingGun.get()).createNewState();
		return new GunSlotsState(states, 0, 0);
	}

	void setState(GunSlotsState state) {
		for(int i = 0; i < this.guns.length; i++) {
			GunState gun = i < state.getNbSlots() ? state.getGun(i) : null;
			this.guns[i] = gun == null ? null : this.createGun(gun);
		}
		this.selected = Math.min(state.selected, this.guns.length - 1);
		this.switchLeft = state.switchLeft;
	}

	// Null if the player is unarmed
	Gun getSelected() {
		return this.guns[this.selected];
	}

	// Null if nothing was dropped by the last tick
	GunState getDroppedGun() {
		return this.droppedGun;
	}
}
