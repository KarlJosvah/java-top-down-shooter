package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.List;
import java.util.ArrayList;

import game.MatchView;
import game.PlayerInput;

// Sent by a player at each tick, on UDP: all the inputs that the host did not confirm yet.
// This way, a lost packet changes nothing: the next one has the same inputs.
class InputMessage extends Message {
	private static final int DIRECTION_BITS = 15;
	private static final int DODGE_BIT = 16;
	private static final int FIRE_BIT = 32;
	private static final int RELOAD_BIT = 64;
	private static final int SWITCH_BIT = 128;
	private static final int DROP_BIT = 256;
	private static final int PICKUP_BIT = 512;
	private static final int FIRST_SLOT_BIT = 1024;
	private static final int SECOND_SLOT_BIT = 2048;
	private static final int DISTANCE_BIT = 4096;
	private static final int ALL_BITS = 8191;

	private final long key;
	private final int firstNumber;
	private final List<PlayerInput> inputs;

	// key: the secret given by the host, to know who sends this. firstNumber: of the first input, the others follow.
	InputMessage(long key, int firstNumber, List<PlayerInput> inputs) {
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
		output.writeByte(this.inputs.size());
		for(PlayerInput input: this.inputs) {
			// 9 directions, then one bit for each other key
			int keys = (input.getDirectionX() + 1) * 3 + input.getDirectionY() + 1;
			keys |= input.isDodging() ? InputMessage.DODGE_BIT : 0;
			keys |= input.isFiring() ? InputMessage.FIRE_BIT : 0;
			keys |= input.isReloading() ? InputMessage.RELOAD_BIT : 0;
			keys |= input.isSwitching() ? InputMessage.SWITCH_BIT : 0;
			keys |= input.isDropping() ? InputMessage.DROP_BIT : 0;
			keys |= input.getPickedGun() != 0 ? InputMessage.PICKUP_BIT : 0;
			keys |= input.getThrowableSlot() == 1 ? InputMessage.FIRST_SLOT_BIT : 0;
			keys |= input.getThrowableSlot() == 2 ? InputMessage.SECOND_SLOT_BIT : 0;
			// Never with a gun to pick up: nothing is thrown at the same time, and it would not fit in the packet
			boolean hasDistance = input.getAimDistance() != 0 && input.getPickedGun() == 0;
			keys |= hasDistance ? InputMessage.DISTANCE_BIT : 0;
			output.writeShort(keys);
			output.writeFloat((float) input.getAimAngle());
			if(input.getPickedGun() != 0) {
				output.writeInt(input.getPickedGun());
			}
			if(hasDistance) {
				output.writeShort(input.getAimDistance());
			}
		}
	}

	static InputMessage read(DataInputStream input) throws IOException {
		long key = input.readLong();
		int firstNumber = input.readInt();
		int nbInputs = input.readUnsignedByte();
		if(nbInputs > MatchView.MAX_PENDING_INPUTS) {
			throw new IOException(nbInputs + " inputs");
		}
		List<PlayerInput> inputs = new ArrayList<PlayerInput>();
		for(int i = 0; i < nbInputs; i++) {
			int keys = input.readUnsignedShort();
			int direction = keys & InputMessage.DIRECTION_BITS;
			if(direction >= 9 || keys > InputMessage.ALL_BITS) {
				throw new IOException("unknown input " + keys);
			}
			double angle = Protocol.checkFinite(input.readFloat());
			int throwableSlot = (keys & InputMessage.FIRST_SLOT_BIT) != 0 ? 1 : (keys & InputMessage.SECOND_SLOT_BIT) != 0 ? 2 : 0;
			int pickedGun = (keys & InputMessage.PICKUP_BIT) != 0 ? input.readInt() : 0;
			int aimDistance = (keys & InputMessage.DISTANCE_BIT) != 0 ? input.readUnsignedShort() : 0;
			inputs.add(new PlayerInput(direction / 3 - 1, direction % 3 - 1, angle, (keys & InputMessage.DODGE_BIT) != 0, (keys & InputMessage.FIRE_BIT) != 0, (keys & InputMessage.RELOAD_BIT) != 0, (keys & InputMessage.SWITCH_BIT) != 0, (keys & InputMessage.DROP_BIT) != 0, pickedGun, throwableSlot, aimDistance));
		}
		return new InputMessage(key, firstNumber, inputs);
	}

// ======================================================================================================================================================

	long getKey() {
		return this.key;
	}

	int getFirstNumber() {
		return this.firstNumber;
	}

	List<PlayerInput> getInputs() {
		return this.inputs;
	}
}
