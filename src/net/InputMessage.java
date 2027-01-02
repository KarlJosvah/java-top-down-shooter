package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.List;
import java.util.ArrayList;

import game.BagAction;
import game.MatchView;
import game.PlayerInput;

// Sent by a player at each tick, on UDP: all the inputs that the host did not confirm yet.
// This way, a lost packet changes nothing: the next one has the same inputs.
class InputMessage extends Message {
	private static final int DIRECTION_BITS = 15;
	// After the 9 directions: the player gives up its life, without anything else
	private static final int RESPAWN_DIRECTION = 9;
	private static final int DODGE_BIT = 16;
	private static final int FIRE_BIT = 32;
	private static final int RELOAD_BIT = 64;
	private static final int SWITCH_BIT = 128;
	private static final int DROP_BIT = 256;
	private static final int PICKUP_BIT = 512;
	// On 4 bits, 0 for none
	private static final int SLOT_SHIFT = 10;
	private static final int SLOT_BITS = 15;
	private static final int LAST_SLOT = 8;
	private static final int DISTANCE_BIT = 16384;
	private static final int BAG_BIT = 32768;
	// With the kind of the action: its slot is on the bits above
	private static final int BAG_KIND_BITS = 7;
	private static final int BAG_SLOT_SHIFT = 3;

	private final long key;
	private final int firstNumber;
	private final List<PlayerInput> inputs;
	private final boolean isActive;

	// key: the secret given by the host, to know who sends this. firstNumber: of the first input, the others follow.
	// isActive: true if the player did something since the last message, also in a menu
	InputMessage(long key, int firstNumber, List<PlayerInput> inputs, boolean isActive) {
		this.isActive = isActive;
		this.key = key;
		this.firstNumber = firstNumber;
		this.inputs = inputs;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.INPUT;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeLong(this.key);
		output.writeInt(this.firstNumber);
		output.writeBoolean(this.isActive);
		output.writeByte(this.inputs.size());
		for(PlayerInput input: this.inputs) {
			// 9 directions, then one bit for each other key
			int keys = input.isRespawning() ? InputMessage.RESPAWN_DIRECTION : (input.getDirectionX() + 1) * 3 + input.getDirectionY() + 1;
			keys |= input.isDodging() ? InputMessage.DODGE_BIT : 0;
			keys |= input.isFiring() ? InputMessage.FIRE_BIT : 0;
			keys |= input.isReloading() ? InputMessage.RELOAD_BIT : 0;
			keys |= input.isSwitching() ? InputMessage.SWITCH_BIT : 0;
			keys |= input.isDropping() ? InputMessage.DROP_BIT : 0;
			keys |= input.getPickedGun() != 0 ? InputMessage.PICKUP_BIT : 0;
			keys |= input.getThrowableSlot() << InputMessage.SLOT_SHIFT;
			// Never with a gun to pick up: nothing is thrown at the same time, and it would not fit in the packet
			boolean hasDistance = input.getAimDistance() != 0 && input.getPickedGun() == 0;
			keys |= hasDistance ? InputMessage.DISTANCE_BIT : 0;
			keys |= input.getBagAction() != null ? InputMessage.BAG_BIT : 0;
			output.writeShort(keys);
			output.writeFloat((float) input.getAimAngle());
			if(input.getPickedGun() != 0) {
				output.writeInt(input.getPickedGun());
			}
			if(hasDistance) {
				output.writeShort(input.getAimDistance());
			}
			if(input.getBagAction() != null) {
				output.writeByte(input.getBagAction().slot << InputMessage.BAG_SLOT_SHIFT | input.getBagAction().kind.ordinal());
				output.writeByte(input.getBagAction().item);
			}
		}
	}

	static InputMessage read(DataInputStream input) throws IOException {
		long key = input.readLong();
		int firstNumber = input.readInt();
		boolean isActive = input.readBoolean();
		int nbInputs = input.readUnsignedByte();
		if(nbInputs > MatchView.MAX_PENDING_INPUTS) {
			throw new IOException(nbInputs + " inputs");
		}
		List<PlayerInput> inputs = new ArrayList<PlayerInput>();
		for(int i = 0; i < nbInputs; i++) {
			int keys = input.readUnsignedShort();
			int direction = keys & InputMessage.DIRECTION_BITS;
			int throwableSlot = keys >> InputMessage.SLOT_SHIFT & InputMessage.SLOT_BITS;
			if(direction > InputMessage.RESPAWN_DIRECTION || direction == InputMessage.RESPAWN_DIRECTION && keys != direction || throwableSlot > InputMessage.LAST_SLOT) {
				throw new IOException("unknown input " + keys);
			}
			double angle = Protocol.checkFinite(input.readFloat());
			if(direction == InputMessage.RESPAWN_DIRECTION) {
				inputs.add(PlayerInput.respawn(angle));
				continue;
			}
			int pickedGun = (keys & InputMessage.PICKUP_BIT) != 0 ? input.readInt() : 0;
			int aimDistance = (keys & InputMessage.DISTANCE_BIT) != 0 ? input.readUnsignedShort() : 0;
			BagAction bagAction = (keys & InputMessage.BAG_BIT) != 0 ? InputMessage.readBagAction(input) : null;
			inputs.add(new PlayerInput(direction / 3 - 1, direction % 3 - 1, angle, (keys & InputMessage.DODGE_BIT) != 0, (keys & InputMessage.FIRE_BIT) != 0, (keys & InputMessage.RELOAD_BIT) != 0, (keys & InputMessage.SWITCH_BIT) != 0, (keys & InputMessage.DROP_BIT) != 0, pickedGun, throwableSlot, aimDistance, bagAction));
		}
		return new InputMessage(key, firstNumber, inputs, isActive);
	}

	private static BagAction readBagAction(DataInputStream input) throws IOException {
		int bits = input.readUnsignedByte();
		int kind = bits & InputMessage.BAG_KIND_BITS;
		int item = input.readUnsignedByte();
		if(kind >= BagAction.Kind.values().length || item >= BagAction.Kind.values()[kind].getNbItems()) {
			throw new IOException("unknown bag action " + kind + " " + item);
		}
		return new BagAction(BagAction.Kind.values()[kind], bits >> InputMessage.BAG_SLOT_SHIFT, item);
	}

// ======================================================================================================================================================

	long getKey() {
		return this.key;
	}

	int getFirstNumber() {
		return this.firstNumber;
	}

	boolean isActive() {
		return this.isActive;
	}

	List<PlayerInput> getInputs() {
		return this.inputs;
	}
}
