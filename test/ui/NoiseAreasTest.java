package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import java.awt.image.BufferedImage;

import org.junit.Test;

import config.ThrowableType;

import game.Noise;
import game.Weapon;

public class NoiseAreasTest {
	private static final double DELTA = 1E-6;

	private final NoiseAreas areas = new NoiseAreas(1, 40, true);
	// The player sees from 0 to 100
	private final Path2D view = new Path2D.Double(new Rectangle2D.Double(0, 0, 100, 100));

	// realPlace: or null
	private void hear(int areaNumber, double x, Point2D realPlace, boolean isHighlighted) {
		this.areas.add(new Noise(areaNumber, Noise.Kind.DODGE, null, 1, x, 50, realPlace, isHighlighted, false), this.view);
	}

// ======================================================================================================================================================

	@Test
	public void areaFadesOut() {
		this.hear(1, 200, null, false);
		assertEquals(1, this.areas.getOpacity(1), NoiseAreasTest.DELTA);
		this.areas.tick(0.25);
		assertEquals(0.75, this.areas.getOpacity(1), NoiseAreasTest.DELTA);
		this.areas.tick(0.8);
		assertTrue(this.areas.isEmpty());
	}

	@Test
	public void nextNoiseRefreshesTheSameArea() {
		this.hear(1, 200, null, false);
		this.areas.tick(0.5);
		this.hear(1, 220, null, false);
		this.hear(2, 300, null, false);
		assertEquals(1, this.areas.getOpacity(1), NoiseAreasTest.DELTA);
		assertEquals(1, this.areas.getOpacity(2), NoiseAreasTest.DELTA);
		// Only at its new place
		assertEquals(0, this.getRed(165));
		assertTrue(this.getRed(220) > 100);
	}

	@Test
	public void whatIsSeenHasNoArea() {
		this.hear(1, 200, null, false);
		this.hear(1, 60, new Point2D.Double(50, 50), false);
		assertTrue(this.areas.isEmpty());
		// Seen through everything
		this.hear(1, 200, new Point2D.Double(210, 50), true);
		assertTrue(this.areas.isEmpty());
		// The host tells it, but the screen does not show it
		this.hear(1, 200, new Point2D.Double(110, 50), false);
		assertEquals(1, this.areas.getOpacity(1), NoiseAreasTest.DELTA);
	}

	@Test
	public void ownNoisesHaveNoArea() {
		this.areas.add(new Noise(0, Noise.Kind.DODGE, null, 1, 200, 50, null, false, true), this.view);
		assertTrue(this.areas.isEmpty());
		// But its hidden mine has one, if the host allows it
		Noise mine = new Noise(1, Noise.Kind.BLAST, Weapon.get(ThrowableType.MINE), 1, 200, 50, null, false, true);
		this.areas.add(mine, this.view);
		assertEquals(1, this.areas.getOpacity(1), NoiseAreasTest.DELTA);
		NoiseAreas without = new NoiseAreas(1, 40, false);
		without.add(mine, this.view);
		assertTrue(without.isEmpty());
		// The same noise of someone else
		without.add(new Noise(1, Noise.Kind.BLAST, Weapon.get(ThrowableType.MINE), 1, 200, 50, null, false, false), this.view);
		assertEquals(1, without.getOpacity(1), NoiseAreasTest.DELTA);
	}

	@Test
	public void areasCanBeDisabled() {
		NoiseAreas none = new NoiseAreas(0, 40, true);
		none.add(new Noise(1, Noise.Kind.DODGE, null, 1, 200, 50, null, false, false), this.view);
		assertTrue(none.isEmpty());
	}

	@Test
	public void areaIsTheSameEverywhereButOnItsBorder() {
		this.hear(1, 200, null, false);
		// Nothing shows that its center is special
		assertEquals(this.getRed(200), this.getRed(225), 1);
		assertTrue(this.getRed(236) < this.getRed(200));
		assertEquals(0, this.getRed(245));
	}

	private int getRed(int x) {
		BufferedImage image = new BufferedImage(400, 100, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		this.areas.render(g, Color.RED, 0.5);
		g.dispose();
		return new Color(image.getRGB(x, 50)).getRed();
	}
}
