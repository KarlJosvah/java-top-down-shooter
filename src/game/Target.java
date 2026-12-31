package game;

import java.util.Random;

import config.EffectType;
import config.MatchConfig;
import config.TargetType;

// A target of the training ground. It does not attack, and does not block the players.
class Target implements Body {
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;
	// In pixels, so that a fast one cannot go through a wall
	private static final double STEP = 5;
	// Its effects need a life to know which one is the most recent
	private static final LifeState LIFE = new LifeState(1, 0, 0, 0, 0, 0, 0, 0);

	private final int id;
	private final TargetType type;
	private final MatchConfig config;
	private final GridMap map;
	private final Random random;
	private final Effects effects;
	// Center of its tile
	private final double firstX;
	private final double firstY;

	private double x;
	private double y;
	private double oldX;
	private double oldY;
	// In radians. For a circle: where it is on it
	private double angle;
	// Before another random direction
	private double turnLeft;
	// Since it is there, for the one that hides
	private double age;
	private int hp;
	// 0 if it is not broken
	private double returnLeft;
	// Part of a HP that the poison has already taken
	private double poisoned;
	// Who threw the poison, or 0
	private int poisonerId;

	// x and y: center of its tile, in pixels
	Target(int id, TargetType type, MatchConfig config, GridMap map, Random random, double x, double y) {
		this.id = id;
		this.type = type;
		this.config = config;
		this.map = map;
		this.random = random;
		this.effects = new Effects(config);
		this.firstX = x;
		this.firstY = y;
		this.start();
	}

	// Also when it comes back
	private void start() {
		this.angle = this.type == TargetType.VERTICAL ? Math.PI / 2 : 0;
		this.x = this.firstX + (this.type == TargetType.CIRCLE ? this.config.targetCircleRadius.get() : 0);
		this.y = this.firstY;
		this.oldX = this.x;
		this.oldY = this.y;
		this.turnLeft = 0;
		this.age = 0;
		this.hp = this.config.targetHp.get();
		this.returnLeft = 0;
		this.poisoned = 0;
		this.poisonerId = 0;
		this.effects.setState(EffectsState.NONE);
	}

// ======================================================================================================================================================

	// Once per tick, before the bullets
	void tick(double elapsedSecond) {
		if(this.isBroken()) {
			this.returnLeft -= elapsedSecond;
			if(this.returnLeft <= Target.EPSILON) {
				this.start();
			}
			return;
		}
		this.oldX = this.x;
		this.oldY = this.y;
		this.age += elapsedSecond;
		double distance = this.config.targetSpeed.get() * this.effects.getSpeedFactor() * elapsedSecond;
		switch(this.type) {
			case HORIZONTAL:
			case VERTICAL:
				this.move(distance);
				break;
			case RANDOM:
				this.turnLeft -= elapsedSecond;
				if(this.turnLeft <= 0) {
					double minimum = this.config.targetTurnMin.get();
					this.turnLeft = minimum + this.random.nextDouble() * (this.config.targetTurnMax.get() - minimum);
					this.angle = this.random.nextDouble() * Math.PI * 2;
				}
				this.move(distance);
				break;
			case CIRCLE:
				double radius = this.config.targetCircleRadius.get();
				this.angle = (this.angle + distance / radius) % (Math.PI * 2);
				this.x = this.firstX + Math.cos(this.angle) * radius;
				this.y = this.firstY + Math.sin(this.angle) * radius;
				break;
			default:
				break;
		}
	}

	// Straight on. A wall makes it turn back.
	private void move(double distance) {
		int nbSteps = (int) Math.ceil(distance / Target.STEP);
		for(int i = 0; i < nbSteps; i++) {
			double newX = this.x + Math.cos(this.angle) * distance / nbSteps;
			double newY = this.y + Math.sin(this.angle) * distance / nbSteps;
			if(this.isFree(newX, newY)) {
				this.x = newX;
				this.y = newY;
			} else {
				this.angle += Math.PI;
			}
		}
	}

	private boolean isFree(double centerX, double centerY) {
		int size = this.map.getTileSize();
		double radius = this.getRadius();
		for(int tileX = (int) Math.floor((centerX - radius) / size); tileX <= Math.floor((centerX + radius) / size); tileX++) {
			for(int tileY = (int) Math.floor((centerY - radius) / size); tileY <= Math.floor((centerY + radius) / size); tileY++) {
				// To the closest point of the tile
				double toX = centerX - Math.max(tileX * size, Math.min(centerX, (tileX + 1) * size));
				double toY = centerY - Math.max(tileY * size, Math.min(centerY, (tileY + 1) * size));
				if(this.map.isBlocked(tileX, tileY) && Math.hypot(toX, toY) < radius - Target.EPSILON) {
					return false;
				}
			}
		}
		return true;
	}

	// Returns the HP really taken
	int takeDamage(int damage) {
		if(!this.isTouchable()) {
			return 0;
		}
		int taken = Math.min(damage, this.hp);
		this.hp -= taken;
		if(this.hp == 0) {
			this.returnLeft = this.config.targetReturnDelay.get();
			this.effects.setState(EffectsState.NONE);
		}
		return taken;
	}

	// The other bonuses and maluses do nothing. throwerId: who threw it
	void start(EffectType effect, int throwerId) {
		boolean isUseful = effect == EffectType.SLOW_MOTION || effect == EffectType.FREEZE || effect == EffectType.POISON;
		if(!isUseful || !this.config.targetsTakeMaluses.get()) {
			return;
		}
		this.effects.start(effect);
		this.poisonerId = effect == EffectType.POISON ? throwerId : this.poisonerId;
	}

	// Once per tick, after the hits. Returns the HP that the poison takes: nothing while it is hidden
	int tickEffects(double elapsedSecond) {
		int taken = 0;
		if(this.isPoisoned()) {
			this.poisoned += this.effects.getStrength(EffectType.POISON) * elapsedSecond;
			int nbHp = (int) (this.poisoned + Target.EPSILON);
			this.poisoned -= nbHp;
			taken = this.takeDamage(nbHp);
		}
		this.effects.tick();
		return taken;
	}

// ======================================================================================================================================================

	private boolean isBroken() {
		return this.returnLeft > 0;
	}

	// 1 most of the time, 0 while it is hidden
	private double getOpacity() {
		if(this.type != TargetType.HIDING) {
			return 1;
		}
		double shown = this.config.targetShownDuration.get();
		double shownLeft = shown - this.age % (shown + this.config.targetHiddenDuration.get());
		double fade = this.config.targetFadeDuration.get();
		return shownLeft <= Target.EPSILON ? 0 : fade == 0 ? 1 : Math.min(1, shownLeft / fade);
	}

	@Override
	public boolean isTouchable() {
		return !this.isBroken() && this.getOpacity() > 0;
	}

	@Override
	public boolean canGetEffects() {
		return this.isTouchable();
	}

	// By someone, and losing HP now
	boolean isPoisoned() {
		return this.isTouchable() && this.effects.isActive(EffectType.POISON);
	}

	int getPoisonerId() {
		return this.poisonerId;
	}

	@Override
	public double getX() {
		return this.x;
	}

	@Override
	public double getY() {
		return this.y;
	}

	@Override
	public double getRadius() {
		return this.config.collisionSize.get() / 2.0;
	}

	int getId() {
		return this.id;
	}

	TargetState getState() {
		return new TargetState(this.id, this.type, this.x, this.y, this.oldX, this.oldY, this.getRadius(), this.hp, this.getOpacity(), this.effects.getLastShown(Target.LIFE));
	}
}
