package config;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;

import java.nio.file.Path;
import java.nio.file.Files;

import java.util.Arrays;
import java.util.Locale;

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
		// Not active: a new version can change it
		assertTrue(Files.readString(file).contains("\n#player.hp = 200"));
	}

	@Test
	public void oldFileOnlyKeepsWhatThePlayerChanged() throws Exception {
		// The first versions wrote all the settings
		MatchConfig config = this.load("# Rules\n# HP of a player\nplayer.hp = 200\n# mine\nplayer.maximum-shield = 60\nunknown.key = 1\n");

		assertEquals(60, (int) config.maximumShield.get());
		String text = this.readFile();
		assertTrue(text, text.startsWith("# Rules\n# HP of a player\n#player.hp = 200\n# mine\nplayer.maximum-shield = 60\nunknown.key = 1\n"));
		assertEquals(1, text.split("player\\.hp =", -1).length - 1);
		new MatchConfig().load(this.folder.getRoot().toPath().resolve("test.properties"));
		assertEquals(text, this.readFile());
	}

	// Returns the message of the refusal
	private static String refuse(Config config, Setting<?> setting, String text) throws Exception {
		try {
			config.change(setting, text);
		} catch(IllegalArgumentException e) {
			return e.getMessage();
		}
		throw new AssertionError("It should be refused: " + text);
	}

	@Test
	public void changeKeepsTheRestOfTheFile() throws Exception {
		MatchConfig config = this.load("# mine\nplayer.hp = 150\n");
		config.change(config.playerHp, "120");
		config.change(config.maximumShield, "60");
		assertEquals(120, (int) config.playerHp.get());
		assertTrue(this.readFile(), this.readFile().startsWith("# mine\nplayer.hp = 120\n"));
		assertTrue(this.readFile().contains("\nplayer.maximum-shield = 60"));
		assertFalse(config.playerHp.isDefault());

		config.reset(Arrays.asList(config.playerHp, config.maximumShield));
		assertTrue(config.playerHp.isDefault() && config.maximumShield.isDefault());
		assertTrue(this.readFile(), this.readFile().startsWith("# mine\n#player.hp = 200\n"));
		assertTrue(this.readFile().contains("\n#player.maximum-shield = "));
	}

	@Test
	public void wrongChangeIsRefused() throws Exception {
		MatchConfig config = this.load("");
		String text = this.readFile();
		assertEquals("must be a whole number", ConfigTest.refuse(config, config.playerHp, "many"));
		assertTrue(ConfigTest.refuse(config, config.playerHp, "0").startsWith("must be from"));
		// Two settings together: neither of them is reset
		String message = ConfigTest.refuse(config, config.wallLengthMin, "" + (config.wallLengthMax.get() + 1));
		assertTrue(message, message.contains("is greater than"));
		assertTrue(config.wallLengthMin.isDefault() && config.wallLengthMax.isDefault());
		assertEquals(text, this.readFile());
	}

	@Test
	public void everySettingHasWhatTheOptionsNeed() {
		for(Config config: new Config[] {new MatchConfig(), new PlayerConfig()}) {
			for(Setting<?> setting: config.getSettings()) {
				assertFalse(setting.getKey(), setting.getTitle().isEmpty() || setting.getDescription().isEmpty() || setting.getSection().isEmpty());
				assertEquals(setting.getKey(), setting.getKind() == Setting.Kind.CHOICE, setting.getChoices().contains(setting.getText()));
			}
		}
		assertEquals("HUD size", new PlayerConfig().hudSize.getTitle());
		assertEquals("Assault rifle fire rate", new MatchConfig().assaultRifle.fireRate.getTitle());
	}

	@Test
	public void newDefaultsReachThePlayer() throws Exception {
		// As if 150 was the default of the last version
		this.load("");
		MatchConfig config = this.load(this.readFile().replace("#player.hp = 200", "#player.hp = 150"));
		assertEquals(200, (int) config.playerHp.get());
		assertTrue(this.readFile().contains("#player.hp = 200"));
		// The same value as the default, but chosen by the player in a new file
		config = this.load(this.readFile().replace("#player.hp = 200", "player.hp = 200"));
		assertEquals(200, (int) config.playerHp.get());
		assertTrue(this.readFile().contains("\nplayer.hp = 200"));
	}

	@Test
	public void savingMakesTheLineActive() throws Exception {
		PlayerConfig config = this.loadPlayer("");
		config.save(config.windowWidth, 900);
		assertTrue(this.readFile().contains("\ndisplay.window-width = 900"));
		assertFalse(this.readFile().contains("#display.window-width"));
		assertEquals(900, (int) this.loadPlayer(this.readFile()).windowWidth.get());
		// Also with the default: the player chose it
		config.save(config.windowWidth, 1280);
		this.loadPlayer(this.readFile());
		assertTrue(this.readFile().contains("\ndisplay.window-width = 1280"));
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
		// 0: unlimited, or no goal
		assertArrayEquals(new int[] {5, 10, 15, 20, 30, 0}, new MatchConfig().getDurationChoices());
		assertArrayEquals(new int[] {3, 120}, this.load("match.duration-choices = 3 ,120\nmatch.unlimited-duration = false\n").getDurationChoices());
		assertArrayEquals(new int[] {0, 10, 15, 20, 25, 30, 35, 40, 45, 50}, new MatchConfig().getKillGoalChoices());
		assertArrayEquals(new int[] {0, 3}, this.load("match.kill-goal-choices = 3\n").getKillGoalChoices());
		for(String text: new String[] {"", "0", "5,", "5;10", "601", "a"}) {
			assertEquals(6, this.load("match.duration-choices = " + text + "\n").getDurationChoices().length);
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

	private String getKeys(KeyboardType keyboard, String text) throws Exception {
		PlayerConfig config = new PlayerConfig(keyboard);
		config.load(this.write(text));
		String result = "";
		for(Control control: new Control[] {Control.MOVE_UP, Control.MOVE_LEFT, Control.DROP}) {
			result += config.getBindings(control).get() + ";";
		}
		return result;
	}

	@Test
	public void defaultKeysFollowTheKeyboard() throws Exception {
		String qwerty = this.getKeys(KeyboardType.QWERTY, "");
		String azerty = this.getKeys(KeyboardType.AZERTY, "");
		assertEquals("W, UP;A, LEFT;CTRL+Q;", qwerty);
		assertEquals("Z, UP;Q, LEFT;CTRL+A;", azerty);
		assertEquals(qwerty, this.getKeys(KeyboardType.AZERTY, "controls.keyboard = QWERTY\n"));
		assertEquals(azerty, this.getKeys(KeyboardType.QWERTY, "controls.keyboard = azerty\n"));
		// The file of 1.0.0 had the QWERTY keys active
		assertEquals(azerty, this.getKeys(KeyboardType.AZERTY, "controls.move-up = W, UP\ncontrols.move-left = A, LEFT\ncontrols.drop = CTRL+Q\n"));
		// Back to the other keyboard, with the same file
		assertEquals(qwerty, this.getKeys(KeyboardType.QWERTY, this.readFile()));
	}

	@Test
	public void chosenKeysComeBeforeTheKeyboard() throws Exception {
		assertEquals("I;Q, LEFT;CTRL+A;", this.getKeys(KeyboardType.AZERTY, "controls.move-up = I\n"));
		// Z is taken: all the others stay like on a QWERTY keyboard
		assertEquals("W, UP;A, LEFT;CTRL+Q;", this.getKeys(KeyboardType.AZERTY, "controls.reload = Z\n"));
	}

	@Test
	public void keyboardIsFoundFromItsLanguage() {
		assertEquals(KeyboardType.AZERTY, KeyboardType.get(Locale.FRANCE));
		assertEquals(KeyboardType.AZERTY, KeyboardType.get(new Locale("nl", "BE")));
		for(Locale locale: new Locale[] {null, Locale.US, Locale.CANADA_FRENCH, Locale.JAPAN, new Locale("fr", "CH"), new Locale("nl", "NL")}) {
			assertEquals(KeyboardType.QWERTY, KeyboardType.get(locale));
		}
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
