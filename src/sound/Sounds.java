package sound;

import java.util.logging.Logger;

import java.io.BufferedInputStream;

import javax.sound.sampled.Clip;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.AudioInputStream;

import config.MatchConfig;
import config.PlayerConfig;

import tools.Log;
import tools.AssetsLoader;

// Plays every sound by its name. It is the only class that knows how they are made, and how loud they are:
// to replace one, for example with a recorded file, nothing else changes.
public class Sounds {
	private static final Logger LOGGER = Log.get(Sounds.class);

	private static final String MENU_FILE_PATH = "pickup-coin-2.wav";
	// In percent, from the lowest to the highest gain of the sound card
	private static final double MENU_VOLUME = 80;

	// Loaded once and never closed: in Java 11, closing a sound that has just played can block for 2 seconds
	// Null if it could not be loaded
	static Clip menuClip = null;
	private static boolean isLoaded = false;

	private final PlayerConfig config;
	private final MatchConfig rules;

	// config: for the volumes, rules: those of the host during a match
	public Sounds(PlayerConfig config, MatchConfig rules) {
		this.config = config;
		this.rules = rules;
		Sounds.load();
	}

// ======================================================================================================================================================

	// Before the first one is played, else it would be late. Without a sound card, the game is only silent.
	private static void load() {
		if(Sounds.isLoaded) {
			return;
		}
		Sounds.isLoaded = true;
		try {
			Sounds.menuClip = Sounds.loadClip(Sounds.MENU_FILE_PATH, Sounds.MENU_VOLUME);
		} catch(Exception e) {
			LOGGER.warning("Could not load the sound " + Sounds.MENU_FILE_PATH + ": " + e);
		}
	}

	private static Clip loadClip(String filePath, double volume) throws Exception {
		Clip result = AudioSystem.getClip();
		try(BufferedInputStream file = AssetsLoader.openSound(filePath); AudioInputStream samples = AudioSystem.getAudioInputStream(file)) {
			result.open(samples);
		}
		FloatControl gain = (FloatControl) result.getControl(FloatControl.Type.MASTER_GAIN);
		gain.setValue((float) (gain.getMinimum() + (gain.getMaximum() - gain.getMinimum()) * volume / 100));
		return result;
	}

	// From its start, even if it is still playing
	private static void restart(Clip clip) {
		if(clip != null) {
			clip.stop();
			clip.setFramePosition(0);
			clip.start();
		}
	}

// ======================================================================================================================================================

	// Does not wait for the end
	public void play(Sound sound) {
		switch(sound) {
			case MENU:
				Sounds.restart(Sounds.menuClip);
				break;
			case FLASHBANG:
				Tone.play(this.rules.tonePitch.get(), this.rules.toneDuration.get(), this.config.flashbangVolume.get());
				break;
			default:
				throw new IllegalArgumentException("Nothing makes the sound " + sound);
		}
	}
}
