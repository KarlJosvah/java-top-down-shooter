package game;

import java.util.List;
import java.util.ArrayList;

import config.GunSettings;
import config.MatchConfig;

// Flies in a straight line, from the center of its shooter: a gun through a wall cannot shoot behind it.
public class Bullet {
	private final Shot shot;
	private final int pellet;
	private final GunSettings gun;
	private final double angle;
	private final double directionX;
	private final double directionY;
	private final double speed;
	private final int damage;
	private final double radius;

	private double distance = 0;
	private double oldDistance = 0;
	// Where it stops: a wall, a player, or the range of the gun
	private double maxDistance;
	private boolean isStoppedByObject;

	// The destructibles also stop it, but they can appear and disappear during its flight: see findDestructible
	// pellet: its number in the shot, from 0
	Bullet(Shot shot, int pellet, MatchConfig config, GridMap map) {
		this.shot = shot;
		this.pellet = pellet;
		this.gun = config.getGun(shot.gun);
		this.angle = shot.angle + Math.toRadians(shot.spread) * Bullet.getDeviation(shot, pellet, this.gun.pellets.get());
		this.directionX = Math.cos(this.angle);
		this.directionY = Math.sin(this.angle);
		double range = this.gun.range.get();
		this.speed = this.gun.bulletSpeed.get() * (shot.isFast ? 1 + config.bulletSpeed.strength.get() / 100 : 1);
		this.damage = (int) Math.round(this.gun.damage.get() * (shot.isPowerful ? 1 + config.powerUp.strength.get() / 100 : 1));
		this.radius = config.bulletSize.get() / 2;
		double wallDistance = map.getWallDistance(shot.x, shot.y, this.directionX, this.directionY, range);
		this.isStoppedByObject = wallDistance < range;
		this.maxDistance = Math.min(wallDistance, range);
	}

// ======================================================================================================================================================

	// All the bullets of a shot
	static List<Bullet> create(Shot shot, MatchConfig config, GridMap map) {
		List<Bullet> result = new ArrayList<Bullet>();
		for(int i = 0; i < config.getGun(shot.gun).pellets.get(); i++) {
			result.add(new Bullet(shot, i, config, map));
		}
		return result;
	}

	// From -1 to 1: part of the spread. It looks random, but it only depends on the shot: the player and the host find the same one.
	private static double getDeviation(Shot shot, int pellet, int nbPellets) {
		long key = ((long) shot.shooterId << 32 | shot.inputNumber & 0xFFFFFFFFL) * 64 + pellet * 2;
		double random = Bullet.toRandom(key);
		if(nbPellets == 1) {
			// More often near the middle
			return random + Bullet.toRandom(key + 1) - 1;
		}
		// Each pellet has its own part of the spread
		return (pellet + random) / nbPellets * 2 - 1;
	}

	// From 0 to 1, very different for two keys that follow each other (SplitMix64)
	private static double toRandom(long key) {
		long bits = key * 0x9E3779B97F4A7C15L;
		bits = (bits ^ bits >>> 30) * 0xBF58476D1CE4E5B9L;
		bits = (bits ^ bits >>> 27) * 0x94D049BB133111EBL;
		return ((bits ^ bits >>> 31) >>> 11) * 0x1.0p-53;
	}

	void tick(double elapsedSecond) {
		this.moveTo(this.distance + this.speed * elapsedSecond);
	}

	// newDistance: from its start
	void moveTo(double newDistance) {
		this.oldDistance = this.distance;
		this.distance = Math.min(newDistance, this.maxDistance);
	}

	// From its start, a number of ticks after it was shot
	double getDistanceAt(int ticks) {
		return Math.max(0, Math.min(this.maxDistance, ticks * Match.TICK_SECOND * this.speed));
	}

	void stopAt(double newMaxDistance) {
		this.maxDistance = Math.min(this.maxDistance, newMaxDistance);
		this.isStoppedByObject = true;
		this.distance = Math.min(this.distance, this.maxDistance);
		this.oldDistance = Math.min(this.oldDistance, this.maxDistance);
	}

	// What stopped it during the last tick, or null. The distance starts from where it was before this tick.
	GridMap.Ray findDestructible(GridMap map) {
		GridMap.Ray result = map.cast(this.getX(0), this.getY(0), this.directionX, this.directionY, this.distance - this.oldDistance, true);
		return result.isStopped && map.getDestructibleHp(result.tileX, result.tileY) > 0 ? result : null;
	}

	// Where it touched this circle during the last tick, from its start, or -1.
	// The whole way is checked: a fast bullet cannot jump over a player.
	double getHitDistance(double x, double y, double radius) {
		double toX = x - this.shot.x;
		double toY = y - this.shot.y;
		double along = toX * this.directionX + toY * this.directionY;
		double side = toX * this.directionY - toY * this.directionX;
		double reach = radius + this.radius;
		if(Math.abs(side) > reach) {
			return -1;
		}
		double half = Math.sqrt(reach * reach - side * side);
		if(along + half < this.oldDistance || along - half > this.distance) {
			return -1;
		}
		return Math.max(this.oldDistance, along - half);
	}

// ======================================================================================================================================================

	int getPellet() {
		return this.pellet;
	}

	GunSettings getGun() {
		return this.gun;
	}

	int getDamage() {
		return this.damage;
	}

	Shot getShot() {
		return this.shot;
	}

	double getSpeed() {
		return this.speed;
	}

	public boolean isStopped() {
		return this.distance >= this.maxDistance;
	}

	public double getRadius() {
		return this.radius;
	}

	// False when it only reached its range
	public boolean isStoppedByObject() {
		return this.isStoppedByObject;
	}

	public double getAngle() {
		return this.angle;
	}

	// From its start to where it is drawn. tickProgress: from 0 (previous tick) to 1 (last tick)
	public double getDistance(double tickProgress) {
		return this.oldDistance + (this.distance - this.oldDistance) * tickProgress;
	}

	public double getX(double tickProgress) {
		return this.shot.x + this.directionX * this.getDistance(tickProgress);
	}

	public double getY(double tickProgress) {
		return this.shot.y + this.directionY * this.getDistance(tickProgress);
	}
}
