package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Rectangle2D;

import java.util.List;

import tools.Function;

// Draws the ammo batches in world pixels: one rectangle for each category of guns
public class AmmoRenderer {
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final Stroke BORDER_STROKE = new BasicStroke(1.5f);
	private static final double WIDTH = 8;
	private static final double HEIGHT = 16;
	private static final double GAP = 3;

// ======================================================================================================================================================

	// x and y: center of the batch
	public static void render(Graphics2D g, List<Color> colors, double x, double y) {
		Stroke oldStroke = g.getStroke();
		g.setStroke(AmmoRenderer.BORDER_STROKE);
		double left = x - (colors.size() * (AmmoRenderer.WIDTH + AmmoRenderer.GAP) - AmmoRenderer.GAP) / 2;
		for(Color color: colors) {
			Rectangle2D shape = new Rectangle2D.Double(left, y - AmmoRenderer.HEIGHT / 2, AmmoRenderer.WIDTH, AmmoRenderer.HEIGHT);
			g.setColor(color);
			g.fill(shape);
			g.setColor(AmmoRenderer.BORDER_COLOR);
			g.draw(shape);
			left += AmmoRenderer.WIDTH + AmmoRenderer.GAP;
		}
		g.setStroke(oldStroke);
	}
}
