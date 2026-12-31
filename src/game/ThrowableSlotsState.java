package game;

import config.EffectType;
import config.ThrowableType;

// Everything that changes in what a player can throw: the throwables, and the stored bonuses and maluses
public class ThrowableSlotsState {
	// Selected slot when a gun is used
	public static final int NONE = -1;
	// The stored bonuses and maluses are after the throwables, always at the same place
	public static final int FIRST_EFFECT = 2;
	static final ThrowableSlotsState EMPTY = new ThrowableSlotsState(new ThrowableType[0], new int[0], ThrowableSlotsState.NONE, false);

	// Null for an empty slot
	private final ThrowableType[] types;
	private final int[] counts;
	// Null for an empty slot. One bonus or malus in each
	private final EffectType[] effects;
	public final int selected;
	// True until the mouse button is released: after a throw or a selection, the same click does nothing more
	public final boolean isButtonUsed;

	// Without bonuses or maluses
	public ThrowableSlotsState(ThrowableType[] types, int[] counts, int selected, boolean isButtonUsed) {
		this(types, counts, new EffectType[0], selected, isButtonUsed);
	}

	public ThrowableSlotsState(ThrowableType[] types, int[] counts, EffectType[] effects, int selected, boolean isButtonUsed) {
		this.types = types.clone();
		this.counts = counts.clone();
		this.effects = effects.clone();
		this.selected = selected;
		this.isButtonUsed = isButtonUsed;
	}

	public int getNbSlots() {
		return this.types.length;
	}

	// Null if this slot is empty
	public ThrowableType getType(int slot) {
		return this.types[slot];
	}

	// 0 if this slot is empty
	public int getCount(int slot) {
		return this.counts[slot];
	}

	public int getNbEffectSlots() {
		return this.effects.length;
	}

	// slot: from 0. Null if this slot is empty
	public EffectType getEffect(int slot) {
		return this.effects[slot];
	}

	// Null when something else is used
	public ThrowableType getSelectedType() {
		return this.selected >= 0 && this.selected < this.types.length ? this.types[this.selected] : null;
	}

	// Null when something else is used
	public EffectType getSelectedEffect() {
		int slot = this.selected - ThrowableSlotsState.FIRST_EFFECT;
		return slot >= 0 && slot < this.effects.length ? this.effects[slot] : null;
	}

	public int count(ThrowableType type) {
		int result = 0;
		for(int i = 0; i < this.types.length; i++) {
			result += this.types[i] == type ? this.counts[i] : 0;
		}
		return result;
	}
}
