package game;

import config.ThrowableType;

// Goes in the slots of the player who walks on it, if there is room
public class GroundThrowable extends GroundItem {
	public final ThrowableType type;

	public GroundThrowable(int id, ThrowableType type, double x, double y) {
		super(id, x, y);
		this.type = type;
	}
}
