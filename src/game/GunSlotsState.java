package game;

// Everything that changes in the guns of a player
public class GunSlotsState {
	// Null for an empty slot
	private final GunState[] guns;
	public final int selected;
	// Seconds before the player can shoot or switch again
	public final double switchLeft;

	public GunSlotsState(GunState[] guns, int selected, double switchLeft) {
		this.guns = guns.clone();
		this.selected = selected;
		this.switchLeft = switchLeft;
	}

	public int getNbSlots() {
		return this.guns.length;
	}

	// Null if this slot is empty
	public GunState getGun(int slot) {
		return this.guns[slot];
	}

	// Null for an unarmed player
	public GunState getSelectedGun() {
		return this.guns[this.selected];
	}
}
