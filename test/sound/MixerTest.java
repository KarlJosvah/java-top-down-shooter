package sound;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;

import org.junit.Test;

// Without the sound card: only what it would receive
public class MixerTest {
	private final Mixer mixer = new Mixer(0.05);

	private static float[] createFlat(int length, double level) {
		float[] result = new float[length];
		Arrays.fill(result, (float) level);
		return result;
	}

	// side: 0 for the left one, 1 for the right one
	private static double getSample(byte[] block, int number, int side) {
		int index = number * 4 + side * 2;
		return (block[index + 1] << 8 | block[index] & 0xFF) / (double) Short.MAX_VALUE;
	}

	@Test
	public void eachSideHasItsVolume() {
		this.mixer.add(MixerTest.createFlat(1000, 0.5), 1, 0.2, false);
		byte[] block = this.mixer.mix();
		assertEquals(0.5, MixerTest.getSample(block, 100, 0), 1E-3);
		assertEquals(0.1, MixerTest.getSample(block, 100, 1), 1E-3);
	}

	@Test
	public void soundsAreAddedAndEnd() {
		this.mixer.add(MixerTest.createFlat(Mixer.BLOCK_SAMPLES + 10, 0.1), 1, 1, false);
		this.mixer.add(MixerTest.createFlat(20, 0.2), 1, 1, false);
		byte[] block = this.mixer.mix();
		assertEquals(0.3, MixerTest.getSample(block, 19, 0), 1E-3);
		assertEquals(0.1, MixerTest.getSample(block, 20, 0), 1E-3);
		assertEquals(1, this.mixer.getNbVoices());
		block = this.mixer.mix();
		assertEquals(0.1, MixerTest.getSample(block, 9, 1), 1E-3);
		assertEquals(0, MixerTest.getSample(block, 10, 1), 1E-3);
		assertEquals(0, this.mixer.getNbVoices());
	}

	@Test
	public void manyLoudSoundsAreNotCut() {
		for(int i = 0; i < 100; i++) {
			this.mixer.add(MixerTest.createFlat(1000, 0.9), 1, 1, false);
		}
		assertEquals(Mixer.MAX_VOICES, this.mixer.getNbVoices());
		double sample = MixerTest.getSample(this.mixer.mix(), 5, 0);
		assertTrue("" + sample, sample > 0.95 && sample <= 1);
		// Always louder with a louder sound, and the same under the limit
		assertEquals(0.5, Mixer.limit(0.5), 1E-9);
		assertEquals(-0.5, Mixer.limit(-0.5), 1E-9);
		assertTrue(Mixer.limit(1.2) > Mixer.limit(1) && Mixer.limit(1) > Mixer.limit(0.7));
	}

	@Test
	public void soundThatIsAloneStartsAgain() {
		float[] samples = MixerTest.createFlat(1000, 0.1);
		this.mixer.add(samples, 1, 1, true);
		this.mixer.mix();
		this.mixer.add(samples, 1, 1, true);
		assertEquals(1, this.mixer.getNbVoices());
		assertEquals(0.1, MixerTest.getSample(this.mixer.mix(), 0, 0), 1E-3);
	}
}
