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
			// 9 directions, with or without a dodge
			output.writeByte((input.getDirectionX() + 1) * 3 + input.getDirectionY() + 1 + (input.isDodging() ? 9 : 0));
			output.writeFloat((float) input.getAimAngle());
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
			int keys = input.readUnsignedByte();
			if(keys >= 18) {
				throw new IOException("unknown input " + keys);
			}
			double angle = Protocol.checkFinite(input.readFloat());
			inputs.add(new PlayerInput(keys % 9 / 3 - 1, keys % 3 - 1, angle, keys >= 9));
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
