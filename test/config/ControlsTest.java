package config;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.event.KeyEvent;

import java.nio.file.Path;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.BeforeClass;
import org.junit.rules.TemporaryFolder;

import tools.Log;

public class ControlsTest {
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	// The warnings of the invalid files are expected
	@BeforeClass
	public static void hideWarnings() {
		Log.setLevel(Log.LogLevel.ERROR);
	}

	private Controls load(String text) throws Exception {
		Path file = this.folder.getRoot().toPath().resolve("player.properties");
		Files.writeString(file, text);
		PlayerConfig config = new PlayerConfig();
		config.load(file);
		// What was added to the file must be readable too
		PlayerConfig again = new PlayerConfig();
		again.load(file);
		assertEquals(config.getValues(), again.getValues());
		return new Controls(config);
	}

	private static Control findKey(Controls controls, int keyCode, boolean isCtrlDown) {
		return controls.find(Binding.Type.KEY, keyCode, isCtrlDown);
	}

// ======================================================================================================================================================

	@Test
	public void defaultsAreTheUsualKeys() throws Exception {
		Controls controls = this.load("");
		assertEquals(Control.MOVE_UP, ControlsTest.findKey(controls, KeyEvent.VK_W, false));
		assertEquals(Control.MOVE_UP, ControlsTest.findKey(controls, KeyEvent.VK_UP, false));
		assertEquals(Control.STORED_3, ControlsTest.findKey(controls, KeyEvent.VK_NUMPAD3, false));
		assertEquals(Control.THROWABLE_2, controls.find(Binding.Type.BUTTON, 2, false));
		assertEquals(Control.SWITCH_GUN, controls.find(Binding.Type.WHEEL, Binding.WHEEL_UP, false));
		assertEquals(Control.ZOOM_IN, controls.find(Binding.Type.WHEEL, Binding.WHEEL_UP, true));
		assertEquals(Control.ZOOM_OUT, controls.find(Binding.Type.WHEEL, Binding.WHEEL_DOWN, true));
		assertEquals(null, ControlsTest.findKey(controls, KeyEvent.VK_ESCAPE, false));
	}

	@Test
	public void ctrlOnlyMattersWhenItIsUsed() throws Exception {
		Controls controls = this.load("");
		assertEquals(null, ControlsTest.findKey(controls, KeyEvent.VK_Q, false));
		assertEquals(Control.DROP, ControlsTest.findKey(controls, KeyEvent.VK_Q, true));
		// The player still walks and reloads with Ctrl
		assertEquals(Control.RELOAD, ControlsTest.findKey(controls, KeyEvent.VK_R, true));
		assertTrue(controls.isHeld(Control.MOVE_UP, true, binding -> binding.getCode() == KeyEvent.VK_W));
		// On a French keyboard: Q walks, Ctrl + Q drops
		controls = this.load("controls.move-left = Q");
		assertTrue(controls.isHeld(Control.MOVE_LEFT, false, binding -> binding.getCode() == KeyEvent.VK_Q));
		assertFalse(controls.isHeld(Control.MOVE_LEFT, true, binding -> binding.getCode() == KeyEvent.VK_Q));
		assertEquals(null, ControlsTest.findKey(controls, KeyEvent.VK_A, false));
	}

	@Test
	public void namesAreEasyToWrite() throws Exception {
		Controls controls = this.load("controls.dodge = shift,mouse_4\ncontrols.drop = Ctrl + x\ncontrols.reload = ctrl");
		assertEquals(Control.DODGE, ControlsTest.findKey(controls, KeyEvent.VK_SHIFT, false));
		assertEquals(Control.DODGE, controls.find(Binding.Type.BUTTON, 4, false));
		assertEquals(Control.DROP, ControlsTest.findKey(controls, KeyEvent.VK_X, true));
		assertEquals(Control.RELOAD, ControlsTest.findKey(controls, KeyEvent.VK_CONTROL, true));
		assertEquals("Shift / Mouse 4", controls.getTitle(Control.DODGE));
		assertEquals("Ctrl + X", controls.getTitle(Control.DROP));
	}

	@Test
	public void wrongKeysGoBackToTheDefault() throws Exception {
		for(String text: new String[] {"SPACEBAR", "", "R,", "ESCAPE", "F1", "CTRL+", "CTRL+CTRL+Q"}) {
			assertEquals(text, "Space", this.load("controls.dodge = " + text).getTitle(Control.DODGE));
		}
		// The wheel is never held
		assertEquals("W / Up", this.load("controls.move-up = WHEEL_UP").getTitle(Control.MOVE_UP));
	}

	@Test
	public void aKeyCannotDoTwoThings() throws Exception {
		Controls controls = this.load("controls.reload = F");
		assertEquals("R", controls.getTitle(Control.RELOAD));
		assertEquals("F", controls.getTitle(Control.PICK_UP));
		// Going back to a default can take the key of another one
		controls = this.load("controls.reload = X\ncontrols.pick-up = X\ncontrols.bag = R");
		assertEquals("R F B", controls.getTitle(Control.RELOAD) + " " + controls.getTitle(Control.PICK_UP) + " " + controls.getTitle(Control.BAG));
		// Swapping two of them is fine
		controls = this.load("controls.reload = F\ncontrols.pick-up = R");
		assertEquals("F R", controls.getTitle(Control.RELOAD) + " " + controls.getTitle(Control.PICK_UP));
	}

	@Test
	public void titlesAreShort() throws Exception {
		Controls controls = this.load("controls.throwable-1 = PAGE_UP");
		assertEquals("Scroll", controls.getTitle(Control.SWITCH_GUN));
		assertEquals("Ctrl + scroll", controls.getTitle(Control.ZOOM_IN, Control.ZOOM_OUT));
		assertEquals("Ctrl + scroll up", controls.getTitle(Control.ZOOM_IN));
		assertEquals("Page up", controls.getTitle(Control.THROWABLE_1));
		assertEquals("Pa", controls.getShortTitle(Control.THROWABLE_1));
		assertEquals("MC", controls.getShortTitle(Control.THROWABLE_2));
		assertEquals("1", controls.getFirstTitle(Control.STORED_1));
	}
}
