package config;

import java.util.Map;
import java.util.List;
import java.util.EnumMap;
import java.util.ArrayList;
import java.util.logging.Logger;

import tools.Log;
import tools.GameFolder;
import tools.Log.LogLevel;

// Preferences of the player on this computer. They never change the rules of a match.
public class PlayerConfig extends Config {
	private static final Logger LOGGER = Log.get(PlayerConfig.class);

	private static final String FILE_NAME = "player.properties";

	public static final int MAX_NAME_LENGTH = 16;
	public static final String DEFAULT_COLOR = "#37C2FF";

	public enum WindowMode {
		FULLSCREEN,
		BORDERLESS,
		WINDOWED
	}

// ======================================================================================================================================================

	public final Setting<String> name = this.addText("profile.name", "", text -> text.isEmpty() || PlayerConfig.isValidName(text), "Your name, up to " + PlayerConfig.MAX_NAME_LENGTH + " characters. Asked at launch if empty.");
	public final Setting<String> color = this.addColor("profile.color", PlayerConfig.DEFAULT_COLOR, "Your color");

	private final Setting<KeyboardType> keyboard = this.addChoice("controls.keyboard", KeyboardType.AUTO, "Your keyboard, for the default keys: AZERTY moves with Z, Q, S, D. AUTO follows the language of the keyboard when the game starts.");
	private final Map<Control, Setting<Bindings>> bindings = this.addControls();

	public final Setting<String> commandKey = this.addText("controls.command-line", "/", PlayerConfig::isCommandKey, "The sign that opens the command line, found from what your keyboard writes. Only one, and not a letter or a number. During a match, it does not open it if its key already does something else.");

	public final Setting<Integer> commandHistory = this.addInt("command.history", 50, 0, 1000, "Number of previous lines that Up brings back in the command line");
	public final Setting<Double> commandAnswerDuration = this.addDouble("command.answer-duration", 4, 0.5, 60, "Seconds that the answer to a command stays on the screen");

	public final Setting<WindowMode> windowMode = this.addChoice("display.window-mode", WindowMode.FULLSCREEN, "How the game is shown");
	public final Setting<Integer> windowWidth = this.addInt("display.window-width", 1280, 640, 7680, "Width in pixels, in windowed mode");
	public final Setting<Integer> windowHeight = this.addInt("display.window-height", 720, 360, 4320, "Height in pixels, in windowed mode");
	public final Setting<Double> hudSize = this.addDouble("display.hud-size", 100, 50, 200, "Size of what is over the match, in percent. It also grows with the window.");
	public final Setting<Double> hudMargin = this.addDouble("display.hud-margin", 16, 0, 60, "Space between it and the sides of the screen, in pixels in a window of 1280 x 720");
	public final Setting<Double> boxOpacity = this.addDouble("display.box-opacity", 85, 0, 100, "Opacity of its boxes, in percent");
	public final Setting<Double> boxCorners = this.addDouble("display.box-corners", 6, 0, 20, "Radius of the corners of the boxes, in pixels, 0 for square ones");
	public final Setting<Double> notificationDuration = this.addDouble("display.notification-duration", 4, 0.5, 60, "Seconds that a message stays on the screen during a match");
	public final Setting<Double> selectedNameDuration = this.addDouble("display.selected-name-duration", 1.5, 0, 60, "Seconds that the name of the gun or of the item that you have just selected stays on the screen, 0 to never show it");
	public final Setting<Boolean> killVisuals = this.addBoolean("display.kill-message-visuals", true, "The messages about kills have the colors of the players and the drawing of what was used. If not, only their text.");
	public final Setting<Boolean> smoothMinimap = this.addBoolean("display.smooth-minimap", true, "Smooth sides for your field of view on the minimap. Without it, each tile is seen or not.");
	public final Setting<Boolean> zoomIndicator = this.addBoolean("display.zoom-indicator", true, "Show the zoom above your life, with a scope");
	public final Setting<Integer> zoomIndicatorSteps = this.addInt("display.zoom-indicator-steps", 5, 2, 20, "Small dots on the line of the zoom. They do not change how you zoom.");
	public final Setting<Boolean> autoZoom = this.addBoolean("display.auto-zoom", true, "The zoom goes to its maximum when you select a gun with a scope, or when your gun gets one");
	public final Setting<Double> lastDeathDuration = this.addDouble("display.last-death-duration", 60, 0, 3600, "Seconds that a cross shows your last death on the minimap, 0 to never show it");
	public final Setting<Double> lastDeathDistance = this.addDouble("display.last-death-distance", 80, 0, 2000, "The cross disappears when you come back this close to it, in pixels");
	public final Setting<Double> memoryDuration = this.addDouble("display.memory-duration", 1.5, 0, 60, "Seconds that what you have just seen stays visible in the dark, 0 for never. Never longer than the host allows.");
	public final Setting<Double> memoryOpacity = this.addDouble("display.memory-opacity", 50, 0, 100, "Opacity of what you have just seen, in percent");
	public final Setting<String> noiseAreaColor = this.addColor("display.noise-area-color", "#FF2D2D", "Color of the areas that show what you hear in the dark");
	public final Setting<Double> noiseAreaOpacity = this.addDouble("display.noise-area-opacity", 35, 0, 100, "Opacity of these areas when they appear, in percent, 0 for none");
	public final Setting<Double> aimLineOpacity = this.addDouble("display.aim-line-opacity", 78, 0, 100, "Opacity of the white aim line where it starts, in percent, 0 for no line. The red lines do not change.");
	public final Setting<Double> farLineOpacity = this.addDouble("display.red-line-far-opacity", 25, 0, 100, "Opacity of a red line beyond the range of the gun, in percent of the rest of the line, 0 to hide this part");
	public final Setting<Double> effectTimerOpacity = this.addDouble("display.effect-timer-opacity", 50, 0, 100, "Opacity of the grey pie that shows the time left of a bonus or a malus, in percent");
	public final Setting<Double> hitFlashStrength = this.addDouble("display.hit-flash-strength", 35, 0, 100, "Opacity of the red flash when you are hit, in percent, 0 for no flash");
	public final Setting<Double> hitArrowDuration = this.addDouble("display.hit-arrow-duration", 1, 0.1, 10, "Seconds that the red arrow towards the shooter stays");
	public final Setting<Double> damageNumberDuration = this.addDouble("display.damage-number-duration", 0.9, 0.1, 10, "Seconds that the damage you make stays above your target");

	public final Setting<Double> volume = this.addDouble("sound.volume", 100, 0, 100, "Volume of all the sounds, in percent, 0 for a silent game");
	public final Setting<Double> gunsVolume = this.addDouble("sound.guns-volume", 100, 0, 100, "Volume of the shots, in percent of all the sounds");
	public final Setting<Double> blastsVolume = this.addDouble("sound.blasts-volume", 100, 0, 100, "Same for the blasts");
	public final Setting<Double> actionsVolume = this.addDouble("sound.actions-volume", 100, 0, 100, "Same for the other things that the players do: reload, dodge, switch, throw, steps, hits taken, destructibles");
	public final Setting<Double> interfaceVolume = this.addDouble("sound.interface-volume", 100, 0, 100, "Same for the menus, and for what only you hear: hits, kills and pickups");
	public final Setting<Double> flashbangVolume = this.addDouble("sound.flashbang-volume", 25, 0, 100, "Volume of the high-pitched sound of a flashbang, in percent, 0 for no sound");

	public final Setting<Double> sideStrength = this.addDouble("sound.side-strength", 85, 0, 100, "How much a sound on one side is weaker in the other ear, in percent, 0 to hear everything in the middle");
	public final Setting<Double> soundDelay = this.addDouble("sound.delay", 0.05, 0.02, 0.5, "Seconds between the game and the sound card. Increase it if the sounds crackle.");

	public final Setting<LogLevel> logLevel = this.addChoice("debug.log-level", LogLevel.INFO, "Least important messages to log");

// ======================================================================================================================================================

	private final KeyboardType detectedKeyboard;

	public PlayerConfig() {
		this(KeyboardType.QWERTY);
	}

	// detectedKeyboard: the one of the system, never AUTO
	PlayerConfig(KeyboardType detectedKeyboard) {
		super("Your own preferences. They only apply to you.");
		this.detectedKeyboard = detectedKeyboard;
	}

	private Map<Control, Setting<Bindings>> addControls() {
		Map<Control, Setting<Bindings>> result = new EnumMap<Control, Setting<Bindings>>(Control.class);
		for(Control control: Control.values()) {
			// Only once for all of them
			String help = control.ordinal() == 0 ? ". For each action: names separated by commas, like A, SPACE, F5, NUMPAD1, SHIFT, MOUSE_LEFT, MOUSE_MIDDLE, MOUSE_RIGHT, MOUSE_4, MOUSE_5, WHEEL_UP, WHEEL_DOWN, or with Ctrl like CTRL+Q" : "";
			result.put(control, this.addBindings(control, control.getTitle() + help));
		}
		return result;
	}

	Setting<Bindings> getBindings(Control control) {
		return this.bindings.get(control);
	}

	// Null for a setting that is not about keys
	public Control getControl(Setting<?> setting) {
		return this.bindings.keySet().stream().filter(control -> this.getBindings(control) == setting).findFirst().orElse(null);
	}

	// What already uses this key, or null. Without the one that the player is changing
	public Control findOther(Control changed, Binding binding) {
		return this.bindings.keySet().stream().filter(control -> control != changed && this.getBindings(control).get().getAll().stream().anyMatch(binding::isSame)).findFirst().orElse(null);
	}

	@Override
	public String getApplyText(Setting<?> setting) {
		if(setting == this.windowMode || setting == this.windowWidth || setting == this.windowHeight || setting == this.soundDelay) {
			return "Used after a restart of the game.";
		}
		return setting == this.name || setting == this.color ? "Used from your next match." : "";
	}

	// Without a name, the game cannot be played
	@Override
	public boolean canReset(Setting<?> setting) {
		return setting != this.name;
	}

	@Override
	protected void updateDefaults() {
		KeyboardType type = this.keyboard.get() == KeyboardType.AUTO ? this.detectedKeyboard : this.keyboard.get();
		this.setDefaultBindings(type == KeyboardType.AZERTY);
		if(type == KeyboardType.AZERTY && this.hasChosenDefaultKey()) {
			// The keys that the player chose come first
			LOGGER.info("The default keys stay those of a QWERTY keyboard: the ones of an AZERTY keyboard are already used");
			this.setDefaultBindings(false);
		}
	}

	private void setDefaultBindings(boolean isAzerty) {
		for(Control control: Control.values()) {
			this.getBindings(control).setDefault(Bindings.parse(control.getDefaultBindings(isAzerty), control.isHeld()));
		}
	}

	// True if a key that the player chose is also a default of something else
	private boolean hasChosenDefaultKey() {
		List<Bindings> chosen = new ArrayList<Bindings>();
		List<Bindings> defaults = new ArrayList<Bindings>();
		for(Setting<Bindings> setting: this.bindings.values()) {
			(setting.isChosen() ? chosen : defaults).add(setting.get());
		}
		return chosen.stream().anyMatch(first -> defaults.stream().anyMatch(first::hasSame));
	}

	// The same key cannot do two things. The defaults have no such problem, so this always ends.
	@Override
	protected void validate() {
		boolean hasChanged = true;
		while(hasChanged) {
			hasChanged = false;
			for(Control first: Control.values()) {
				for(Control second: Control.values()) {
					if(first.compareTo(second) < 0 && this.getBindings(first).get().hasSame(this.getBindings(second).get())) {
						this.resetBoth(this.getBindings(first), this.getBindings(second), "shares a key with");
						hasChanged = true;
					}
				}
			}
		}
	}

	// Letters of any language, numbers, spaces and a few signs
	public static boolean isNameCharacter(char character) {
		return Character.isLetterOrDigit(character) || " _-.'".indexOf(character) >= 0;
	}

	private static boolean isCommandKey(String text) {
		return text.length() == 1 && text.charAt(0) > ' ' && !Character.isLetterOrDigit(text.charAt(0)) && !Character.isISOControl(text.charAt(0));
	}

	// 0xRRGGBB
	public int getColorValue() {
		return Integer.parseInt(this.color.get().substring(1), 16);
	}

	public static boolean isValidName(String name) {
		return !name.trim().isEmpty() && name.length() <= PlayerConfig.MAX_NAME_LENGTH && name.chars().allMatch(character -> PlayerConfig.isNameCharacter((char) character));
	}

	public static PlayerConfig load() {
		PlayerConfig result = new PlayerConfig(KeyboardType.detect());
		result.load(GameFolder.getConfig().resolve(PlayerConfig.FILE_NAME));
		return result;
	}
}
