package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.BasicStroke;
import java.awt.RenderingHints;

import tools.Function;

import game.GridMap;
import game.FieldOfView;

// Draws the map in world pixels: the caller moves and scales the graphics.
// Only what is inside the clip is drawn. Outside of the map, it is all wall.
public class MapRenderer {
	private static final Color FLOOR_COLOR = Function.getColorFromHex("#8B94A3");
	private static final Color GRID_COLOR = Function.getColorFromHex("#848D9D");
	private static final Color EQUIPMENT_COLOR = new Color(46, 160, 140, 90);
	private static final Color EQUIPMENT_BORDER_COLOR = Function.getColorFromHex("#1F7F70");
	private static final Color WALL_COLOR = Function.getColorFromHex("#3B4252");
	private static final Color WALL_BORDER_COLOR = Function.getColorFromHex("#222733");

	private static final Color DESTRUCTIBLE_COLOR = Function.getColorFromHex("#B07B47");
	private static final Color DESTRUCTIBLE_BORDER_COLOR = Function.getColorFromHex("#5F3E1F");
	// In pixels, for a tile of 40
	private static final int DESTRUCTIBLE_SPACE = 2;
	// From side to side, one more at each third of the damage
	private static final double[][][] CRACKS = {
		{{0.05, 0.3}, {0.3, 0.42}, {0.42, 0.25}, {0.6, 0.05}},
		{{0.95, 0.45}, {0.7, 0.55}, {0.62, 0.8}, {0.45, 0.95}},
		{{0.05, 0.75}, {0.25, 0.65}, {0.5, 0.52}, {0.75, 0.3}, {0.95, 0.2}}
	};

	private static final int[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
	private static final Stroke GRID_STROKE = new BasicStroke(1);
	private static final Stroke WALL_BORDER_STROKE = new BasicStroke(3);
	private static final Stroke DESTRUCTIBLE_STROKE = new BasicStroke(2.5f);

// ======================================================================================================================================================

	// Without the destructibles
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

		MapRenderer.renderEquipment(g, map, firstX, firstY, lastX, lastY);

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

	// The equipment area, with a line around it
	private static void renderEquipment(Graphics2D g, GridMap map, int firstX, int firstY, int lastX, int lastY) {
		int size = map.getTileSize();
		g.setStroke(MapRenderer.WALL_BORDER_STROKE);
		for(int x = firstX; x <= lastX; x++) {
			for(int y = firstY; y <= lastY; y++) {
				if(!map.isEquipment(x, y)) {
					continue;
				}
				g.setColor(MapRenderer.EQUIPMENT_COLOR);
				g.fillRect(x * size, y * size, size, size);
				g.setColor(MapRenderer.EQUIPMENT_BORDER_COLOR);
				for(int[] side: MapRenderer.SIDES) {
					if(!map.isEquipment(x + side[0], y + side[1])) {
						// From one corner of this side to the other
						int left = x * size + (side[0] == 1 ? size : 0);
						int top = y * size + (side[1] == 1 ? size : 0);
						g.drawLine(left, top, left + (side[0] == 0 ? size : 0), top + (side[1] == 0 ? size : 0));
					}
				}
			}
		}
	}

	// view: null for all of them, else only those that the player sees. destructibleHp: of a new one
	public static void renderDestructibles(Graphics2D g, GridMap map, int destructibleHp, FieldOfView view) {
		int size = map.getTileSize();
		Rectangle clip = g.getClipBounds();
		Stroke oldStroke = g.getStroke();
		g.setStroke(MapRenderer.DESTRUCTIBLE_STROKE);
		for(int x = Math.floorDiv(clip.x, size); x <= Math.floorDiv(clip.x + clip.width, size); x++) {
			for(int y = Math.floorDiv(clip.y, size); y <= Math.floorDiv(clip.y + clip.height, size); y++) {
				int hp = map.getDestructibleHp(x, y);
				// The view stops at its side: it only touches it
				if(hp > 0 && (view == null || view.getShape().intersects(x * size - 1, y * size - 1, size + 2, size + 2))) {
					MapRenderer.renderDestructible(g, x * size, y * size, size, (double) hp / destructibleHp);
				}
			}
		}
		g.setStroke(oldStroke);
	}

	// A wooden box, with more cracks when it is damaged. health: from 0 to 1
	private static void renderDestructible(Graphics2D g, int left, int top, int size, double health) {
		int space = MapRenderer.DESTRUCTIBLE_SPACE * size / 40;
		int side = size - space * 2;
		g.setColor(MapRenderer.DESTRUCTIBLE_COLOR);
		g.fillRect(left + space, top + space, side, side);
		g.setColor(MapRenderer.DESTRUCTIBLE_BORDER_COLOR);
		g.drawRect(left + space, top + space, side, side);
		int nbCracks = (int) Math.ceil((1 - health) * MapRenderer.CRACKS.length);
		for(int i = 0; i < Math.min(nbCracks, MapRenderer.CRACKS.length); i++) {
			double[][] crack = MapRenderer.CRACKS[i];
			for(int j = 1; j < crack.length; j++) {
				g.drawLine((int) (left + crack[j - 1][0] * size), (int) (top + crack[j - 1][1] * size), (int) (left + crack[j][0] * size), (int) (top + crack[j][1] * size));
			}
		}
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
