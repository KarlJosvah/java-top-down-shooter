package config;

import java.awt.im.InputContext;

import java.util.Set;
import java.util.Locale;

// Where the letters are. The default keys depend on it.
public enum KeyboardType {
	// The one of the system
	AUTO,
	QWERTY,
	AZERTY;

	// They write in French, but without an AZERTY keyboard
	private static final Set<String> OTHER_COUNTRIES = Set.of("CA", "CH", "LU");

	// Never AUTO: QWERTY if it is not known
	static KeyboardType detect() {
		try {
			return KeyboardType.get(InputContext.getInstance().getLocale());
		} catch(RuntimeException | Error e) {
			// Without a screen
			return QWERTY;
		}
	}

	// locale: language of the keyboard, or null
	static KeyboardType get(Locale locale) {
		if(locale == null) {
			return QWERTY;
		}
		boolean isFrench = locale.getLanguage().equals("fr") && !KeyboardType.OTHER_COUNTRIES.contains(locale.getCountry());
		return isFrench || locale.getLanguage().equals("nl") && locale.getCountry().equals("BE") ? AZERTY : QWERTY;
	}
}
