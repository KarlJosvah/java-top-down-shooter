package render;

import java.awt.Color;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Path2D;
import java.awt.geom.Ellipse2D;

import tools.Function;

import game.PickupType;

// Draws the heals and shields in world pixels: a green orb, or a blue hexagon.
// The unbreakable shield has a second hexagon around it.
public class PickupRenderer {
	public static final Color SHIELD_COLOR = Function.getColorFromHex("#3D9BFF");
	private static final Color HEAL_COLOR = Function.getColorFromHex("#3ECF5A");
	private static final Color HEAL_LIGHT_COLOR = Function.getColorFromHex("#B9F5C4");
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final Stroke BORDER_STROKE = new BasicStroke(1.5f);
	private static final Stroke RING_BORDER_STROKE = new BasicStroke(5);
	private static final Stroke RING_STROKE = new BasicStroke(2.5f);
	private static final double RADIUS = 9;
	private static final double RING_RADIUS = 14;

// ======================================================================================================================================================

	// x and y: its center
	public static void render(Graphics2D g, PickupType type, double x, double y) {
		Stroke oldStroke = g.getStroke();
		if(type == PickupType.HEAL) {
			PickupRenderer.renderShape(g, PickupRenderer.createCircle(x, y, PickupRenderer.RADIUS), PickupRenderer.HEAL_COLOR);
			g.setColor(PickupRenderer.HEAL_LIGHT_COLOR);
			g.fill(PickupRenderer.createCircle(x - 3, y - 3, 2.5));
		} else {
			if(type == PickupType.UNBREAKABLE_SHIELD) {
				Shape ring = PickupRenderer.createHexagon(x, y, PickupRenderer.RING_RADIUS);
				g.setColor(PickupRenderer.BORDER_COLOR);
				g.setStroke(PickupRenderer.RING_BORDER_STROKE);
				g.draw(ring);
				g.setColor(PickupRenderer.SHIELD_COLOR);
				g.setStroke(PickupRenderer.RING_STROKE);
				g.draw(ring);
			}
			PickupRenderer.renderShape(g, PickupRenderer.createHexagon(x, y, PickupRenderer.RADIUS), PickupRenderer.SHIELD_COLOR);
		}
		g.setStroke(oldStroke);
	}

	private static void renderShape(Graphics2D g, Shape shape, Color color) {
		g.setColor(color);
		g.fill(shape);
		g.setColor(PickupRenderer.BORDER_COLOR);
		g.setStroke(PickupRenderer.BORDER_STROKE);
		g.draw(shape);
	}

	private static Shape createCircle(double x, double y, double radius) {
		return new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
	}

	private static Shape createHexagon(double x, double y, double radius) {
		Path2D result = new Path2D.Double();
		for(int i = 0; i < 6; i++) {
			double angle = Math.PI / 3 * i + Math.PI / 6;
			if(i == 0) {
				result.moveTo(x + Math.cos(angle) * radius, y + Math.sin(angle) * radius);
			} else {
				result.lineTo(x + Math.cos(angle) * radius, y + Math.sin(angle) * radius);
			}
		}
		result.closePath();
		return result;
	}
}
