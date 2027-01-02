package render;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

import org.junit.Test;

import game.Player;
import game.MapFile;
import game.AimLine;
import game.GridMap;

import net.TrainingClient;

import config.GunType;
import config.MatchConfig;
import config.PlayerConfig;

public class AimRendererTest {
	// Brightness of the line on a black background, right after the player
	private int getBrightness(double opacity) throws Exception {
		MatchConfig config = new MatchConfig();
		TrainingClient client = new TrainingClient(config, MapFile.load(config), 1, "Bob", 0);
		Player player = client.getMatch().getPlayer();
		BufferedImage image = new BufferedImage(300, 40, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.translate(20 - player.getX(1), 20 - player.getY(1));
		AimRenderer.renderLine(g, player, new Point2D.Double(player.getX(1) + 270, player.getY(1)), opacity, 1);
		g.dispose();
		int result = 0;
		for(int x = 0; x < image.getWidth(); x++) {
			for(int y = 0; y < image.getHeight(); y++) {
				result = Math.max(result, new Color(image.getRGB(x, y)).getRed());
			}
		}
		return result;
	}

	// The pistol reaches 200 pixels here, and the line is 250 pixels long
	private int getRed(double farOpacity, int distance) throws Exception {
		MatchConfig config = new MatchConfig();
		TrainingClient client = new TrainingClient(config, MapFile.load(config), 1, "Bob", 0);
		Player player = client.getMatch().getPlayer();
		config.change(config.pistol.range, "200");
		GridMap map = client.getMatch().getMap();
		int tile = map.getTileSize();
		map.setDestructible((int) (player.getX() + 250) / tile, (int) player.getY() / tile, 50);
		AimLine line = AimLine.create(config, map, GunType.PISTOL, player.getX(), player.getY(), 0);
		assertTrue("" + line.length, line.fullLength == 200 && line.length > 205 && line.length < 260);
		BufferedImage image = new BufferedImage(400, 40, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		g.translate(20 - player.getX(1), 20 - player.getY(1));
		AimRenderer.renderAimingLine(g, player, 0, line, farOpacity, 1);
		g.dispose();
		int result = 0;
		for(int y = 0; y < image.getHeight(); y++) {
			result = Math.max(result, new Color(image.getRGB(20 + distance, y)).getRed());
		}
		return result;
	}

	@Test
	public void redLineIsFainterBeyondTheRange() throws Exception {
		assertEquals(210, this.getRed(25, 195), 6);
		assertEquals(53, this.getRed(25, 204), 6);
		assertEquals(0, this.getRed(0, 204));
		assertEquals(0, this.getRed(25, 300));
	}

	@Test
	public void lineHasTheOpacityOfThePlayer() throws Exception {
		assertEquals(0, this.getBrightness(0));
		assertEquals(127, this.getBrightness(50), 6);
		assertTrue(this.getBrightness(100) > 245);
		// As it always was
		assertEquals(200, this.getBrightness(new PlayerConfig().aimLineOpacity.get()), 6);
	}
}
