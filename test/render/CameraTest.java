package render;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.geom.Point2D;

import org.junit.Test;

import config.MatchConfig;

public class CameraTest {
	private static final double TICK = 0.01;
	private static final double DELTA = 1E-6;
	private static final double PLAYER_X = 1000;
	private static final double PLAYER_Y = 700;

	private final MatchConfig config = new MatchConfig();
	private final Camera camera = new Camera(this.config);

	private void look(double cursorX, double cursorY, int width, int height, double range, int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.camera.tick(CameraTest.TICK, cursorX, cursorY, width, height, range, 1);
		}
	}

	// Where the player is on the screen
	private Point2D getPlayer(int width, int height) {
		return this.camera.getTransform(CameraTest.PLAYER_X, CameraTest.PLAYER_Y, width, height, 1).transform(new Point2D.Double(CameraTest.PLAYER_X, CameraTest.PLAYER_Y), null);
	}

// ======================================================================================================================================================

	@Test
	public void playerIsCenteredWhenTheCursorIs() {
		this.look(640, 360, 1280, 720, 1000, 500);
		assertEquals(0, this.getPlayer(1280, 720).distance(640, 360), CameraTest.DELTA);
	}

	@Test
	public void cameraMovesTowardTheCursor() {
		this.look(840, 260, 1280, 720, 1000, 500);
		double ratio = this.config.cameraCursorPercentage.get() / 100;
		assertEquals(0, this.getPlayer(1280, 720).distance(640 - 200 * ratio, 360 + 100 * ratio), CameraTest.DELTA);
	}

	@Test
	public void gunRangeLimitsTheCamera() {
		this.look(1280, 720, 1280, 720, 200, 500);
		double expected = 200 * this.config.cameraRangePercentage.get() / 100;
		assertEquals(expected, this.getPlayer(1280, 720).distance(640, 360), CameraTest.DELTA);
	}

	@Test
	public void playerStaysOnTheScreen() {
		// Also with the cursor out of the window
		for(int[] cursor: new int[][] {{0, 0}, {1280, 720}, {-5000, 360}, {640, 9000}}) {
			this.look(cursor[0], cursor[1], 1280, 720, 100000, 500);
			Point2D player = this.getPlayer(1280, 720);
			assertTrue(player.toString(), player.getX() > 50 && player.getX() < 1230 && player.getY() > 50 && player.getY() < 670);
		}
	}

	@Test
	public void cameraDoesNotJump() {
		double last = 0;
		for(int i = 0; i < 100; i++) {
			this.look(1280, 360, 1280, 720, 1000, 1);
			double moved = this.getPlayer(1280, 720).distance(640, 360);
			assertTrue(moved > last && moved - last < 30);
			last = moved;
		}
	}

	@Test
	public void biggerScreensDoNotShowMore() throws Exception {
		for(int[] screen: new int[][] {{1280, 720}, {1920, 1080}, {3840, 2160}, {640, 360}, {1024, 768}, {3440, 1440}}) {
			Point2D size = this.camera.getTransform(0, 0, screen[0], screen[1], 1).createInverse().deltaTransform(new Point2D.Double(screen[0], screen[1]), null);
			assertTrue(size.toString(), size.getX() <= 1280 + CameraTest.DELTA && size.getY() <= 720 + CameraTest.DELTA);
			assertTrue(size.toString(), size.getX() >= 1280 - CameraTest.DELTA || size.getY() >= 720 - CameraTest.DELTA);
		}
	}

	@Test
	public void zoomShowsMoreOnEveryScreen() throws Exception {
		for(int i = 0; i < 500; i++) {
			this.camera.tick(CameraTest.TICK, 300, 200, 1280, 720, 1000, 1.8);
		}
		assertEquals(1.8, this.camera.getZoom(1), CameraTest.DELTA);
		for(int[] screen: new int[][] {{1280, 720}, {1920, 1080}, {640, 360}}) {
			Point2D size = this.camera.getTransform(0, 0, screen[0], screen[1], 1).createInverse().deltaTransform(new Point2D.Double(screen[0], screen[1]), null);
			assertEquals(1280 * 1.8, size.getX(), 1E-3);
			assertEquals(720 * 1.8, size.getY(), 1E-3);
		}
		// Still the opposite of the drawing, also during a change
		this.camera.tick(CameraTest.TICK, 300, 200, 1280, 720, 1000, 1);
		for(double progress: new double[] {0, 0.5, 1}) {
			Point2D world = this.camera.toWorld(300, 200, CameraTest.PLAYER_X, CameraTest.PLAYER_Y, 1280, 720, progress);
			Point2D point = this.camera.getTransform(CameraTest.PLAYER_X, CameraTest.PLAYER_Y, 1280, 720, progress).transform(world, null);
			assertEquals(0, point.distance(300, 200), CameraTest.DELTA);
		}
	}

	@Test
	public void screenToWorldIsTheOppositeOfTheDrawing() {
		this.look(1500, 100, 1920, 1080, 1000, 7);
		for(double progress: new double[] {0, 0.3, 1}) {
			Point2D world = this.camera.toWorld(300, 900, CameraTest.PLAYER_X, CameraTest.PLAYER_Y, 1920, 1080, progress);
			Point2D screen = this.camera.getTransform(CameraTest.PLAYER_X, CameraTest.PLAYER_Y, 1920, 1080, progress).transform(world, null);
			assertEquals(0, screen.distance(300, 900), CameraTest.DELTA);
		}
	}

	@Test
	public void cameraIsDrawnBetweenTwoTicks() {
		this.look(1280, 360, 1280, 720, 1000, 1);
		double before = this.camera.getTransform(0, 0, 1280, 720, 0).getTranslateX();
		double middle = this.camera.getTransform(0, 0, 1280, 720, 0.5).getTranslateX();
		double after = this.camera.getTransform(0, 0, 1280, 720, 1).getTranslateX();
		assertEquals(640, before, CameraTest.DELTA);
		assertTrue(after < before);
		assertEquals((before + after) / 2, middle, CameraTest.DELTA);
	}
}
