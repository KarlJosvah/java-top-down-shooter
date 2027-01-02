package sound;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.Paths;

import java.util.Set;
import java.util.List;
import java.util.Arrays;
import java.util.HashSet;
import java.util.stream.Stream;
import java.util.stream.Collectors;

import org.junit.Test;

import config.GunType;
import config.MatchConfig;
import config.PlayerConfig;

public class SoundsTest {
	// Nobody has to hear the tests: what is played is only written here
	private static class SilentMixer extends Mixer {
		private double left = 0;
		private double right = 0;
		private boolean isAlone = false;

		private SilentMixer() {
			super(0.05);
		}

		@Override
		void play(float[] samples, double left, double right, boolean isAlone) {
			this.left = left;
			this.right = right;
			this.isAlone = isAlone;
		}
	}

	private final PlayerConfig config = new PlayerConfig();
	private final MatchConfig rules = new MatchConfig();
	private final SilentMixer mixer = new SilentMixer();
	private final Sounds sounds = new Sounds(this.config, this.rules, this.mixer);

	@Test
	public void everyNameHasItsOwnSound() {
		Set<Integer> different = new HashSet<Integer>();
		for(Sound sound: Sound.values()) {
			float[] samples = this.sounds.getSamples(sound);
			double highest = 0;
			for(float sample: samples) {
				highest = Math.max(highest, Math.abs(sample));
			}
			assertTrue(sound + " " + highest, highest > 0.1 && highest <= 1);
			// Else it makes a click
			assertEquals(sound.name(), 0, samples[0], 0.01);
			assertEquals(sound.name(), 0, samples[samples.length - 1], 0.01);
			different.add(Arrays.hashCode(samples));
		}
		assertEquals(Sound.values().length, different.size());
		for(GunType type: GunType.values()) {
			assertEquals(Sound.Group.GUNS, Sound.getShot(type).group);
		}
	}

	@Test
	public void flashbangHasItsPitchAndFadesOut() throws Exception {
		this.rules.change(this.rules.tonePitch, "1000");
		this.rules.change(this.rules.toneDuration, "1");
		float[] samples = new Sounds(this.config, this.rules, this.mixer).getSamples(Sound.FLASHBANG);
		assertEquals(44100, samples.length);
		int nbWaves = 0;
		double highestAtTheEnd = 0;
		for(int i = 1; i < samples.length; i++) {
			nbWaves += samples[i - 1] < 0 && samples[i] >= 0 ? 1 : 0;
			highestAtTheEnd = i > 40000 ? Math.max(highestAtTheEnd, samples[i]) : 0;
		}
		assertEquals(1000, nbWaves, 5);
		assertTrue("" + highestAtTheEnd, highestAtTheEnd < 0.1);
	}

	@Test
	public void volumesAreMultiplied() throws Exception {
		this.config.change(this.config.volume, "50");
		this.config.change(this.config.gunsVolume, "40");
		this.config.change(this.config.blastsVolume, "0");
		this.sounds.play(Sound.SHOT_PISTOL);
		assertEquals(0.2, this.mixer.left, 1E-9);
		assertEquals(0.2, this.mixer.right, 1E-9);
		this.sounds.play(Sound.SHOT_PISTOL, 0.5, 0);
		assertEquals(0.1, this.mixer.left, 1E-9);
		this.sounds.play(Sound.BLAST);
		assertEquals(0, this.mixer.left, 1E-9);
		this.sounds.play(Sound.MENU);
		assertEquals(0.5, this.mixer.left, 1E-9);
		assertTrue(this.mixer.isAlone);
	}

	@Test
	public void soundComesFromItsSide() throws Exception {
		this.sounds.play(Sound.STEP, 1, 1);
		assertEquals(1, this.mixer.right, 1E-9);
		assertEquals(Math.sqrt(0.15), this.mixer.left, 1E-9);
		this.sounds.play(Sound.STEP, 1, -0.5);
		assertEquals(1, this.mixer.left, 1E-9);
		assertTrue(this.mixer.right < 1 && this.mixer.right > 0.5);
		this.config.change(this.config.sideStrength, "0");
		this.sounds.play(Sound.STEP, 1, 1);
		assertEquals(1, this.mixer.left, 1E-9);
	}

	@Test
	public void soundsAreMadeOnce() {
		assertSame(this.sounds.getSamples(Sound.BLAST), new Sounds(this.config, this.rules, this.mixer).getSamples(Sound.BLAST));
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
