package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

import java.awt.image.BufferedImage;

import java.util.List;
import java.util.ArrayList;

import org.junit.Test;

public class MemoryTest {
	private static final double DELTA = 1E-6;
	private static final String KEY = "a";

	private final Memory memory = new Memory();
	private final List<Memory.Thing> things = new ArrayList<Memory.Thing>();
	// Where the last picture was drawn
	private double drawnX = -1;
	// The player sees from 0 to 100
	private double viewLeft = 0;

	private void place(double x, boolean canMove, boolean isAlwaysSeen) {
		this.things.clear();
		this.things.add(new Memory.Thing(MemoryTest.KEY, x, 50, 20, canMove, isAlwaysSeen, g -> this.drawnX = x));
	}

	private void tick(double seconds) {
		Path2D view = new Path2D.Double(new Rectangle2D.Double(this.viewLeft, 0, 100, 100));
		this.memory.tick(seconds, view, this.things, 1.5, 0.5);
	}

	private double getOpacity() {
		return this.memory.getOpacity(MemoryTest.KEY);
	}

// ======================================================================================================================================================

	@Test
	public void pictureStaysThenFadesOut() {
		this.place(50, true, false);
		this.tick(0.1);
		this.viewLeft = 200;
		this.things.clear();
		this.tick(1.4);
		assertEquals(1, this.getOpacity(), MemoryTest.DELTA);
		this.tick(0.35);
		assertEquals(0.5, this.getOpacity(), MemoryTest.DELTA);
		this.tick(0.3);
		assertTrue(this.memory.isEmpty());
	}

	@Test
	public void pictureDoesNotMove() {
		this.place(50, true, false);
		this.tick(0.1);
		this.viewLeft = 200;
		// Still known by the game, but not seen
		this.place(130, true, false);
		this.tick(0.1);
		this.memory.render(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB).createGraphics(), 0.5);
		assertEquals(50, this.drawnX, 0);
	}

	@Test
	public void whatWasNeverSeenIsNotRemembered() {
		this.place(150, true, false);
		this.tick(0.1);
		assertTrue(this.memory.isEmpty());
		// Only a small part of it
		this.place(105, true, false);
		this.tick(0.1);
		assertTrue(this.memory.isEmpty());
	}

	@Test
	public void seeingThePlaceRemovesThePicture() {
		for(boolean canMove: new boolean[] {true, false}) {
			this.viewLeft = 0;
			this.place(50, canMove, false);
			this.tick(0.1);
			this.viewLeft = 200;
			this.things.clear();
			this.tick(0.1);
			assertEquals(1, this.getOpacity(), 0);
			this.viewLeft = 0;
			this.tick(0.1);
			assertTrue(this.memory.isEmpty());
		}
	}

	@Test
	public void playerWhoWalksOutOfTheViewIsRemembered() {
		for(double x = 80; x <= 120; x += 3) {
			this.place(x, true, false);
			this.tick(0.01);
		}
		// At the last moment when it was clearly seen
		assertEquals(1, this.getOpacity(), 0);
		this.memory.render(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB).createGraphics(), 1);
		assertEquals(98, this.drawnX, 0);
	}

	@Test
	public void pictureIsHiddenWhileAPartOfThePlayerIsSeen() {
		this.place(98, true, false);
		this.tick(0.01);
		this.place(104, true, false);
		this.tick(5);
		assertEquals(0, this.getOpacity(), 0);
		this.things.clear();
		this.tick(0.01);
		assertEquals(1, this.getOpacity(), 0);
		// Seen again, but far from there
		this.viewLeft = 200;
		this.place(305, true, false);
		this.tick(0.01);
		assertTrue(this.memory.isEmpty());
	}

	@Test
	public void hiddenPartOfAnItemStaysInTheDark() {
		this.place(95, false, false);
		this.tick(0.1);
		this.viewLeft = -10;
		this.tick(5);
		assertEquals(1, this.getOpacity(), 0);
	}

	@Test
	public void highlightedPlayerIsRememberedFromAnywhere() {
		this.place(500, true, true);
		this.tick(0.1);
		this.place(520, true, false);
		this.tick(0.1);
		assertEquals(1, this.getOpacity(), 0);
	}

	@Test
	public void killedPlayerIsForgotten() {
		this.place(50, true, false);
		this.tick(0.1);
		this.memory.forget(MemoryTest.KEY, 0.5);
		assertTrue(this.memory.isEmpty());
		// Still shown for a moment
		this.tick(0.1);
		assertTrue(this.memory.isEmpty());
		this.tick(0.5);
		this.tick(0.1);
		assertEquals(1, this.getOpacity(), 0);
	}

	@Test
	public void pictureIsTranslucent() {
		BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		this.things.add(new Memory.Thing(MemoryTest.KEY, 50, 50, 20, true, false, picture -> {
			picture.setColor(Color.WHITE);
			picture.fillRect(0, 0, 10, 10);
		}));
		this.tick(0.1);
		this.memory.render(g, 0.5);
		assertEquals(128, new Color(image.getRGB(5, 5)).getRed(), 1);
	}
}
