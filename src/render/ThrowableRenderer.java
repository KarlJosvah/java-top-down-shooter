package render;

import java.awt.Color;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Path2D;
import java.awt.geom.Ellipse2D;

import java.util.Map;
import java.util.EnumMap;

import tools.Function;

import game.Projectile;

import config.ThrowableType;

// Draws the throwables in world pixels: diamonds on the ground, balls in flight, and their explosions
public class ThrowableRenderer {
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final Color LIGHT_COLOR = Function.getColorFromHex("#FF2828");
	private static final Stroke BORDER_STROKE = new BasicStroke(2);
	private static final Stroke BLAST_STROKE = new BasicStroke(4);
	private static final double DIAMOND_RADIUS = 13;
	private static final int BLAST_OPACITY = 150;

	private static final Map<ThrowableType, Color> COLORS = new EnumMap<ThrowableType, Color>(ThrowableType.class);

	static {
		ThrowableRenderer.COLORS.put(ThrowableType.GRENADE, Function.getColorFromHex("#E8513F"));
		ThrowableRenderer.COLORS.put(ThrowableType.FLASHBANG, Function.getColorFromHex("#F4F4F4"));
		ThrowableRenderer.COLORS.put(ThrowableType.RICOCHET, Function.getColorFromHex("#2FC6E6"));
		ThrowableRenderer.COLORS.put(ThrowableType.MINE, Function.getColorFromHex("#B06BFF"));
	}

// ======================================================================================================================================================

	public static Color getColor(ThrowableType type) {
		return ThrowableRenderer.COLORS.get(type);
	}

	// x and y: its center, scale: 1 for the full size
	public static void renderDiamond(Graphics2D g, ThrowableType type, double x, double y, double scale) {
		double height = ThrowableRenderer.DIAMOND_RADIUS * scale;
		double width = height * 0.75;
		Path2D shape = new Path2D.Double();
		shape.moveTo(x, y - height);
		shape.lineTo(x + width, y);
		shape.lineTo(x, y + height);
		shape.lineTo(x - width, y);
		shape.closePath();
		ThrowableRenderer.renderShape(g, shape, ThrowableRenderer.getColor(type));
	}

	// Waiting on the ground: with a red light, unlike the one to pick up
	public static void renderMine(Graphics2D g, double x, double y) {
		ThrowableRenderer.renderDiamond(g, ThrowableType.MINE, x, y, 1);
		g.setColor(ThrowableRenderer.LIGHT_COLOR);
		g.fill(new Ellipse2D.Double(x - 3, y - 3, 6, 6));
	}

	// color: of the throwable, or of the bonus / malus
	public static void renderBall(Graphics2D g, Color color, double x, double y) {
		ThrowableRenderer.renderShape(g, new Ellipse2D.Double(x - Projectile.RADIUS, y - Projectile.RADIUS, Projectile.RADIUS * 2, Projectile.RADIUS * 2), color);
	}

	private static void renderShape(Graphics2D g, Shape shape, Color color) {
		Stroke oldStroke = g.getStroke();
		g.setColor(color);
		g.fill(shape);
		g.setColor(ThrowableRenderer.BORDER_COLOR);
		g.setStroke(ThrowableRenderer.BORDER_STROKE);
		g.draw(shape);
		g.setStroke(oldStroke);
	}

	// Grows quickly up to the border of the blast, and fades out. progress: from 0 to 1
	public static void renderExplosion(Graphics2D g, ThrowableType type, double x, double y, double blastRadius, double progress) {
		double radius = blastRadius * (1 - Math.pow(1 - progress, 4));
		Color color = ThrowableRenderer.getColor(type);
		int opacity = (int) Math.round(ThrowableRenderer.BLAST_OPACITY * (1 - progress));
		Shape circle = new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
		Stroke oldStroke = g.getStroke();
		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), opacity));
		g.fill(circle);
		g.setStroke(ThrowableRenderer.BLAST_STROKE);
		g.draw(circle);
		g.setStroke(oldStroke);
	}
}
