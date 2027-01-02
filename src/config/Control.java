package config;

import java.util.Locale;

// Everything that a player can do with a key or the mouse during a match. Esc and the menus are not here: they never change.
public enum Control {
	MOVE_UP("Move up", "W, UP", true),
	MOVE_LEFT("Move left", "A, LEFT", true),
	MOVE_DOWN("Move down", "S, DOWN", true),
	MOVE_RIGHT("Move right", "D, RIGHT", true),
	SHOOT("Shoot, or throw", "MOUSE_LEFT", true),
	DODGE("Dodge", "SPACE", false),
	RELOAD("Reload", "R", false),
	SWITCH_GUN("Switch gun", "WHEEL_UP, WHEEL_DOWN", false),
	ZOOM_IN("Zoom in, with a scope", "CTRL+WHEEL_UP", false),
	ZOOM_OUT("Zoom out, with a scope", "CTRL+WHEEL_DOWN", false),
	PICK_UP("Pick up a gun", "F", false),
	NEXT_GUN("Next gun to pick up", "MOUSE_RIGHT", false),
	DROP("Drop what is selected", "CTRL+Q", false),
	THROWABLE_1("Throwable 1", "G", false),
	THROWABLE_2("Throwable 2", "MOUSE_MIDDLE", false),
	STORED_1("Stored bonus / malus 1", "1, NUMPAD1", false),
	STORED_2("Stored bonus / malus 2", "2, NUMPAD2", false),
	STORED_3("Stored bonus / malus 3", "3, NUMPAD3", false),
	STORED_4("Stored bonus / malus 4", "4, NUMPAD4", false),
	STORED_5("Stored bonus / malus 5", "5, NUMPAD5", false),
	STORED_6("Stored bonus / malus 6", "6, NUMPAD6", false),
	BAG("Bag", "B", false),
	SCOREBOARD("Scoreboard", "TAB", true),
	LOG("Game log", "L", false);

	private final String title;
	private final String defaultBindings;
	private final boolean isHeld;

	private Control(String title, String defaultBindings, boolean isHeld) {
		this.title = title;
		this.defaultBindings = defaultBindings;
		this.isHeld = isHeld;
	}

// ======================================================================================================================================================

	// number: from 0
	public static Control getThrowable(int number) {
		return Control.values()[Control.THROWABLE_1.ordinal() + number];
	}

	// Same
	public static Control getStored(int number) {
		return Control.values()[Control.STORED_1.ordinal() + number];
	}

	public String getTitle() {
		return this.title;
	}

	// Same places on both keyboards: W and A are where Z and Q are on an AZERTY one
	String getDefaultBindings(boolean isAzerty) {
		if(isAzerty && this == MOVE_UP) {
			return "Z, UP";
		}
		if(isAzerty && this == MOVE_LEFT) {
			return "Q, LEFT";
		}
		if(isAzerty && this == DROP) {
			return "CTRL+A";
		}
		return this.defaultBindings;
	}

	// True if it works as long as the key is down: the mouse wheel cannot do it
	boolean isHeld() {
		return this.isHeld;
	}

	// Like "controls.move-up"
	String getKey() {
		return "controls." + this.name().toLowerCase(Locale.ROOT).replace('_', '-');
	}
}
