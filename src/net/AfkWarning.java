package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by the host to a player who does nothing: it is removed soon, or not anymore
class AfkWarning extends Message {
	private final double secondsLeft;

	// secondsLeft: before it is removed. Negative if it did something: nothing happens then
	AfkWarning(double secondsLeft) {
		this.secondsLeft = secondsLeft;
	}

	@Override
	MessageType getType() {
		return MessageType.AFK_WARNING;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeDouble(this.secondsLeft);
	}

	static AfkWarning read(DataInputStream input) throws IOException {
		return new AfkWarning(Protocol.checkFinite(input.readDouble()));
	}

	double getSecondsLeft() {
		return this.secondsLeft;
	}
}
