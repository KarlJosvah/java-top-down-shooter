package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.List;
import java.util.ArrayList;

import game.GroundGun;
import game.GroundAmmo;
import game.GroundItem;
import game.GroundPickup;
import game.GroundEffect;
import game.GroundThrowable;
import game.GroundAccessory;

import config.GunType;

// Sent by the host to one player when the items on the ground that it can see or pick up change: all of them
class GroundItemList extends Message {
	private static final int GUN = 0;
	private static final int AMMO = 1;
	private static final int PICKUP = 2;
	private static final int ACCESSORY = 3;
	private static final int EFFECT = 4;
	private static final int THROWABLE = 5;
	private static final int STORED_EFFECT = 6;

	private final List<GroundItem> items;

	GroundItemList(List<GroundItem> items) {
		this.items = items;
	}

	@Override
	MessageType getType() {
		return MessageType.GROUND_ITEM_LIST;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeShort(this.items.size());
		for(GroundItem item: this.items) {
			output.writeInt(item.id);
			output.writeFloat((float) item.x);
			output.writeFloat((float) item.y);
			if(item instanceof GroundGun) {
				output.writeByte(GroundItemList.GUN);
				output.writeByte(((GroundGun) item).type.ordinal());
				Protocol.writeAccessories(output, ((GroundGun) item).accessories);
			} else if(item instanceof GroundPickup) {
				output.writeByte(GroundItemList.PICKUP);
				output.writeByte(((GroundPickup) item).type.ordinal());
			} else if(item instanceof GroundAccessory) {
				output.writeByte(GroundItemList.ACCESSORY);
				output.writeByte(((GroundAccessory) item).type.ordinal());
			} else if(item instanceof GroundEffect) {
				output.writeByte(((GroundEffect) item).isStored ? GroundItemList.STORED_EFFECT : GroundItemList.EFFECT);
				output.writeByte(((GroundEffect) item).type.ordinal());
			} else if(item instanceof GroundThrowable) {
				output.writeByte(GroundItemList.THROWABLE);
				output.writeByte(((GroundThrowable) item).type.ordinal());
			} else {
				List<GunType> types = ((GroundAmmo) item).types;
				output.writeByte(GroundItemList.AMMO);
				output.writeByte(types.size());
				for(GunType type: types) {
					output.writeByte(type.ordinal());
				}
			}
		}
	}

	static GroundItemList read(DataInputStream input) throws IOException {
		List<GroundItem> items = new ArrayList<GroundItem>();
		int nbItems = input.readUnsignedShort();
		for(int i = 0; i < nbItems; i++) {
			int id = input.readInt();
			double x = Protocol.checkFinite(input.readFloat());
			double y = Protocol.checkFinite(input.readFloat());
			int kind = input.readUnsignedByte();
			if(kind == GroundItemList.GUN) {
				items.add(new GroundGun(id, Protocol.readGunType(input), Protocol.readAccessories(input), x, y));
			} else if(kind == GroundItemList.AMMO) {
				List<GunType> types = new ArrayList<GunType>();
				int nbTypes = input.readUnsignedByte();
				for(int j = 0; j < nbTypes; j++) {
					types.add(Protocol.readGunType(input));
				}
				items.add(new GroundAmmo(id, types, x, y));
			} else if(kind == GroundItemList.PICKUP) {
				items.add(new GroundPickup(id, Protocol.readPickupType(input), x, y));
			} else if(kind == GroundItemList.ACCESSORY) {
				items.add(new GroundAccessory(id, Protocol.readAccessoryType(input), x, y));
			} else if(kind == GroundItemList.EFFECT || kind == GroundItemList.STORED_EFFECT) {
				items.add(new GroundEffect(id, Protocol.readEffectType(input), kind == GroundItemList.STORED_EFFECT, x, y));
			} else if(kind == GroundItemList.THROWABLE) {
				items.add(new GroundThrowable(id, Protocol.getThrowableType(input.readUnsignedByte()), x, y));
			} else {
				throw new IOException("unknown item " + kind);
			}
		}
		return new GroundItemList(items);
	}

	List<GroundItem> getItems() {
		return this.items;
	}
}
