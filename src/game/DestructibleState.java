package game;

// An object that fills one tile, until the bullets destroy it
public class DestructibleState {
	// In tiles
	public final int x;
	public final int y;
	// 0 once destroyed
	public final int hp;

	public DestructibleState(int x, int y, int hp) {
		this.x = x;
		this.y = y;
		this.hp = hp;
	}
}
