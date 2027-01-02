package sound;

import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.Paths;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Stream;
import java.util.stream.Collectors;

import org.junit.Test;

import config.MatchConfig;
import config.PlayerConfig;

public class SoundsTest {
	// Without a sound card, they only do nothing
	@Test
	public void everyNameHasASound() throws Exception {
		MatchConfig rules = new MatchConfig();
		// Nobody has to hear the tests
		rules.change(rules.toneDuration, "0");
		Sounds sounds = new Sounds(new PlayerConfig(), rules);
		Sounds.menuClip = null;
		for(Sound sound: Sound.values()) {
			sounds.play(sound);
		}
	}

	@Test
	public void nothingElseKnowsHowSoundsAreMade() throws Exception {
		try(Stream<Path> files = Files.walk(Paths.get("src"))) {
			List<String> users = files.filter(file -> file.toString().endsWith(".java") && SoundsTest.usesSoundCard(file)).map(file -> file.getParent().getFileName().toString()).distinct().collect(Collectors.toList());
			assertEquals(Arrays.asList("sound"), users);
		}
	}

	private static boolean usesSoundCard(Path file) {
		try {
			return new String(Files.readAllBytes(file), "UTF-8").contains("javax.sound");
		} catch(Exception e) {
			throw new IllegalStateException(e);
		}
	}
}
