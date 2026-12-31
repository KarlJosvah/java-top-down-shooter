package game;

import config.ThrowableType;

// Everything that changes in the throwables of a player
public class ThrowableSlotsState {
	// Selected slot when a gun is used
	public static final int NONE = -1;
	static final ThrowableSlotsState EMPTY = new ThrowableSlotsState(new ThrowableType[0], new int[0], ThrowableSlotsState.NONE, false);

	// Null for an empty slot
	private final ThrowableType[] types;
	private final int[] counts;
	public final int selected;
	// True until the mouse button is released: after a throw or a selection, the same click does nothing more
	public final boolean isButtonUsed;

	public ThrowableSlotsState(ThrowableType[] types, int[] counts, int selected, boolean isButtonUsed) {
		this.types = types.clone();
		this.counts = counts.clone();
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

	// Null when a gun is used
	public ThrowableType getSelectedType() {
		return this.selected == ThrowableSlotsState.NONE ? null : this.types[this.selected];
	}

	public int count(ThrowableType type) {
		int result = 0;
		for(int i = 0; i < this.types.length; i++) {
			result += this.types[i] == type ? this.counts[i] : 0;
		}
		return result;
	}
}
