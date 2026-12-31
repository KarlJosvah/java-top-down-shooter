package game;

import java.util.Arrays;

import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;

// What a player can throw: the throwables, one kind in each slot, and the stored bonuses and maluses, one in each slot.
// When one is selected, it is used instead of the gun.
class ThrowableSlots {
	private final int maximum;
	// Null for an empty slot
	private final ThrowableType[] types;
	private final int[] counts;
	private final EffectType[] effects;
	// See ThrowableSlotsState for the numbers of the slots
	private int selected = ThrowableSlotsState.NONE;
	private boolean isButtonUsed = false;
	// By the last tick, or null
	private ThrowableType thrown = null;
	private ThrowableType dropped = null;
	private EffectType thrownEffect = null;
	private EffectType droppedEffect = null;

	ThrowableSlots(MatchConfig config) {
		this.maximum = config.throwableTotal.get();
		this.types = new ThrowableType[config.throwableSlots.get()];
		this.counts = new int[this.types.length];
		this.effects = new EffectType[config.effectSlots.get()];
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
		if(slot != this.selected && this.isFilled(slot)) {
			this.select(slot, input, guns);
		} else if(wasSelected && (slot == this.selected || input.isSwitching())) {
			this.select(ThrowableSlotsState.NONE, input, guns);
		} else if(wasSelected && input.isDropping()) {
			this.dropped = this.getSelected();
			this.droppedEffect = this.getSelectedEffect();
			this.removeOne(this.selected, guns);
		} else if(wasSelected && input.isFiring() && !this.isButtonUsed && input.getPickedGun() == 0 && guns.isReady()) {
			this.isButtonUsed = true;
			if(canThrow) {
				this.thrown = this.getSelected();
				this.thrownEffect = this.getSelectedEffect();
				this.removeOne(this.selected, guns);
			}
		}
		return !wasSelected && this.selected == ThrowableSlotsState.NONE;
	}

	// Also for a dead player, who does not tick
	void forgetLastTick() {
		this.thrown = null;
		this.dropped = null;
		this.thrownEffect = null;
		this.droppedEffect = null;
	}

	private boolean isFilled(int slot) {
		int effectSlot = slot - ThrowableSlotsState.FIRST_EFFECT;
		return slot >= 0 && slot < this.types.length && this.types[slot] != null || effectSlot >= 0 && effectSlot < this.effects.length && this.effects[effectSlot] != null;
	}

	private void select(int slot, PlayerInput input, GunSlots guns) {
		if(guns.isReady()) {
			this.selected = slot;
			this.isButtonUsed = input.isFiring();
			guns.startSwitch();
		}
	}

	// After the last one, the gun is back
	private void removeOne(int slot, GunSlots guns) {
		if(slot >= ThrowableSlotsState.FIRST_EFFECT) {
			this.effects[slot - ThrowableSlotsState.FIRST_EFFECT] = null;
		} else if(--this.counts[slot] == 0) {
			this.types[slot] = null;
		}
		if(slot == this.selected && !this.isFilled(slot)) {
			this.selected = ThrowableSlotsState.NONE;
		}
		guns.startSwitch();
	}

	// Called after tick. Does nothing if this action is not possible anymore.
	void use(BagAction action, GunSlots guns) {
		if(action.kind == BagAction.Kind.DROP_THROWABLE && action.slot < this.types.length && action.isFor(this.types[action.slot])) {
			this.dropped = this.types[action.slot];
			this.removeOne(action.slot, guns);
		} else if(action.kind == BagAction.Kind.DROP_EFFECT && action.slot < this.effects.length && action.isFor(this.effects[action.slot])) {
			this.droppedEffect = this.effects[action.slot];
			this.removeOne(ThrowableSlotsState.FIRST_EFFECT + action.slot, guns);
		}
	}

	// In the equipment area: one more, or the first one instead of the old ones
	void put(int slot, ThrowableType type, GunSlots guns) {
		this.counts[slot] = this.types[slot] == type ? this.counts[slot] + 1 : 1;
		this.types[slot] = type;
		guns.startSwitch();
	}

	// Same
	void put(int slot, EffectType type, GunSlots guns) {
		this.effects[slot] = type;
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

	// Same. In the first empty slot: the others keep their keys
	boolean add(EffectType type) {
		int slot = Arrays.asList(this.effects).indexOf(null);
		if(slot == -1) {
			return false;
		}
		this.effects[slot] = type;
		return true;
	}

// ======================================================================================================================================================

	ThrowableSlotsState getState() {
		return new ThrowableSlotsState(this.types, this.counts, this.effects, this.selected, this.isButtonUsed);
	}

	void setState(ThrowableSlotsState state) {
		for(int i = 0; i < this.types.length; i++) {
			this.types[i] = i < state.getNbSlots() ? state.getType(i) : null;
			this.counts[i] = i < state.getNbSlots() ? state.getCount(i) : 0;
		}
		for(int i = 0; i < this.effects.length; i++) {
			this.effects[i] = i < state.getNbEffectSlots() ? state.getEffect(i) : null;
		}
		this.selected = this.isFilled(state.selected) ? state.selected : ThrowableSlotsState.NONE;
		this.isButtonUsed = state.isButtonUsed;
	}

	// Null when something else is used
	ThrowableType getSelected() {
		return this.selected >= 0 && this.selected < this.types.length ? this.types[this.selected] : null;
	}

	// Null when something else is used
	EffectType getSelectedEffect() {
		return this.selected >= ThrowableSlotsState.FIRST_EFFECT ? this.effects[this.selected - ThrowableSlotsState.FIRST_EFFECT] : null;
	}

	// Null if none was thrown by the last tick
	EffectType getThrownEffect() {
		return this.thrownEffect;
	}

	// Null if none was dropped by the last tick
	EffectType getDroppedEffect() {
		return this.droppedEffect;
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
