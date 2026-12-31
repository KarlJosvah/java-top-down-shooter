package game;

import config.GunType;
import config.EffectType;
import config.AccessoryType;
import config.ThrowableType;

// What a player asks with the bag: to drop something, or to move an accessory to the other gun.
// It tells the slot and what the player sees there: if it is something else for the host, nothing happens.
public class BagAction {
	public enum Kind {
		DROP_GUN(GunType.values()),
		DROP_THROWABLE(ThrowableType.values()),
		DROP_EFFECT(EffectType.values()),
		DROP_ACCESSORY(AccessoryType.values()),
		MOVE_ACCESSORY(AccessoryType.values());

		private final Enum<?>[] items;

		private Kind(Enum<?>[] items) {
			this.items = items;
		}

		public int getNbItems() {
			return this.items.length;
		}
	}

	public final Kind kind;
	// From 0, for this kind of item. For an accessory: the slot of its gun
	public final int slot;
	// Number of its type
	public final int item;

	public BagAction(Kind kind, int slot, int item) {
		this.kind = kind;
		this.slot = slot;
		this.item = item;
	}

// ======================================================================================================================================================

	public static BagAction drop(int slot, GunType type) {
		return new BagAction(Kind.DROP_GUN, slot, type.ordinal());
	}

	// One of them
	public static BagAction drop(int slot, ThrowableType type) {
		return new BagAction(Kind.DROP_THROWABLE, slot, type.ordinal());
	}

	public static BagAction drop(int slot, EffectType type) {
		return new BagAction(Kind.DROP_EFFECT, slot, type.ordinal());
	}

	public static BagAction drop(int gunSlot, AccessoryType type) {
		return new BagAction(Kind.DROP_ACCESSORY, gunSlot, type.ordinal());
	}

	public static BagAction move(int gunSlot, AccessoryType type) {
		return new BagAction(Kind.MOVE_ACCESSORY, gunSlot, type.ordinal());
	}

// ======================================================================================================================================================

	// type: null for an empty slot
	boolean isFor(Enum<?> type) {
		return type != null && this.kind.items[this.item] == type;
	}

	// Only for DROP_ACCESSORY and MOVE_ACCESSORY
	public AccessoryType getAccessory() {
		return (AccessoryType) this.kind.items[this.item];
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof BagAction && ((BagAction) other).kind == this.kind && ((BagAction) other).slot == this.slot && ((BagAction) other).item == this.item;
	}

	@Override
	public int hashCode() {
		return (this.kind.ordinal() * 31 + this.slot) * 31 + this.item;
	}

	@Override
	public String toString() {
		return this.kind + " " + this.slot + " " + this.kind.items[this.item];
	}
}
