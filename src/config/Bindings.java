package config;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

// All the keys and buttons that do the same thing
class Bindings {
	private final List<Binding> bindings;

	private Bindings(List<Binding> bindings) {
		this.bindings = bindings;
	}

// ======================================================================================================================================================

	// text: separated by commas. isHeld: see Control. Throws an IllegalArgumentException if it is not valid
	static Bindings parse(String text, boolean isHeld) {
		List<Binding> result = new ArrayList<Binding>();
		for(String part: text.split(",", -1)) {
			Binding binding = Binding.parse(part);
			if(isHeld && binding.getType() == Binding.Type.WHEEL) {
				throw new IllegalArgumentException("cannot use the mouse wheel, which is never held");
			}
			result.add(binding);
		}
		return new Bindings(result);
	}

	List<Binding> getAll() {
		return this.bindings;
	}

	boolean hasSame(Bindings other) {
		return this.bindings.stream().anyMatch(binding -> other.bindings.stream().anyMatch(binding::isSame));
	}

	// As in the config file
	@Override
	public String toString() {
		return this.bindings.stream().map(Binding::toString).collect(Collectors.joining(", "));
	}
}
