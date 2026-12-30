package game;

import config.GunSettings;

// Flies in a straight line, from the center of its shooter: a gun through a wall cannot shoot behind it.
public class Bullet {
	public static final double RADIUS = 4;

	private final Shot shot;
	private final double directionX;
	private final double directionY;
	private final double speed;

	private double distance = 0;
	private double oldDistance = 0;
	// Where it stops: a wall, a player, or the range of the gun
	private double maxDistance;
	private boolean isStoppedByObject;

	// The destructibles also stop it, but they can appear and disappear during its flight: see findDestructible
	Bullet(Shot shot, GunSettings gun, GridMap map) {
		this.shot = shot;
		this.directionX = Math.cos(shot.angle);
		this.directionY = Math.sin(shot.angle);
		this.speed = gun.bulletSpeed.get();
		double wallDistance = map.getWallDistance(shot.x, shot.y, this.directionX, this.directionY, gun.range.get());
		this.isStoppedByObject = wallDistance < gun.range.get();
		this.maxDistance = Math.min(wallDistance, gun.range.get());
	}

// ======================================================================================================================================================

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
		double reach = radius + Bullet.RADIUS;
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

	Shot getShot() {
		return this.shot;
	}

	double getSpeed() {
		return this.speed;
	}

	public boolean isStopped() {
		return this.distance >= this.maxDistance;
	}

	// False when it only reached its range
	public boolean isStoppedByObject() {
		return this.isStoppedByObject;
	}

	public double getAngle() {
		return this.shot.angle;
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
