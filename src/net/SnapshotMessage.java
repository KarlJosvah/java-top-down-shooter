package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.Map;
import java.util.LinkedHashMap;

import game.Snapshot;
import game.PlayerState;

// Sent by the host many times per second, on UDP. A lost one does not matter: the next one replaces it.
class SnapshotMessage extends Message {
	private final Snapshot snapshot;

	SnapshotMessage(Snapshot snapshot) {
		this.snapshot = snapshot;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.SNAPSHOT;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.snapshot.getTick());
		output.writeInt(this.snapshot.getLastInput());

		// Exact numbers: the player continues the calculation from here
		PlayerState own = this.snapshot.getOwnState();
		output.writeDouble(own.x);
		output.writeDouble(own.y);
		output.writeDouble(own.dodgeTimeLeft);
		output.writeDouble(own.dodgeDirectionX);
		output.writeDouble(own.dodgeDirectionY);
		double[] cooldowns = own.getDodgeCooldowns();
		output.writeByte(cooldowns.length);
		for(double cooldown: cooldowns) {
			output.writeDouble(cooldown);
		}

		output.writeByte(this.snapshot.getOthers().size());
		for(Map.Entry<Integer, Snapshot.Position> entry: this.snapshot.getOthers().entrySet()) {
			output.writeInt(entry.getKey());
			output.writeFloat((float) entry.getValue().x);
			output.writeFloat((float) entry.getValue().y);
			output.writeFloat((float) entry.getValue().angle);
		}
	}

	static SnapshotMessage read(DataInputStream input) throws IOException {
		int tick = input.readInt();
		int lastInput = input.readInt();

		double[] own = new double[5];
		for(int i = 0; i < own.length; i++) {
			own[i] = Protocol.checkFinite(input.readDouble());
		}
		double[] cooldowns = new double[input.readUnsignedByte()];
		for(int i = 0; i < cooldowns.length; i++) {
			cooldowns[i] = Protocol.checkFinite(input.readDouble());
		}

		int nbOthers = input.readUnsignedByte();
		Map<Integer, Snapshot.Position> others = new LinkedHashMap<Integer, Snapshot.Position>();
		for(int i = 0; i < nbOthers; i++) {
			int id = input.readInt();
			double x = Protocol.checkFinite(input.readFloat());
			double y = Protocol.checkFinite(input.readFloat());
			others.put(id, new Snapshot.Position(x, y, Protocol.checkFinite(input.readFloat())));
		}
		return new SnapshotMessage(new Snapshot(tick, lastInput, new PlayerState(own[0], own[1], own[2], own[3], own[4], cooldowns), others));
	}

// ======================================================================================================================================================

	Snapshot getSnapshot() {
		return this.snapshot;
	}
}
