package config;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;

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
	public void durationsAreAList() throws Exception {
		assertArrayEquals(new int[] {5, 10, 15, 20, 30}, new MatchConfig().getDurationChoices());
		assertArrayEquals(new int[] {3, 120}, this.load("match.duration-choices = 3 ,120\n").getDurationChoices());
		for(String text: new String[] {"", "0", "5,", "5;10", "601", "a"}) {
			assertEquals(5, this.load("match.duration-choices = " + text + "\n").getDurationChoices().length);
		}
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
		assertEquals(38, (int) config.collisionSize.get());
		assertEquals(29, (int) this.load("map.tile-size=30\nplayer.collision-size=29\n").collisionSize.get());
		// The default of the first versions
		assertEquals(38, (int) this.load("map.tile-size=40\nplayer.collision-size=44\n").collisionSize.get());
	}

	@Test
	public void markOfNotepadIsIgnored() throws Exception {
		assertEquals(300, (int) this.load("\uFEFFplayer.hp=300\n").playerHp.get());
	}

	private PlayerConfig loadPlayer(String text) throws Exception {
		PlayerConfig result = new PlayerConfig();
		result.load(this.write(text));
		return result;
	}

	private String readFile() throws Exception {
		return Files.readString(this.folder.getRoot().toPath().resolve("test.properties"));
	}

	@Test
	public void savingOnlyChangesItsLine() throws Exception {
		this.loadPlayer("# note about profile.name\r\nprofile.name=Old\r\ndisplay.window-width =  900\r\nunknown.key = 1\r\n");
		String before = this.readFile();
		PlayerConfig config = this.loadPlayer(before);
		config.save(config.name, "Zo\u00E9 O'Neil-2");

		assertEquals("Zo\u00E9 O'Neil-2", config.name.get());
		assertEquals(before.replace("profile.name=Old", "profile.name = Zo\u00E9 O'Neil-2"), this.readFile());
		assertEquals("Zo\u00E9 O'Neil-2", this.loadPlayer(this.readFile()).name.get());
		assertEquals(1, this.folder.getRoot().list().length);
	}

	@Test
	public void savingFindsEveryKindOfLine() throws Exception {
		for(String line: new String[] {"profile.name:Old", "  profile.name Old", "profile.name", "profile.name = O\\\n   ld", "\uFEFFprofile.name = Old", "profile.name = Old\nprofile.name = Older"}) {
			PlayerConfig config = this.loadPlayer(line + "\ndisplay.window-width = 900\n");
			config.save(config.name, "New");
			PlayerConfig loaded = this.loadPlayer(this.readFile());
			assertEquals(line, "New", loaded.name.get());
			assertEquals(line, 900, (int) loaded.windowWidth.get());
			assertFalse(line, this.readFile().contains("Old") || this.readFile().contains("ld\n"));
		}
	}

	@Test
	public void savingWorksWhenTheFileIsGone() throws Exception {
		PlayerConfig config = this.loadPlayer("");
		Files.delete(this.folder.getRoot().toPath().resolve("test.properties"));
		config.save(config.color, "#123ABC");
		assertEquals("#123ABC", this.loadPlayer(this.readFile()).color.get());
	}

	@Test
	public void invalidNamesAndColorsUseTheDefaults() throws Exception {
		for(String name: new String[] {"a name that is too long", "a<b", "tab\\tbed"}) {
			assertEquals("", this.loadPlayer("profile.name = " + name + "\n").name.get());
		}
		for(String color: new String[] {"", "red", "#12345", "#1234567", "#GGGGGG"}) {
			assertEquals(PlayerConfig.DEFAULT_COLOR, this.loadPlayer("profile.color = " + color + "\n").color.get());
		}
	}

	@Test
	public void choicesIgnoreTheCase() throws Exception {
		PlayerConfig config = new PlayerConfig();
		config.load(this.write("display.window-mode = windowed\n"));

		assertEquals(PlayerConfig.WindowMode.WINDOWED, config.windowMode.get());
	}
}
