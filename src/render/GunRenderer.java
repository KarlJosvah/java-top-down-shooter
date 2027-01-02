package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Rectangle;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.AffineTransform;

import java.util.Map;
import java.util.EnumMap;

import tools.Function;

import config.GunType;

// Draws the silhouettes of the guns, seen from the side, with the barrel to the right
public class GunRenderer {
	private static final Color BORDER_COLOR = Function.getColorFromHex("#141414");
	private static final Stroke BORDER_STROKE = new BasicStroke(1.5f);

	// All of them fit in this size
	public static final int WIDTH = 100;
	public static final int HEIGHT = 40;

	private static final Map<GunType, Area> SHAPES = new EnumMap<GunType, Area>(GunType.class);

	static {
		// Each part: x, y of its corners
		GunRenderer.add(GunType.PISTOL, new int[][] {{30, 8, 74, 8, 74, 18, 30, 18}, {32, 16, 46, 16, 41, 36, 28, 36}, {46, 18, 56, 18, 52, 24, 46, 24}});
		GunRenderer.add(GunType.ASSAULT_RIFLE, new int[][] {{0, 12, 22, 14, 22, 21, 0, 27}, {20, 10, 68, 10, 68, 21, 20, 21}, {68, 13, 98, 13, 98, 17, 68, 17}, {26, 20, 36, 20, 32, 34, 23, 34}, {46, 20, 57, 20, 63, 37, 52, 37}, {84, 7, 88, 7, 88, 14, 84, 14}});
		GunRenderer.add(GunType.SMG, new int[][] {{8, 13, 24, 13, 24, 17, 8, 17}, {8, 13, 12, 13, 12, 27, 8, 27}, {22, 9, 66, 9, 66, 21, 22, 21}, {66, 13, 80, 13, 80, 17, 66, 17}, {28, 20, 38, 20, 35, 33, 25, 33}, {48, 20, 56, 20, 56, 39, 48, 39}});
		GunRenderer.add(GunType.MARKSMAN_RIFLE, new int[][] {{0, 15, 24, 12, 24, 22, 0, 29}, {22, 12, 62, 12, 62, 21, 22, 21}, {62, 14, 100, 14, 100, 18, 62, 18}, {28, 20, 37, 20, 32, 32, 24, 32}, {46, 20, 56, 20, 57, 30, 47, 30}, {32, 4, 54, 4, 54, 9, 32, 9}, {40, 8, 46, 8, 46, 13, 40, 13}});
		GunRenderer.add(GunType.SNIPER, new int[][] {{0, 15, 16, 12, 30, 14, 30, 21, 16, 20, 0, 29}, {28, 13, 54, 13, 54, 21, 28, 21}, {54, 15, 94, 15, 94, 18, 54, 18}, {92, 12, 100, 12, 100, 21, 92, 21}, {30, 20, 37, 20, 33, 30, 26, 30}, {28, 2, 36, 4, 48, 4, 58, 1, 58, 11, 48, 8, 36, 8, 28, 10}, {40, 7, 45, 7, 45, 14, 40, 14}, {62, 18, 66, 18, 60, 34, 56, 34}});
		GunRenderer.add(GunType.SHOTGUN, new int[][] {{0, 17, 26, 11, 32, 21, 0, 31}, {24, 10, 48, 10, 48, 21, 24, 21}, {48, 10, 98, 10, 98, 15, 48, 15}, {48, 15, 90, 15, 90, 18, 48, 18}, {56, 15, 76, 15, 74, 24, 58, 24}});
		GunRenderer.add(GunType.MACHINE_GUN, new int[][] {{0, 11, 20, 11, 20, 24, 0, 28}, {18, 8, 62, 8, 62, 23, 18, 23}, {62, 10, 82, 10, 82, 19, 62, 19}, {82, 13, 100, 13, 100, 17, 82, 17}, {22, 22, 31, 22, 28, 34, 19, 34}, {38, 22, 60, 22, 60, 39, 38, 39}, {76, 18, 80, 18, 87, 37, 83, 37}});
	}

// ======================================================================================================================================================

	private static void add(GunType type, int[][] parts) {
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
		GunRenderer.SHAPES.put(type, shape);
	}

	// The part of the full size that this one really uses
	public static Rectangle getBounds(GunType type) {
		return GunRenderer.SHAPES.get(type).getBounds();
	}

	// x and y: top left corner, scale: 1 for the full size
	public static void render(Graphics2D g, GunType type, Color color, double x, double y, double scale) {
		AffineTransform transform = AffineTransform.getTranslateInstance(x, y);
		transform.scale(scale, scale);
		Area shape = GunRenderer.SHAPES.get(type).createTransformedArea(transform);
		Stroke oldStroke = g.getStroke();
		g.setColor(color);
		g.fill(shape);
		g.setColor(GunRenderer.BORDER_COLOR);
		g.setStroke(GunRenderer.BORDER_STROKE);
		g.draw(shape);
		g.setStroke(oldStroke);
	}
}
