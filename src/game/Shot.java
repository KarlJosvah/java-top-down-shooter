package game;

import config.GunType;

// What has just left a gun: a bullet, or several pellets. With it, everyone can calculate where they are.
public class Shot {
	public final int shooterId;
	// Input of the shooter that fired it: with the shooter, it tells the bullets apart
	public final int inputNumber;
	// Of the host
	public final int tick;
	public final GunType gun;
	public final double x;
	public final double y;
	// Where the player aimed
	public final double angle;
	// In degrees, with the recoil
	public final double spread;

	public Shot(int shooterId, int inputNumber, int tick, GunType gun, double x, double y, double angle, double spread) {
		this.shooterId = shooterId;
		this.inputNumber = inputNumber;
		this.tick = tick;
		this.gun = gun;
		this.x = x;
		this.y = y;
		this.angle = angle;
		// As it is sent: everyone must calculate the same bullets
		this.spread = (float) spread;
	}
}
