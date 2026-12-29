package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.RenderingHints;

import tools.Function;

import game.GridMap;

// Draws the map in world pixels: the caller moves and scales the graphics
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
		int width = map.getWidth() * size;
		int height = map.getHeight() * size;
		Stroke oldStroke = g.getStroke();

		g.setColor(MapRenderer.FLOOR_COLOR);
		g.fillRect(0, 0, width, height);
		g.setColor(MapRenderer.GRID_COLOR);
		g.setStroke(MapRenderer.GRID_STROKE);
		for(int x = 0; x <= width; x += size) {
			g.drawLine(x, 0, x, height);
		}
		for(int y = 0; y <= height; y += size) {
			g.drawLine(0, y, width, y);
		}

		// All the walls first, so that they do not cover the borders of the others.
		// With smooth edges, thin lines would show between the tiles when zoomed.
		Object oldAntialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.setColor(MapRenderer.WALL_COLOR);
		for(int x = 0; x < map.getWidth(); x++) {
			for(int y = 0; y < map.getHeight(); y++) {
				if(map.isWall(x, y)) {
					g.fillRect(x * size, y * size, size, size);
				}
			}
		}
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAntialiasing);
		g.setColor(MapRenderer.WALL_BORDER_COLOR);
		g.setStroke(MapRenderer.WALL_BORDER_STROKE);
		for(int x = 0; x < map.getWidth(); x++) {
			for(int y = 0; y < map.getHeight(); y++) {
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
