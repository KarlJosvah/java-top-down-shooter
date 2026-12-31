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

import net.TrainingClient;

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

	@Test
	public void lineHasTheOpacityOfThePlayer() throws Exception {
		assertEquals(0, this.getBrightness(0));
		assertEquals(127, this.getBrightness(50), 6);
		assertTrue(this.getBrightness(100) > 245);
		// As it always was
		assertEquals(200, this.getBrightness(new PlayerConfig().aimLineOpacity.get()), 6);
	}
}
