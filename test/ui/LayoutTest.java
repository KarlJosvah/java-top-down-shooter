package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.After;

import config.PlayerConfig;

import java.nio.file.Path;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.rules.TemporaryFolder;

public class LayoutTest {
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	// The style is for the whole game
	@After
	public void restore() {
		Layout.setStyle(new PlayerConfig());
	}

	private void setStyle(int size, int margin) throws Exception {
		Path file = this.folder.getRoot().toPath().resolve("player.properties");
		Files.writeString(file, "display.hud-size = " + size + "\ndisplay.hud-margin = " + margin + "\n");
		PlayerConfig config = new PlayerConfig();
		config.load(file);
		Layout.setStyle(config);
	}

// ======================================================================================================================================================

	@Test
	public void hudGrowsWithTheWindow() {
		assertEquals(1, Layout.getScale(1280, 720), 0);
		assertEquals(1.5, Layout.getScale(1920, 1080), 0);
		// The narrow side counts
		assertEquals(1, Layout.getScale(1280, 1080), 0);
		// Still readable
		assertEquals(0.85, Layout.getScale(640, 360), 0);
		assertEquals(1, Layout.getPanelScale(640, 360), 0);
		assertEquals(1.5, Layout.getPanelScale(1920, 1080), 0);
	}

	@Test
	public void playerChoosesSizeAndMargin() throws Exception {
		assertEquals(16, Layout.getPixelMargin(1280, 720));
		this.setStyle(50, 40);
		assertEquals(0.5, Layout.getScale(1280, 720), 0);
		assertEquals(20, Layout.getPixelMargin(1280, 720));
	}

	@Test
	public void everythingStaysOnTheScreen() throws Exception {
		for(int size: new int[] {50, 100, 200}) {
			this.setStyle(size, 60);
			for(int[] screen: new int[][] {{640, 360}, {1280, 720}, {700, 1000}, {2560, 1080}}) {
				double scale = Layout.getScale(screen[0], screen[1]);
				assertTrue(scale > 0 && screen[0] / scale >= 600 && screen[1] / scale >= 379);
				// Some room for the panels between what is above and under them
				assertTrue(Layout.getPanelTop(screen[0], screen[1]) + Hud.getBottomHeight(screen[0], screen[1]) < screen[1]);
			}
		}
	}
}
