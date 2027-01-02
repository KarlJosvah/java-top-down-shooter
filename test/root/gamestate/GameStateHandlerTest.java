package root.gamestate;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.event.KeyEvent;

import org.junit.Test;

import config.PlayerConfig;

public class GameStateHandlerTest {
	private static class FakeState extends NewState {
		private int nbKeyPressed = 0;
		private int nbClosed = 0;
		private String cursor = "";
		private int nbClicks = 0;
		private String typed = "";
		private int nbScrolls = 0;
		private int nbCommandKeys = 0;
		private boolean isWriting = false;
		// Where a click goes, or null
		private GameState next = null;

		@Override
		public void mousePressed(int x, int y, int button) {
			this.nbClicks++;
			if(this.next != null) {
				this.changeState(this.next);
			}
		}

		@Override
		public void mouseMoved(int x, int y) {
			this.cursor = x + ", " + y;
		}

		@Override
		public void keyTyped(char keyChar) {
			this.typed += keyChar;
		}

		@Override
		public void mouseWheelMoved(int rotation) {
			this.nbScrolls++;
		}

		@Override
		protected boolean canOpenCommandLine() {
			return !this.isWriting;
		}

		@Override
		protected void commandLineUsed() {
			this.nbCommandKeys++;
		}

		@Override
		public void keyPressed(int keyCode) {
			this.nbKeyPressed++;
		}

		@Override
		public void closeState() {
			this.nbClosed++;
		}
	}

	private final FakeState first = new FakeState();
	private final FakeState second = new FakeState();
	private final PlayerConfig config = new PlayerConfig();
	private final GameStateHandler handler = new GameStateHandler(null, this.first) {
		@Override
		public PlayerConfig getPlayerConfig() {
			return GameStateHandlerTest.this.config;
		}
	};

// ======================================================================================================================================================

	@Test
	public void keysAreHeldUntilReleased() {
		this.handler.keyPressed(KeyEvent.VK_W);
		assertTrue(this.handler.isKeyDown(KeyEvent.VK_W));
		this.handler.keyReleased(KeyEvent.VK_W);
		assertFalse(this.handler.isKeyDown(KeyEvent.VK_W));
	}

	@Test
	public void releaseAllKeysReleasesThemAll() {
		this.handler.keyPressed(KeyEvent.VK_W);
		this.handler.keyPressed(KeyEvent.VK_CONTROL);
		this.handler.releaseAllKeys();

		assertFalse(this.handler.isKeyDown(KeyEvent.VK_W));
		assertFalse(this.handler.isKeyDown(KeyEvent.VK_CONTROL));
	}

	@Test
	public void keyHeldSinceThePreviousStateIsIgnoredUntilReleased() {
		this.handler.keyPressed(KeyEvent.VK_ENTER);
		this.handler.changeState(this.second);
		this.handler.keyPressed(KeyEvent.VK_ENTER);
		assertEquals(0, this.second.nbKeyPressed);
		assertTrue(this.handler.isKeyDown(KeyEvent.VK_ENTER));

		this.handler.keyReleased(KeyEvent.VK_ENTER);
		this.handler.keyPressed(KeyEvent.VK_ENTER);
		assertEquals(1, this.second.nbKeyPressed);
	}

	@Test
	public void otherKeysWorkInTheNewState() {
		this.handler.keyPressed(KeyEvent.VK_ENTER);
		this.handler.changeState(this.second);
		this.handler.keyPressed(KeyEvent.VK_W);

		assertEquals(1, this.second.nbKeyPressed);
	}

	@Test
	public void newStateKnowsWhereTheCursorIs() {
		this.handler.changeState(this.second);
		assertEquals("", this.second.cursor);
		this.handler.mouseMoved(1, 2);
		this.handler.mouseDragged(30, 40);
		this.handler.changeState(this.first);
		assertEquals("30, 40", this.first.cursor);
	}

	@Test
	public void doubleClickDoesNotGoThroughTwoStates() throws Exception {
		this.first.next = this.second;
		this.handler.mousePressed(1, 2, 1);
		this.handler.mouseReleased(1, 2, 1);
		this.handler.mousePressed(1, 2, 1);
		assertEquals(1, this.first.nbClicks);
		assertEquals(0, this.second.nbClicks);
		Thread.sleep(350);
		this.handler.mousePressed(1, 2, 1);
		assertEquals(1, this.second.nbClicks);
	}

	@Test
	public void stateGetsNothingWhileTheCommandLineIsOpen() {
		this.handler.keyTyped('a');
		this.handler.keyTyped('/');
		assertTrue(this.handler.isCommandLineOpen());
		assertEquals(1, this.first.nbCommandKeys);
		this.handler.keyTyped('b');
		this.handler.keyPressed(KeyEvent.VK_LEFT);
		this.handler.mousePressed(1, 2, 1);
		this.handler.mouseWheelMoved(1);
		assertEquals("a", this.first.typed);
		assertEquals(0, this.first.nbKeyPressed + this.first.nbClicks + this.first.nbScrolls);
		assertEquals(2, this.first.nbCommandKeys);
	}

	@Test
	public void keyThatClosesTheCommandLineIsIgnoredUntilReleased() {
		this.handler.keyTyped('/');
		this.handler.keyPressed(KeyEvent.VK_ENTER);
		assertFalse(this.handler.isCommandLineOpen());
		this.handler.keyPressed(KeyEvent.VK_ENTER);
		assertEquals(0, this.first.nbKeyPressed);
		this.handler.keyReleased(KeyEvent.VK_ENTER);
		this.handler.keyPressed(KeyEvent.VK_ENTER);
		assertEquals(1, this.first.nbKeyPressed);
	}

	@Test
	public void commandLineDoesNotOpenInANameField() {
		this.first.isWriting = true;
		this.handler.keyTyped('/');
		assertFalse(this.handler.isCommandLineOpen());
		assertEquals("/", this.first.typed);
	}

	@Test
	public void statesAreClosedOnce() {
		this.handler.changeState(this.second);
		this.handler.closeState();
		this.handler.closeState();

		assertEquals(1, this.first.nbClosed);
		assertEquals(1, this.second.nbClosed);
	}
}
