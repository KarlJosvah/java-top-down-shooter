package sound;

import java.util.Map;
import java.util.EnumMap;

import java.util.logging.Logger;

import java.io.BufferedInputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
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
	private static final double MENU_LEVEL = 0.28;

	// Made once, and shared by all the screens
	private static final Map<Sound, float[]> SAMPLES = new EnumMap<Sound, float[]>(Sound.class);
	private static Mixer sharedMixer = null;

	private final PlayerConfig config;
	private final Mixer mixer;
	// The only one that changes with the rules
	private final float[] flashbangTone;

	// config: for the volumes, rules: those of the host during a match
	public Sounds(PlayerConfig config, MatchConfig rules) {
		this(config, rules, Sounds.getSharedMixer(config));
	}

	Sounds(PlayerConfig config, MatchConfig rules, Mixer mixer) {
		this.config = config;
		this.mixer = mixer;
		// Before the first one is played, else it would be late
		if(Sounds.SAMPLES.isEmpty()) {
			for(Sound sound: Sound.values()) {
				if(sound != Sound.FLASHBANG) {
					Sounds.SAMPLES.put(sound, Sounds.create(sound));
				}
			}
		}
		this.flashbangTone = Synth.createTone(rules.tonePitch.get(), rules.toneDuration.get());
	}

	private static Mixer getSharedMixer(PlayerConfig config) {
		if(Sounds.sharedMixer == null) {
			Sounds.sharedMixer = new Mixer(config.soundDelay.get());
		}
		return Sounds.sharedMixer;
	}

// ======================================================================================================================================================

	// Seconds, limits in hertz, strengths and levels: the bigger the gun, the lower and longer its sound
	private static float[] create(Sound sound) {
		switch(sound) {
			case MENU:
				return Sounds.load(Sounds.MENU_FILE_PATH, Sounds.MENU_LEVEL);
			case HIT:
				return new Synth(0.07).addTone(0, 0.07, 1500, 1000, 1).create(0.25);
			case KILL:
				return new Synth(0.4).addTone(0, 0.2, 880, 880, 1).addTone(0.1, 0.3, 1320, 1320, 1).create(0.35);
			case PICKUP:
				return new Synth(0.22).addTone(0, 0.12, 660, 660, 1).addTone(0.07, 0.15, 990, 990, 1).create(0.22);
			case SHOT_PISTOL:
				return Sounds.createShot(0.25, 6000, 180, 0.5);
			case SHOT_ASSAULT_RIFLE:
				return Sounds.createShot(0.22, 6500, 150, 0.5);
			case SHOT_SMG:
				return Sounds.createShot(0.16, 7500, 230, 0.42);
			case SHOT_MARKSMAN_RIFLE:
				return Sounds.createShot(0.4, 7500, 120, 0.6);
			case SHOT_SNIPER:
				return Sounds.createShot(0.8, 5500, 70, 0.75);
			case SHOT_SHOTGUN:
				return Sounds.createShot(0.5, 3500, 85, 0.7);
			case SHOT_MACHINE_GUN:
				return Sounds.createShot(0.2, 4800, 110, 0.5);
			case BLAST:
				return new Synth(1.3).addNoise(0, 1.3, 2500, 120, 0, 1).addTone(0, 0.9, 95, 30, 1).create(0.85);
			case BLAST_FLASHBANG:
				return new Synth(0.6).addNoise(0, 0.6, 9000, 1500, 0, 1).addTone(0, 0.2, 400, 120, 0.6).create(0.7);
			case BREAK:
				return new Synth(0.35).addNoise(0, 0.2, 4000, 800, 0, 1).addNoise(0.06, 0.15, 3000, 600, 0, 0.7).addNoise(0.13, 0.22, 2500, 400, 0, 0.5).create(0.45);
			case DODGE:
				return new Synth(0.25).addNoise(0, 0.25, 1800, 500, 0.06, 1).create(0.25);
			case RELOAD:
				return new Synth(0.4).addNoise(0, 0.06, 5000, 2000, 0, 1).addTone(0, 0.05, 900, 600, 0.5).addNoise(0.28, 0.08, 7000, 2500, 0, 1).addTone(0.28, 0.06, 1300, 900, 0.5).create(0.3);
			case SWITCH:
				return new Synth(0.16).addNoise(0, 0.05, 4000, 1500, 0, 0.7).addNoise(0.08, 0.06, 6000, 2000, 0, 1).create(0.25);
			case STEP:
				return new Synth(0.09).addNoise(0, 0.09, 700, 200, 0.005, 1).create(0.25);
			case THROW:
				return new Synth(0.2).addNoise(0, 0.2, 3000, 900, 0.05, 1).create(0.2);
			case HURT:
				return new Synth(0.2).addTone(0, 0.2, 230, 90, 1).addNoise(0, 0.1, 1500, 300, 0, 0.6).create(0.45);
			case DEATH:
				return new Synth(0.9).addTone(0, 0.9, 320, 55, 1).addNoise(0, 0.5, 1200, 150, 0, 0.5).create(0.5);
			default:
				throw new IllegalArgumentException("Nothing makes the sound " + sound);
		}
	}

	// A crack that becomes duller, and a thump under it
	private static float[] createShot(double seconds, double crackLimit, double thumpPitch, double level) {
		return new Synth(seconds).addNoise(0, seconds, crackLimit, crackLimit / 8, 0, 1).addTone(0, seconds * 0.6, thumpPitch * 2, thumpPitch / 2, 0.8).create(level);
	}

	// Silent if it cannot be read
	private static float[] load(String filePath, double level) {
		AudioFormat format = new AudioFormat(Synth.SAMPLE_RATE, 16, 1, true, false);
		try(BufferedInputStream file = AssetsLoader.openSound(filePath); AudioInputStream input = AudioSystem.getAudioInputStream(format, AudioSystem.getAudioInputStream(file))) {
			byte[] bytes = input.readAllBytes();
			float[] result = new float[bytes.length / 2];
			for(int i = 0; i < result.length; i++) {
				result[i] = (float) ((bytes[i * 2 + 1] << 8 | bytes[i * 2] & 0xFF) / 32768.0 * level);
			}
			return result;
		} catch(Exception e) {
			LOGGER.warning("Could not load the sound " + filePath + ": " + e);
			return new float[0];
		}
	}

// ======================================================================================================================================================

	// At the place of the player
	public void play(Sound sound) {
		this.play(sound, 1, 0);
	}

	// Does not wait for the end. strength: from 0 to 1, less when it is far, side: from -1 on the left to 1 on the right
	public void play(Sound sound, double strength, double side) {
		double volume = strength * this.config.volume.get() / 100 * this.getVolume(sound.group) / 100;
		double shownSide = Math.max(-1, Math.min(1, side)) * this.config.sideStrength.get() / 100;
		boolean isAlone = sound == Sound.MENU || sound == Sound.FLASHBANG;
		this.mixer.play(this.getSamples(sound), volume * Math.sqrt(1 - Math.max(0, shownSide)), volume * Math.sqrt(1 - Math.max(0, -shownSide)), isAlone);
	}

	float[] getSamples(Sound sound) {
		return sound == Sound.FLASHBANG ? this.flashbangTone : Sounds.SAMPLES.get(sound);
	}

	// In percent
	private double getVolume(Sound.Group group) {
		switch(group) {
			case GUNS:
				return this.config.gunsVolume.get();
			case BLASTS:
				return this.config.blastsVolume.get();
			case ACTIONS:
				return this.config.actionsVolume.get();
			case INTERFACE:
				return this.config.interfaceVolume.get();
			default:
				return this.config.flashbangVolume.get();
		}
	}
}
