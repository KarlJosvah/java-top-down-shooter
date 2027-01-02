package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.Graphics2D;
import java.awt.Rectangle;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import java.awt.image.BufferedImage;

import java.util.Set;
import java.util.HashSet;

import org.junit.Before;
import org.junit.Test;

import config.Setting;
import config.Control;
import config.Controls;
import config.MatchConfig;
import config.PlayerConfig;

public class OptionsPanelTest {
	private final PlayerConfig playerConfig = new PlayerConfig();
	private final MatchConfig matchConfig = new MatchConfig();
	private final Controls controls = new Controls(this.playerConfig);
	private final Set<Integer> keysDown = new HashSet<Integer>();
	private int nbChanges = 0;
	private int nbCloses = 0;
	private final OptionsPanel panel = this.create(this.matchConfig);

	private OptionsPanel create(MatchConfig config) {
		return new OptionsPanel(this.playerConfig, config, this.keysDown::contains, () -> this.nbChanges++, () -> this.nbCloses++);
	}

	@Before
	public void show() {
		this.panel.update(640, 360);
	}

	// Pressed, then released
	private void press(int... keyCodes) {
		for(int keyCode: keyCodes) {
			this.keysDown.add(keyCode);
			this.panel.press(keyCode);
			this.keysDown.remove(keyCode);
			this.panel.tick(1);
		}
	}

	private void write(String text) {
		for(char character: text.toCharArray()) {
			this.panel.type(character);
		}
	}

	private void erase(int nbTimes) {
		for(int i = 0; i < nbTimes; i++) {
			this.press(KeyEvent.VK_BACK_SPACE);
		}
	}

	// Alone in the list
	private void find(Setting<?> setting) {
		this.erase(30);
		this.write(setting.getKey());
		while(this.panel.getSelected() != setting) {
			this.press(KeyEvent.VK_DOWN);
		}
	}

	private void click(int row, int x, int button) {
		Rectangle bounds = this.panel.getRowBounds(row);
		this.panel.press(bounds.x + x, bounds.y + 5, button);
		this.panel.release();
	}

// ======================================================================================================================================================

	@Test
	public void everySettingIsInATab() {
		for(int i = 0; i < 2; i++) {
			Set<Setting<?>> shown = new HashSet<Setting<?>>();
			for(int j = 0; j < 40; j++) {
				shown.addAll(this.panel.getShown());
				this.press(KeyEvent.VK_PAGE_DOWN);
			}
			assertEquals(new HashSet<Setting<?>>((i == 0 ? this.playerConfig : this.matchConfig).getSettings()), shown);
			this.press(KeyEvent.VK_TAB);
		}
	}

	@Test
	public void everythingIsDrawn() {
		for(int[] size: new int[][] {{640, 360}, {1920, 1080}}) {
			BufferedImage image = new BufferedImage(size[0], size[1], BufferedImage.TYPE_INT_RGB);
			Graphics2D g = image.createGraphics();
			this.panel.update(size[0], size[1]);
			for(int i = 0; i < 40; i++) {
				this.panel.render(g);
				this.press(KeyEvent.VK_PAGE_DOWN);
			}
			g.dispose();
			// The last row of the list is above the texts at the bottom
			assertTrue(image.getRGB(size[0] / 2, size[1] / 2) != 0);
			this.press(KeyEvent.VK_TAB);
		}
	}

	@Test
	public void matchRulesAreNotShownDuringAMatch() {
		OptionsPanel other = this.create(null);
		other.update(640, 360);
		other.press(KeyEvent.VK_TAB);
		assertTrue(this.playerConfig.getSettings().containsAll(other.getShown()));
	}

	@Test
	public void searchLooksForAllTheWords() {
		this.press(KeyEvent.VK_TAB);
		this.write("SNIPER seconds reload");
		assertEquals(1, this.panel.getShown().size());
		assertEquals(this.matchConfig.sniper.reloadTime, this.panel.getSelected());
		this.write("zzz");
		assertEquals(null, this.panel.getSelected());
		this.press(KeyEvent.VK_ENTER, KeyEvent.VK_DELETE, KeyEvent.VK_DOWN);
		// The first one only stops the search
		this.press(KeyEvent.VK_ESCAPE);
		assertEquals(0, this.nbCloses);
		this.press(KeyEvent.VK_ESCAPE);
		assertEquals(1, this.nbCloses);
	}

	@Test
	public void numberIsWritten() {
		this.find(this.playerConfig.hudMargin);
		this.press(KeyEvent.VK_ENTER);
		this.erase(10);
		this.write("99");
		this.press(KeyEvent.VK_ENTER);
		assertTrue(this.panel.getMessage(), this.panel.getMessage().contains("must be from"));
		assertEquals(16, this.playerConfig.hudMargin.get(), 0);
		this.erase(2);
		// Also with a comma
		this.write("20,5");
		this.press(KeyEvent.VK_ENTER);
		assertEquals(20.5, this.playerConfig.hudMargin.get(), 0);
		assertEquals(1, this.nbChanges);
		// Cancelled
		this.press(KeyEvent.VK_ENTER);
		this.write("1");
		this.press(KeyEvent.VK_ESCAPE);
		assertEquals(20.5, this.playerConfig.hudMargin.get(), 0);
		assertEquals(0, this.nbCloses);
		this.press(KeyEvent.VK_DELETE);
		assertTrue(this.playerConfig.hudMargin.isDefault());
	}

	@Test
	public void switchAndChoiceNeedOnePress() {
		this.find(this.playerConfig.smoothMinimap);
		this.click(0, 5, MouseEvent.BUTTON1);
		assertFalse(this.playerConfig.smoothMinimap.get());
		this.find(this.playerConfig.windowMode);
		this.press(KeyEvent.VK_LEFT);
		assertEquals(PlayerConfig.WindowMode.WINDOWED, this.playerConfig.windowMode.get());
		this.press(KeyEvent.VK_ENTER);
		assertEquals(PlayerConfig.WindowMode.FULLSCREEN, this.playerConfig.windowMode.get());
	}

	@Test
	public void newKeyReplacesTheOldOnes() {
		this.find(this.playerConfig.getSettings().stream().filter(setting -> setting.getKey().equals("controls.dodge")).findFirst().get());
		this.press(KeyEvent.VK_ENTER);
		// Already used
		this.press(KeyEvent.VK_R);
		assertTrue(this.panel.getMessage(), this.panel.getMessage().startsWith("R is already used: Reload"));
		this.press(KeyEvent.VK_F1);
		assertFalse(this.panel.getMessage().isEmpty());
		this.press(KeyEvent.VK_K);
		assertEquals("K", this.controls.getTitle(Control.DODGE));
		// One more, with Ctrl
		this.press(KeyEvent.VK_INSERT);
		this.keysDown.add(KeyEvent.VK_CONTROL);
		this.panel.press(KeyEvent.VK_CONTROL);
		this.panel.tick(0.01);
		this.press(KeyEvent.VK_K);
		this.keysDown.clear();
		this.panel.tick(1);
		assertEquals("K / Ctrl + K", this.controls.getTitle(Control.DODGE));
		// Ctrl alone
		this.press(KeyEvent.VK_ENTER, KeyEvent.VK_CONTROL);
		assertEquals("Ctrl", this.controls.getTitle(Control.DODGE));
		this.press(KeyEvent.VK_ENTER);
		this.panel.scroll(1);
		assertTrue(this.panel.getMessage(), this.panel.getMessage().startsWith("Scroll down is already used"));
		this.press(KeyEvent.VK_ESCAPE);
		assertEquals("Ctrl", this.controls.getTitle(Control.DODGE));
		assertEquals(0, this.nbCloses);
	}

	@Test
	public void letterOfANewKeyIsNotSearched() {
		this.find(this.playerConfig.getSettings().stream().filter(setting -> setting.getKey().equals("controls.dodge")).findFirst().get());
		this.press(KeyEvent.VK_ENTER);
		this.keysDown.add(KeyEvent.VK_K);
		this.panel.press(KeyEvent.VK_K);
		this.panel.type('k');
		assertEquals(1, this.panel.getShown().size());
	}

	@Test
	public void doubleClickIsNotANewKey() {
		this.find(this.playerConfig.getSettings().stream().filter(setting -> setting.getKey().equals("controls.dodge")).findFirst().get());
		this.click(0, 5, MouseEvent.BUTTON1);
		this.click(0, 5, MouseEvent.BUTTON1);
		assertEquals("", this.panel.getMessage());
		this.panel.tick(1);
		this.click(0, 5, 4);
		assertEquals("Mouse 4", this.controls.getTitle(Control.DODGE));
	}

	@Test
	public void colorIsWritten() {
		this.find(this.playerConfig.color);
		this.press(KeyEvent.VK_ENTER);
		this.erase(7);
		this.write("#12z3");
		this.press(KeyEvent.VK_ENTER);
		assertTrue(this.playerConfig.color.isDefault());
		this.write("456");
		this.press(KeyEvent.VK_ENTER);
		assertEquals("#123456", this.playerConfig.color.get());
	}

	@Test
	public void nameStays() {
		this.playerConfig.save(this.playerConfig.name, "Bob");
		this.find(this.playerConfig.name);
		this.press(KeyEvent.VK_DELETE, KeyEvent.VK_ENTER);
		this.erase(3);
		this.press(KeyEvent.VK_ENTER);
		assertEquals("Profile.name cannot be empty", "Bob", this.playerConfig.name.get());
		assertTrue(this.panel.getMessage(), this.panel.getMessage().contains("cannot be empty"));
	}

	@Test
	public void onlyChangedRowHasAReset() {
		this.find(this.playerConfig.hudSize);
		Rectangle row = this.panel.getRowBounds(0);
		this.playerConfig.save(this.playerConfig.hudSize, 120.0);
		this.click(0, row.width - 10, MouseEvent.BUTTON1);
		assertTrue(this.playerConfig.hudSize.isDefault());
	}
}
