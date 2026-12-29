package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.BasicStroke;
import java.awt.RenderingHints;

import tools.Function;

import game.GridMap;

// Draws the map in world pixels: the caller moves and scales the graphics.
// Only what is inside the clip is drawn. Outside of the map, it is all wall.
public class MapRenderer {
	private static final Color FLOOR_COLOR = Function.getColorFromHex("#8B94A3");
	private static final Color GRID_COLOR = Function.getColorFromHex("#848D9D");
	private static final Color WALL_COLOR = Function.getColorFromHex("#3B4252");
	private static final Color WALL_BORDER_COLOR = Function.getColorFromHex("#222733");

	private static final Stroke GRID_STROKE = new BasicStroke(1);
	private static final Stroke WALL_BORDER_STROKE = new BasicStroke(3);

// ======================================================================================================================================================

	public static void render(Graphics2D g, GridMap map) {
		int size = map.getTileSize();
		Rectangle clip = g.getClipBounds();
		if(clip == null) {
			clip = new Rectangle(0, 0, map.getWidth() * size, map.getHeight() * size);
		}
		// Visible tiles, with one more on each side for the borders
		int firstX = Math.floorDiv(clip.x, size) - 1;
		int firstY = Math.floorDiv(clip.y, size) - 1;
		int lastX = Math.floorDiv(clip.x + clip.width, size) + 1;
		int lastY = Math.floorDiv(clip.y + clip.height, size) + 1;
		Stroke oldStroke = g.getStroke();

		g.setColor(MapRenderer.FLOOR_COLOR);
		g.fill(clip);
		g.setColor(MapRenderer.GRID_COLOR);
		g.setStroke(MapRenderer.GRID_STROKE);
		for(int x = firstX; x <= lastX; x++) {
			g.drawLine(x * size, clip.y, x * size, clip.y + clip.height);
		}
		for(int y = firstY; y <= lastY; y++) {
			g.drawLine(clip.x, y * size, clip.x + clip.width, y * size);
		}

		// All the walls first, so that they do not cover the borders of the others.
		// With smooth edges, thin lines would show between the tiles when zoomed.
		Object oldAntialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setColor(MapRenderer.WALL_COLOR);
		for(int x = firstX; x <= lastX; x++) {
			for(int y = firstY; y <= lastY; y++) {
				if(map.isWall(x, y)) {
					g.fillRect(x * size, y * size, size, size);
				}
			}
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAntialiasing);
		g.setColor(MapRenderer.WALL_BORDER_COLOR);
		g.setStroke(MapRenderer.WALL_BORDER_STROKE);
		for(int x = firstX; x <= lastX; x++) {
			for(int y = firstY; y <= lastY; y++) {
				if(map.isWall(x, y)) {
					MapRenderer.renderBorders(g, map, x, y);
				}
			}
		}
		g.setStroke(oldStroke);
	}

	// Only the sides next to the floor, so that a wall looks like a single block
	private static void renderBorders(Graphics2D g, GridMap map, int x, int y) {
		int size = map.getTileSize();
		int left = x * size;
		int top = y * size;
		int right = left + size;
		int bottom = top + size;
		if(!map.isWall(x - 1, y)) {
			g.drawLine(left, top, left, bottom);
		}
		if(!map.isWall(x + 1, y)) {
			g.drawLine(right, top, right, bottom);
		}
		if(!map.isWall(x, y - 1)) {
			g.drawLine(left, top, right, top);
		}
		if(!map.isWall(x, y + 1)) {
			g.drawLine(left, bottom, right, bottom);
		}
	}
}
