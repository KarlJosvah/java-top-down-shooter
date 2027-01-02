package sound;

import java.util.logging.Logger;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.LineUnavailableException;

import tools.Log;

// Plays a simple sound, without a file
class Tone {
	private static final Logger LOGGER = Log.get(Tone.class);

	private static final int SAMPLE_RATE = 44100;
	// Without it, the start makes a click
	private static final double START_SECOND = 0.01;

	// Does not wait for the end. pitch: in hertz, volume: in percent. Without a sound card, nothing happens.
	static void play(double pitch, double seconds, double volume) {
		if(volume <= 0 || seconds <= 0) {
			return;
		}
		byte[] samples = Tone.createSamples(pitch, seconds, volume);
		Thread thread = new Thread(() -> Tone.play(samples), "tone");
		thread.setDaemon(true);
		thread.start();
	}

	private static void play(byte[] samples) {
		AudioFormat format = new AudioFormat(Tone.SAMPLE_RATE, 16, 1, true, false);
		try(SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
			line.open(format);
			line.start();
			line.write(samples, 0, samples.length);
			line.drain();
		} catch(LineUnavailableException | IllegalArgumentException e) {
			LOGGER.warning("Could not play a sound: " + e);
		}
	}

	// On 2 bytes each, the smallest one first. The sound fades out until its end.
	static byte[] createSamples(double pitch, double seconds, double volume) {
		int nbSamples = (int) (seconds * Tone.SAMPLE_RATE);
		byte[] result = new byte[nbSamples * 2];
		for(int i = 0; i < nbSamples; i++) {
			double second = (double) i / Tone.SAMPLE_RATE;
			double strength = Math.min(1, second / Tone.START_SECOND) * (1 - (double) i / nbSamples) * Math.min(100, volume) / 100;
			int sample = (int) Math.round(Math.sin(second * pitch * Math.PI * 2) * strength * Short.MAX_VALUE);
			result[i * 2] = (byte) sample;
			result[i * 2 + 1] = (byte) (sample >> 8);
		}
		return result;
	}
}
