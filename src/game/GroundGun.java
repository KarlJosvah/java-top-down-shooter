package game;

import config.GunType;

// A gun that lies on the map, as the players know it
public class GroundGun {
	// To tell them apart, never 0
	public final int id;
	public final GunType type;
	// Its center, in world pixels
	public final double x;
	public final double y;

	public GroundGun(int id, GunType type, double x, double y) {
		this.id = id;
		this.type = type;
		this.x = x;
		this.y = y;
	}
}
