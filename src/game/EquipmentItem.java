package game;

import java.util.List;
import java.util.ArrayList;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.AccessoryType;
import config.ThrowableType;

// Something that a player can take in the equipment area of the training ground, as often as wanted
public class EquipmentItem {
	public enum Kind {
		GUN,
		ACCESSORY,
		THROWABLE,
		// A stored bonus or malus
		EFFECT,
		// These two work at once: they need no slot
		PICKUP,
		AMMO
	}

	// A batch for each gun of the player
	public static final EquipmentItem AMMO = new EquipmentItem(Kind.AMMO, null);

	public final Kind kind;
	// GunType, AccessoryType, ThrowableType, EffectType or PickupType. Null for the ammo
	private final Enum<?> type;

	private EquipmentItem(Kind kind, Enum<?> type) {
		this.kind = kind;
		this.type = type;
	}

	public EquipmentItem(GunType type) {
		this(Kind.GUN, type);
	}

	public EquipmentItem(AccessoryType type) {
		this(Kind.ACCESSORY, type);
	}

	public EquipmentItem(ThrowableType type) {
		this(Kind.THROWABLE, type);
	}

	public EquipmentItem(EffectType type) {
		this(Kind.EFFECT, type);
	}

	public EquipmentItem(PickupType type) {
		this(Kind.PICKUP, type);
	}

	// Every item of the game, by kind
	public static List<EquipmentItem> getAll() {
		List<EquipmentItem> result = new ArrayList<EquipmentItem>();
		for(GunType type: GunType.values()) {
			result.add(new EquipmentItem(type));
		}
		for(AccessoryType type: AccessoryType.values()) {
			result.add(new EquipmentItem(type));
		}
		for(ThrowableType type: ThrowableType.values()) {
			result.add(new EquipmentItem(type));
		}
		for(EffectType type: EffectType.values()) {
			result.add(new EquipmentItem(type));
		}
		for(PickupType type: PickupType.values()) {
			result.add(new EquipmentItem(type));
		}
		result.add(EquipmentItem.AMMO);
		return result;
	}

// ======================================================================================================================================================

	// Each one only for its kind
	public GunType getGun() {
		return (GunType) this.type;
	}

	public AccessoryType getAccessory() {
		return (AccessoryType) this.type;
	}

	public ThrowableType getThrowable() {
		return (ThrowableType) this.type;
	}

	public EffectType getEffect() {
		return (EffectType) this.type;
	}

	public PickupType getPickup() {
		return (PickupType) this.type;
	}

	// True if it works at once
	public boolean isUsedAtOnce() {
		return this.kind == Kind.PICKUP || this.kind == Kind.AMMO;
	}

// ======================================================================================================================================================

	// slot: from 0, for this kind of item. For an accessory: the slot of its gun. If it is full, the new item replaces the old one.
	public boolean canGoTo(MatchConfig config, GunSlotsState guns, ThrowableSlotsState throwables, int slot) {
		switch(this.kind) {
			case GUN:
				// Only one of each category, unless the host allows two
				return slot >= 0 && slot < guns.getNbSlots() && (config.sameGunTwice.get() || !EquipmentItem.hasGun(guns, this.getGun()));
			case ACCESSORY:
				GunState gun = slot >= 0 && slot < guns.getNbSlots() ? guns.getGun(slot) : null;
				return gun != null && !gun.accessories.contains(this.getAccessory()) && config.getAccessory(this.getAccessory()).isFor(gun.type);
			case THROWABLE:
				return slot >= 0 && slot < throwables.getNbSlots() && this.canThrowableGoTo(config, throwables, slot);
			case EFFECT:
				return slot >= 0 && slot < throwables.getNbEffectSlots() && throwables.getEffect(slot) != this.getEffect();
			default:
				return true;
		}
	}

	private static boolean hasGun(GunSlotsState guns, GunType type) {
		for(int i = 0; i < guns.getNbSlots(); i++) {
			if(guns.getGun(i) != null && guns.getGun(i).type == type) {
				return true;
			}
		}
		return false;
	}

	// All those of the same type are in one slot
	private boolean canThrowableGoTo(MatchConfig config, ThrowableSlotsState throwables, int slot) {
		boolean isSame = throwables.getType(slot) == this.getThrowable();
		if(!isSame && throwables.count(this.getThrowable()) > 0) {
			return false;
		}
		int total = isSame ? 0 : -throwables.getCount(slot);
		for(int i = 0; i < throwables.getNbSlots(); i++) {
			total += throwables.getCount(i);
		}
		return total < config.throwableTotal.get();
	}

	// The first slot that can have it without losing anything, or -1. 0 if it works at once
	public int findSlot(MatchConfig config, GunSlotsState guns, ThrowableSlotsState throwables) {
		int nbSlots = Math.max(guns.getNbSlots(), Math.max(throwables.getNbSlots(), throwables.getNbEffectSlots()));
		for(int i = 0; i < nbSlots; i++) {
			if(this.canGoTo(config, guns, throwables, i) && !this.isReplacing(guns, throwables, i)) {
				return i;
			}
		}
		return this.isUsedAtOnce() ? 0 : -1;
	}

	// Only for a slot where it can go
	private boolean isReplacing(GunSlotsState guns, ThrowableSlotsState throwables, int slot) {
		switch(this.kind) {
			case GUN:
				return guns.getGun(slot) != null;
			case ACCESSORY:
				return GunSlotsState.getExchanged(guns.getGun(slot), this.getAccessory()) != null;
			case THROWABLE:
				// Another slot may already have the same ones, but then it cannot go here
				return throwables.getType(slot) != null && throwables.getType(slot) != this.getThrowable();
			case EFFECT:
				return throwables.getEffect(slot) != null;
			default:
				return false;
		}
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof EquipmentItem && ((EquipmentItem) other).kind == this.kind && ((EquipmentItem) other).type == this.type;
	}

	@Override
	public int hashCode() {
		return this.kind.hashCode() * 31 + (this.type == null ? 0 : this.type.hashCode());
	}

	@Override
	public String toString() {
		return this.kind + (this.type == null ? "" : " " + this.type);
	}
}
