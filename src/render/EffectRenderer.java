package render;

import java.awt.Color;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Area;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.AffineTransform;

import java.util.Map;
import java.util.EnumMap;

import tools.Function;

import config.EffectType;

// Draws the icons of the bonuses and maluses
public class EffectRenderer {
	// All of them fit in a square of this size, around their center
	public static final int SIZE = 26;

	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	// For the dark icons
	private static final Color LIGHT_BORDER_COLOR = Function.getColorFromHex("#E6E6E6");
	private static final int DARK_LIMIT = 100;
	private static final Color STORED_COLOR = new Color(60, 64, 74, 200);
	private static final double STORED_RADIUS = 17;
	private static final double STORED_ICON_SCALE = 0.8;
	private static final int AREA_OPACITY = 90;
	private static final int TIME_GREY = 150;

	private static final Map<EffectType, Color> COLORS = new EnumMap<EffectType, Color>(EffectType.class);
	private static final Map<EffectType, Area> SHAPES = new EnumMap<EffectType, Area>(EffectType.class);

	static {
		Area arrows = EffectRenderer.createShape(new double[][] {{0, -12, 11, -2, 5, -2, 0, -6, -5, -2, -11, -2}, {0, -1, 11, 10, 5, 10, 0, 5, -5, 10, -11, 10}});
		EffectRenderer.add(EffectType.SPEED, "#35E0E8", arrows);
		EffectRenderer.add(EffectType.POWER_UP, "#FF9A2E", arrows);
		EffectRenderer.add(EffectType.BULLET_SPEED, "#FF7AC8", arrows);
		// A plus, with a small sign at its top right
		double[] plus = {-6, -6, 0, -6, 0, 0, 6, 0, 6, 6, 0, 6, 0, 12, -6, 12, -6, 6, -12, 6, -12, 0, -6, 0};
		EffectRenderer.add(EffectType.HEALTH_BOOST, "#4FD66B", EffectRenderer.createShape(new double[][] {plus, {7.5, -12, 13, -6, 9.5, -6, 9.5, -2, 5.5, -2, 5.5, -6, 2, -6}}));
		EffectRenderer.add(EffectType.REGENERATION, "#4FD66B", EffectRenderer.createShape(new double[][] {plus, {6, -12, 9, -12, 9, -9, 12, -9, 12, -6, 9, -6, 9, -3, 6, -3, 6, -6, 3, -6, 3, -9, 6, -9}}));
		EffectRenderer.add(EffectType.INVULNERABILITY, "#FFFFFF", EffectRenderer.createShape(new double[][] {{0, -12, 10.4, -6, 10.4, 6, 0, 12, -10.4, 6, -10.4, -6}}));
		// An eye, with a hole around its center
		Path2D lids = new Path2D.Double();
		lids.moveTo(-13, 0);
		lids.quadTo(0, -17, 13, 0);
		lids.quadTo(0, 17, -13, 0);
		Area eye = new Area(lids);
		eye.subtract(new Area(new Ellipse2D.Double(-5.5, -5.5, 11, 11)));
		eye.add(new Area(new Ellipse2D.Double(-2.5, -2.5, 5, 5)));
		EffectRenderer.add(EffectType.FULL_VIEW, "#FFFFFF", eye);

		EffectRenderer.add(EffectType.SLOW_MOTION, "#0A0A0A", arrows.createTransformedArea(AffineTransform.getScaleInstance(1, -1)));
		EffectRenderer.add(EffectType.FREEZE, "#9FDCFF", EffectRenderer.createShape(new double[][] {{-11, -7, -7, -11, 11, 7, 7, 11}, {7, -11, 11, -7, -7, 11, -11, 7}}));
		Area orb = new Area(new Ellipse2D.Double(-10, -10, 20, 20));
		EffectRenderer.add(EffectType.POISON, "#A23BE0", orb);
		EffectRenderer.add(EffectType.BLINDNESS, "#2B2B33", orb);
		EffectRenderer.add(EffectType.HIGHLIGHT, "#FFFFFF", orb);
	}

// ======================================================================================================================================================

	private static void add(EffectType type, String color, Area shape) {
		EffectRenderer.COLORS.put(type, Function.getColorFromHex(color));
		EffectRenderer.SHAPES.put(type, shape);
	}

	// Each part: x, y of its corners
	private static Area createShape(double[][] parts) {
		Area result = new Area();
		for(double[] part: parts) {
			Path2D path = new Path2D.Double();
			path.moveTo(part[0], part[1]);
			for(int i = 2; i < part.length; i += 2) {
				path.lineTo(part[i], part[i + 1]);
			}
			path.closePath();
			result.add(new Area(path));
		}
		return result;
	}

	public static Color getColor(EffectType type) {
		return EffectRenderer.COLORS.get(type);
	}

	// x and y: its center
	public static void render(Graphics2D g, EffectType type, double x, double y) {
		Shape shape = EffectRenderer.SHAPES.get(type).createTransformedArea(AffineTransform.getTranslateInstance(x, y));
		Stroke oldStroke = g.getStroke();
		Color color = EffectRenderer.COLORS.get(type);
		boolean isDark = Math.max(color.getRed(), Math.max(color.getGreen(), color.getBlue())) < EffectRenderer.DARK_LIMIT;
		g.setColor(isDark ? EffectRenderer.LIGHT_BORDER_COLOR : EffectRenderer.BORDER_COLOR);
		// Half of it is under the shape
		g.setStroke(new BasicStroke(3));
		g.draw(shape);
		g.setColor(color);
		g.fill(shape);
		g.setStroke(oldStroke);
	}

	// The one to store and throw: smaller, inside a circle. scale: 1 for the full size
	public static void renderStored(Graphics2D g, EffectType type, double x, double y, double scale) {
		AffineTransform oldTransform = g.getTransform();
		Stroke oldStroke = g.getStroke();
		g.translate(x, y);
		g.scale(scale, scale);
		Shape circle = new Ellipse2D.Double(-EffectRenderer.STORED_RADIUS, -EffectRenderer.STORED_RADIUS, EffectRenderer.STORED_RADIUS * 2, EffectRenderer.STORED_RADIUS * 2);
		g.setColor(EffectRenderer.STORED_COLOR);
		g.fill(circle);
		g.setColor(EffectRenderer.BORDER_COLOR);
		g.setStroke(new BasicStroke(5));
		g.draw(circle);
		g.setColor(EffectRenderer.LIGHT_BORDER_COLOR);
		g.setStroke(new BasicStroke(2));
		g.draw(circle);
		g.scale(EffectRenderer.STORED_ICON_SCALE, EffectRenderer.STORED_ICON_SCALE);
		EffectRenderer.render(g, type, 0, 0);
		g.setTransform(oldTransform);
		g.setStroke(oldStroke);
	}

	// Everyone who enters this circle gets the effect
	public static void renderArea(Graphics2D g, EffectType type, double x, double y, double radius) {
		Color color = EffectRenderer.getColor(type);
		Shape circle = new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
		Stroke oldStroke = g.getStroke();
		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), EffectRenderer.AREA_OPACITY));
		g.fill(circle);
		g.setColor(color);
		g.setStroke(new BasicStroke(3));
		g.draw(circle);
		g.setStroke(oldStroke);
	}

	// Grey pie over an icon. progress: 1 for all the time left, 0 at the end, opacity: in percent
	public static void renderTime(Graphics2D g, double x, double y, double radius, double progress, double opacity) {
		g.setColor(new Color(EffectRenderer.TIME_GREY, EffectRenderer.TIME_GREY, EffectRenderer.TIME_GREY, (int) Math.round(255 * opacity / 100)));
		g.fill(new Arc2D.Double(x - radius, y - radius, radius * 2, radius * 2, 90, 360 * Math.min(1, progress), Arc2D.PIE));
	}
}
