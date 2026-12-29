package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.geom.Path2D;
import java.awt.geom.AffineTransform;

import java.util.List;
import java.util.ArrayList;

import config.PlayerConfig;

import game.Player;
import game.LifeState;

// What a player sees when a bullet hits: a red flash, and an arrow towards the shooter
class HitFeedback {
	private static final Color COLOR = new Color(255, 40, 40);
	private static final double FLASH_SECOND = 0.25;
	// In world pixels, from the border of the player
	private static final double ARROW_SPACE = 24;
	private static final double ARROW_LENGTH = 22;
	private static final double ARROW_HALF_WIDTH = 15;

	private static class Arrow {
		private final double angle;
		private double secondsLeft;

		private Arrow(double angle, double secondsLeft) {
			this.angle = angle;
			this.secondsLeft = secondsLeft;
		}
	}

	private final double flashStrength;
	private final double arrowDuration;
	private final List<Arrow> arrows = new ArrayList<Arrow>();
	private double flashLeft = 0;
	// -1 until the player is known
	private int lastHit = -1;

	HitFeedback(PlayerConfig config) {
		this.flashStrength = config.hitFlashStrength.get() / 100;
		this.arrowDuration = config.hitArrowDuration.get();
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond, LifeState life) {
		this.flashLeft = Math.max(0, this.flashLeft - elapsedSecond);
		this.arrows.forEach(arrow -> arrow.secondsLeft -= elapsedSecond);
		this.arrows.removeIf(arrow -> arrow.secondsLeft <= 0);
		if(life.isDead()) {
			// Nothing must be left at the respawn
			this.flashLeft = 0;
			this.arrows.clear();
		} else if(this.lastHit != -1 && life.hitNumber != this.lastHit) {
			this.flashLeft = HitFeedback.FLASH_SECOND;
			this.arrows.add(new Arrow(life.hitAngle, this.arrowDuration));
		}
		this.lastHit = life.hitNumber;
	}

	// In world pixels. The arrows fade out.
	void renderArrows(Graphics2D g, Player player, double tickProgress) {
		double start = player.getRadius() + HitFeedback.ARROW_SPACE;
		for(Arrow arrow: this.arrows) {
			Path2D shape = new Path2D.Double();
			shape.moveTo(start + HitFeedback.ARROW_LENGTH, 0);
			shape.lineTo(start, -HitFeedback.ARROW_HALF_WIDTH);
			shape.lineTo(start, HitFeedback.ARROW_HALF_WIDTH);
			shape.closePath();
			AffineTransform transform = AffineTransform.getTranslateInstance(player.getX(tickProgress), player.getY(tickProgress));
			transform.rotate(arrow.angle);
			shape.transform(transform);
			g.setColor(HitFeedback.getColor(arrow.secondsLeft / this.arrowDuration));
			g.fill(shape);
		}
	}

	// Over the whole screen
	void renderFlash(Graphics2D g, int renderWidth, int renderHeight) {
		if(this.flashLeft > 0) {
			g.setColor(HitFeedback.getColor(this.flashStrength * this.flashLeft / HitFeedback.FLASH_SECOND));
			g.fillRect(0, 0, renderWidth, renderHeight);
		}
	}

	// opacity: from 0 to 1
	private static Color getColor(double opacity) {
		return new Color(HitFeedback.COLOR.getRed(), HitFeedback.COLOR.getGreen(), HitFeedback.COLOR.getBlue(), (int) Math.round(255 * Math.max(0, Math.min(1, opacity))));
	}
}
