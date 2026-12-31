package root;

import net.Protocol;

// Version of the game, for the players. To change by hand, with the same number as the git tag.
public class Version {
	public static final String NAME = "0.6.3";

	private Version() {
	}

	// The protocol tells who can play together: see Protocol.VERSION
	public static String getText() {
		return "Version " + Version.NAME + "  -  Protocol " + Protocol.VERSION;
	}
}
