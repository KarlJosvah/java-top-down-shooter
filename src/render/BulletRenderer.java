package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Line2D;
import java.awt.geom.Ellipse2D;

import tools.Function;

import game.Bullet;

// Draws the bullets in world pixels
public class BulletRenderer {
	private static final Color COLOR = Function.getColorFromHex("#FFF3BF");
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final Color IMPACT_COLOR = Color.WHITE;
	private static final double LENGTH = 18;
	private static final double IMPACT_RADIUS = 14;
	private static final float WIDTH = (float) Bullet.RADIUS * 2;

	private static final Stroke STROKE = new BasicStroke(WIDTH - 3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final Stroke BORDER_STROKE = new BasicStroke(WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
	private static final Stroke IMPACT_STROKE = new BasicStroke(3);

// ======================================================================================================================================================

	public static void render(Graphics2D g, Bullet bullet, double tickProgress) {
		double x = bullet.getX(tickProgress);
		double y = bullet.getY(tickProgress);
		// Not behind its start
		double length = Math.min(BulletRenderer.LENGTH, bullet.getDistance(tickProgress));
		Line2D line = new Line2D.Double(x - Math.cos(bullet.getAngle()) * length, y - Math.sin(bullet.getAngle()) * length, x, y);
		Stroke oldStroke = g.getStroke();
		g.setStroke(BulletRenderer.BORDER_STROKE);
		g.setColor(BulletRenderer.BORDER_COLOR);
		g.draw(line);
		g.setStroke(BulletRenderer.STROKE);
		g.setColor(BulletRenderer.COLOR);
		g.draw(line);
		g.setStroke(oldStroke);
	}

	// Small circle where a bullet stopped. progress: from 0 to 1, it grows and disappears
	public static void renderImpact(Graphics2D g, Bullet bullet, double progress) {
		double radius = BulletRenderer.IMPACT_RADIUS * (0.3 + 0.7 * progress);
		Stroke oldStroke = g.getStroke();
		g.setStroke(BulletRenderer.IMPACT_STROKE);
		g.setColor(new Color(BulletRenderer.IMPACT_COLOR.getRed(), BulletRenderer.IMPACT_COLOR.getGreen(), BulletRenderer.IMPACT_COLOR.getBlue(), (int) (255 * (1 - progress))));
		g.draw(new Ellipse2D.Double(bullet.getX(1) - radius, bullet.getY(1) - radius, radius * 2, radius * 2));
		g.setStroke(oldStroke);
	}
}
