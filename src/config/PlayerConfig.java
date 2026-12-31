package config;

import java.nio.file.Path;

import tools.Log.LogLevel;

// Preferences of the player on this computer. They never change the rules of a match.
public class PlayerConfig extends Config {
	public static final Path FILE = Path.of("config", "player.properties");

	public static final int MAX_NAME_LENGTH = 16;
	public static final String DEFAULT_COLOR = "#37C2FF";

	public enum WindowMode {
		FULLSCREEN,
		BORDERLESS,
		WINDOWED
	}

// ======================================================================================================================================================

	public final Setting<String> name = this.addText("profile.name", "", text -> text.isEmpty() || PlayerConfig.isValidName(text), "Your name, up to " + PlayerConfig.MAX_NAME_LENGTH + " characters. Asked at launch if empty.");
	public final Setting<String> color = this.addText("profile.color", PlayerConfig.DEFAULT_COLOR, text -> text.matches("#[0-9a-fA-F]{6}"), "Your color, like " + PlayerConfig.DEFAULT_COLOR);

	public final Setting<WindowMode> windowMode = this.addChoice("display.window-mode", WindowMode.FULLSCREEN, "How the game is shown");
	public final Setting<Integer> windowWidth = this.addInt("display.window-width", 1280, 640, 7680, "Width in pixels, in windowed mode");
	public final Setting<Integer> windowHeight = this.addInt("display.window-height", 720, 360, 4320, "Height in pixels, in windowed mode");
	public final Setting<Double> notificationDuration = this.addDouble("display.notification-duration", 4, 0.5, 60, "Seconds that a message stays on the screen during a match");
	public final Setting<Double> effectTimerOpacity = this.addDouble("display.effect-timer-opacity", 50, 0, 100, "Opacity of the grey pie that shows the time left of a bonus or a malus, in percent");
	public final Setting<Double> hitFlashStrength = this.addDouble("display.hit-flash-strength", 35, 0, 100, "Opacity of the red flash when you are hit, in percent, 0 for no flash");
	public final Setting<Double> hitArrowDuration = this.addDouble("display.hit-arrow-duration", 1, 0.1, 10, "Seconds that the red arrow towards the shooter stays");
	public final Setting<Double> damageNumberDuration = this.addDouble("display.damage-number-duration", 0.9, 0.1, 10, "Seconds that the damage you make stays above your target");

	public final Setting<Double> flashbangVolume = this.addDouble("sound.flashbang-volume", 25, 0, 100, "Volume of the high-pitched sound of a flashbang, in percent, 0 for no sound");

	public final Setting<LogLevel> logLevel = this.addChoice("debug.log-level", LogLevel.INFO, "Least important messages to log");

// ======================================================================================================================================================

	public PlayerConfig() {
		super("Your own preferences. They only apply to you.");
	}

	// Letters of any language, numbers, spaces and a few signs
	public static boolean isNameCharacter(char character) {
		return Character.isLetterOrDigit(character) || " _-.'".indexOf(character) >= 0;
	}

	// 0xRRGGBB
	public int getColorValue() {
		return Integer.parseInt(this.color.get().substring(1), 16);
	}

	public static boolean isValidName(String name) {
		return !name.trim().isEmpty() && name.length() <= PlayerConfig.MAX_NAME_LENGTH && name.chars().allMatch(character -> PlayerConfig.isNameCharacter((char) character));
	}

	public static PlayerConfig load() {
		PlayerConfig result = new PlayerConfig();
		result.load(PlayerConfig.FILE);
		return result;
	}
}
