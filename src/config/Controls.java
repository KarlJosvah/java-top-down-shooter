package config;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.function.Predicate;

// The keys and buttons that the player chose
public class Controls {
	private static final String SCROLL_TITLE = "Scroll";
	private static final String CTRL_SCROLL_TITLE = "Ctrl + scroll";

	private final PlayerConfig config;

	public Controls(PlayerConfig config) {
		this.config = config;
	}

// ======================================================================================================================================================

	private List<Binding> getBindings(Control control) {
		return this.config.getBindings(control).get().getAll();
	}

	// What it does, or null. type and code: see Binding. With Ctrl, something without it still works, unless this exact combination does something else.
	public Control find(Binding.Type type, int code, boolean isCtrlDown) {
		Control result = isCtrlDown ? this.findExact(type, code, true) : null;
		return result == null ? this.findExact(type, code, false) : result;
	}

	private Control findExact(Binding.Type type, int code, boolean isWithCtrl) {
		for(Control control: Control.values()) {
			for(Binding binding: this.getBindings(control)) {
				if(binding.isFor(type, code, isWithCtrl)) {
					return control;
				}
			}
		}
		return null;
	}

	// isDown: tells if a key or a button is down, without looking at Ctrl
	public boolean isHeld(Control control, boolean isCtrlDown, Predicate<Binding> isDown) {
		for(Binding binding: this.getBindings(control)) {
			if(isDown.test(binding) && this.find(binding.getType(), binding.getCode(), isCtrlDown) == control) {
				return true;
			}
		}
		return false;
	}

// ======================================================================================================================================================

	// All the ways to do one of these things, like "W / Up"
	public String getTitle(Control... controls) {
		List<Binding> bindings = new ArrayList<Binding>();
		for(Control control: controls) {
			bindings.addAll(this.getBindings(control));
		}
		List<String> titles = new ArrayList<String>();
		for(boolean hasCtrl: new boolean[] {false, true}) {
			// Both directions of the wheel are simply a scroll
			List<Binding> wheel = bindings.stream().filter(binding -> binding.getType() == Binding.Type.WHEEL && binding.hasCtrl() == hasCtrl).collect(Collectors.toList());
			if(wheel.stream().map(Binding::getCode).distinct().count() == 2) {
				bindings.removeAll(wheel);
				titles.add(hasCtrl ? Controls.CTRL_SCROLL_TITLE : Controls.SCROLL_TITLE);
			}
		}
		bindings.forEach(binding -> titles.add(binding.getTitle()));
		return String.join(" / ", titles);
	}

	// Only the first way
	public String getFirstTitle(Control control) {
		return this.getBindings(control).get(0).getTitle();
	}

	// The sign that opens the command line
	public String getCommandKey() {
		return this.config.commandKey.get();
	}

	// Same as getFirstTitle, with 1 or 2 letters
	public String getShortTitle(Control control) {
		return this.getBindings(control).get(0).getShortTitle();
	}
}
