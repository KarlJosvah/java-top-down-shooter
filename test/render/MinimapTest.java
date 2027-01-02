package render;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.util.Set;
import java.util.Arrays;
import java.util.HashSet;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.image.BufferedImage;

import org.junit.Test;

import config.MatchConfig;

import game.GridMap;
import game.MapFile;
import game.FieldOfView;

import net.TrainingClient;

public class MinimapTest {
	// 20 x 10 tiles of 40 pixels, with only the walls around, and a destructible
	private final GridMap map = GridMap.fromBytes(20, 10, 40, new byte[25]);

	private static int getRed(BufferedImage image, int tileX, int tileY) {
		return new Color(image.getRGB(tileX * 4 + 2, tileY * 4 + 2)).getRed();
	}

	@Test
	public void scaleIsWhole() {
		Minimap minimap = new Minimap(this.map, true);
		assertEquals(8, minimap.getScale(160));
		assertEquals(7, minimap.getScale(159));
		assertEquals(1, minimap.getScale(5));
	}

	// How much red there can be in the pixels, without the player, which hides the start of the view
	private Set<Integer> getColors(boolean isSmooth) {
		BufferedImage image = new BufferedImage(80, 40, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		new Minimap(this.map, isSmooth).render(g, 0, 0, 4, new FieldOfView(this.map, 420, 200, 0.3, 60, 200), 420, 200, Color.BLACK);
		g.dispose();
		Set<Integer> result = new HashSet<Integer>();
		for(int x = 0; x < 80; x++) {
			for(int y = 0; y < 40; y++) {
				result.add(new Color(image.getRGB(x, y)).getRed());
			}
		}
		return result;
	}

	@Test
	public void onlySmoothViewHasSoftSides() {
		// Floor, view and wall
		assertEquals(new HashSet<Integer>(Arrays.asList(0, 80, 190)), this.getColors(false));
		assertTrue(this.getColors(true).size() > 10);
	}

	@Test
	public void equipmentAreaIsShown() throws Exception {
		MatchConfig config = new MatchConfig();
		GridMap training = new TrainingClient(config, MapFile.load(config), 1, "Bob", 0).getMatch().getMap();
		BufferedImage image = new BufferedImage(training.getWidth(), training.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		// The player and its view are in the top left corner
		new Minimap(training, true).render(g, 0, 0, 1, new FieldOfView(training, 60, 60, Math.PI, 60, 40), 60, 60, Color.RED);
		g.dispose();
		int nbTiles = 0;
		for(int x = 0; x < training.getWidth(); x++) {
			for(int y = 0; y < training.getHeight(); y++) {
				boolean isShown = image.getRGB(x, y) == new Color(46, 160, 140).getRGB();
				assertEquals(training.isEquipment(x, y), isShown);
				nbTiles += isShown ? 1 : 0;
			}
		}
		assertTrue(nbTiles > 0);
	}

	@Test
	public void onlyWallsPlayerAndViewAreShown() {
		this.checkWhatIsShown(true);
		this.checkWhatIsShown(false);
	}

	private void checkWhatIsShown(boolean isSmooth) {
		this.map.setDestructible(5, 2, 100);
		BufferedImage image = new BufferedImage(80, 40, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		// In the middle, looking to the right
		Minimap minimap = new Minimap(this.map, isSmooth);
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
