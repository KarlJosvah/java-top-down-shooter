package game;

import config.MatchConfig;

// What the host tells a player about the others: only what is in its field of view, so that a modified game cannot show more.
// A bit more is sent, because the host knows late where the player goes and looks. The screen still shows the exact view.
class Sight {
	// Smallest side of the square around a bullet that is looked at, in pixels
	private static final double MIN_BULLET_SIZE = 16;
	// Against the rounding errors, in pixels and in radians
	private static final double MARGIN = 0.01;

	// Its exact shape is slow to calculate, and most things are clearly outside: it is only made when it is needed
	private static class View {
		private final MatchConfig config;
		private final GridMap map;
		private final double x;
		private final double y;
		private final double angle;
		private final double width;
		private final double distance;
		private final double circleRadius;
		private FieldOfView exactView = null;

		private View(MatchConfig config, GridMap map, double x, double y, double angle, double width, double distance, double circleRadius) {
			this.config = config;
			this.map = map;
			this.x = x;
			this.y = y;
			this.angle = angle;
			this.width = width;
			this.distance = distance;
			this.circleRadius = circleRadius;
		}

		// Any part of a square around this point
		private boolean sees(double centerX, double centerY, double size) {
			if(this.isClearlyOutside(centerX - this.x, centerY - this.y, size * Math.sqrt(0.5) + Sight.MARGIN)) {
				return false;
			}
			if(this.exactView == null) {
				this.exactView = new FieldOfView(this.map, this.config.destructiblesBlockVision.get(), this.x, this.y, this.angle, this.width, this.distance, this.circleRadius);
			}
			return this.exactView.getShape().intersects(centerX - size / 2, centerY - size / 2, size, size);
		}

		// Too far, or beside the view and out of the circle, without looking at the walls. radius: of the circle around the square
		private boolean isClearlyOutside(double toX, double toY, double radius) {
			double length = Math.hypot(toX, toY);
			if(length > Math.max(this.distance, this.circleRadius) + radius) {
				return true;
			}
			if(length <= this.circleRadius + radius || this.width >= 360) {
				return false;
			}
			double turn = Math.abs(Math.IEEEremainder(Math.atan2(toY, toX) - this.angle, Math.PI * 2));
			return turn > Math.toRadians(this.width) / 2 + Math.asin(radius / length) + Sight.MARGIN;
		}
	}

	private final boolean isHiding;
	private final boolean isBlind;
	private final View view;
	// From where the player will be in a moment, or null if it does not move
	private final View nextView;

	// angle: where the player looks
	Sight(MatchConfig config, GridMap map, Player player, double angle) {
		this.isHiding = config.hideOutsideFov.get();
		this.isBlind = player.isBlind();
		if(!this.isHiding || this.isBlind) {
			this.view = null;
			this.nextView = null;
			return;
		}
		double width = player.getFovAngle() + config.viewMargin.get() * 2;
		// Also when the player does not zoom: it can at any time
		double distance = player.getFovDistance();
		double circleRadius = player.getCircleRadius() > 0 ? player.getCircleRadius() + config.circleMargin.get() : 0;
		double x = player.getX();
		double y = player.getY();
		this.view = new View(config, map, x, y, angle, width, distance, circleRadius);

		double moveX = x - player.getX(0);
		double moveY = y - player.getY(0);
		double move = Math.hypot(moveX, moveY);
		double lead = move * Match.TICK_SPEED * config.viewLead.get();
		if(lead > 0) {
			// Not through a wall or a destructible
			double free = map.cast(x, y, moveX / move, moveY / move, lead + player.getRadius(), true).distance - player.getRadius();
			lead = Math.max(0, Math.min(lead, free));
		}
		this.nextView = lead < 1 ? null : new View(config, map, x + moveX / move * lead, y + moveY / move * lead, angle, width, distance, circleRadius);
	}

// ======================================================================================================================================================

	boolean sees(Body other) {
		return this.sees(other.getX(), other.getY(), other.getRadius() * 2);
	}

	// The last part of what it has flown lately that is in view: its two distances from the start of the bullet. Null if there is none.
	// startDistance and endDistance: what to look at
	double[] findSeenPart(Bullet bullet, double startDistance, double endDistance) {
		double size = Math.max(Sight.MIN_BULLET_SIZE, bullet.getRadius() * 4);
		// The squares touch each other
		int nbSteps = (int) Math.ceil((endDistance - startDistance) / size);
		double[] result = null;
		for(int i = nbSteps; i >= 0; i--) {
			double distance = Math.min(endDistance, startDistance + i * size);
			boolean isSeen = this.sees(bullet.getStartX() + Math.cos(bullet.getAngle()) * distance, bullet.getStartY() + Math.sin(bullet.getAngle()) * distance, size);
			if(isSeen && result == null) {
				result = new double[] {distance, distance};
			} else if(isSeen) {
				result[0] = distance;
			} else if(result != null) {
				return result;
			}
		}
		return result;
	}

	// Any part of a square around this point
	boolean sees(double x, double y, double size) {
		if(!this.isHiding) {
			return true;
		}
		if(this.isBlind) {
			return false;
		}
		return this.view.sees(x, y, size) || this.nextView != null && this.nextView.sees(x, y, size);
	}
}
