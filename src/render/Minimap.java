package render;

import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.AlphaComposite;
import java.awt.RenderingHints;

import java.awt.geom.Point2D;
import java.awt.geom.AffineTransform;

import java.awt.image.BufferedImage;

import game.GridMap;
import game.FieldOfView;

// The whole map with one small square per tile: only the walls, the equipment area, the player and what it can see
public class Minimap {
	private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 160);
	private static final Color WALL_COLOR = new Color(190, 190, 190);
	// Same color as on the ground, but not translucent
	public static final Color EQUIPMENT_COLOR = new Color(46, 160, 140);
	private static final Color VIEW_COLOR = new Color(255, 255, 255, 80);
	private static final int MIN_PLAYER_SIZE = 5;
	private static final Color DEATH_COLOR = new Color(255, 70, 70);
	// Half of its side
	private static final int DEATH_SIZE = 4;
	private static final Stroke DEATH_STROKE = new BasicStroke(2);
	private static final Stroke DEATH_BORDER_STROKE = new BasicStroke(4);

	private final GridMap map;
	// One pixel per tile
	private final BufferedImage ground;
	// Not used when the view is smooth
	private final BufferedImage view;
	private final boolean isSmooth;

	// isSmooth: false to show the view tile by tile
	public Minimap(GridMap map, boolean isSmooth) {
		this.map = map;
		this.isSmooth = isSmooth;
		this.ground = new BufferedImage(map.getWidth(), map.getHeight(), BufferedImage.TYPE_INT_ARGB);
		this.view = new BufferedImage(map.getWidth(), map.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for(int x = 0; x < map.getWidth(); x++) {
			for(int y = 0; y < map.getHeight(); y++) {
				Color floorColor = map.isEquipment(x, y) ? Minimap.EQUIPMENT_COLOR : Minimap.BACKGROUND_COLOR;
				this.ground.setRGB(x, y, (map.isWall(x, y) ? Minimap.WALL_COLOR : floorColor).getRGB());
			}
		}
	}

// ======================================================================================================================================================

	// Whole pixels for each tile, as big as possible inside a square of this size
	public int getScale(int size) {
		return Math.max(1, size / Math.max(this.map.getWidth(), this.map.getHeight()));
	}

	// A cross where the player died, in world pixels. Called after render, with the same values
	public void renderDeath(Graphics2D g, int left, int top, int scale, Point2D death) {
		int size = Minimap.DEATH_SIZE;
		// The whole cross stays inside
		int x = left + Math.max(size, Math.min(this.map.getWidth() * scale - size - 1, (int) (death.getX() / this.map.getTileSize() * scale)));
		int y = top + Math.max(size, Math.min(this.map.getHeight() * scale - size - 1, (int) (death.getY() / this.map.getTileSize() * scale)));
		Stroke oldStroke = g.getStroke();
		for(boolean isBorder: new boolean[] {true, false}) {
			g.setColor(isBorder ? Color.BLACK : Minimap.DEATH_COLOR);
			g.setStroke(isBorder ? Minimap.DEATH_BORDER_STROKE : Minimap.DEATH_STROKE);
			g.drawLine(x - size, y - size, x + size, y + size);
			g.drawLine(x - size, y + size, x + size, y - size);
		}
		g.setStroke(oldStroke);
	}

	// left and top: on the screen, scale: see getScale, x and y: of the player, in world pixels
	public void render(Graphics2D g, int left, int top, int scale, FieldOfView seen, double x, double y, Color playerColor) {
		int width = this.map.getWidth() * scale;
		int height = this.map.getHeight() * scale;
		g.drawImage(this.ground, left, top, width, height, null);
		if(this.isSmooth) {
			this.renderSmoothView(g, left, top, scale, seen);
		} else {
			this.updateView(seen);
			g.drawImage(this.view, left, top, width, height, null);
		}
		int size = Math.max(Minimap.MIN_PLAYER_SIZE, scale);
		int playerX = left + (int) Math.floor(x / this.map.getTileSize() * scale) - size / 2;
		int playerY = top + (int) Math.floor(y / this.map.getTileSize() * scale) - size / 2;
		g.setColor(Color.BLACK);
		g.fillRect(playerX - 1, playerY - 1, size + 2, size + 2);
		g.setColor(playerColor);
		g.fillRect(playerX, playerY, size, size);
	}

	// The exact view, with the pixels of the screen
	private void renderSmoothView(Graphics2D g, int left, int top, int scale, FieldOfView seen) {
		AffineTransform transform = AffineTransform.getTranslateInstance(left, top);
		double pixelScale = (double) scale / this.map.getTileSize();
		transform.scale(pixelScale, pixelScale);
		Graphics2D viewG = (Graphics2D) g.create();
		viewG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		// Without it, the sides jump from a pixel to the next one while the player turns
		viewG.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		viewG.setColor(Minimap.VIEW_COLOR);
		viewG.fill(transform.createTransformedShape(seen.getShape()));
		viewG.dispose();
	}

	// Without smoothing: each tile is seen or not
	private void updateView(FieldOfView seen) {
		Graphics2D g = this.view.createGraphics();
		g.setComposite(AlphaComposite.Clear);
		g.fillRect(0, 0, this.view.getWidth(), this.view.getHeight());
		g.setComposite(AlphaComposite.Src);
		g.scale(1.0 / this.map.getTileSize(), 1.0 / this.map.getTileSize());
		g.setColor(Minimap.VIEW_COLOR);
		g.fill(seen.getShape());
		g.dispose();
	}
}
