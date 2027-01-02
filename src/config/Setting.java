package config;

import java.util.function.Function;

// One value of a config file, always valid: it keeps its default until a valid text is parsed
public class Setting<T> {
	private final String key;
	private final String description;
	private T defaultValue;
	private final Function<String, T> parser;

	private volatile T value;
	// By the player, in the file. It can be the same as the default.
	private boolean isChosen = false;

	// parser: must throw an IllegalArgumentException, with a readable message, when the text is not valid
	Setting(String key, T defaultValue, String description, Function<String, T> parser) {
		this.key = key;
		this.defaultValue = defaultValue;
		this.description = description;
		this.parser = parser;
		this.value = defaultValue;
	}

// ======================================================================================================================================================

	public T get() {
		return this.value;
	}

	public String getKey() {
		return this.key;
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
