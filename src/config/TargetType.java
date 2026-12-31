package config;

// Behaviors of the targets of the training ground, with their character in a map file
public enum TargetType {
	STILL('T'),
	// Left and right
	HORIZONTAL('-'),
	// Up and down
	VERTICAL('|'),
	CIRCLE('O'),
	RANDOM('R'),
	// It appears and disappears
	HIDING('H');

	private final char character;

	private TargetType(char character) {
		this.character = character;
	}

	public char getCharacter() {
		return this.character;
	}
}
