package sound;

import java.util.List;
import java.util.ArrayList;

import java.util.logging.Logger;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.LineUnavailableException;

import tools.Log;

// Plays many sounds at the same time, each one with its volume on each side. Without a sound card, nothing happens.
class Mixer {
	private static final Logger LOGGER = Log.get(Mixer.class);

	// Above this, the oldest one stops
	static final int MAX_VOICES = 32;
	// Calculated at once: 10 ms
	static final int BLOCK_SAMPLES = Synth.SAMPLE_RATE / 100;
	// Two sides, on 2 bytes each
	private static final int FRAME_BYTES = 4;
	// Under it nothing changes, above it the sounds are pressed together instead of being cut
	private static final double SOFT_LEVEL = 0.6;

	// A sound that is playing
	private static class Voice {
		private final float[] samples;
		private final float left;
		private final float right;
		private int position = 0;

		private Voice(float[] samples, double left, double right) {
			this.samples = samples;
			this.left = (float) left;
			this.right = (float) right;
		}
	}

	// Seconds between the game and the sound card
	private final double delay;
	// Filled by the game loop thread, read by the thread of the mixer
	private final List<Voice> voices = new ArrayList<Voice>();
	private boolean isStarted = false;
	private boolean hasFailed = false;

	Mixer(double delay) {
		this.delay = delay;
	}

// ======================================================================================================================================================

	// Does not wait for the end. left, right: volumes from 0 to 1, isAlone: stops the same one if it is still playing
	void play(float[] samples, double left, double right, boolean isAlone) {
		if(samples.length == 0 || left <= 0 && right <= 0) {
			return;
		}
		this.add(samples, left, right, isAlone);
		if(!this.isStarted) {
			this.isStarted = true;
			Thread thread = new Thread(this::run, "sounds");
			thread.setDaemon(true);
			thread.setPriority(Thread.MAX_PRIORITY);
			thread.start();
		}
	}

	void add(float[] samples, double left, double right, boolean isAlone) {
		synchronized(this.voices) {
			if(this.hasFailed) {
				return;
			}
			if(isAlone) {
				this.voices.removeIf(voice -> voice.samples == samples);
			}
			if(this.voices.size() >= Mixer.MAX_VOICES) {
				this.voices.remove(0);
			}
			this.voices.add(new Voice(samples, left, right));
		}
	}

	int getNbVoices() {
		synchronized(this.voices) {
			return this.voices.size();
		}
	}

	private void run() {
		AudioFormat format = new AudioFormat(Synth.SAMPLE_RATE, 16, 2, true, false);
		try(SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
			line.open(format, Math.max(2 * Mixer.BLOCK_SAMPLES, (int) (this.delay * Synth.SAMPLE_RATE)) * Mixer.FRAME_BYTES);
			line.start();
			while(true) {
				byte[] block = this.mix();
				// Waits for some space
				if(line.write(block, 0, block.length) < block.length) {
					// Removed during the game
					Thread.sleep(10);
				}
			}
		} catch(LineUnavailableException | IllegalArgumentException | InterruptedException e) {
			LOGGER.warning("No sound: " + e);
			synchronized(this.voices) {
				this.hasFailed = true;
				this.voices.clear();
			}
		}
	}

	// The next block, for the sound card: left then right, the smallest byte first
	byte[] mix() {
		float[] left = new float[Mixer.BLOCK_SAMPLES];
		float[] right = new float[Mixer.BLOCK_SAMPLES];
		synchronized(this.voices) {
			for(Voice voice: this.voices) {
				int length = Math.min(Mixer.BLOCK_SAMPLES, voice.samples.length - voice.position);
				for(int i = 0; i < length; i++) {
					float sample = voice.samples[voice.position + i];
					left[i] += sample * voice.left;
					right[i] += sample * voice.right;
				}
				voice.position += length;
			}
			this.voices.removeIf(voice -> voice.position >= voice.samples.length);
		}
		byte[] result = new byte[Mixer.BLOCK_SAMPLES * Mixer.FRAME_BYTES];
		for(int i = 0; i < Mixer.BLOCK_SAMPLES; i++) {
			Mixer.write(result, i * Mixer.FRAME_BYTES, left[i]);
			Mixer.write(result, i * Mixer.FRAME_BYTES + 2, right[i]);
		}
		return result;
	}

	private static void write(byte[] block, int index, float sample) {
		int value = (int) Math.round(Mixer.limit(sample) * Short.MAX_VALUE);
		block[index] = (byte) value;
		block[index + 1] = (byte) (value >> 8);
	}

	// Never reaches 1
	static double limit(double sample) {
		double level = Math.abs(sample);
		if(level <= Mixer.SOFT_LEVEL) {
			return sample;
		}
		double space = 1 - Mixer.SOFT_LEVEL;
		return Math.signum(sample) * (Mixer.SOFT_LEVEL + space * Math.tanh((level - Mixer.SOFT_LEVEL) / space));
	}
}
