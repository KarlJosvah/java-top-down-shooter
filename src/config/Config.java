package config;

import java.io.IOException;
import java.io.StringReader;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.charset.StandardCharsets;

import java.util.Map;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Properties;
import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Predicate;
import java.util.logging.Logger;

import tools.Log;

// A .properties file. The first part of a key is its section: "match.respawn-delay" is in the section "match"
public abstract class Config {
	private static final Logger LOGGER = Log.get(Config.class);

	private final String title;
	private Path file = null;
	private final Map<String, Setting<?>> settings = new LinkedHashMap<String, Setting<?>>();

	protected Config(String title) {
		this.title = title;
	}

// ======================================================================================================================================================

	protected final Setting<Integer> addInt(String key, int defaultValue, int min, int max, String description) {
		return this.add(key, defaultValue, description + " (" + min + " to " + max + ")", text -> {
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
		return this.add(key, defaultValue, description + " (" + min + " to " + max + ")", text -> {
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
		return this.add(key, defaultValue, description + " (true or false)", text -> {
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
		return this.add(key, defaultValue, description + " " + Arrays.toString(choices), text -> {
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
		return this.add(control.getKey(), Bindings.parse(control.getDefaultBindings(), control.isHeld()), description, text -> Bindings.parse(text, control.isHeld()));
	}

	protected final Setting<String> addText(String key, String defaultValue, Predicate<String> isValid, String description) {
		return this.add(key, defaultValue, description, text -> {
			if(!isValid.test(text)) {
				throw new IllegalArgumentException("is not valid");
			}
			return text;
		});
	}

	private <T> Setting<T> add(String key, T defaultValue, String description, java.util.function.Function<String, T> parser) {
		Setting<T> setting = new Setting<T>(key, defaultValue, description, parser);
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
		LOGGER.warning(this.title + ": " + first.getKey() + " (" + first.get() + ") " + problem + " " + second.getKey() + " (" + second.get() + "), using the defaults for both");
		first.reset();
		second.reset();
	}

// ======================================================================================================================================================

	// Never fails: anything missing or not valid uses its default. Missing settings are added to the file.
	public final void load(Path file) {
		this.file = file;
		for(Setting<?> setting: this.settings.values()) {
			setting.reset();
		}

		Properties properties = new Properties();
		boolean isNewFile = !Files.exists(file);
		String text = "";
		if(!isNewFile) {
			try {
				text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
				if(text.startsWith("\uFEFF")) {
					// Mark that some editors, like Notepad, put at the start of the file
					text = text.substring(1);
				}
				properties.load(new StringReader(text));
			} catch(IOException | IllegalArgumentException e) {
				LOGGER.warning("Could not read " + file + ", using all the defaults: " + e);
				return;
			}
		}

		List<Setting<?>> missing = new ArrayList<Setting<?>>();
		for(Setting<?> setting: this.settings.values()) {
			String value = properties.getProperty(setting.getKey());
			if(value == null) {
				missing.add(setting);
				continue;
			}
			try {
				setting.parse(value);
			} catch(IllegalArgumentException e) {
				LOGGER.warning(file + ": " + setting.getKey() + " = " + value + " " + e.getMessage() + ", using the default " + setting.getDefaultText());
			}
		}
		for(String key: properties.stringPropertyNames()) {
			if(!this.settings.containsKey(key)) {
				LOGGER.warning(file + ": unknown setting " + key + ", ignored");
			}
		}
		this.validate();

		if(!missing.isEmpty()) {
			this.writeMissing(file, isNewFile, text, missing);
		}
	}

	// Changes a setting, and only its line in the file, to keep what the user wrote.
	// If the file cannot be written, the value is still used until the game closes.
	public final <T> void save(Setting<T> setting, T value) {
		setting.parse(value.toString());
		if(this.file == null) {
			return;
		}
		String line = setting.getKey() + " = " + setting.get().toString().replace("\\", "\\\\");
		// The line can use = or : or a space, and a \ at its end continues it on the next one
		Pattern oldLine = Pattern.compile("(?m)^(\uFEFF?)[ \\t\\f]*" + Pattern.quote(setting.getKey()) + "(?=[ \\t\\f=:\\r\\n]|$)(?:\\\\(?:\\r?\\n|.)|[^\\\\\\r\\n])*");
		Path newFile = this.file.resolveSibling(this.file.getFileName() + ".tmp");
		try {
			String text = Files.exists(this.file) ? new String(Files.readAllBytes(this.file), StandardCharsets.UTF_8) : "";
			Matcher matcher = oldLine.matcher(text);
			if(matcher.find()) {
				text = matcher.replaceAll("$1" + Matcher.quoteReplacement(line));
			} else {
				text += (text.isEmpty() || text.endsWith("\n") ? "" : System.lineSeparator()) + line + System.lineSeparator();
			}
			// Written next to it first: the settings are not lost if the game stops in the middle
			Files.createDirectories(this.file.toAbsolutePath().getParent());
			Files.write(newFile, text.getBytes(StandardCharsets.UTF_8));
			Files.move(newFile, this.file, StandardCopyOption.REPLACE_EXISTING);
		} catch(IOException e) {
			LOGGER.warning("Could not save " + setting.getKey() + " in " + this.file + ": " + e);
		}
	}

	// Only adds to the end of the file, to keep what the user wrote
	private void writeMissing(Path file, boolean isNewFile, String currentText, List<Setting<?>> missing) {
		String newLine = System.lineSeparator();
		StringBuilder result = new StringBuilder();
		if(isNewFile) {
			result.append("# ").append(this.title).append(newLine);
			result.append("# Delete a line, or the whole file, to get the default back").append(newLine);
		} else if(!currentText.isEmpty() && !currentText.endsWith("\n")) {
			result.append(newLine);
		}

		String section = "";
		for(Setting<?> setting: missing) {
			String settingSection = setting.getKey().substring(0, setting.getKey().indexOf('.'));
			if(!settingSection.equals(section)) {
				section = settingSection;
				result.append(newLine).append("# ===== ").append(section).append(" =====").append(newLine);
			}
			result.append("# ").append(setting.getDescription()).append(newLine);
			result.append(setting.getKey()).append(" = ").append(setting.getDefaultText()).append(newLine);
		}

		try {
			if(file.getParent() != null) {
				Files.createDirectories(file.getParent());
			}
			Files.write(file, result.toString().getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch(IOException e) {
			LOGGER.warning("Could not write " + file + ": " + e);
		}
	}
}
