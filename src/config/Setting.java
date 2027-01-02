package config;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

// One value of a config file, always valid: it keeps its default until a valid text is parsed
public class Setting<T> {
	// How the player changes it in the options
	public enum Kind {
		SWITCH,
		NUMBER,
		CHOICE,
		TEXT,
		COLOR,
		KEYS
	}

	// Words of the keys that are not written like the others
	private static final Map<String, String> SPECIAL_WORDS = Map.of("hp", "HP", "hud", "HUD", "afk", "AFK", "smg", "SMG");

	private final String key;
	private final Kind kind;
	private final String title;
	// Only for a CHOICE
	private final List<String> choices;
	private final String description;
	private T defaultValue;
	private final Function<String, T> parser;

	private volatile T value;
	// By the player, in the file. It can be the same as the default.
	private boolean isChosen = false;

	// parser: must throw an IllegalArgumentException, with a readable message, when the text is not valid
	// title: null to make it from the key
	Setting(String key, Kind kind, String title, List<String> choices, T defaultValue, String description, Function<String, T> parser) {
		this.key = key;
		this.kind = kind;
		this.title = title == null ? Setting.createTitle(key) : title;
		this.choices = choices;
		this.defaultValue = defaultValue;
		this.description = description;
		this.parser = parser;
		this.value = defaultValue;
	}

// ======================================================================================================================================================

	// "Fire rate" for "guns.fire-rate"
	private static String createTitle(String key) {
		String result = "";
		for(String word: key.substring(key.indexOf('.') + 1).split("-")) {
			result += (result.isEmpty() ? "" : " ") + Setting.SPECIAL_WORDS.getOrDefault(word, word);
		}
		return result.substring(0, 1).toUpperCase(Locale.ROOT) + result.substring(1);
	}

	public T get() {
		return this.value;
	}

	public String getKey() {
		return this.key;
	}

	public Kind getKind() {
		return this.kind;
	}

	public String getTitle() {
		return this.title;
	}

	// The first part of the key
	public String getSection() {
		return this.key.substring(0, this.key.indexOf('.'));
	}

	// As in the file
	public List<String> getChoices() {
		return this.choices;
	}

	// As in the file
	public String getText() {
		return this.value.toString();
	}

	public boolean isDefault() {
		return this.getText().equals(this.getDefaultText());
	}

	public String getDescription() {
		return this.description;
	}

	public String getDefaultText() {
		return this.defaultValue.toString();
	}

// ======================================================================================================================================================

	void parse(String text) {
		this.value = this.parser.apply(text.trim());
	}

	// From the file
	void choose(String text) {
		this.parse(text);
		this.isChosen = true;
	}

	void reset() {
		this.value = this.defaultValue;
		this.isChosen = false;
	}

	boolean isChosen() {
		return this.isChosen;
	}

	// What the player chose does not change
	void setDefault(T newDefault) {
		this.defaultValue = newDefault;
		if(!this.isChosen) {
			this.value = newDefault;
		}
	}
}
