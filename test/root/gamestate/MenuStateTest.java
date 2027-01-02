package root.gamestate;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.Graphics2D;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import java.awt.image.BufferedImage;

import org.junit.Before;
import org.junit.Test;

public class MenuStateTest {
	private static final int FIRST_Y = 100;

	private static class FakeMenu extends MenuState {
		private String chosen = "";
		private int nbEscapes = 0;
		private final boolean hasBack;

		private FakeMenu(boolean hasBack) {
			super("Title", "One", "Two");
			this.hasBack = hasBack;
		}

		@Override
		public void render(Graphics2D g, int renderWidth, int renderHeight) {
			this.renderOptions(g, renderWidth / 2, MenuStateTest.FIRST_Y);
			if(this.hasBack) {
				this.renderBack(g);
			}
		}

		@Override
		protected void optionSelected(String option) {
			this.chosen += option + ";";
		}

		@Override
		protected void escapePressed() {
			this.nbEscapes++;
		}
	}

	private final FakeMenu menu = new FakeMenu(true);
	private final Graphics2D graphics = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB).createGraphics();
	private int secondY = 0;

	@Before
	public void findTheSecondOption() {
		this.secondY = MenuStateTest.FIRST_Y + this.graphics.getFontMetrics().getHeight() - 2;
	}

// ======================================================================================================================================================

	@Test
	public void mouseSelectsAndChooses() {
		this.menu.render(this.graphics, 640, 360);
		this.menu.mouseMoved(320, this.secondY);
		assertTrue(this.menu.isSelected("Two"));
		assertEquals("", this.menu.chosen);
		// Outside of the options, the last one stays
		this.menu.mouseMoved(5, 300);
		assertTrue(this.menu.isSelected("Two"));
		this.menu.mousePressed(5, 300, MouseEvent.BUTTON1);
		this.menu.mousePressed(320, this.secondY, MouseEvent.BUTTON3);
		assertEquals("", this.menu.chosen);
		this.menu.mousePressed(320, MenuStateTest.FIRST_Y - 2, MouseEvent.BUTTON1);
		assertEquals("One;", this.menu.chosen);
		assertTrue(this.menu.isSelected("One"));
	}

	@Test
	public void keysStillWorkWithTheCursorOnAnOption() {
		this.menu.render(this.graphics, 640, 360);
		this.menu.mouseMoved(320, this.secondY);
		this.menu.keyPressed(KeyEvent.VK_UP);
		this.menu.render(this.graphics, 640, 360);
		assertTrue(this.menu.isSelected("One"));
		this.menu.keyPressed(KeyEvent.VK_ENTER);
		assertEquals("One;", this.menu.chosen);
	}

	@Test
	public void nothingIsChosenBeforeTheFirstFrame() {
		this.menu.mouseMoved(320, this.secondY);
		this.menu.mousePressed(320, this.secondY, MouseEvent.BUTTON1);
		assertFalse(this.menu.isSelected("Two"));
		assertEquals("", this.menu.chosen);
	}

	@Test
	public void backIsLikeEscape() {
		this.menu.render(this.graphics, 640, 360);
		this.menu.mousePressed(20, 20, MouseEvent.BUTTON1);
		assertEquals(1, this.menu.nbEscapes);
		// The back button of the mouse, from anywhere. Not the forward one.
		this.menu.mousePressed(320, this.secondY, 4);
		assertEquals(2, this.menu.nbEscapes);
		this.menu.mousePressed(320, this.secondY, 5);
		assertEquals(2, this.menu.nbEscapes);
		assertEquals("", this.menu.chosen);
		// Only where it is drawn
		FakeMenu other = new FakeMenu(false);
		other.render(this.graphics, 640, 360);
		other.mousePressed(20, 20, MouseEvent.BUTTON1);
		other.mousePressed(20, 20, 4);
		assertEquals(0, other.nbEscapes);
	}
}
