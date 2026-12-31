package game;

import java.util.Arrays;

import config.MatchConfig;
import config.ThrowableType;

// The throwables that a player holds, one kind in each slot. When one is selected, it is used instead of the gun.
class ThrowableSlots {
	private final int maximum;
	// Null for an empty slot
	private final ThrowableType[] types;
	private final int[] counts;
	private int selected = ThrowableSlotsState.NONE;
	private boolean isButtonUsed = false;
	// By the last tick, or null
	private ThrowableType thrown = null;
	private ThrowableType dropped = null;

	ThrowableSlots(MatchConfig config) {
		this.maximum = config.throwableTotal.get();
		this.types = new ThrowableType[config.throwableSlots.get()];
		this.counts = new int[this.types.length];
	}

// ======================================================================================================================================================

	// Called before the tick of the guns, which have the same cooldown. Returns true if this tick is for the guns.
	// canThrow: false to only do the rest
	boolean tick(PlayerInput input, GunSlots guns, boolean canThrow) {
		this.forgetLastTick();
		if(!input.isFiring()) {
			this.isButtonUsed = false;
		}
		boolean wasSelected = this.selected != ThrowableSlotsState.NONE;
		// From 0, or -1 without one
		int slot = input.getThrowableSlot() - 1;
		if(slot >= 0 && slot < this.types.length && this.types[slot] != null && slot != this.selected) {
			this.select(slot, input, guns);
		} else if(wasSelected && (slot == this.selected || input.isSwitching())) {
			this.select(ThrowableSlotsState.NONE, input, guns);
		} else if(wasSelected && input.isDropping()) {
			this.dropped = this.types[this.selected];
			this.removeOne(guns);
		} else if(wasSelected && input.isFiring() && !this.isButtonUsed && input.getPickedGun() == 0 && guns.isReady()) {
			this.isButtonUsed = true;
			if(canThrow) {
				this.thrown = this.types[this.selected];
				this.removeOne(guns);
			}
		}
		return !wasSelected && this.selected == ThrowableSlotsState.NONE;
	}

	// Also for a dead player, who does not tick
	void forgetLastTick() {
		this.thrown = null;
		this.dropped = null;
	}

	private void select(int slot, PlayerInput input, GunSlots guns) {
		if(guns.isReady()) {
			this.selected = slot;
			this.isButtonUsed = input.isFiring();
			guns.startSwitch();
		}
	}

	// After the last one, the gun is back
	private void removeOne(GunSlots guns) {
		this.counts[this.selected]--;
		if(this.counts[this.selected] == 0) {
			this.types[this.selected] = null;
			this.selected = ThrowableSlotsState.NONE;
		}
		guns.startSwitch();
	}

	// Only the host calls it. Returns false if there is no room
	boolean add(ThrowableType type) {
		if(Arrays.stream(this.counts).sum() >= this.maximum) {
			return false;
		}
		int slot = Arrays.asList(this.types).indexOf(type);
		if(slot == -1) {
			slot = Arrays.asList(this.types).indexOf(null);
		}
		if(slot == -1) {
			return false;
		}
		this.types[slot] = type;
		this.counts[slot]++;
		return true;
	}

// ======================================================================================================================================================

	ThrowableSlotsState getState() {
		return new ThrowableSlotsState(this.types, this.counts, this.selected, this.isButtonUsed);
	}

	void setState(ThrowableSlotsState state) {
		for(int i = 0; i < this.types.length; i++) {
			this.types[i] = i < state.getNbSlots() ? state.getType(i) : null;
			this.counts[i] = i < state.getNbSlots() ? state.getCount(i) : 0;
		}
		this.selected = state.selected < this.types.length ? state.selected : ThrowableSlotsState.NONE;
		this.isButtonUsed = state.isButtonUsed;
	}

	// Null when a gun is used
	ThrowableType getSelected() {
		return this.selected == ThrowableSlotsState.NONE ? null : this.types[this.selected];
	}

	boolean isButtonUsed() {
		return this.isButtonUsed;
	}

	// Null if nothing was thrown by the last tick
	ThrowableType getThrown() {
		return this.thrown;
	}

	// Null if nothing was dropped by the last tick
	ThrowableType getDropped() {
		return this.dropped;
	}
}
