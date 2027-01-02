package tools;

import java.io.IOException;

import java.nio.file.Path;
import java.nio.file.Files;

import java.util.List;
import java.util.ArrayList;
import java.util.logging.Logger;

// Where the settings and the logs of the player are. Never beside the game: an update replaces its folder.
public class GameFolder {
	private static final Logger LOGGER = Log.get(GameFolder.class);

	private static final String NAME = "java-top-down-shooter";
	private static final String CONFIG = "config";
	private static final String SAVED_MATCHES = "matches";
	private static final String LOGS = "logs";
	// To use another folder, like for a second window: --folder=D:/test after the name of the game, or -Dgame.folder=D:/test for Java
	private static final String ARGUMENT = "--folder=";
	private static final String PROPERTY = "game.folder";

// ======================================================================================================================================================

	// Called before anything else
	public static void readArguments(String[] args) {
		for(String argument: args) {
			if(argument.startsWith(GameFolder.ARGUMENT)) {
				System.setProperty(GameFolder.PROPERTY, argument.substring(GameFolder.ARGUMENT.length()));
			}
		}
	}

	private static Path get() {
		String folder = System.getProperty(GameFolder.PROPERTY);
		if(folder != null && !folder.trim().isEmpty()) {
			return Path.of(folder.trim());
		}
		String windowsFolder = System.getenv("APPDATA");
		if(windowsFolder != null && !windowsFolder.isEmpty()) {
			return Path.of(windowsFolder, GameFolder.NAME);
		}
		return Path.of(System.getProperty("user.home"), "." + GameFolder.NAME);
	}

	public static Path getConfig() {
		return GameFolder.get().resolve(GameFolder.CONFIG);
	}

	public static Path getSavedMatches() {
		return GameFolder.getConfig().resolve(GameFolder.SAVED_MATCHES);
	}

	public static Path getLogs() {
		return GameFolder.get().resolve(GameFolder.LOGS);
	}

// ======================================================================================================================================================

	// Up to 1.0.0, the settings were where the game starts
	public static void copyOldConfig() {
		List<Path> oldFolders = new ArrayList<Path>();
		oldFolders.add(Path.of(GameFolder.CONFIG));
		// Only given by the installed game: its .exe
		String program = System.getProperty("jpackage.app-path");
		if(program != null && Path.of(program).getParent() != null) {
			oldFolders.add(Path.of(program).getParent().resolve(GameFolder.CONFIG));
		}
		GameFolder.copyOldConfig(oldFolders, GameFolder.getConfig());
	}

	// Only for a new folder. The first old one with settings is used, and nothing is deleted there.
	static void copyOldConfig(List<Path> oldFolders, Path newFolder) {
		if(!GameFolder.findSettings(newFolder).isEmpty()) {
			return;
		}
		for(Path oldFolder: oldFolders) {
			List<Path> files = GameFolder.findSettings(oldFolder);
			if(files.isEmpty()) {
				continue;
			}
			try {
				Files.createDirectories(newFolder);
				for(Path file: files) {
					Files.copy(file, newFolder.resolve(file.getFileName()));
				}
				LOGGER.info("Settings copied from " + oldFolder.toAbsolutePath() + " to " + newFolder.toAbsolutePath());
			} catch(IOException e) {
				LOGGER.warning("Could not copy the settings of " + oldFolder.toAbsolutePath() + ": " + e);
			}
			return;
		}
	}

	private static List<Path> findSettings(Path folder) {
		List<Path> result = new ArrayList<Path>();
		for(String name: new String[] {"player.properties", "match.properties"}) {
			if(Files.isRegularFile(folder.resolve(name))) {
				result.add(folder.resolve(name));
			}
		}
		return result;
	}
}
