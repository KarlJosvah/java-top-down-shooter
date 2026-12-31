package game;

import config.MatchConfig;
import config.AccessoryType;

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

	// For an accessory of the gun in this slot. -1 if there is no other gun
	int getOtherGun(int slot) {
		for(int i = 0; i < this.guns.length; i++) {
			if(i != slot && this.guns[i] != null) {
				return i;
			}
		}
		return -1;
	}

	// What the other gun gives back if it receives this accessory: only for a scope, because there is one at most. Else null
	static AccessoryType getExchanged(GunState other, AccessoryType type) {
		return type.isScope() ? other.accessories.stream().filter(AccessoryType::isScope).findFirst().orElse(null) : null;
	}

	// True if the accessory of the gun in this slot can go on the other gun: both can have what they receive
	public boolean canMove(MatchConfig config, int slot, AccessoryType type) {
		int otherSlot = this.getOtherGun(slot);
		if(!config.bagMovesAccessories.get() || otherSlot == -1 || !this.guns[slot].accessories.contains(type)) {
			return false;
		}
		GunState other = this.guns[otherSlot];
		AccessoryType exchanged = GunSlotsState.getExchanged(other, type);
		return !other.accessories.contains(type) && config.getAccessory(type).isFor(other.type) && (exchanged == null || config.getAccessory(exchanged).isFor(this.guns[slot].type));
	}

	// Null for an unarmed player
	public GunState getSelectedGun() {
		return this.guns[this.selected];
	}
}
