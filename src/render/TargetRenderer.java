package render;

import java.awt.Color;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.AlphaComposite;

import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

import tools.Function;

import game.TargetState;

// Draws a target of the training ground in world pixels: a circle with rings, and its HP above
public class TargetRenderer {
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final Color RING_COLOR = new Color(20, 20, 20, 150);
	private static final Color BAR_COLOR = Function.getColorFromHex("#3ECF5A");
	private static final Color EMPTY_BAR_COLOR = Function.getColorFromHex("#3A1518");
	private static final Stroke BORDER_STROKE = new BasicStroke(2);
	private static final Stroke RING_STROKE = new BasicStroke(3);
	// Half of it is under the target
	private static final Stroke OUTLINE_STROKE = new BasicStroke(9);
	// Compared to its radius
	private static final double RING_RADIUS = 0.62;
	private static final double CENTER_RADIUS = 0.22;
	private static final double BAR_WIDTH = 40;
	private static final double BAR_HEIGHT = 5;
	private static final double BAR_SPACE = 6;

// ======================================================================================================================================================

	// Translucent while it fades out, with an outline for the last malus
	public static void render(Graphics2D g, TargetState target, Color color, int maximumHp, double tickProgress) {
		double x = target.getX(tickProgress);
		double y = target.getY(tickProgress);
		Stroke oldStroke = g.getStroke();
		Composite oldComposite = g.getComposite();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) target.opacity));
		Shape circle = TargetRenderer.createCircle(x, y, target.radius);
		if(target.shownEffect != null) {
			g.setColor(EffectRenderer.getColor(target.shownEffect));
			g.setStroke(TargetRenderer.OUTLINE_STROKE);
			g.draw(circle);
		}
		g.setColor(color);
		g.fill(circle);
		g.setColor(TargetRenderer.RING_COLOR);
		g.setStroke(TargetRenderer.RING_STROKE);
		g.draw(TargetRenderer.createCircle(x, y, target.radius * TargetRenderer.RING_RADIUS));
		g.fill(TargetRenderer.createCircle(x, y, target.radius * TargetRenderer.CENTER_RADIUS));
		g.setColor(TargetRenderer.BORDER_COLOR);
		g.setStroke(TargetRenderer.BORDER_STROKE);
		g.draw(circle);
		TargetRenderer.renderBar(g, x - TargetRenderer.BAR_WIDTH / 2, y - target.radius - TargetRenderer.BAR_SPACE - TargetRenderer.BAR_HEIGHT, (double) target.hp / maximumHp);
		g.setComposite(oldComposite);
		g.setStroke(oldStroke);
	}

	private static void renderBar(Graphics2D g, double x, double y, double progress) {
		Rectangle2D bar = new Rectangle2D.Double(x, y, TargetRenderer.BAR_WIDTH, TargetRenderer.BAR_HEIGHT);
		g.setColor(TargetRenderer.BORDER_COLOR);
		g.draw(bar);
		g.setColor(TargetRenderer.EMPTY_BAR_COLOR);
		g.fill(bar);
		g.setColor(TargetRenderer.BAR_COLOR);
		g.fill(new Rectangle2D.Double(x, y, TargetRenderer.BAR_WIDTH * progress, TargetRenderer.BAR_HEIGHT));
	}

	private static Shape createCircle(double x, double y, double radius) {
		return new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2);
	}
}
