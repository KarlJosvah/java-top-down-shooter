package game;

// Everything that changes in a player: with it, another computer can continue exactly the same way
public class PlayerState {
	public final double x;
	public final double y;
	public final double dodgeTimeLeft;
	public final double dodgeDirectionX;
	public final double dodgeDirectionY;
	private final double[] dodgeCooldowns;
	public final GunSlotsState guns;
	public final LifeState life;
	// Knockback that is left, in pixels
	public final double pushX;
	public final double pushY;
	public final EffectsState effects;
	public final ThrowableSlotsState throwables;
	// Of a white screen, see Flash
	public final int flashTicks;

	// Without bonuses or maluses
	public PlayerState(double x, double y, double dodgeTimeLeft, double dodgeDirectionX, double dodgeDirectionY, double[] dodgeCooldowns, GunSlotsState guns, LifeState life, double pushX, double pushY) {
		this(x, y, dodgeTimeLeft, dodgeDirectionX, dodgeDirectionY, dodgeCooldowns, guns, life, pushX, pushY, EffectsState.NONE);
	}

	// Without throwables
	public PlayerState(double x, double y, double dodgeTimeLeft, double dodgeDirectionX, double dodgeDirectionY, double[] dodgeCooldowns, GunSlotsState guns, LifeState life, double pushX, double pushY, EffectsState effects) {
		this(x, y, dodgeTimeLeft, dodgeDirectionX, dodgeDirectionY, dodgeCooldowns, guns, life, pushX, pushY, effects, ThrowableSlotsState.EMPTY, 0);
	}

	public PlayerState(double x, double y, double dodgeTimeLeft, double dodgeDirectionX, double dodgeDirectionY, double[] dodgeCooldowns, GunSlotsState guns, LifeState life, double pushX, double pushY, EffectsState effects, ThrowableSlotsState throwables, int flashTicks) {
		this.x = x;
		this.y = y;
		this.dodgeTimeLeft = dodgeTimeLeft;
		this.dodgeDirectionX = dodgeDirectionX;
		this.dodgeDirectionY = dodgeDirectionY;
		this.dodgeCooldowns = dodgeCooldowns.clone();
		this.guns = guns;
		this.life = life;
		this.pushX = pushX;
		this.pushY = pushY;
		this.effects = effects;
		this.throwables = throwables;
		this.flashTicks = flashTicks;
	}

	public double[] getDodgeCooldowns() {
		return this.dodgeCooldowns.clone();
	}
}
