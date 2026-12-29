package game;

// Everything that changes in the movement of a player: with it, another computer can continue exactly the same way
public class PlayerState {
	public final double x;
	public final double y;
	public final double dodgeTimeLeft;
	public final double dodgeDirectionX;
	public final double dodgeDirectionY;
	private final double[] dodgeCooldowns;

	public PlayerState(double x, double y, double dodgeTimeLeft, double dodgeDirectionX, double dodgeDirectionY, double[] dodgeCooldowns) {
		this.x = x;
		this.y = y;
		this.dodgeTimeLeft = dodgeTimeLeft;
		this.dodgeDirectionX = dodgeDirectionX;
		this.dodgeDirectionY = dodgeDirectionY;
		this.dodgeCooldowns = dodgeCooldowns.clone();
	}

	public double[] getDodgeCooldowns() {
		return this.dodgeCooldowns.clone();
	}
}
