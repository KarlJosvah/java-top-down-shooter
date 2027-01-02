package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.Font;
import java.awt.Rectangle;

import java.awt.event.KeyEvent;

import org.junit.Before;
import org.junit.Test;

import config.Controls;
import config.PlayerConfig;

public class PauseMenuTest {
	private final PauseMenu menu = new PauseMenu(new Font(Font.SANS_SERIF, Font.BOLD, 32), new Controls(new PlayerConfig()), "", "", false, true);

	@Before
	public void open() {
		this.menu.update(640, 360, true);
		this.menu.setOpen(true);
	}

	private PauseMenu.Choice click(PauseMenu.Choice choice) {
		Rectangle bounds = this.menu.getBounds(choice);
		return this.menu.click((int) bounds.getCenterX(), (int) bounds.getCenterY());
	}

	@Test
	public void keysGoAround() {
		assertEquals(PauseMenu.Choice.RESUME, this.menu.press(KeyEvent.VK_ENTER));
		this.menu.press(KeyEvent.VK_UP);
		assertEquals(PauseMenu.Choice.QUIT, this.menu.press(KeyEvent.VK_ENTER));
		this.menu.press(KeyEvent.VK_DOWN);
		this.menu.press(KeyEvent.VK_DOWN);
		assertEquals(PauseMenu.Choice.RESPAWN, this.menu.press(KeyEvent.VK_ENTER));
		assertEquals(PauseMenu.Choice.RESUME, this.menu.press(KeyEvent.VK_ESCAPE));
		assertEquals(null, this.menu.press(KeyEvent.VK_A));
	}

	@Test
	public void controlsShowTheKeysOfThePlayer() {
		String text = "";
		for(String[] row: this.menu.getControls()) {
			text += row[0] + "=" + row[1] + ";";
		}
		assertTrue(text, text.startsWith("W / Up=Move up;"));
		for(String row: new String[] {"Scroll=Switch gun;", "Ctrl + scroll=Zoom, with a scope;", "Ctrl + Q=Drop what is selected;", "1 2 3 4 5 6=Stored bonus / malus;", "/=Command line;", "Esc=This menu;"}) {
			assertTrue(row, text.contains(row));
		}
		// Two columns of 11 lines: more would not fit in the smallest window
		assertEquals(21, this.menu.getControls().length);
	}

	@Test
	public void mouseChoosesToo() {
		assertEquals(PauseMenu.Choice.RESUME, this.click(PauseMenu.Choice.RESUME));
		assertEquals(PauseMenu.Choice.QUIT, this.click(PauseMenu.Choice.QUIT));
		assertEquals(null, this.menu.click(5, 5));
		Rectangle bounds = this.menu.getBounds(PauseMenu.Choice.RESPAWN);
		this.menu.moveCursor(bounds.x + 1, bounds.y + 1);
		assertEquals(PauseMenu.Choice.RESPAWN, this.menu.press(KeyEvent.VK_ENTER));
	}

	@Test
	public void resetAsksForAConfirmation() {
		assertEquals("Reset my stats", this.menu.getTitle(PauseMenu.Choice.RESET));
		assertEquals(null, this.click(PauseMenu.Choice.RESET));
		assertEquals("Are you sure?", this.menu.getTitle(PauseMenu.Choice.RESET));
		// Another choice cancels it
		this.menu.press(KeyEvent.VK_UP);
		this.menu.press(KeyEvent.VK_DOWN);
		assertEquals("Reset my stats", this.menu.getTitle(PauseMenu.Choice.RESET));
		assertEquals(null, this.menu.press(KeyEvent.VK_ENTER));
		assertEquals(PauseMenu.Choice.RESET, this.menu.press(KeyEvent.VK_ENTER));
		// Also closing the menu
		this.menu.setOpen(true);
		assertEquals(null, this.click(PauseMenu.Choice.RESET));

		PauseMenu forbidden = new PauseMenu(new Font(Font.SANS_SERIF, Font.BOLD, 32), new Controls(new PlayerConfig()), "", "", false, false);
		forbidden.update(640, 360, true);
		Rectangle bounds = forbidden.getBounds(PauseMenu.Choice.RESET);
		for(int i = 0; i < 3; i++) {
			assertEquals(null, forbidden.click((int) bounds.getCenterX(), (int) bounds.getCenterY()));
		}
	}

	@Test
	public void everythingFitsInTheSmallestWindow() {
		PauseMenu host = this.createHostMenu();
		assertEquals(PauseMenu.Choice.values().length, host.getChoices().size());
		for(PauseMenu.Choice choice: host.getChoices()) {
			assertTrue(new Rectangle(0, 0, 640, 360).contains(host.getBounds(choice)));
		}
	}

	private PauseMenu createHostMenu() {
		PauseMenu result = new PauseMenu(new Font(Font.SANS_SERIF, Font.BOLD, 32), new Controls(new PlayerConfig()), "", "", true, true);
		result.update(640, 360, true);
		result.setOpen(true);
		return result;
	}

	@Test
	public void hostHasTwoResets() {
		assertFalse(this.menu.getChoices().contains(PauseMenu.Choice.RESET_ALL));
		PauseMenu host = this.createHostMenu();
		for(int i = 0; i < 4; i++) {
			host.press(KeyEvent.VK_DOWN);
		}
		assertEquals(null, host.press(KeyEvent.VK_ENTER));
		assertEquals("Are you sure?", host.getTitle(PauseMenu.Choice.RESET));
		assertEquals("Reset everyone's stats", host.getTitle(PauseMenu.Choice.RESET_ALL));
		// The confirmation of one is not for the other
		host.press(KeyEvent.VK_DOWN);
		assertEquals(null, host.press(KeyEvent.VK_ENTER));
		assertEquals("Reset my stats", host.getTitle(PauseMenu.Choice.RESET));
		assertEquals(PauseMenu.Choice.RESET_ALL, host.press(KeyEvent.VK_ENTER));
	}

	@Test
	public void mouseFollowsTheSizeOfTheWindow() {
		// Everything is twice as big, and the middle of the lines stays in the middle of the screen
		this.menu.update(2560, 1440, true);
		Rectangle bounds = this.menu.getBounds(PauseMenu.Choice.QUIT);
		assertEquals(PauseMenu.Choice.QUIT, this.menu.click(1280, (int) bounds.getCenterY() * 2));
		assertEquals(null, this.menu.click(1280, 5));
	}

	@Test
	public void deadPlayerCannotRespawn() {
		this.menu.update(640, 360, false);
		assertEquals(null, this.click(PauseMenu.Choice.RESPAWN));
		assertEquals(PauseMenu.Choice.QUIT, this.click(PauseMenu.Choice.QUIT));
	}

	@Test
	public void controlsGoBackToTheMenu() {
		assertEquals(null, this.click(PauseMenu.Choice.CONTROLS));
		assertTrue(this.menu.areControlsShown());
		assertEquals(null, this.menu.press(KeyEvent.VK_ESCAPE));
		assertFalse(this.menu.areControlsShown());
		assertEquals(null, this.click(PauseMenu.Choice.CONTROLS));
		// Nothing behind them is chosen
		assertEquals(null, this.click(PauseMenu.Choice.QUIT));
		assertFalse(this.menu.areControlsShown());
		assertTrue(this.menu.isOpen());
	}
}
