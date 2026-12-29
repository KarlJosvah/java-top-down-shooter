package config;

import java.nio.file.Path;

// Rules of a match. The host's ones are used by everyone.
public class MatchConfig extends Config {
	public static final Path FILE = Path.of("config", "match.properties");

// ======================================================================================================================================================

	public final Setting<Integer> playerLimit = this.addInt("match.player-limit", 10, 2, 10, "Maximum number of players");
	public final Setting<Double> respawnDelay = this.addDouble("match.respawn-delay", 5, 0, 60, "Seconds before a dead player respawns");
	public final Setting<Double> spawnImmunity = this.addDouble("match.spawn-immunity", 2, 0, 60, "Seconds without taking damage after a spawn");
	public final Setting<Boolean> selfDamage = this.addBoolean("match.self-damage", true, "Players can damage themselves");

	public final Setting<Boolean> destructiblesBlockVision = this.addBoolean("destructibles.block-vision", true, "Destructibles block the field of view");
	public final Setting<Boolean> destructiblesBlockBullets = this.addBoolean("destructibles.block-bullets", true, "Destructibles block bullets");

	public final Setting<Integer> playerHp = this.addInt("player.hp", 200, 1, 10000, "HP of a player");
	public final Setting<Integer> startingShield = this.addInt("player.starting-shield", 20, 0, 10000, "Shield after a spawn, up to player.maximum-shield");
	public final Setting<Integer> maximumShield = this.addInt("player.maximum-shield", 50, 0, 10000, "Maximum shield");
	public final Setting<Boolean> shieldRegeneration = this.addBoolean("player.shield-regeneration", false, "The shield comes back over time");

	public final Setting<Integer> dodgeCharges = this.addInt("dodge.charges", 3, 0, 20, "Number of dodge charges");
	public final Setting<Double> dodgeCooldown = this.addDouble("dodge.cooldown", 3, 0, 60, "Seconds before a used charge comes back");
	public final Setting<Boolean> dodgeInvulnerability = this.addBoolean("dodge.invulnerability", false, "No damage taken during a dodge");

	public final Setting<Boolean> hideOutsideFov = this.addBoolean("view.hide-outside-fov", true, "Hide enemies, projectiles and items outside the field of view");

	public final Setting<Integer> ammoCategoriesMin = this.addInt("ammo.categories-per-batch-min", 2, 1, 20, "Minimum gun categories in an ammo batch");
	public final Setting<Integer> ammoCategoriesMax = this.addInt("ammo.categories-per-batch-max", 3, 1, 20, "Maximum gun categories in an ammo batch");

	public final Setting<Integer> dropsMin = this.addInt("drops.per-destructible-min", 1, 0, 20, "Minimum items dropped by a destructible");
	public final Setting<Integer> dropsMax = this.addInt("drops.per-destructible-max", 2, 0, 20, "Maximum items dropped by a destructible");

	public final Setting<Boolean> deathDropGuns = this.addBoolean("death.drop-guns", true, "Drop guns on death");
	public final Setting<Boolean> deathDropAccessories = this.addBoolean("death.drop-accessories", false, "Dropped guns keep their accessories");
	public final Setting<Double> deathAmmoPercentage = this.addDouble("death.ammo-percentage", 50, 0, 100, "Percentage of ammo dropped on death");
	public final Setting<Integer> deathEffectCount = this.addInt("death.bonus-malus-count", 1, 1, 6, "Number of stored bonuses / maluses dropped on death");
	public final Setting<Boolean> deathDropThrowables = this.addBoolean("death.drop-throwables", false, "Drop throwables on death");
	public final Setting<Double> deathRecentHitWindow = this.addDouble("death.recent-hit-window", 5, 0, 60, "A menu respawn counts as a death this many seconds after a hit");

	public final Setting<Integer> gunSlots = this.addInt("inventory.gun-slots", 2, 1, 2, "Number of gun slots");
	public final Setting<Integer> throwableSlots = this.addInt("inventory.throwable-slots", 2, 0, 2, "Number of throwable slots");
	public final Setting<Integer> throwableTotal = this.addInt("inventory.throwable-total", 5, 0, 100, "Maximum throwables carried, all kinds together");
	public final Setting<Integer> effectSlots = this.addInt("inventory.bonus-malus-slots", 6, 0, 6, "Number of stored bonuses / maluses");

// ======================================================================================================================================================

	public MatchConfig() {
		super("Match rules. When you host a game, they apply to every player.");
	}

	public static MatchConfig load() {
		MatchConfig result = new MatchConfig();
		result.load(MatchConfig.FILE);
		return result;
	}

	@Override
	protected void validate() {
		this.checkOrder(this.startingShield, this.maximumShield);
		this.checkOrder(this.ammoCategoriesMin, this.ammoCategoriesMax);
		this.checkOrder(this.dropsMin, this.dropsMax);
	}
}
