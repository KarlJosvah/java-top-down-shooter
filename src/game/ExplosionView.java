package game;

// An explosion that is drawn for a short time
public class ExplosionView {
	private static final int TICKS = 35;

	private final Explosion explosion;
	private int age = 0;

	ExplosionView(Explosion explosion) {
		this.explosion = explosion;
	}

	void tick() {
		this.age++;
	}

	boolean isOver() {
		return this.age > ExplosionView.TICKS;
	}

	public Explosion getExplosion() {
		return this.explosion;
	}

	// From 0 to 1
	public double getProgress() {
		return (double) this.age / ExplosionView.TICKS;
	}
}
