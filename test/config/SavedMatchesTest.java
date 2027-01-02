package config;

import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.io.IOException;

import java.nio.file.Path;
import java.nio.file.Files;

import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.Before;
import org.junit.rules.TemporaryFolder;

public class SavedMatchesTest {
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	private Path file;
	private Path savedFolder;
	private SavedMatches saved;
	private final MatchConfig config = new MatchConfig();

	@Before
	public void prepare() throws Exception {
		this.file = this.folder.getRoot().toPath().resolve("match.properties");
		this.savedFolder = this.folder.getRoot().toPath().resolve("matches");
		this.saved = new SavedMatches(this.savedFolder);
		Files.writeString(this.file, "# my note\nplayer.hp = 350\nnetwork.port = 47000\n");
		this.config.load(this.file);
	}

// ======================================================================================================================================================

	@Test
	public void savedRulesComeBack() throws Exception {
		assertEquals(List.of(), this.saved.getNames());
		this.saved.save("Tanks", this.config);
		this.config.save(this.config.playerHp, 100);
		this.config.save(this.config.selfDamage, false);
		this.saved.save("glass", this.config);
		assertEquals(List.of("glass", "Tanks"), this.saved.getNames());

		this.saved.use("Tanks", this.config);
		assertEquals(350, (int) this.config.playerHp.get());
		assertTrue(this.config.selfDamage.get());
		// Also for the next start, with what the player wrote
		String text = Files.readString(this.file);
		assertTrue(text, text.startsWith("# my note\nplayer.hp = 350\n"));
		assertTrue(text, text.contains("\n#match.self-damage = true"));
		MatchConfig next = new MatchConfig();
		next.load(this.file);
		assertTrue(next.hasSameValues(this.saved.load("Tanks")));
		assertFalse(next.hasSameValues(this.saved.load("glass")));
		this.saved.use("glass", this.config);
		assertEquals(100, (int) this.config.playerHp.get());
		assertFalse(this.config.selfDamage.get());
	}

	@Test
	public void networkStaysTheOneOfThisComputer() throws Exception {
		this.saved.save("Tanks", this.config);
		assertEquals(46250, (int) this.saved.load("Tanks").networkPort.get());
		assertTrue(this.config.hasSameValues(this.saved.load("Tanks")));
		this.saved.use("Tanks", this.config);
		assertEquals(47000, (int) this.config.networkPort.get());
		assertTrue(Files.readString(this.file).contains("\nnetwork.port = 47000\n"));
	}

	@Test
	public void onlyTheChangesAreActive() throws Exception {
		this.saved.save("Tanks", this.config);
		String text = Files.readString(this.savedFolder.resolve("Tanks.properties"));
		assertEquals(1, text.lines().filter(line -> !line.isEmpty() && !line.startsWith("#")).count());
	}

	@Test
	public void namesAreUnique() throws Exception {
		this.saved.save("Tanks", this.config);
		assertEquals("Tanks", this.saved.find("TANKS"));
		assertEquals(null, this.saved.find("Tank"));
		this.config.save(this.config.playerHp, 400);
		this.saved.save("tanks", this.config);
		assertEquals(List.of("Tanks"), this.saved.getNames());
		assertEquals(400, (int) this.saved.load("Tanks").playerHp.get());
	}

	private interface Action {
		void run() throws IOException;
	}

	private void assertFails(Action action) {
		try {
			action.run();
		} catch(IOException e) {
			return;
		}
		fail("It should not work");
	}

	@Test
	public void wrongNamesAreRefused() throws Exception {
		for(String name: new String[] {"Tanks", "Zo\u00E9's 2-1_b", "Console", "v1.1"}) {
			assertTrue(name, SavedMatches.isValidName(name));
		}
		for(String name: new String[] {"", " a", "a ", "..", ".a", "a/b", "a\\b", "a:b", "CON", "nul.1", "com1", "1234567890123456789012345"}) {
			assertFalse(name, SavedMatches.isValidName(name));
			this.assertFails(() -> this.saved.save(name, this.config));
		}
		assertFalse(Files.exists(this.savedFolder));
	}

	@Test
	public void unreadableFileChangesNothing() throws Exception {
		String before = Files.readString(this.file);
		Files.createDirectories(this.savedFolder);
		Files.writeString(this.savedFolder.resolve("Bad.properties"), "player.hp = \\u00zz\n");
		this.assertFails(() -> this.saved.use("Bad", this.config));
		this.assertFails(() -> this.saved.use("Gone", this.config));
		assertEquals(350, (int) this.config.playerHp.get());
		assertEquals(before, Files.readString(this.file));
	}
}
