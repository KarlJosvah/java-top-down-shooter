package config;

import java.awt.event.KeyEvent;

import java.lang.reflect.Field;

import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.HashMap;

// A key, a mouse button or a direction of the mouse wheel, alone or with Ctrl
public class Binding {
	public enum Type {
		KEY,
		BUTTON,
		WHEEL
	}

	// Directions of the wheel, like in the mouse events
	public static final int WHEEL_UP = -1;
	public static final int WHEEL_DOWN = 1;

	private static final String CTRL_PREFIX = "CTRL+";
	private static final String CTRL_TITLE = "Ctrl + ";
	private static final int SHORT_LENGTH = 2;
	// Used by the game itself: see Main
	private static final Set<Integer> RESERVED_KEYS = Set.of(KeyEvent.VK_ESCAPE, KeyEvent.VK_F1, KeyEvent.VK_F2, KeyEvent.VK_F3);

	// Name in the config file, and what it is
	private static final Map<String, Binding> BINDINGS = new HashMap<String, Binding>();

	static {
		// Every key that Java knows: "SPACE" for KeyEvent.VK_SPACE
		for(Field field: KeyEvent.class.getFields()) {
			if(field.getName().startsWith("VK_") && !field.getName().equals("VK_UNDEFINED")) {
				String name = field.getName().substring(3);
				try {
					String title = name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
					Binding.add(new Binding(Type.KEY, field.getInt(null), false, name, title, title.substring(0, Math.min(Binding.SHORT_LENGTH, title.length()))));
				} catch(IllegalAccessException e) {
					// Never: all of them are public
					throw new IllegalStateException(e);
				}
			}
		}
		Binding.add(new Binding(Type.KEY, KeyEvent.VK_CONTROL, false, "CTRL", "Ctrl", "Ct"));
		Binding.add(new Binding(Type.BUTTON, 1, false, "MOUSE_LEFT", "Left click", "LC"));
		Binding.add(new Binding(Type.BUTTON, 2, false, "MOUSE_MIDDLE", "Middle click", "MC"));
		Binding.add(new Binding(Type.BUTTON, 3, false, "MOUSE_RIGHT", "Right click", "RC"));
		Binding.add(new Binding(Type.BUTTON, 4, false, "MOUSE_4", "Mouse 4", "M4"));
		Binding.add(new Binding(Type.BUTTON, 5, false, "MOUSE_5", "Mouse 5", "M5"));
		Binding.add(new Binding(Type.WHEEL, Binding.WHEEL_UP, false, "WHEEL_UP", "Scroll up", "SU"));
		Binding.add(new Binding(Type.WHEEL, Binding.WHEEL_DOWN, false, "WHEEL_DOWN", "Scroll down", "SD"));
	}

	private final Type type;
	private final int code;
	private final boolean hasCtrl;
	private final String name;
	private final String title;
	private final String shortTitle;

	private Binding(Type type, int code, boolean hasCtrl, String name, String title, String shortTitle) {
		this.type = type;
		this.code = code;
		this.hasCtrl = hasCtrl;
		this.name = name;
		this.title = title;
		this.shortTitle = shortTitle;
	}

// ======================================================================================================================================================

	private static void add(Binding binding) {
		Binding.BINDINGS.put(binding.name, binding);
	}

	// text: like "SPACE", "MOUSE_LEFT" or "CTRL+Q". Throws an IllegalArgumentException if it is not valid
	static Binding parse(String text) {
		String name = text.trim().toUpperCase(Locale.ROOT).replace(" ", "");
		boolean hasCtrl = name.startsWith(Binding.CTRL_PREFIX);
		Binding result = Binding.BINDINGS.get(hasCtrl ? name.substring(Binding.CTRL_PREFIX.length()) : name);
		if(result == null) {
			throw new IllegalArgumentException("has an unknown key: " + text.trim());
		}
		if(result.type == Type.KEY && Binding.RESERVED_KEYS.contains(result.code)) {
			throw new IllegalArgumentException("cannot use " + result.name + ", which has another use");
		}
		if(!hasCtrl) {
			return result;
		}
		String title = result.type == Type.KEY ? result.title : result.title.toLowerCase(Locale.ROOT);
		return new Binding(result.type, result.code, true, Binding.CTRL_PREFIX + result.name, Binding.CTRL_TITLE + title, result.shortTitle);
	}

	// What the player has just pressed, or null if the game does not know it. Some keys have two names: always the same one is used.
	public static Binding find(Type type, int code, boolean hasCtrl) {
		if(type == Type.KEY && code == KeyEvent.VK_CONTROL) {
			return Binding.BINDINGS.get("CTRL");
		}
		String name = Binding.BINDINGS.values().stream().filter(binding -> binding.type == type && binding.code == code).map(Binding::toString).sorted().findFirst().orElse(null);
		return name == null || type == Type.KEY && Binding.RESERVED_KEYS.contains(code) ? null : Binding.parse((hasCtrl ? Binding.CTRL_PREFIX : "") + name);
	}

	// code: a key like KeyEvent.VK_SPACE, a button like MouseEvent.BUTTON1, or a direction of the wheel
	boolean isFor(Type otherType, int otherCode, boolean isWithCtrl) {
		return this.type == otherType && this.code == otherCode && this.hasCtrl == isWithCtrl;
	}

	boolean isSame(Binding other) {
		return this.isFor(other.type, other.code, other.hasCtrl);
	}

// ======================================================================================================================================================

	public Type getType() {
		return this.type;
	}

	public int getCode() {
		return this.code;
	}

	boolean hasCtrl() {
		return this.hasCtrl;
	}

	// For the players, like "Ctrl + Q"
	public String getTitle() {
		return this.title;
	}

	// 1 or 2 letters
	String getShortTitle() {
		return this.shortTitle;
	}

	// As in the config file
	@Override
	public String toString() {
		return this.name;
	}
}
