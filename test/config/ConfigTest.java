package config;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.BeforeClass;
import org.junit.rules.TemporaryFolder;

import tools.Log;

public class ConfigTest {
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	// The warnings of the invalid files are expected
	@BeforeClass
	public static void hideWarnings() {
		Log.setLevel(Log.LogLevel.ERROR);
	}

	private Path write(String text) throws Exception {
		Path file = this.folder.getRoot().toPath().resolve("test.properties");
		Files.writeString(file, text);
		return file;
	}

	private MatchConfig load(String text) throws Exception {
		MatchConfig result = new MatchConfig();
		result.load(this.write(text));
		return result;
	}

// ======================================================================================================================================================

	@Test
	public void missingFileIsCreatedWithTheDefaults() throws Exception {
		Path file = this.folder.getRoot().toPath().resolve("new/match.properties");
		MatchConfig config = new MatchConfig();
		config.load(file);

		assertEquals(200, (int) config.playerHp.get());
		assertTrue(Files.readString(file).contains("player.hp = 200"));
	}

	@Test
	public void loadingAgainDoesNotChangeTheFile() throws Exception {
		Path file = this.write("");
		new MatchConfig().load(file);
		String text = Files.readString(file);
		new MatchConfig().load(file);

		assertEquals(text, Files.readString(file));
	}

	@Test
	public void userValuesAndCommentsAreKept() throws Exception {
		String text = "# my note\nplayer.hp=350\nmatch.self-damage = FALSE";
		MatchConfig config = this.load(text);

		assertEquals(350, (int) config.playerHp.get());
		assertFalse(config.selfDamage.get());
		assertTrue(Files.readString(this.folder.getRoot().toPath().resolve("test.properties")).startsWith(text));
	}

	@Test
	public void invalidValuesUseTheDefaults() throws Exception {
		MatchConfig config = this.load("player.hp=abc\nmatch.player-limit=11\nmatch.respawn-delay=NaN\nmatch.self-damage=yes\ndodge.charges=2.5\n");

		assertEquals(200, (int) config.playerHp.get());
		assertEquals(10, (int) config.playerLimit.get());
		assertEquals(5, config.respawnDelay.get(), 0);
		assertTrue(config.selfDamage.get());
		assertEquals(3, (int) config.dodgeCharges.get());
	}

	@Test
	public void minimumAboveMaximumResetsBoth() throws Exception {
		MatchConfig config = this.load("player.starting-shield=80\nplayer.maximum-shield=60\n");

		assertEquals(20, (int) config.startingShield.get());
		assertEquals(50, (int) config.maximumShield.get());
	}

	@Test
	public void playerMustFitBetweenTheWalls() throws Exception {
		MatchConfig config = this.load("map.tile-size=30\nplayer.collision-size=60\n");

		assertEquals(40, (int) config.tileSize.get());
		assertEquals(44, (int) config.collisionSize.get());
		assertEquals(59, (int) this.load("map.tile-size=30\nplayer.collision-size=59\n").collisionSize.get());
	}

	@Test
	public void markOfNotepadIsIgnored() throws Exception {
		assertEquals(300, (int) this.load("\uFEFFplayer.hp=300\n").playerHp.get());
	}

	@Test
	public void choicesIgnoreTheCase() throws Exception {
		PlayerConfig config = new PlayerConfig();
		config.load(this.write("display.window-mode = windowed\n"));

		assertEquals(PlayerConfig.WindowMode.WINDOWED, config.windowMode.get());
	}
}
