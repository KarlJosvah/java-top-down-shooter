package render;

import static org.junit.Assert.assertEquals;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.image.BufferedImage;

import org.junit.Test;

import game.GridMap;
import game.FieldOfView;

public class MinimapTest {
	// 20 x 10 tiles of 40 pixels, with only the walls around, and a destructible
	private final GridMap map = GridMap.fromBytes(20, 10, 40, new byte[25]);

	private static int getRed(BufferedImage image, int tileX, int tileY) {
		return new Color(image.getRGB(tileX * 4 + 2, tileY * 4 + 2)).getRed();
	}

	@Test
	public void scaleIsWhole() {
		Minimap minimap = new Minimap(this.map);
		assertEquals(8, minimap.getScale(160));
		assertEquals(7, minimap.getScale(159));
		assertEquals(1, minimap.getScale(5));
	}

	@Test
	public void onlyWallsPlayerAndViewAreShown() {
		this.map.setDestructible(5, 2, 100);
		BufferedImage image = new BufferedImage(80, 40, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		// In the middle, looking to the right
		Minimap minimap = new Minimap(this.map);
		minimap.render(g, 0, 0, 4, new FieldOfView(this.map, 420, 200, Math.PI, 60, 200), 420, 200, Color.RED);
		// Only the last view is shown
		g.setColor(Color.BLACK);
		g.fillRect(0, 0, 80, 40);
		minimap.render(g, 0, 0, 4, new FieldOfView(this.map, 420, 200, 0, 60, 200), 420, 200, Color.RED);
		g.dispose();
		int wall = MinimapTest.getRed(image, 0, 0);
		int floor = MinimapTest.getRed(image, 5, 5);
		int seen = MinimapTest.getRed(image, 13, 5);
		assertEquals(190, wall);
		assertEquals(0, floor);
		assertEquals(80, seen);
		assertEquals(floor, MinimapTest.getRed(image, 5, 2));
		assertEquals(floor, MinimapTest.getRed(image, 17, 5));
		assertEquals(Color.RED.getRGB(), image.getRGB(42, 20));
	}
}
