package game;

import config.AccessoryType;

// Goes on a gun of the player who walks on it, if one of them can have it
public class GroundAccessory extends GroundItem {
	public final AccessoryType type;

	public GroundAccessory(int id, AccessoryType type, double x, double y) {
		super(id, x, y);
		this.type = type;
	}
}
