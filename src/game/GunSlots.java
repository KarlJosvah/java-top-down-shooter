package game;

import java.util.Set;
import java.util.EnumSet;

import config.GunType;
import config.MatchConfig;
import config.AccessoryType;

// The guns that a player holds: at most one of each category, unless the host allows two. They then share the same reserve of ammo.
// Without any gun, the player is unarmed.
class GunSlots {
	private final MatchConfig config;
	// Null for an empty slot
	private final Gun[] guns;
	private int selected = 0;
	// Seconds before the player can shoot or switch again
	private double switchLeft = 0;
	// By the last tick, or null
	private GunState droppedGun = null;
	private AccessoryType droppedAccessory = null;

	GunSlots(MatchConfig config) {
		this.config = config;
		this.guns = new Gun[config.gunSlots.get()];
		this.guns[0] = this.createGun(config.startingGun.get());
	}

	private Gun createGun(GunType type) {
		return new Gun(this.config, type);
	}

	private Gun createGun(GunState state) {
		Gun result = this.createGun(state.type);
		result.setState(state);
		return result;
	}

// ======================================================================================================================================================

	// Returns true if the selected gun shoots. canShoot: false to only do the rest. isUsed: false when a throwable is selected instead
	boolean tick(double elapsedSecond, PlayerInput input, boolean canShoot, boolean isUsed) {
		this.switchLeft = Timer.countDown(this.switchLeft, elapsedSecond);
		this.droppedGun = null;
		this.droppedAccessory = null;
		if(isUsed && input.isDropping()) {
			this.dropSelected();
		} else if(isUsed && input.isSwitching() && this.switchLeft == 0) {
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
			if(isUsed && i == this.selected) {
				isShooting = this.guns[i].tick(elapsedSecond, input.isFiring() && canShoot && this.switchLeft == 0, input.isReloading());
				this.shareAmmo(this.guns[i]);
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
			this.drop(this.selected);
		}
	}

	// The guns of the same category get the reserve of this one
	private void shareAmmo(Gun source) {
		for(Gun gun: this.guns) {
			if(gun != null && gun.getSettings().type == source.getSettings().type) {
				gun.setAmmo(source.getAmmo());
			}
		}
	}

	// The reserve stays with the other gun of the same category, if there is one
	private GunState removeAmmo(GunState dropped) {
		return this.findGun(dropped.type) == null ? dropped : new GunState(dropped.type, dropped.magazine, 0, dropped.cooldown, dropped.reloadLeft, dropped.recoil, dropped.wasTriggerHeld, dropped.accessories);
	}

	private void drop(int slot) {
		GunState dropped = this.guns[slot].createDroppedState();
		this.guns[slot] = null;
		this.droppedGun = this.removeAmmo(dropped);
		this.switchLeft = this.config.switchCooldown.get();
		if(slot == this.selected) {
			this.selectNext();
		}
	}

	// False if the host does not allow it
	boolean hasBag() {
		return this.config.bag.get();
	}

	// Called after tick, only if it did not shoot. Does nothing if this action is not possible anymore.
	void use(BagAction action) {
		Gun gun = action.slot < this.guns.length ? this.guns[action.slot] : null;
		if(gun == null) {
			return;
		}
		switch(action.kind) {
			case DROP_GUN:
				if(action.isFor(gun.getSettings().type)) {
					this.drop(action.slot);
				}
				break;
			case DROP_ACCESSORY:
				if(gun.getState().accessories.contains(action.getAccessory())) {
					this.droppedAccessory = action.getAccessory();
					gun.changeAccessory(action.getAccessory(), null);
					this.shareAmmo(gun);
					this.switchLeft = this.config.switchCooldown.get();
				}
				break;
			case MOVE_ACCESSORY:
				GunSlotsState state = this.getState();
				if(state.canMove(this.config, action.slot, action.getAccessory())) {
					Gun other = this.guns[state.getOtherGun(action.slot)];
					AccessoryType exchanged = GunSlotsState.getExchanged(other.getState(), action.getAccessory());
					gun.changeAccessory(action.getAccessory(), exchanged);
					this.shareAmmo(gun);
					other.changeAccessory(exchanged, action.getAccessory());
					this.shareAmmo(other);
					this.switchLeft = this.config.switchCooldown.get();
				}
				break;
			default:
				// Not about the guns: see ThrowableSlots
		}
	}

	// False during the cooldown
	boolean isReady() {
		return this.switchLeft == 0;
	}

	// Also for the throwables: they have the same cooldown
	void startSwitch() {
		if(this.guns[this.selected] != null) {
			this.guns[this.selected].stopReload();
		}
		this.switchLeft = this.config.switchCooldown.get();
	}

	// The empty slots are skipped
	private void selectNext() {
		for(int i = 1; i < this.guns.length; i++) {
			int next = (this.selected + i) % this.guns.length;
			if(this.guns[next] != null) {
				this.startSwitch();
				this.selected = next;
				return;
			}
		}
	}

	private Gun findGun(GunType type) {
		for(Gun gun: this.guns) {
			if(gun != null && gun.getSettings().type == type) {
				return gun;
			}
		}
		return null;
	}

	// Only the host calls it. Returns false if the player does not hold a gun of this category
	boolean addAmmo(GunType type, int nbBullets) {
		Gun gun = this.findGun(type);
		if(gun == null) {
			return false;
		}
		gun.addAmmo(nbBullets);
		this.shareAmmo(gun);
		return true;
	}

	// Only the host calls it. The selected gun first. Returns what is left, like Gun.addAccessory.
	AccessoryType addAccessory(AccessoryType type) {
		for(int i = 0; i < this.guns.length; i++) {
			Gun gun = this.guns[(this.selected + i) % this.guns.length];
			AccessoryType left = gun == null ? type : gun.addAccessory(type);
			if(left != type) {
				return left;
			}
		}
		return type;
	}

	// Returns those that are left: not taken, or replaced
	private static Set<AccessoryType> giveAccessories(Gun gun, Set<AccessoryType> accessories) {
		Set<AccessoryType> result = EnumSet.noneOf(AccessoryType.class);
		for(AccessoryType type: accessories) {
			AccessoryType left = gun.addAccessory(type);
			if(left != null) {
				result.add(left);
			}
		}
		return result;
	}

	// In the equipment area. The new gun takes the accessories of the old one, those that it can have.
	void put(int slot, GunType type) {
		Gun old = this.guns[slot];
		this.guns[slot] = null;
		this.place(slot, this.createGun(type).createNewState(), old != null && old.getSettings().type == type ? old.getAmmo() : 0);
		if(old != null) {
			GunSlots.giveAccessories(this.guns[slot], old.getState().accessories);
		}
		if(this.guns[this.selected] == null) {
			this.selected = slot;
		}
		this.startSwitch();
	}

	// Same. A new scope replaces the old one, even a stronger one.
	void put(int slot, AccessoryType type) {
		this.guns[slot].changeAccessory(GunSlotsState.getExchanged(this.guns[slot].getState(), type), type);
		this.startSwitch();
	}

	// In an empty slot. Its bullets are added to those of the same category. keptAmmo: of the gun that it replaces, if it is the same
	private void place(int slot, GunState gun, int keptAmmo) {
		Gun same = this.findGun(gun.type);
		this.guns[slot] = this.createGun(gun);
		this.guns[slot].addAmmo(same == null ? keptAmmo : same.getAmmo());
		this.shareAmmo(this.guns[slot]);
	}

	// Same: a batch for each category
	void addAmmo() {
		for(Gun gun: this.guns) {
			if(gun != null && this.findGun(gun.getSettings().type) == gun) {
				gun.addAmmo(gun.getSettings().ammoPerBatch.get());
				this.shareAmmo(gun);
			}
		}
	}

	// Only the host calls it. Returns what stays on the ground:
	// - the same gun, without its ammo and the accessories that were missing, if the player already has one and cannot have two
	// - nothing (null) if there was an empty slot
	// - else the selected gun, which is replaced, with only the accessories that the new one does not take
	GunState pickUp(GunState found) {
		Gun same = this.findGun(found.type);
		if(same != null && !this.config.sameGunTwice.get()) {
			same.addAmmo(found.magazine + found.ammo);
			return found.withoutAmmo().withAccessories(GunSlots.giveAccessories(same, found.accessories));
		}
		for(int i = 0; i < this.guns.length; i++) {
			if(this.guns[i] == null) {
				this.place(i, found, 0);
				if(this.guns[this.selected] == null) {
					this.selected = i;
				}
				return null;
			}
		}
		Gun old = this.guns[this.selected];
		Set<AccessoryType> accessories = old.getState().accessories;
		old.removeAccessories();
		this.shareAmmo(old);
		this.guns[this.selected] = null;
		this.place(this.selected, found, old.getSettings().type == found.type ? old.getAmmo() : 0);
		return this.removeAmmo(old.createDroppedState()).withAccessories(GunSlots.giveAccessories(this.guns[this.selected], accessories));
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

	// It may be empty
	int getSelectedSlot() {
		return this.selected;
	}

	// Null if the player is unarmed
	Gun getSelected() {
		return this.guns[this.selected];
	}

	// By the last tick, or null
	AccessoryType getDroppedAccessory() {
		return this.droppedAccessory;
	}

	// Null if nothing was dropped by the last tick
	GunState getDroppedGun() {
		return this.droppedGun;
	}
}
