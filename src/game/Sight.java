package game;

import config.MatchConfig;

// What the host tells a player about the others: only what is in its field of view, so that a modified game cannot show more.
// A bit more is sent, because the host knows late where the player goes and looks. The screen still shows the exact view.
class Sight {
	// Side of the square around a bullet that is looked at, in pixels
	private static final double BULLET_SIZE = Bullet.RADIUS * 4;

	private final boolean isHiding;
	private final boolean isBlind;
	private final FieldOfView view;
	// From where the player will be in a moment, or null if it does not move
	private final FieldOfView nextView;

	// angle: where the player looks
	Sight(MatchConfig config, GridMap map, Player player, double angle) {
		this.isHiding = config.hideOutsideFov.get();
		this.isBlind = player.getLife().isDead();
		if(!this.isHiding || this.isBlind) {
			this.view = null;
			this.nextView = null;
			return;
		}
		double width = config.fovAngle.get() + config.viewMargin.get() * 2;
		// Also when the player does not zoom: it can at any time
		double distance = config.fovDistance.get() * player.getMaximumZoom();
		double x = player.getX();
		double y = player.getY();
		this.view = new FieldOfView(map, config.destructiblesBlockVision.get(), x, y, angle, width, distance);

		double moveX = x - player.getX(0);
		double moveY = y - player.getY(0);
		double move = Math.hypot(moveX, moveY);
		double lead = move * Match.TICK_SPEED * config.viewLead.get();
		if(lead > 0) {
			// Not through a wall or a destructible
			double free = map.cast(x, y, moveX / move, moveY / move, lead + player.getRadius(), true).distance - player.getRadius();
			lead = Math.max(0, Math.min(lead, free));
		}
		this.nextView = lead < 1 ? null : new FieldOfView(map, config.destructiblesBlockVision.get(), x + moveX / move * lead, y + moveY / move * lead, angle, width, distance);
	}

// ======================================================================================================================================================

	boolean sees(Player other) {
		return this.sees(other.getX(), other.getY(), other.getRadius() * 2);
	}

	// Any part of what it has flown lately. startDistance and endDistance: from its start
	boolean sees(Bullet bullet, double startDistance, double endDistance) {
		Shot shot = bullet.getShot();
		// The squares touch each other
		int nbSteps = (int) Math.ceil((endDistance - startDistance) / Sight.BULLET_SIZE);
		for(int i = 0; i <= nbSteps; i++) {
			double distance = Math.min(endDistance, startDistance + i * Sight.BULLET_SIZE);
			if(this.sees(shot.x + Math.cos(bullet.getAngle()) * distance, shot.y + Math.sin(bullet.getAngle()) * distance, Sight.BULLET_SIZE)) {
				return true;
			}
		}
		return false;
	}

	// Any part of a square around this point
	boolean sees(double x, double y, double size) {
		if(!this.isHiding) {
			return true;
		}
		if(this.isBlind) {
			return false;
		}
		double left = x - size / 2;
		double top = y - size / 2;
		return this.view.getShape().intersects(left, top, size, size) || this.nextView != null && this.nextView.getShape().intersects(left, top, size, size);
	}
}
