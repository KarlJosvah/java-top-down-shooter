package sound;

import java.util.Random;

// Makes a sound without a file, by adding waves and noises. Always the same one for the same calls.
class Synth {
	static final int SAMPLE_RATE = 44100;
	// Without them, the start and the end make a click
	private static final double START_SECOND = 0.002;
	private static final double END_SECOND = 0.005;
	// How fast it gets weaker: what is left at the end is less than 1 %
	private static final double DECAY = 5;

	private final float[] samples;
	private final Random random = new Random(1);

	Synth(double seconds) {
		this.samples = new float[(int) Math.round(seconds * Synth.SAMPLE_RATE)];
	}

// ======================================================================================================================================================

	// Fades out until its end, for a long one. pitch: in hertz
	static float[] createTone(double pitch, double seconds) {
		float[] result = new float[(int) Math.round(seconds * Synth.SAMPLE_RATE)];
		for(int i = 0; i < result.length; i++) {
			double second = (double) i / Synth.SAMPLE_RATE;
			result[i] = (float) (Math.sin(second * pitch * Math.PI * 2) * Math.min(1, second / 0.01) * (1 - (double) i / result.length));
		}
		return result;
	}

	// A pure wave. Its pitch goes from the first one to the last one, in hertz
	Synth addTone(double start, double seconds, double firstPitch, double lastPitch, double strength) {
		double phase = 0;
		int first = (int) (start * Synth.SAMPLE_RATE);
		int length = Math.min((int) (seconds * Synth.SAMPLE_RATE), this.samples.length - first);
		for(int i = 0; i < length; i++) {
			double progress = (double) i / length;
			phase += firstPitch * Math.pow(lastPitch / firstPitch, progress) / Synth.SAMPLE_RATE;
			this.samples[first + i] += (float) (Math.sin(phase * Math.PI * 2) * strength * Synth.getStrength(i, length, Synth.START_SECOND * Synth.SAMPLE_RATE));
		}
		return this;
	}

	// A hiss, duller with a low limit. The limit goes from the first one to the last one, in hertz. attack: seconds to reach its full strength
	Synth addNoise(double start, double seconds, double firstLimit, double lastLimit, double attack, double strength) {
		double low = 0;
		double lower = 0;
		int first = (int) (start * Synth.SAMPLE_RATE);
		int length = Math.min((int) (seconds * Synth.SAMPLE_RATE), this.samples.length - first);
		for(int i = 0; i < length; i++) {
			double limit = firstLimit * Math.pow(lastLimit / firstLimit, (double) i / length);
			double part = 1 - Math.exp(-limit * Math.PI * 2 / Synth.SAMPLE_RATE);
			low += (this.random.nextDouble() * 2 - 1 - low) * part;
			lower += (low - lower) * part;
			// What is removed makes it weaker
			double correction = Math.sqrt(1 / part);
			this.samples[first + i] += (float) (lower * correction * strength * Synth.getStrength(i, length, Math.max(Synth.START_SECOND, attack) * Synth.SAMPLE_RATE));
		}
		return this;
	}

	private static double getStrength(int sample, int length, double startSamples) {
		return Math.min(1, sample / startSamples) * Math.exp(-Synth.DECAY * sample / length);
	}

	// level: of its loudest moment, from 0 to 1
	float[] create(double level) {
		float highest = 0;
		for(float sample: this.samples) {
			highest = Math.max(highest, Math.abs(sample));
		}
		float[] result = new float[this.samples.length];
		for(int i = 0; i < result.length; i++) {
			double end = Math.min(1, (result.length - 1 - i) / (Synth.END_SECOND * Synth.SAMPLE_RATE));
			result[i] = highest == 0 ? 0 : (float) (this.samples[i] / highest * level * end);
		}
		return result;
	}
}
