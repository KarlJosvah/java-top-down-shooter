package game;

import config.GunType;

// Picked up with a key
public class GroundGun extends GroundItem {
	public final GunType type;

	public GroundGun(int id, GunType type, double x, double y) {
		super(id, x, y);
		this.type = type;
	}
}
