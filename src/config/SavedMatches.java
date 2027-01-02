package config;

import java.io.IOException;
import java.io.StringReader;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;

import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Properties;
import java.util.stream.Stream;
import java.util.stream.Collectors;

import tools.GameFolder;

// Match rules that the player saved, each one with its name: one file for each, like match.properties
public class SavedMatches {
	public static final int MAX_NAME_LENGTH = 24;
	private static final String EXTENSION = ".properties";
	// Windows does not accept them for a file, also with an extension
	private static final List<String> RESERVED_NAMES = Arrays.asList("con", "prn", "aux", "nul");

	private final Path folder;

	public SavedMatches() {
		this(GameFolder.getSavedMatches());
	}

	SavedMatches(Path folder) {
		this.folder = folder;
	}

// ======================================================================================================================================================

	public static boolean isValidName(String name) {
		String start = name.toLowerCase().split("\\.", 2)[0].trim();
		boolean isReserved = SavedMatches.RESERVED_NAMES.contains(start) || start.matches("(com|lpt)[0-9]");
		boolean isClean = !name.isEmpty() && name.equals(name.trim()) && !name.startsWith(".") && name.length() <= SavedMatches.MAX_NAME_LENGTH;
		return isClean && !isReserved && name.chars().allMatch(character -> PlayerConfig.isNameCharacter((char) character));
	}

	// In alphabetical order. Also those that the player put in the folder, like the ones of a friend.
	public List<String> getNames() throws IOException {
		if(!Files.isDirectory(this.folder)) {
			return new ArrayList<String>();
		}
		try(Stream<Path> files = Files.list(this.folder)) {
			return files.filter(Files::isRegularFile).map(file -> file.getFileName().toString())
				.filter(name -> name.endsWith(SavedMatches.EXTENSION))
				.map(name -> name.substring(0, name.length() - SavedMatches.EXTENSION.length()))
				.filter(SavedMatches::isValidName)
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.collect(Collectors.toList());
		}
	}

	// The saved name that is the same, or null. "Snipers" and "snipers" are the same: some computers cannot have both files.
	public String find(String name) throws IOException {
		return this.getNames().stream().filter(name::equalsIgnoreCase).findFirst().orElse(null);
	}

	private Path getFile(String name) {
		return this.folder.resolve(name + SavedMatches.EXTENSION);
	}

	// Replaces the one that has this name
	public void save(String name, MatchConfig config) throws IOException {
		if(!SavedMatches.isValidName(name)) {
			throw new IOException("this name cannot be used");
		}
		String oldName = this.find(name);
		config.copyTo(this.getFile(oldName == null ? name : oldName));
	}

	// Changes nothing in the game: see use
	public MatchConfig load(String name) throws IOException {
		Path file = this.getFile(name);
		if(!Files.exists(file)) {
			throw new IOException("its file is not there anymore");
		}
		try {
			// A config uses its defaults for a file that it cannot read: here it must be told
			new Properties().load(new StringReader(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)));
		} catch(IllegalArgumentException e) {
			throw new IOException("its file is not valid", e);
		}
		MatchConfig result = new MatchConfig();
		result.load(file);
		return result;
	}

	// The rules of config become those that were saved, also for the next time that the game starts
	public void use(String name, MatchConfig config) throws IOException {
		config.copyFrom(this.load(name));
	}
}
