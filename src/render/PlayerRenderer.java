package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.AlphaComposite;

import java.awt.geom.Path2D;
import java.awt.geom.AffineTransform;

import tools.Function;

import game.Player;

// Draws a player in world pixels: a square with a point showing where it faces
public class PlayerRenderer {
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final float IMMUNE_ALPHA = 0.45f;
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
		Composite oldComposite = g.getComposite();
		if(player.isShownInvulnerable()) {
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, PlayerRenderer.IMMUNE_ALPHA));
		}
		Color outline = player.getLife().isUnbreakable() ? PickupRenderer.SHIELD_COLOR : null;
		if(player.getShownEffect() != null) {
			outline = EffectRenderer.getColor(player.getShownEffect());
		}
		PlayerRenderer.render(g, player.getX(tickProgress), player.getY(tickProgress), player.getRadius(), player.getAngle(), color, outline);
		g.setComposite(oldComposite);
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
