package config;

import java.nio.file.Path;

import tools.Log.LogLevel;

// Preferences of the player on this computer. They never change the rules of a match.
public class PlayerConfig extends Config {
	public static final Path FILE = Path.of("config", "player.properties");

	public enum WindowMode {
		FULLSCREEN,
		BORDERLESS,
		WINDOWED
	}

// ======================================================================================================================================================

	public final Setting<WindowMode> windowMode = this.addChoice("display.window-mode", WindowMode.FULLSCREEN, "How the game is shown");
	public final Setting<Integer> windowWidth = this.addInt("display.window-width", 1280, 640, 7680, "Width in pixels, in windowed mode");
	public final Setting<Integer> windowHeight = this.addInt("display.window-height", 720, 360, 4320, "Height in pixels, in windowed mode");

	public final Setting<LogLevel> logLevel = this.addChoice("debug.log-level", LogLevel.INFO, "Least important messages to log");

// ======================================================================================================================================================

	public PlayerConfig() {
		super("Your own preferences. They only apply to you.");
	}

	public static PlayerConfig load() {
		PlayerConfig result = new PlayerConfig();
		result.load(PlayerConfig.FILE);
		return result;
	}
}
