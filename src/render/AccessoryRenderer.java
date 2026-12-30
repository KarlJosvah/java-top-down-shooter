package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.AffineTransform;

import java.util.Map;
import java.util.EnumMap;

import tools.Function;

import config.AccessoryType;

// Draws the accessories: simple yellow shapes
public class AccessoryRenderer {
	public static final Color COLOR = Function.getColorFromHex("#FFD43B");
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");

	// All of them fit in a square of this size, around their center
	public static final int SIZE = 20;

	private static final Map<AccessoryType, Area> SHAPES = new EnumMap<AccessoryType, Area>(AccessoryType.class);

	static {
		// Each part: x, y of its corners
		// A small box and its beam
		AccessoryRenderer.add(AccessoryType.AIMING_LINE, new int[][] {{-10, -6, 0, -6, 0, 6, -10, 6}, {0, -2, 10, -2, 10, 2, 0, 2}});
		// Two arrows
		AccessoryRenderer.add(AccessoryType.FAST_RELOAD, new int[][] {{-9, -8, 0, 0, -9, 8}, {1, -8, 10, 0, 1, 8}});
		// Curved, with a wide top
		AccessoryRenderer.add(AccessoryType.BIG_MAGAZINE, new int[][] {{-7, -10, 5, -10, 5, -6, -7, -6}, {-5, -7, 3, -7, 5, 1, -3, 2}, {-3, 1, 5, 0, 9, 8, 1, 10}});
		// Two feet under a bar
		AccessoryRenderer.add(AccessoryType.STABILITY, new int[][] {{-10, -8, 10, -8, 10, -3, -10, -3}, {-3, -4, 1, -4, -5, 9, -9, 9}, {-1, -4, 3, -4, 9, 9, 5, 9}});
		// One, two or three marks under the tube
		int[] tube = {-10, -8, -4, -6, 4, -6, 10, -9, 10, 3, 4, 0, -4, 0, -10, 2};
		AccessoryRenderer.add(AccessoryType.SMALL_SCOPE, new int[][] {tube, {-2, 4, 2, 4, 2, 9, -2, 9}});
		AccessoryRenderer.add(AccessoryType.MEDIUM_SCOPE, new int[][] {tube, {-5, 4, -1, 4, -1, 9, -5, 9}, {2, 4, 6, 4, 6, 9, 2, 9}});
		AccessoryRenderer.add(AccessoryType.LARGE_SCOPE, new int[][] {tube, {-9, 4, -5, 4, -5, 9, -9, 9}, {-2, 4, 2, 4, 2, 9, -2, 9}, {5, 4, 9, 4, 9, 9, 5, 9}});
	}

// ======================================================================================================================================================

	private static void add(AccessoryType type, int[][] parts) {
		Area shape = new Area();
		for(int[] part: parts) {
			Path2D path = new Path2D.Double();
			path.moveTo(part[0], part[1]);
			for(int i = 2; i < part.length; i += 2) {
				path.lineTo(part[i], part[i + 1]);
			}
			path.closePath();
			shape.add(new Area(path));
		}
		AccessoryRenderer.SHAPES.put(type, shape);
	}

	// x and y: its center, scale: 1 for the full size
	public static void render(Graphics2D g, AccessoryType type, double x, double y, double scale) {
		AffineTransform transform = AffineTransform.getTranslateInstance(x, y);
		transform.scale(scale, scale);
		Area shape = AccessoryRenderer.SHAPES.get(type).createTransformedArea(transform);
		Stroke oldStroke = g.getStroke();
		g.setColor(AccessoryRenderer.BORDER_COLOR);
		// Half of it is under the shape
		g.setStroke(new BasicStroke((float) (3 * scale)));
		g.draw(shape);
		g.setColor(AccessoryRenderer.COLOR);
		g.fill(shape);
		g.setStroke(oldStroke);
	}
}
