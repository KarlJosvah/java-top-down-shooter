package root.gamestate;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.event.KeyEvent;

import org.junit.Test;

public class GameStateHandlerTest {
	private static class FakeState extends NewState {
		private int nbKeyPressed = 0;
		private int nbClosed = 0;
		private String cursor = "";

		@Override
		public void mouseMoved(int x, int y) {
			this.cursor = x + ", " + y;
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
	private final GameStateHandler handler = new GameStateHandler(null, this.first);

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
	public void statesAreClosedOnce() {
		this.handler.changeState(this.second);
		this.handler.closeState();
		this.handler.closeState();

		assertEquals(1, this.first.nbClosed);
		assertEquals(1, this.second.nbClosed);
	}
}
