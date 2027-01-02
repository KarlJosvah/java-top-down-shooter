package game;

import java.util.List;
import java.util.ArrayList;

import config.GunSettings;
import config.MatchConfig;

// Flies in a straight line, from the center of its shooter: a gun through a wall cannot shoot behind it.
public class Bullet {
	// Against the rounding errors, in pixels
	private static final double MARGIN = 1;

	// Null for the one of someone else, on the side of a player
	private final Shot shot;
	private final int pellet;
	// See Flight
	private int number = 0;
	private final double startX;
	private final double startY;
	private final double startTick;
	private final GunSettings gun;
	private final double angle;
	private final double directionX;
	private final double directionY;
	private final double speed;
	private final int damage;
	private final double radius;

	// To the first wall
	private final double wallDistance;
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
		this.startX = shot.x;
		this.startY = shot.y;
		this.startTick = shot.tick;
		this.gun = config.getGun(shot.gun);
		this.angle = shot.angle + Math.toRadians(shot.spread) * Bullet.getDeviation(shot, pellet, this.gun.pellets.get());
		this.directionX = Math.cos(this.angle);
		this.directionY = Math.sin(this.angle);
		double range = this.gun.range.get();
		this.speed = Bullet.getSpeed(config, this.gun, shot.isFast);
		this.damage = (int) Math.round(this.gun.damage.get() * (shot.isPowerful ? 1 + config.powerUp.strength.get() / 100 : 1));
		this.radius = config.bulletSize.get() / 2;
		this.wallDistance = map.getWallDistance(shot.x, shot.y, this.directionX, this.directionY, range);
		this.isStoppedByObject = this.wallDistance < range;
		this.maxDistance = Math.min(this.wallDistance, range);
	}

	// Only to show it. The host tells where it stops, but not before it happens: with the range of the gun, it would tell where it was shot from.
	Bullet(Flight flight, MatchConfig config, GridMap map) {
		this.shot = null;
		this.pellet = 0;
		this.number = flight.number;
		this.startX = flight.x;
		this.startY = flight.y;
		this.startTick = flight.tick;
		this.gun = config.getGun(flight.gun);
		this.angle = flight.angle;
		this.directionX = Math.cos(this.angle);
		this.directionY = Math.sin(this.angle);
		this.speed = Bullet.getSpeed(config, this.gun, flight.isFast);
		this.damage = 0;
		this.radius = config.bulletSize.get() / 2;
		this.wallDistance = map.getWallDistance(flight.x, flight.y, this.directionX, this.directionY, (map.getWidth() + map.getHeight()) * map.getTileSize());
		this.update(flight);
	}

	private static double getSpeed(MatchConfig config, GunSettings gun, boolean isFast) {
		return gun.bulletSpeed.get() * (isFast ? 1 + config.bulletSpeed.strength.get() / 100 : 1);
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

	// The start of this part of the same flight, from the start of this one
	private double getDistance(Flight flight) {
		return (flight.x - this.startX) * this.directionX + (flight.y - this.startY) * this.directionY;
	}

	// False if it was out of view between this one and the new one
	boolean continuesWith(Flight flight) {
		return this.getDistance(flight) <= this.maxDistance + Bullet.MARGIN;
	}

	// With the last news from the host. It can also fly again, if the player turns and sees more of its way.
	void update(Flight flight) {
		this.maxDistance = flight.isOver() ? this.getDistance(flight) + flight.end : this.wallDistance;
		this.isStoppedByObject = !flight.isOver() || flight.isStoppedByObject;
		this.distance = Math.min(this.distance, this.maxDistance);
		this.oldDistance = Math.min(this.oldDistance, this.maxDistance);
	}

	// From one place to another of its way, in pixels from its start. isInView: false if it is not seen anymore at the end
	Flight createFlight(double from, double to, boolean isInView) {
		boolean isOver = this.isStopped() || !isInView;
		return new Flight(this.number, this.startTick + from / (this.speed * Match.TICK_SECOND), this.gun.type, this.shot.isFast, this.startX + this.directionX * from, this.startY + this.directionY * from, this.angle, isOver ? to - from : Flight.NO_END, this.isStopped() && isInView && this.isStoppedByObject);
	}

	// What stopped it during the last tick, or null. The distance starts from where it was before this tick.
	GridMap.Ray findDestructible(GridMap map) {
		GridMap.Ray result = map.cast(this.getX(0), this.getY(0), this.directionX, this.directionY, this.distance - this.oldDistance, true);
		return result.isStopped && map.getDestructibleHp(result.tileX, result.tileY) > 0 ? result : null;
	}

	// Where it touched this circle during the last tick, from its start, or -1.
	// The whole way is checked: a fast bullet cannot jump over a player.
	double getHitDistance(double x, double y, double radius) {
		double toX = x - this.startX;
		double toY = y - this.startY;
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

	// See Flight. Only known for the ones that the host moves, or that it told
	int getNumber() {
		return this.number;
	}

	void setNumber(int number) {
		this.number = number;
	}

	double getStartX() {
		return this.startX;
	}

	double getStartY() {
		return this.startY;
	}

	// On the clock of the host
	double getStartTick() {
		return this.startTick;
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
		return this.startX + this.directionX * this.getDistance(tickProgress);
	}

	public double getY(double tickProgress) {
		return this.startY + this.directionY * this.getDistance(tickProgress);
	}
}
