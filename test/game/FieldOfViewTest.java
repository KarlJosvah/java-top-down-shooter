package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.geom.Path2D;

import java.util.Random;

import org.junit.Test;

import config.MatchConfig;

public class FieldOfViewTest {
	// 40 x 30 tiles of 40 pixels, empty inside
	private final GridMap map = new GridMap(40, 30, 40);

	private boolean sees(double angle, double width, double x, double y) {
		return new FieldOfView(this.map, 800, 600, angle, width, 500).getShape().contains(x, y);
	}

// ======================================================================================================================================================

	@Test
	public void onlyWhatIsInFrontIsSeen() {
		assertTrue(this.sees(0, 100, 1000, 600));
		assertFalse(this.sees(0, 100, 600, 600));
		assertFalse(this.sees(0, 100, 800, 800));
		assertTrue(this.sees(Math.PI / 2, 100, 800, 800));
		// Looking left, where the angles jump from 180 to -180 degrees
		assertTrue(this.sees(Math.PI, 100, 600, 650));
		assertTrue(this.sees(Math.PI, 100, 600, 550));
		// The sides are at 50 degrees
		assertTrue(this.sees(0, 100, 800 + 100 * Math.cos(Math.toRadians(49)), 600 + 100 * Math.sin(Math.toRadians(49))));
		assertFalse(this.sees(0, 100, 800 + 100 * Math.cos(Math.toRadians(51)), 600 + 100 * Math.sin(Math.toRadians(51))));
	}

	@Test
	public void viewStopsAtItsDistance() {
		assertTrue(this.sees(0, 100, 1299, 600));
		assertFalse(this.sees(0, 100, 1301, 600));
	}

	@Test
	public void viewCanBeAllAround() {
		for(int i = 0; i < 100; i++) {
			assertTrue(this.sees(1, 360, 800 + 490 * Math.cos(i), 600 + 490 * Math.sin(i)));
		}
	}

	@Test
	public void wallsHideWhatIsBehind() {
		this.map.addWall(25, 15);
		// In front of the wall, behind it, then beside it
		assertTrue(this.sees(0, 100, 990, 610));
		assertFalse(this.sees(0, 100, 1060, 620));
		assertFalse(this.sees(0, 100, 1250, 620));
		assertTrue(this.sees(0, 100, 1250, 590));
		assertTrue(this.sees(0, 100, 1060, 660));
	}

	@Test
	public void circleIsAllAround() {
		this.map.addWall(18, 14);
		for(double width: new double[] {20, 100, 300}) {
			Path2D view = new FieldOfView(this.map, true, 810, 610, 0, width, 500, 90).getShape();
			for(int i = 0; i < 360; i++) {
				double side = Math.abs(Math.IEEEremainder(i + 0.5, 360)) - width / 2;
				double toX = Math.cos(Math.toRadians(i + 0.5));
				double toY = Math.sin(Math.toRadians(i + 0.5));
				double free = this.map.cast(810, 610, toX, toY, 500, true).distance;
				for(int distance = 5; distance < 400; distance += 10) {
					if(Math.abs(free - distance) > 1) {
						assertEquals(width + " " + i + " " + distance, distance < free && (side < 0 || distance < 90), view.contains(810 + toX * distance, 610 + toY * distance));
					}
				}
			}
		}
	}

	@Test
	public void circleCanBeLargerThanTheView() {
		Path2D view = new FieldOfView(this.map, true, 800, 600, 0, 100, 50, 90).getShape();
		assertTrue(view.contains(885, 600) && view.contains(715, 600));
		assertFalse(view.contains(895, 600));
	}

	// Compared with a straight line to each point
	@Test
	public void viewIsRightOnRandomMaps() {
		Random random = new Random(1);
		int nbSeen = 0;
		int nbHidden = 0;
		for(int seed = 0; seed < 60; seed++) {
			GridMap randomMap = new Match(new MatchConfig(), MapSize.SMALL, seed).getMap();
			double x = 0;
			double y = 0;
			do {
				x = random.nextDouble() * 1600;
				y = random.nextDouble() * 1200;
			} while(randomMap.isBlocked((int) (x / 40), (int) (y / 40)));
			double angle = random.nextDouble() * 10 - 5;
			double circleRadius = seed % 2 * 300;
			double width = seed % 5 == 0 ? 360 : 20 + random.nextInt(320);
			FieldOfView view = new FieldOfView(randomMap, true, x, y, angle, width, 600, circleRadius);
			for(int i = 0; i < 1000; i++) {
				double toX = random.nextDouble() * 1600 - x;
				double toY = random.nextDouble() * 1200 - y;
				double distance = Math.hypot(toX, toY);
				double free = randomMap.cast(x, y, toX / distance, toY / distance, 5000, true).distance;
				double side = Math.abs(Math.IEEEremainder(Math.atan2(toY, toX) - angle, Math.PI * 2)) - Math.toRadians(width / 2);
				// Too close to the limit to be sure
				if(Math.abs(free - distance) < 0.5 || Math.abs(distance - 600) < 0.5 || Math.abs(distance - circleRadius) < 0.5 || Math.abs(side) < 0.001) {
					continue;
				}
				boolean isSeen = distance < free && (distance < 600 && side < 0 || distance < circleRadius);
				// Just beside a corner, the limit is only exact to a small part of a pixel
				if(view.getShape().contains(x + toX, y + toY) != isSeen) {
					assertTrue("seed " + seed, view.getShape().intersects(x + toX - 0.5, y + toY - 0.5, 1, 1) && !view.getShape().contains(x + toX - 0.5, y + toY - 0.5, 1, 1));
				}
				nbSeen += isSeen ? 1 : 0;
				nbHidden += isSeen ? 0 : 1;
			}
		}
		assertTrue(nbSeen + " " + nbHidden, nbSeen > 3000 && nbHidden > 3000);
	}

	@Test
	public void settingsHaveUsefulLimits() {
		MatchConfig config = new MatchConfig();
		// A gun must not shoot farther than its player sees
		assertTrue(config.fovDistance.get() >= config.pistol.range.get());
		assertEquals(100, config.fovAngle.get(), 0);
	}
}
