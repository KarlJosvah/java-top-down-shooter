package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.Rectangle;

import java.awt.geom.RoundRectangle2D;

// The rounded boxes of everything that is over the match and in the menus. The player chooses their look: see setStyle.
public class BoxRenderer {
	// The opacity is not for this one: behind it there is nothing to see
	public static final Color SOLID_COLOR = new Color(22, 26, 35);
	public static final Color BORDER_COLOR = new Color(74, 80, 96);
	public static final Color SELECTED_BORDER_COLOR = Color.WHITE;
	private static final Stroke BORDER_STROKE = new BasicStroke(1);
	private static final Stroke SELECTED_STROKE = new BasicStroke(2);

	private static volatile double radius = 6;
	private static volatile Color color = BoxRenderer.SOLID_COLOR;

// ======================================================================================================================================================

	// radius: of the corners, in pixels, opacity: in percent
	public static void setStyle(double radius, double opacity) {
		BoxRenderer.radius = radius;
		BoxRenderer.color = new Color(BoxRenderer.SOLID_COLOR.getRed(), BoxRenderer.SOLID_COLOR.getGreen(), BoxRenderer.SOLID_COLOR.getBlue(), (int) Math.round(255 * opacity / 100));
	}

	// inset: from the sides of the box. The corners of something inside follow those of the box.
	private static RoundRectangle2D createShape(double x, double y, double width, double height, double inset) {
		double innerWidth = Math.max(0, width - inset * 2);
		double innerHeight = Math.max(0, height - inset * 2);
		double size = Math.min(Math.max(0, BoxRenderer.radius - inset) * 2, Math.min(innerWidth, innerHeight));
		return new RoundRectangle2D.Double(x + inset, y + inset, innerWidth, innerHeight, size, size);
	}

	// Dark, with a thin border
	public static void render(Graphics2D g, double x, double y, double width, double height) {
		BoxRenderer.render(g, x, y, width, height, false);
	}

	public static void render(Graphics2D g, double x, double y, double width, double height, boolean isSelected) {
		BoxRenderer.fill(g, x, y, width, height, BoxRenderer.color);
		if(isSelected) {
			BoxRenderer.renderBorder(g, x, y, width, height, BoxRenderer.SELECTED_BORDER_COLOR, true);
		} else {
			BoxRenderer.renderBorder(g, x, y, width, height, BoxRenderer.BORDER_COLOR, false);
		}
	}

	// For the texts that come and go
	public static void renderWithoutBorder(Graphics2D g, double x, double y, double width, double height) {
		BoxRenderer.fill(g, x, y, width, height, BoxRenderer.color);
	}

	// A line of a menu, always opaque
	public static void renderSolid(Graphics2D g, Rectangle bounds, Color fillColor) {
		BoxRenderer.fill(g, bounds.x, bounds.y, bounds.width, bounds.height, fillColor);
		BoxRenderer.renderBorder(g, bounds.x, bounds.y, bounds.width, bounds.height, BoxRenderer.BORDER_COLOR, false);
	}

	// Without a border
	public static void fill(Graphics2D g, double x, double y, double width, double height, Color fillColor) {
		g.setColor(fillColor);
		g.fill(BoxRenderer.createShape(x, y, width, height, 0));
	}

	// Inside the box
	public static void renderBorder(Graphics2D g, double x, double y, double width, double height, Color borderColor, boolean isThick) {
		Stroke oldStroke = g.getStroke();
		g.setStroke(isThick ? BoxRenderer.SELECTED_STROKE : BoxRenderer.BORDER_STROKE);
		g.setColor(borderColor);
		g.draw(BoxRenderer.createShape(x, y, width, height, isThick ? 1 : 0.5));
		g.setStroke(oldStroke);
	}
}
