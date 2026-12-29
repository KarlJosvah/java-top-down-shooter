package game;

// For everything that waits
class Timer {
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;

	private Timer() {
	}

	// Seconds left after a tick, exactly 0 at the end
	static double countDown(double secondsLeft, double elapsedSecond) {
		double result = secondsLeft - elapsedSecond;
		return result < Timer.EPSILON ? 0 : result;
	}
}
