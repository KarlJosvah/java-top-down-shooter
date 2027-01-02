package config;

import java.io.IOException;
import java.io.StringReader;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;

import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.HashSet;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Properties;
import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.function.Predicate;
import java.util.logging.Logger;

import tools.Log;

// A .properties file. The first part of a key is its section: "match.respawn-delay" is in the section "match"
public abstract class Config {
	private static final Logger LOGGER = Log.get(Config.class);

	// Only the settings that the player changed are active in the file. The others are written like "#player.hp = 200",
	// so that a new version can change their defaults. Up to 1.0.0 all of them were active: those files do not have this line.
	private static final String FORMAT_LINE = "# file-format = 2";
	private static final String HELP_LINE = "# To change a setting, delete the # before its name and write your value. Put the # back to get the default.";
	private static final String OLD_HELP_LINE = "# Delete a line, or the whole file, to get the default back";
	// Without a space, unlike the texts
	private static final Pattern UNCHANGED_LINE = Pattern.compile("(?m)^#([a-z0-9.-]+)[ \\t]*=[^\\r\\n]*");

	private final String title;
	private Path file = null;
	private final Map<String, Setting<?>> settings = new LinkedHashMap<String, Setting<?>>();
	// While the player changes something: a problem between two settings is refused, instead of resetting both
	private boolean isStrict = false;

	protected Config(String title) {
		this.title = title;
	}

// ======================================================================================================================================================

	protected final Setting<Integer> addInt(String key, int defaultValue, int min, int max, String description) {
		return this.add(key, Setting.Kind.NUMBER, null, List.of(), defaultValue, description + " (" + min + " to " + max + ")", text -> {
			int value = 0;
			try {
				value = Integer.parseInt(text);
			} catch(NumberFormatException e) {
				throw new IllegalArgumentException("must be a whole number");
			}
			if(value < min || value > max) {
				throw new IllegalArgumentException("must be from " + min + " to " + max);
			}
			return value;
		});
	}

	protected final Setting<Double> addDouble(String key, double defaultValue, double min, double max, String description) {
		return this.add(key, Setting.Kind.NUMBER, null, List.of(), defaultValue, description + " (" + min + " to " + max + ")", text -> {
			double value = 0;
			try {
				value = Double.parseDouble(text);
			} catch(NumberFormatException e) {
				throw new IllegalArgumentException("must be a number");
			}
			// Written this way to also refuse NaN
			if(!(value >= min && value <= max)) {
				throw new IllegalArgumentException("must be from " + min + " to " + max);
			}
			return value;
		});
	}

	protected final Setting<Boolean> addBoolean(String key, boolean defaultValue, String description) {
		return this.add(key, Setting.Kind.SWITCH, null, List.of(), defaultValue, description + " (true or false)", text -> {
			if(text.equalsIgnoreCase("true")) {
				return true;
			}
			if(text.equalsIgnoreCase("false")) {
				return false;
			}
			throw new IllegalArgumentException("must be true or false");
		});
	}

	protected final <E extends Enum<E>> Setting<E> addChoice(String key, E defaultValue, String description) {
		E[] choices = defaultValue.getDeclaringClass().getEnumConstants();
		return this.add(key, Setting.Kind.CHOICE, null, Arrays.stream(choices).map(E::name).collect(Collectors.toList()), defaultValue, description + " " + Arrays.toString(choices), text -> {
			for(E choice: choices) {
				if(choice.name().equalsIgnoreCase(text)) {
					return choice;
				}
			}
			throw new IllegalArgumentException("must be one of " + Arrays.toString(choices));
		});
	}

	// The keys and buttons of the player
	protected final Setting<Bindings> addBindings(Control control, String description) {
		return this.add(control.getKey(), Setting.Kind.KEYS, control.getTitle(), List.of(), Bindings.parse(control.getDefaultBindings(false), control.isHeld()), description, text -> Bindings.parse(text, control.isHeld()));
	}

	protected final Setting<String> addText(String key, String defaultValue, Predicate<String> isValid, String description) {
		return this.add(key, Setting.Kind.TEXT, null, List.of(), defaultValue, description, text -> {
			if(!isValid.test(text)) {
				throw new IllegalArgumentException("is not valid");
			}
			return text;
		});
	}

	// Like #37C2FF
	protected final Setting<String> addColor(String key, String defaultValue, String description) {
		return this.add(key, Setting.Kind.COLOR, null, List.of(), defaultValue, description + ", like " + defaultValue, text -> {
			if(!text.matches("#[0-9a-fA-F]{6}")) {
				throw new IllegalArgumentException("must be a color like " + defaultValue);
			}
			return text;
		});
	}

	private <T> Setting<T> add(String key, Setting.Kind kind, String title, List<String> choices, T defaultValue, String description, java.util.function.Function<String, T> parser) {
		Setting<T> setting = new Setting<T>(key, kind, title, choices, defaultValue, description, parser);
		if(this.settings.put(key, setting) != null) {
			throw new IllegalStateException("Setting defined twice: " + key);
		}
		return setting;
	}

// ======================================================================================================================================================

	// All the settings as texts, to send them
	public final Map<String, String> getValues() {
		Map<String, String> result = new LinkedHashMap<String, String>();
		for(Setting<?> setting: this.settings.values()) {
			result.put(setting.getKey(), setting.get().toString());
		}
		return result;
	}

	// The opposite of getValues. All of them must be there and valid, else an IllegalArgumentException is thrown.
	public final void setValues(Map<String, String> values) {
		if(!values.keySet().equals(this.settings.keySet())) {
			throw new IllegalArgumentException("not the same settings");
		}
		for(Setting<?> setting: this.settings.values()) {
			setting.parse(values.get(setting.getKey()));
		}
		this.validate();
	}

// ======================================================================================================================================================

	// Rules between several settings, checked once all of them are loaded
	protected void validate() {
	}

	// Both settings go back to their defaults if min is greater than max
	protected final <T extends Comparable<T>> void checkOrder(Setting<T> min, Setting<T> max) {
		if(min.get().compareTo(max.get()) > 0) {
			this.resetBoth(min, max, "is greater than");
		}
	}

	// problem: written between the two settings, like "is greater than"
	protected final void resetBoth(Setting<?> first, Setting<?> second, String problem) {
		if(this.isStrict) {
			throw new IllegalArgumentException("\"" + first.getTitle() + "\" " + problem + " \"" + second.getTitle() + "\"");
		}
		LOGGER.warning(this.title + ": " + first.getKey() + " (" + first.get() + ") " + problem + " " + second.getKey() + " (" + second.get() + "), using the defaults for both");
		first.reset();
		second.reset();
	}

// ======================================================================================================================================================

	// Called after the file is read and before validate, for the defaults that depend on another setting
	protected void updateDefaults() {
	}

	// Never fails: anything missing or not valid uses its default. Missing settings are added to the file.
	public final void load(Path file) {
		this.file = file;
		for(Setting<?> setting: this.settings.values()) {
			setting.reset();
		}

		Properties properties = new Properties();
		String text = "";
		if(Files.exists(file)) {
			try {
				text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
				properties.load(new StringReader(Config.removeMark(text)));
			} catch(IOException | IllegalArgumentException e) {
				LOGGER.warning("Could not read " + file + ", using all the defaults: " + e);
				this.updateDefaults();
				return;
			}
		}

		boolean isOldFile = !text.contains(Config.FORMAT_LINE);
		List<Setting<?>> unchanged = new ArrayList<Setting<?>>();
		for(Setting<?> setting: this.settings.values()) {
			String value = properties.getProperty(setting.getKey());
			if(value == null) {
				continue;
			}
			try {
				setting.choose(value);
			} catch(IllegalArgumentException e) {
				LOGGER.warning(file + ": " + setting.getKey() + " = " + value + " " + e.getMessage() + ", using the default " + setting.getDefaultText());
			}
			if(isOldFile && setting.isChosen() && setting.get().toString().equals(setting.getDefaultText())) {
				// Written by the game, not by the player
				setting.reset();
				unchanged.add(setting);
			}
		}
		this.updateDefaults();
		for(String key: properties.stringPropertyNames()) {
			if(!this.settings.containsKey(key)) {
				LOGGER.warning(file + ": unknown setting " + key + ", ignored");
			}
		}
		this.validate();

		String newText = this.createText(text, unchanged, properties);
		if(!newText.equals(text)) {
			try {
				Config.write(file, newText);
			} catch(IOException e) {
				LOGGER.warning("Could not write " + file + ": " + e);
			}
		}
	}

	// Mark that some editors, like Notepad, put at the start of the file
	private static String removeMark(String text) {
		return text.startsWith("\uFEFF") ? text.substring(1) : text;
	}

	// The line can use = or : or a space, and a \ at its end continues it on the next one
	private static Pattern createLinePattern(Setting<?> setting) {
		return Pattern.compile("(?m)^(\uFEFF?)[ \\t\\f]*" + Pattern.quote(setting.getKey()) + "(?=[ \\t\\f=:\\r\\n]|$)(?:\\\\(?:\\r?\\n|.)|[^\\\\\\r\\n])*");
	}

	// For a setting that the player did not change
	private static String createUnchangedLine(Setting<?> setting) {
		return "#" + setting.getKey() + " = " + setting.getDefaultText().replace("\\", "\\\\");
	}

	// Written next to the file first: the settings are not lost if the game stops in the middle
	private static void write(Path file, String text) throws IOException {
		Path newFile = file.resolveSibling(file.getFileName() + ".tmp");
		Files.createDirectories(file.toAbsolutePath().getParent());
		Files.write(newFile, text.getBytes(StandardCharsets.UTF_8));
		Files.move(newFile, file, StandardCopyOption.REPLACE_EXISTING);
	}

	// Keeps what the player wrote. unchanged: still active in the file, but with a default of the game
	private String createText(String text, List<Setting<?>> unchanged, Properties properties) {
		for(Setting<?> setting: unchanged) {
			text = Config.resetLine(text, setting);
		}
		text = text.replace(Config.OLD_HELP_LINE, Config.HELP_LINE);

		// The defaults can be new ones
		Set<String> found = new HashSet<String>();
		unchanged.forEach(setting -> found.add(setting.getKey()));
		text = Config.UNCHANGED_LINE.matcher(text).replaceAll(match -> {
			Setting<?> setting = this.settings.get(match.group(1));
			found.add(match.group(1));
			return Matcher.quoteReplacement(setting == null ? match.group() : Config.createUnchangedLine(setting));
		});
		List<Setting<?>> missing = new ArrayList<Setting<?>>(this.settings.values());
		missing.removeIf(setting -> found.contains(setting.getKey()) || properties.containsKey(setting.getKey()));
		return text + this.createEnd(text, missing);
	}

	// Changes a setting, and only its line in the file, to keep what the user wrote.
	// If the file cannot be written, the value is still used until the game closes.
	public final <T> void save(Setting<T> setting, T value) {
		setting.choose(value.toString());
		if(this.file == null) {
			return;
		}
		try {
			Config.write(this.file, Config.replaceLine(this.readFile(), setting, setting.get().toString()));
		} catch(IOException e) {
			LOGGER.warning("Could not save " + setting.getKey() + " in " + this.file + ": " + e);
		}
	}

	// For the options. In the order of the file
	public final List<Setting<?>> getSettings() {
		return new ArrayList<Setting<?>>(this.settings.values());
	}

	// When a change of this setting is used, if it is not at once. Empty for nothing to tell
	public String getApplyText(Setting<?> setting) {
		return "";
	}

	// False for a setting that needs a value of the player
	public boolean canReset(Setting<?> setting) {
		return true;
	}

	// From the options. Nothing changes if it throws an IllegalArgumentException, whose message tells why.
	// After an IOException, the value is used but it is not in the file.
	public final void change(Setting<?> setting, String text) throws IOException {
		if(text.trim().isEmpty() && !this.canReset(setting)) {
			throw new IllegalArgumentException("cannot be empty");
		}
		this.changeTogether(List.of(setting), () -> setting.choose(text));
		if(this.file != null) {
			Config.write(this.file, Config.replaceLine(this.readFile(), setting, setting.getText()));
		}
	}

	// Same exceptions
	public final void reset(List<Setting<?>> changed) throws IOException {
		List<Setting<?>> resettable = new ArrayList<Setting<?>>(changed);
		resettable.removeIf(setting -> !this.canReset(setting));
		this.changeTogether(resettable, () -> resettable.forEach(Setting::reset));
		if(this.file != null) {
			String text = this.readFile();
			for(Setting<?> setting: resettable) {
				text = Config.resetLine(text, setting);
			}
			Config.write(this.file, text);
		}
	}

	private void changeTogether(List<Setting<?>> changed, Runnable change) {
		// Null for those that the player did not choose
		Map<Setting<?>, String> oldTexts = new LinkedHashMap<Setting<?>, String>();
		changed.forEach(setting -> oldTexts.put(setting, setting.isChosen() ? setting.getText() : null));
		this.isStrict = true;
		try {
			change.run();
			this.validate();
			this.updateDefaults();
			this.validate();
		} catch(IllegalArgumentException e) {
			for(Setting<?> setting: changed) {
				if(oldTexts.get(setting) == null) {
					setting.reset();
				} else {
					setting.choose(oldTexts.get(setting));
				}
			}
			this.updateDefaults();
			throw e;
		} finally {
			this.isStrict = false;
		}
	}

	private String readFile() throws IOException {
		return Files.exists(this.file) ? new String(Files.readAllBytes(this.file), StandardCharsets.UTF_8) : Config.FORMAT_LINE + System.lineSeparator();
	}

	// The text of a file, with the default of the game for the setting
	private static String resetLine(String text, Setting<?> setting) {
		return Config.createLinePattern(setting).matcher(text).replaceAll("$1" + Matcher.quoteReplacement(Config.createUnchangedLine(setting)));
	}

	// The text of a file, with this value for the setting
	private static String replaceLine(String text, Setting<?> setting, String value) {
		String line = setting.getKey() + " = " + value.replace("\\", "\\\\");
		Pattern oldLine = Config.createLinePattern(setting);
		if(!oldLine.matcher(text).find()) {
			oldLine = Pattern.compile("(?m)^()#" + Pattern.quote(setting.getKey()) + "[ \\t]*=[^\\r\\n]*");
		}
		Matcher matcher = oldLine.matcher(text);
		if(matcher.find()) {
			return matcher.replaceAll("$1" + Matcher.quoteReplacement(line));
		}
		return text + (text.isEmpty() || text.endsWith("\n") ? "" : System.lineSeparator()) + line + System.lineSeparator();
	}

// ======================================================================================================================================================

	// False for the settings of this computer, that a copy must not change
	protected boolean isCopied(Setting<?> setting) {
		return true;
	}

	// A new file with the same choices. This config keeps its own file.
	final void copyTo(Path newFile) throws IOException {
		String text = this.createEnd("", new ArrayList<Setting<?>>(this.settings.values()));
		for(Setting<?> setting: this.settings.values()) {
			if(this.isCopied(setting) && setting.isChosen()) {
				text = Config.replaceLine(text, setting, setting.get().toString());
			}
		}
		Config.write(newFile, text);
	}

	// Takes the choices of another config of the same kind, also in the file. What the player wrote around them stays.
	// Nothing changes if the file cannot be written.
	final void copyFrom(Config other) throws IOException {
		if(this.file != null) {
			String text = this.readFile();
			for(Setting<?> setting: this.settings.values()) {
				Setting<?> newSetting = other.settings.get(setting.getKey());
				if(!this.isCopied(setting)) {
					continue;
				}
				if(newSetting.isChosen()) {
					text = Config.replaceLine(text, setting, newSetting.get().toString());
				} else {
					text = Config.resetLine(text, setting);
				}
			}
			Config.write(this.file, text);
		}
		for(Setting<?> setting: this.settings.values()) {
			Setting<?> newSetting = other.settings.get(setting.getKey());
			if(this.isCopied(setting) && newSetting.isChosen()) {
				setting.choose(newSetting.get().toString());
			} else if(this.isCopied(setting)) {
				setting.reset();
			}
		}
	}

	// Without those that are not copied
	public final boolean hasSameValues(Config other) {
		return this.settings.values().stream().allMatch(setting -> !this.isCopied(setting) || setting.get().toString().equals(other.settings.get(setting.getKey()).get().toString()));
	}

	// What the file does not have yet. Can be empty.
	private String createEnd(String text, List<Setting<?>> missing) {
		String newLine = System.lineSeparator();
		StringBuilder result = new StringBuilder();
		boolean isFormatMissing = !text.contains(Config.FORMAT_LINE);
		if(!text.isEmpty() && !text.endsWith("\n") && (isFormatMissing || !missing.isEmpty())) {
			result.append(newLine);
		}
		if(text.isEmpty()) {
			result.append("# ").append(this.title).append(newLine);
		}
		if(!text.contains(Config.HELP_LINE)) {
			result.append(Config.HELP_LINE).append(newLine);
		}
		if(isFormatMissing) {
			result.append("# The next line is for the game: keep it").append(newLine).append(Config.FORMAT_LINE).append(newLine);
		}

		String section = "";
		for(Setting<?> setting: missing) {
			String settingSection = setting.getSection();
			if(!settingSection.equals(section)) {
				section = settingSection;
				result.append(newLine).append("# ===== ").append(section).append(" =====").append(newLine);
			}
			result.append("# ").append(setting.getDescription()).append(newLine);
			result.append(Config.createUnchangedLine(setting)).append(newLine);
		}
		return result.toString();
	}
}
