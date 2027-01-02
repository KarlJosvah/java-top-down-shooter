package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class HudTest {
	// Middle of the tallest part of the line, which is the big dot
	private static double getZoomDot(double zoom) {
		BufferedImage image = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		Hud.renderZoom(g, zoom, 1.8, 5, 1280, 720);
		g.dispose();
		int tallest = 0;
		int first = 0;
		int last = 0;
		for(int x = 0; x < 1280; x++) {
			int height = 0;
			for(int y = 0; y < 720; y++) {
				height += (image.getRGB(x, y) & 0xFF) > 0 ? 1 : 0;
			}
			// As long as the life
			assertTrue(height == 0 || x >= 516 && x < 764);
			if(height > tallest) {
				tallest = height;
				first = x;
			}
			last = height == tallest ? x : last;
		}
		// White before the big dot, grey after it
		for(int x = 524; x < 756; x++) {
			int blue = image.getRGB(x, 604) & 0xFF;
			assertTrue(x < first ? blue == 255 : x <= last + Hud.ZOOM_HEIGHT || blue < 200);
		}
		return (first + last + 1) / 2.0;
	}

// ======================================================================================================================================================

	@Test
	public void bigDotFollowsTheZoom() {
		assertEquals(523, HudTest.getZoomDot(1), 1);
		assertEquals(640, HudTest.getZoomDot(1.4), 1);
		// Also between two steps
		assertEquals(523 + 234 * 0.625, HudTest.getZoomDot(1.5), 1);
		assertEquals(757, HudTest.getZoomDot(1.8), 1);
	}
}
