package game;

import java.awt.geom.Point2D;

import java.util.List;
import java.util.ArrayList;

import config.MatchConfig;
import config.ThrowableType;
import config.ThrowableSettings;

// Something that was thrown, from the center of the player. The player and the host calculate the same way:
// - most of them fly to a point, over the players, and stay there
// - the ricochet goes straight on, and bounces on the walls and the destructibles
// The host alone decides when it explodes.
public class Projectile {
	public static final double RADIUS = 7;
	// Small steps, so that it cannot jump over a corner
	private static final double STEP = 4;
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;

	private final int throwerId;
	private final int inputNumber;
	private final ThrowableSettings settings;
	private final GridMap map;

	private double x;
	private double y;
	private double directionX;
	private double directionY;
	// Before it lands. Not used by the ricochet.
	private double distanceLeft;
	private int bouncesLeft;
	private double age = 0;
	// Landed, or at the end of its last bounce
	private boolean isStopped = false;

	// angle: in radians, distance: from the player to the cursor
	Projectile(MatchConfig config, GridMap map, int throwerId, int inputNumber, ThrowableType type, double x, double y, double angle, double distance) {
		this.throwerId = throwerId;
		this.inputNumber = inputNumber;
		this.settings = config.getThrowable(type);
		this.map = map;
		this.x = x;
		this.y = y;
		this.directionX = Math.cos(angle);
		this.directionY = Math.sin(angle);
		this.distanceLeft = Projectile.isBouncing(type) ? 0 : Projectile.getLandingDistance(config, map, type, x, y, angle, distance);
		this.bouncesLeft = config.ricochetBounces.get();
	}

// ======================================================================================================================================================

	public static boolean isBouncing(ThrowableType type) {
		return type == ThrowableType.RICOCHET;
	}

	// From the player to where it lands: the cursor, but not farther than its range, a wall or a destructible
	public static double getLandingDistance(MatchConfig config, GridMap map, ThrowableType type, double x, double y, double angle, double distance) {
		double wanted = Math.min(distance, config.getThrowable(type).range.get());
		double free = map.getFreeDistance(x, y, Math.cos(angle), Math.sin(angle), wanted + Projectile.RADIUS) - Projectile.RADIUS;
		return Math.max(0, Math.min(wanted, free));
	}

	// Way of a ricochet to show before the throw: the start, the first bounce, and the end of the reflected part.
	// Without a bounce, only two points.
	public static List<Point2D> getAimPoints(MatchConfig config, GridMap map, double x, double y, double angle) {
		Projectile projectile = new Projectile(config, map, 0, 0, ThrowableType.RICOCHET, x, y, angle, 0);
		List<Point2D> result = new ArrayList<Point2D>();
		result.add(new Point2D.Double(x, y));
		double left = projectile.settings.flightSpeed.get() * projectile.settings.duration.get();
		while(left > 0 && !projectile.isStopped) {
			double length = Math.min(Projectile.STEP, left);
			left -= length;
			if(projectile.bounce(length) && result.size() == 1) {
				result.add(new Point2D.Double(projectile.x, projectile.y));
				left = Math.min(left, config.ricochetLineLength.get());
			}
		}
		result.add(new Point2D.Double(projectile.x, projectile.y));
		return result;
	}

	void tick(double elapsedSecond) {
		this.age += elapsedSecond;
		double distance = this.settings.flightSpeed.get() * elapsedSecond;
		if(!Projectile.isBouncing(this.settings.type)) {
			double move = Math.min(distance, this.distanceLeft);
			this.x += this.directionX * move;
			this.y += this.directionY * move;
			this.distanceLeft -= move;
			this.isStopped = this.distanceLeft <= Projectile.EPSILON;
			return;
		}
		int nbSteps = (int) Math.ceil(distance / Projectile.STEP);
		for(int i = 0; i < nbSteps && !this.isStopped; i++) {
			this.bounce(distance / nbSteps);
		}
	}

	// One small step of a ricochet. Returns true if it bounces instead. When it cannot anymore, it stops there.
	private boolean bounce(double length) {
		double newX = this.x + this.directionX * length;
		double newY = this.y + this.directionY * length;
		// The front of it
		double sideX = Math.signum(this.directionX) * Projectile.RADIUS;
		double sideY = Math.signum(this.directionY) * Projectile.RADIUS;
		boolean isBlockedX = this.isBlocked(newX + sideX, this.y);
		boolean isBlockedY = this.isBlocked(this.x, newY + sideY);
		if(!isBlockedX && !isBlockedY && this.isBlocked(newX + sideX, newY + sideY)) {
			// Only a corner: on which side of it?
			isBlockedX = this.isBlocked(newX + sideX, this.y + sideY);
			isBlockedY = this.isBlocked(this.x + sideX, newY + sideY) || !isBlockedX;
		}
		if(!isBlockedX && !isBlockedY) {
			this.x = newX;
			this.y = newY;
			return false;
		}
		if(this.bouncesLeft == 0) {
			this.isStopped = true;
			return false;
		}
		this.bouncesLeft--;
		this.directionX *= isBlockedX ? -1 : 1;
		this.directionY *= isBlockedY ? -1 : 1;
		return true;
	}

	private boolean isBlocked(double pointX, double pointY) {
		int size = this.map.getTileSize();
		return this.map.isBlocked((int) Math.floor(pointX / size), (int) Math.floor(pointY / size));
	}

	// True if there is no wall between this and a point. The destructibles do not protect.
	boolean reaches(double pointX, double pointY) {
		double toX = pointX - this.x;
		double toY = pointY - this.y;
		double distance = Math.hypot(toX, toY);
		return distance == 0 || this.map.getWallDistance(this.x, this.y, toX / distance, toY / distance, distance) >= distance - Projectile.EPSILON;
	}

	// Only the host calls it. True if this player makes it explode
	boolean isTriggeredBy(Player player) {
		if(this.settings.triggerDistance == null || player.getLife().isDead() || this.age < this.settings.armingDelay.get() || !this.isStopped && !Projectile.isBouncing(this.settings.type)) {
			return false;
		}
		return this.getDistance(player) <= this.settings.triggerDistance.get() && this.reaches(player.getX(), player.getY());
	}

// ======================================================================================================================================================

	// To the border of the player, 0 if it is under it
	double getDistance(Player player) {
		return Math.max(0, Math.hypot(player.getX() - this.x, player.getY() - this.y) - player.getRadius());
	}

	// At the end of its time
	boolean isOld() {
		return this.age >= this.settings.duration.get() - Projectile.EPSILON;
	}

	boolean isStopped() {
		return this.isStopped;
	}

	ThrowableSettings getSettings() {
		return this.settings;
	}

	double getX() {
		return this.x;
	}

	double getY() {
		return this.y;
	}

	int getThrowerId() {
		return this.throwerId;
	}

	ProjectileState getState() {
		return new ProjectileState(this.throwerId, this.inputNumber, this.settings.type, this.x, this.y, this.isStopped);
	}

	Explosion createExplosion(int hostTick) {
		return new Explosion(this.throwerId, this.inputNumber, this.settings.type, hostTick, this.x, this.y);
	}
}
