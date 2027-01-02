package game;

import config.GunType;

// What has just left a gun: a bullet, or several pellets. With it, the host and the shooter calculate where they are. The others only get a Flight.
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
	// With these bonuses of the shooter, also if they end during the flight
	public final boolean isPowerful;
	public final boolean isFast;

	// Without bonuses
	public Shot(int shooterId, int inputNumber, int tick, GunType gun, double x, double y, double angle, double spread) {
		this(shooterId, inputNumber, tick, gun, x, y, angle, spread, false, false);
	}

	public Shot(int shooterId, int inputNumber, int tick, GunType gun, double x, double y, double angle, double spread, boolean isPowerful, boolean isFast) {
		this.shooterId = shooterId;
		this.inputNumber = inputNumber;
		this.tick = tick;
		this.gun = gun;
		this.x = x;
		this.y = y;
		this.angle = angle;
		// As it is sent: everyone must calculate the same bullets
		this.spread = (float) spread;
		this.isPowerful = isPowerful;
		this.isFast = isFast;
	}

	// One number for a player and its input, also used for what is thrown
	static long getKey(int playerId, int inputNumber) {
		return (long) playerId << 32 | inputNumber & 0xFFFFFFFFL;
	}
}
