package game;

import config.ThrowableType;

// End of something that was thrown. The host decides it.
public class Explosion {
	// To find what exploded: see ProjectileState
	public final int throwerId;
	public final int inputNumber;
	public final ThrowableType type;
	// Of the host
	public final int tick;
	public final double x;
	public final double y;

	public Explosion(int throwerId, int inputNumber, ThrowableType type, int tick, double x, double y) {
		this.throwerId = throwerId;
		this.inputNumber = inputNumber;
		this.type = type;
		this.tick = tick;
		this.x = x;
		this.y = y;
	}

	long getKey() {
		return Shot.getKey(this.throwerId, this.inputNumber);
	}
}
