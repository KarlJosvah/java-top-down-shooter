package tools;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.nio.file.Files;

import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.Before;
import org.junit.After;
import org.junit.rules.TemporaryFolder;

public class GameFolderTest {
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	private Path root;
	private String oldProperty;

	@Before
	public void prepare() {
		this.root = this.folder.getRoot().toPath();
		this.oldProperty = System.getProperty("game.folder");
	}

	@After
	public void restore() {
		if(this.oldProperty == null) {
			System.clearProperty("game.folder");
		} else {
			System.setProperty("game.folder", this.oldProperty);
		}
	}

	private Path write(String file, String text) throws Exception {
		Path path = this.root.resolve(file);
		Files.createDirectories(path.getParent());
		Files.writeString(path, text);
		return path.getParent();
	}

// ======================================================================================================================================================

	@Test
	public void argumentChangesTheFolder() {
		System.clearProperty("game.folder");
		GameFolder.readArguments(new String[] {"other"});
		assertTrue(GameFolder.getConfig().toString().contains("java-top-down-shooter"));
		GameFolder.readArguments(new String[] {"--folder=" + this.root});
		assertEquals(this.root.resolve("config"), GameFolder.getConfig());
		assertEquals(this.root.resolve("logs"), GameFolder.getLogs());
	}

	@Test
	public void oldSettingsAreCopiedOnce() throws Exception {
		Path empty = this.root.resolve("nothing");
		Path first = this.write("first/player.properties", "a = 1");
		this.write("first/notes.txt", "not a setting");
		Path second = this.write("second/match.properties", "b = 1");
		Path target = this.root.resolve("new/config");

		GameFolder.copyOldConfig(List.of(empty, first, second), target);
		assertEquals("a = 1", Files.readString(target.resolve("player.properties")));
		assertFalse(Files.exists(target.resolve("match.properties")));
		assertFalse(Files.exists(target.resolve("notes.txt")));
		assertTrue(Files.exists(first.resolve("player.properties")));

		// The new ones are never replaced
		Files.writeString(target.resolve("player.properties"), "a = 2");
		GameFolder.copyOldConfig(List.of(first, second), target);
		assertEquals("a = 2", Files.readString(target.resolve("player.properties")));
		assertFalse(Files.exists(target.resolve("match.properties")));
	}

	@Test
	public void sameFolderIsNotAProblem() throws Exception {
		Path config = this.write("config/player.properties", "a = 1");
		GameFolder.copyOldConfig(List.of(config), config);
		assertEquals("a = 1", Files.readString(config.resolve("player.properties")));
	}
}
