package game;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;
import config.GunSettings;
import config.AccessoryType;

// Position in world pixels. For the walls and the destructibles, a player is a circle: turning never gets it stuck.
public class Player implements Body {
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;
	private static final int MAX_PUSHES = 8;

	private final double radius;
	private final double speed;
	private final Dodge dodge;
	private final GunSlots guns;
	private final Life life;
	private final Push push;
	private final Effects effects;
	private final ThrowableSlots throwables;
	private final Flash flash;
	// Part of a HP that the regeneration has already given
	private double regenerated = 0;
	// Same for the poison
	private double poisoned = 0;
	// Only for a player that the host moves: its other effects are not known here
	private EffectType shownEffect = null;
	private boolean isHighlightTold = false;
	// Who threw the poison, or 0
	private int poisonerId = 0;

	private double x;
	private double y;
	private double oldX;
	private double oldY;
	private double angle = 0;
	// By the last tick
	private boolean hasStartedDodge = false;
	private double walkedDistance = 0;

	// collisionSize: diameter in pixels, speed: pixels per second
	Player(double x, double y, double collisionSize, double speed, Dodge dodge, GunSlots guns, Life life, Push push, Effects effects, ThrowableSlots throwables, Flash flash) {
		this.x = x;
		this.y = y;
		this.oldX = x;
		this.oldY = y;
		this.radius = collisionSize / 2;
		this.speed = speed;
		this.dodge = dodge;
		this.guns = guns;
		this.life = life;
		this.push = push;
		this.effects = effects;
		this.throwables = throwables;
		this.flash = flash;
	}

// ======================================================================================================================================================

	// Returns true if the player shoots, from its new position. A dead player does nothing.
	boolean tick(double elapsedSecond, PlayerInput input, GridMap map) {
		if(this.life.getState().isDead()) {
			this.oldX = this.x;
			this.oldY = this.y;
			this.throwables.forgetLastTick();
			return false;
		}
		this.tick(elapsedSecond, input.getDirectionX(), input.getDirectionY(), input.getAimAngle(), input.isDodging(), map);
		boolean canAttack = this.effects.canAttack() && this.life.canAttack();
		boolean isGunUsed = this.throwables.tick(input, this.guns, canAttack);
		boolean isShooting = this.guns.tick(elapsedSecond, input, canAttack && !this.throwables.isButtonUsed(), isGunUsed);
		if(input.getBagAction() != null && !isShooting && this.guns.hasBag()) {
			this.guns.use(input.getBagAction());
			this.throwables.use(input.getBagAction(), this.guns);
		}
		return isShooting;
	}

	// Called when tick returns true
	Shot createShot(int id, int inputNumber, int hostTick) {
		return new Shot(id, inputNumber, hostTick, this.guns.getSelected().getSettings().type, this.x, this.y, this.angle, this.guns.getSelected().getLastSpread(), this.effects.isActive(EffectType.POWER_UP), this.effects.isActive(EffectType.BULLET_SPEED));
	}

	// What the last tick threw, or null
	Projectile createProjectile(MatchConfig config, GridMap map, int id, int inputNumber, PlayerInput input) {
		if(this.throwables.getThrownEffect() != null) {
			return new Projectile(config, map, id, inputNumber, this.throwables.getThrownEffect(), this.x, this.y, this.angle, input.getAimDistance());
		}
		return this.throwables.getThrown() == null ? null : new Projectile(config, map, id, inputNumber, this.throwables.getThrown(), this.x, this.y, this.angle, input.getAimDistance());
	}

	// directionX and directionY: -1, 0 or 1. Diagonals are not faster.
	// aimAngle: where to look, in radians, isDodging: starts a dodge in the direction of the movement
	void tick(double elapsedSecond, int directionX, int directionY, double aimAngle, boolean isDodging, GridMap map) {
		this.angle = aimAngle;
		this.oldX = this.x;
		this.oldY = this.y;

		this.hasStartedDodge = false;
		this.walkedDistance = 0;
		boolean isFrozen = this.effects.isActive(EffectType.FREEZE);
		boolean isMoving = !isFrozen && (directionX != 0 || directionY != 0);
		double length = Math.hypot(directionX, directionY);
		this.dodge.tickCooldowns(elapsedSecond);
		if(isDodging && isMoving) {
			this.hasStartedDodge = this.dodge.start(directionX / length, directionY / length);
		}

		// The direction cannot change during a dodge. When it ends, the rest of the tick is a normal move.
		double dodgeSecond = this.dodge.use(elapsedSecond);
		double dodgeDistance = isFrozen ? 0 : this.dodge.getSpeed() * dodgeSecond;
		this.move(this.dodge.getDirectionX() * dodgeDistance, this.dodge.getDirectionY() * dodgeDistance, map);
		if(isMoving) {
			double fromX = this.x;
			double fromY = this.y;
			double distance = this.speed * this.effects.getSpeedFactor() * (elapsedSecond - dodgeSecond);
			this.move(directionX / length * distance, directionY / length * distance, map);
			this.walkedDistance = Math.hypot(this.x - fromX, this.y - fromY);
		}

		double pushProgress = this.push.getProgress(elapsedSecond);
		this.move(this.push.getLeftX() * pushProgress, this.push.getLeftY() * pushProgress, map);
		this.push.use(pushProgress);
	}

	// Slides along the walls. Small steps, so that a fast move cannot go through a wall.
	private void move(double moveX, double moveY, GridMap map) {
		int nbSteps = (int) Math.ceil(Math.hypot(moveX, moveY) / (this.radius / 2));
		for(int i = 0; i < nbSteps; i++) {
			double lastX = this.x;
			double lastY = this.y;
			this.x += moveX / nbSteps;
			this.y += moveY / nbSteps;
			if(!this.leaveWalls(map)) {
				this.x = lastX;
				this.y = lastY;
				return;
			}
		}
	}

	// Pushes the player out of the walls, the deepest one first: this way, it does not
	// catch on the line between two tiles of the same wall. False if there is no room.
	private boolean leaveWalls(GridMap map) {
		int size = map.getTileSize();
		for(int i = 0; i < Player.MAX_PUSHES; i++) {
			double deepest = Player.EPSILON;
			double pushX = 0;
			double pushY = 0;
			for(int tileX = (int) Math.floor((this.x - this.radius) / size); tileX <= Math.floor((this.x + this.radius) / size); tileX++) {
				for(int tileY = (int) Math.floor((this.y - this.radius) / size); tileY <= Math.floor((this.y + this.radius) / size); tileY++) {
					if(!map.isBlocked(tileX, tileY)) {
						continue;
					}
					// From the closest point of the tile to the center of the player
					double fromX = this.x - Math.max(tileX * size, Math.min(this.x, (tileX + 1) * size));
					double fromY = this.y - Math.max(tileY * size, Math.min(this.y, (tileY + 1) * size));
					double distance = Math.hypot(fromX, fromY);
					if(distance == 0) {
						return false;
					}
					double depth = this.radius - distance;
					if(depth > deepest) {
						deepest = depth;
						pushX = fromX / distance * depth;
						pushY = fromY / distance * depth;
					}
				}
			}
			if(deepest == Player.EPSILON) {
				return true;
			}
			this.x += pushX;
			this.y += pushY;
		}
		return false;
	}

// ======================================================================================================================================================

	PlayerState getState() {
		return this.dodge.createState(this.x, this.y, this.guns.getState(), this.life.getState(), this.push, this.effects.getState(), this.throwables.getState(), this.flash.getTicksLeft());
	}

	void setState(PlayerState state) {
		this.x = state.x;
		this.y = state.y;
		this.dodge.setState(state);
		this.guns.setState(state.guns);
		this.life.setState(state.life);
		this.push.set(state.pushX, state.pushY);
		this.effects.setState(state.effects);
		this.throwables.setState(state.throwables);
		this.flash.setTicksLeft(state.flashTicks);
	}

	// The host does it at each of its ticks, even without an input: a player who sends nothing does not keep them longer.
	void tickEffects() {
		this.effects.tick();
		this.flash.tick();
	}

	// The own player does it after each input, to guess the same time as the host
	void guessEffects() {
		this.tickEffects();
		this.life.tickImmunity(Match.TICK_SECOND);
	}

	// Only the host calls these ones, up to respawn
	// See GunSlots
	GunState pickUp(GunState found) {
		return this.guns.pickUp(found);
	}

	// By the last tick, or null
	GunState getDroppedGun() {
		return this.guns.getDroppedGun();
	}

	// By the last tick, or null
	AccessoryType getDroppedAccessory() {
		return this.guns.getDroppedAccessory();
	}

	// See GunSlots
	boolean addAmmo(GunType type, int nbBullets) {
		return this.guns.addAmmo(type, nbBullets);
	}

	// See GunSlots
	AccessoryType addAccessory(AccessoryType type) {
		return this.guns.addAccessory(type);
	}

	// By the last tick, or null
	ThrowableType getDroppedThrowable() {
		return this.throwables.getDropped();
	}

	// See ThrowableSlots
	boolean addThrowable(ThrowableType type) {
		return this.throwables.add(type);
	}

	// By the last tick, or null
	EffectType getDroppedEffect() {
		return this.throwables.getDroppedEffect();
	}

	// Returns false if there is no room
	boolean store(EffectType type) {
		return this.throwables.add(type);
	}

	// A white screen. Not just after a spawn.
	void startFlash(double seconds) {
		if(this.life.canBeHurt()) {
			this.flash.start(seconds);
		}
	}

	// See Life
	boolean use(PickupType type) {
		return this.life.use(type, this.effects.getMaximumHp());
	}

	// In the equipment area. Returns false if it cannot go there. slot: see EquipmentItem
	boolean take(MatchConfig config, EquipmentItem item, int slot) {
		if(!item.canGoTo(config, this.getGunSlots(), this.getThrowables(), slot)) {
			return false;
		}
		switch(item.kind) {
			case GUN:
				this.guns.put(slot, item.getGun());
				return true;
			case ACCESSORY:
				this.guns.put(slot, item.getAccessory());
				return true;
			case THROWABLE:
				this.throwables.put(slot, item.getThrowable(), this.guns);
				return true;
			case EFFECT:
				this.throwables.put(slot, item.getEffect(), this.guns);
				return true;
			case PICKUP:
				return this.use(item.getPickup());
			default:
				this.guns.addAmmo();
				return true;
		}
	}

	// Returns false for a dead player. sourceId: who threw it, or 0
	boolean start(EffectType type, int sourceId) {
		if(this.life.getState().isDead()) {
			return false;
		}
		int oldMaximum = this.effects.getMaximumHp();
		this.effects.start(type);
		this.poisonerId = type == EffectType.POISON ? sourceId : this.poisonerId;
		// The HP of the health boost, but not again if it was already active
		this.life.heal(this.effects.getMaximumHp() - oldMaximum, this.effects.getMaximumHp());
		return true;
	}

	// Called before tickLife. Returns true if the player dies from it
	boolean tickPoison(double elapsedSecond) {
		this.poisoned = this.effects.isActive(EffectType.POISON) ? this.poisoned + this.effects.getStrength(EffectType.POISON) * elapsedSecond : 0;
		int nbHp = (int) (this.poisoned + Player.EPSILON);
		this.poisoned -= nbHp;
		if(nbHp == 0 || this.effects.isActive(EffectType.INVULNERABILITY) || !this.life.takePoison(nbHp)) {
			return false;
		}
		this.effects.clearForDeath();
		return true;
	}

	// 0 for nobody
	int getPoisonerId() {
		return this.poisonerId;
	}

	// Also the effects. Returns true when the player must respawn
	boolean tickLife(double elapsedSecond) {
		this.regenerated = this.effects.isActive(EffectType.REGENERATION) ? this.regenerated + this.effects.getStrength(EffectType.REGENERATION) * elapsedSecond : 0;
		int nbHp = (int) (this.regenerated + Player.EPSILON);
		this.regenerated -= nbHp;
		this.life.heal(nbHp, this.effects.getMaximumHp());
		this.tickEffects();
		this.life.limitHp(this.effects.getMaximumHp());
		this.life.regenerateShield(elapsedSecond);
		return this.life.tick(elapsedSecond);
	}

	// Returns true if the player dies from it. knockback: in pixels, bulletAngle: where the bullet was going
	boolean takeHit(int damage, double knockback, double bulletAngle) {
		if(this.dodge.isProtecting() || this.effects.isActive(EffectType.INVULNERABILITY) || !this.life.canBeHurt()) {
			return false;
		}
		this.push.add(bulletAngle, knockback);
		boolean isKilled = this.life.takeDamage(damage, Math.IEEEremainder(bulletAngle + Math.PI, Math.PI * 2));
		if(isKilled) {
			this.effects.clearForDeath();
		}
		return isKilled;
	}

	// Dead at once, to respawn after the usual delay
	void giveUp() {
		this.life.giveUp();
		this.effects.clearForDeath();
	}

	// Like a new player, somewhere else
	void respawn(double newX, double newY) {
		this.life.spawn();
		double[] cooldowns = new double[this.getState().getDodgeCooldowns().length];
		this.setState(new PlayerState(newX, newY, 0, 0, 0, cooldowns, this.guns.createNewState(), this.life.getState(), 0, 0, this.effects.getState()));
		this.setOldPosition(newX, newY);
	}

	// For a player that the host moves
	void moveTo(Snapshot.Position position) {
		this.oldX = this.x;
		this.oldY = this.y;
		this.x = position.x;
		this.y = position.y;
		this.angle = position.angle;
		// Its HP are not known here
		this.life.setState(new LifeState(1, 0, 0, position.isImmune ? 1 : 0, position.isUnbreakable ? 1 : 0, position.spawnNumber, 0, 0));
		this.shownEffect = position.shownEffect;
		this.isHighlightTold = position.isHighlighted;
	}

	// Where the drawing starts from
	void setOldPosition(double oldX, double oldY) {
		this.oldX = oldX;
		this.oldY = oldY;
	}

// ======================================================================================================================================================

	@Override
	public double getX() {
		return this.x;
	}

	@Override
	public double getY() {
		return this.y;
	}

	// Position to draw. tickProgress: from 0 (previous tick) to 1 (last tick)
	public double getX(double tickProgress) {
		return this.oldX + (this.x - this.oldX) * tickProgress;
	}

	public double getY(double tickProgress) {
		return this.oldY + (this.y - this.oldY) * tickProgress;
	}

	@Override
	public double getRadius() {
		return this.radius;
	}

	@Override
	public boolean isTouchable() {
		return !this.life.getState().isDead();
	}

	// Not just after a spawn
	@Override
	public boolean canGetEffects() {
		return this.isTouchable() && !this.life.getState().isImmune();
	}

	// True if the last tick did it
	boolean hasStartedDodge() {
		return this.hasStartedDodge;
	}

	// By the last tick, in pixels, without the dodges and the pushes
	double getWalkedDistance() {
		return this.walkedDistance;
	}

	// Even if it is empty, or if something to throw is used instead
	int getSelectedGunSlot() {
		return this.guns.getSelectedSlot();
	}

	// Dodges that can be used now
	public int getDodgeCharges() {
		return this.dodge.countCharges();
	}

	public GunSlotsState getGunSlots() {
		return this.guns.getState();
	}

	// The selected gun, or null for an unarmed player
	public GunState getGunState() {
		return this.getGunSlots().getSelectedGun();
	}

	// Values of the selected gun, or null for an unarmed player
	public GunSettings getGunSettings() {
		return this.guns.getSelected() == null ? null : this.guns.getSelected().getSettings();
	}

	// 1 without a scope on the selected gun, 2 to show and see twice as far
	public double getMaximumZoom() {
		return this.guns.getSelected() == null || !this.isGunUsed() ? 1 : this.guns.getSelected().getMaximumZoom();
	}

	public ThrowableSlotsState getThrowables() {
		return this.throwables.getState();
	}

	// The stored bonus or malus that is used instead of the gun, or null
	public EffectType getSelectedEffect() {
		return this.throwables.getSelectedEffect();
	}

	// False when something to throw is selected instead
	public boolean isGunUsed() {
		return this.getSelectedThrowable() == null && this.getSelectedEffect() == null;
	}

	// The one that is used instead of the gun, or null
	public ThrowableType getSelectedThrowable() {
		return this.throwables.getSelected();
	}

	// From 0 to 1 for a completely white screen
	public double getFlashOpacity() {
		return this.flash.getOpacity();
	}

	// Grows when a flashbang starts
	public int getFlashTicks() {
		return this.flash.getTicksLeft();
	}

	// Dead, or in front of a white screen: the host tells it nothing about the others
	boolean isBlind() {
		return this.life.getState().isDead() || this.flash.isBlinding();
	}

	// Of the selected gun, from 0 to 1. -1 when it is not reloading
	public double getReloadProgress() {
		return this.guns.getSelected() == null ? -1 : this.guns.getSelected().getReloadProgress();
	}

	// For each charge, from 0 when it was just used to 1 when it is ready. The most ready ones first
	public double[] getDodgeProgress() {
		return this.dodge.getProgress();
	}

	// In degrees, if it shoots now
	public double getSpread() {
		return this.guns.getSelected() == null || !this.isGunUsed() ? 0 : this.guns.getSelected().getSpread();
	}

	public EffectsState getEffects() {
		return this.effects.getState();
	}

	// The one to draw around the player, or null: see Effects
	public EffectType getShownEffect() {
		return this.shownEffect != null ? this.shownEffect : this.effects.getLastShown(this.life.getState());
	}

	// After a spawn, or with the bonus
	public boolean isShownInvulnerable() {
		return this.life.getState().isImmune() || this.effects.isShown(EffectType.INVULNERABILITY);
	}

	// Everyone sees it, wherever it is
	public boolean isHighlighted() {
		return this.isHighlightTold || this.effects.isActive(EffectType.HIGHLIGHT);
	}

	// With the bonuses
	public int getMaximumHp() {
		return this.effects.getMaximumHp();
	}

	// In degrees, 360 to see all around
	public double getFovAngle() {
		return this.effects.getFovAngle();
	}

	// In pixels, with the scope of the selected gun
	public double getFovDistance() {
		return this.effects.getFovDistance() * this.getMaximumZoom();
	}

	// In pixels, of the small circle where it sees all around, 0 for none
	public double getCircleRadius() {
		return this.effects.getCircleRadius();
	}

	public LifeState getLife() {
		return this.life.getState();
	}

	// In radians: 0 is to the right, and it turns clockwise
	public double getAngle() {
		return this.angle;
	}
}
