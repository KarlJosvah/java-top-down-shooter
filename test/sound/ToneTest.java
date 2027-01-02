package sound;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ToneTest {
	private static int getSample(byte[] samples, int number) {
		return samples[number * 2 + 1] << 8 | samples[number * 2] & 0xFF;
	}

	@Test
	public void soundHasItsPitchAndFadesOut() {
		byte[] samples = Tone.createSamples(1000, 1, 50);
		assertEquals(44100 * 2, samples.length);
		int nbWaves = 0;
		int highest = 0;
		int highestAtTheEnd = 0;
		for(int i = 1; i < 44100; i++) {
			nbWaves += ToneTest.getSample(samples, i - 1) < 0 && ToneTest.getSample(samples, i) >= 0 ? 1 : 0;
			highest = Math.max(highest, ToneTest.getSample(samples, i));
			highestAtTheEnd = i > 40000 ? Math.max(highestAtTheEnd, ToneTest.getSample(samples, i)) : 0;
		}
		assertEquals(1000, nbWaves, 5);
		assertTrue("" + highest, highest > 15500 && highest < 16384);
		assertTrue("" + highestAtTheEnd, highestAtTheEnd < 1600);
	}
}
