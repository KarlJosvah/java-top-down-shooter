package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Path2D;
import java.awt.geom.AffineTransform;

import java.util.function.Consumer;

import tools.Function;

import game.Player;

// Draws a player in world pixels: a square with a point showing where it faces
public class PlayerRenderer {
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final double IMMUNE_ALPHA = 0.45;
	private static final Stroke BORDER_STROKE = new BasicStroke(2);
	// Half of it is under the player
	private static final Stroke OUTLINE_STROKE = new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

	// Shape facing right, for a radius of 1. Its corners go a bit out of the circle used for the walls.
	private static final double BACK_X = -1;
	private static final double FRONT_X = 0.55;
	private static final double POINT_X = 1.32;
	private static final double HALF_HEIGHT = 0.775;

// ======================================================================================================================================================

	// From the center of the player to its point, in world pixels
	static double getPointDistance(Player player) {
		return PlayerRenderer.POINT_X * player.getRadius();
	}

	// Translucent while it cannot be hurt, with an outline for the last effect, or a blue one for an unbreakable shield
	public static void render(Graphics2D g, Player player, Color color, double tickProgress) {
		PlayerRenderer.createPicture(player, color, tickProgress).accept(g);
	}

	// Always draws the player as it is now, even if it moves or changes later
	public static Consumer<Graphics2D> createPicture(Player player, Color color, double tickProgress) {
		double x = player.getX(tickProgress);
		double y = player.getY(tickProgress);
		double radius = player.getRadius();
		double angle = player.getAngle();
		double opacity = player.isShownInvulnerable() ? PlayerRenderer.IMMUNE_ALPHA : 1;
		Color shieldColor = player.getLife().isUnbreakable() ? PickupRenderer.SHIELD_COLOR : null;
		Color outline = player.getShownEffect() == null ? shieldColor : EffectRenderer.getColor(player.getShownEffect());
		return g -> {
			Composite oldComposite = g.getComposite();
			Opacity.reduce(g, opacity);
			PlayerRenderer.render(g, x, y, radius, angle, color, outline);
			g.setComposite(oldComposite);
		};
	}

	public static void render(Graphics2D g, double x, double y, double radius, double angle, Color color) {
		PlayerRenderer.render(g, x, y, radius, angle, color, null);
	}

	// outline: null for none
	private static void render(Graphics2D g, double x, double y, double radius, double angle, Color color, Color outline) {
		Path2D shape = new Path2D.Double();
		shape.moveTo(PlayerRenderer.BACK_X, -PlayerRenderer.HALF_HEIGHT);
		shape.lineTo(PlayerRenderer.FRONT_X, -PlayerRenderer.HALF_HEIGHT);
		shape.lineTo(PlayerRenderer.POINT_X, 0);
		shape.lineTo(PlayerRenderer.FRONT_X, PlayerRenderer.HALF_HEIGHT);
		shape.lineTo(PlayerRenderer.BACK_X, PlayerRenderer.HALF_HEIGHT);
		shape.closePath();

		// The shape is moved instead of the graphics, to keep the same border width for all sizes
		AffineTransform transform = AffineTransform.getTranslateInstance(x, y);
		transform.rotate(angle);
		transform.scale(radius, radius);
		shape.transform(transform);

		Stroke oldStroke = g.getStroke();
		if(outline != null) {
			g.setColor(outline);
			g.setStroke(PlayerRenderer.OUTLINE_STROKE);
			g.draw(shape);
		}
		g.setColor(color);
		g.fill(shape);
		g.setColor(PlayerRenderer.BORDER_COLOR);
		g.setStroke(PlayerRenderer.BORDER_STROKE);
		g.draw(shape);
		g.setStroke(oldStroke);
	}
}
