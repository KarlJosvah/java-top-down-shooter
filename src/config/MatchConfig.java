package config;

import java.util.Map;
import java.util.Arrays;
import java.util.EnumMap;

import tools.GameFolder;

// Rules of a match. The host's ones are used by everyone.
public class MatchConfig extends Config {
	private static final String FILE_NAME = "match.properties";
	private static final int MAX_DURATION = 600;
	private static final int MAX_KILL_GOAL = 999;

// ======================================================================================================================================================

	public final Setting<Integer> playerLimit = this.addInt("match.player-limit", 10, 2, 10, "Maximum number of players");
	public final Setting<String> durationChoices = this.addText("match.duration-choices", "5, 10, 15, 20, 30", text -> MatchConfig.areNumbers(text, MatchConfig.MAX_DURATION), "Durations that the host can choose, in minutes (1 to 600)");
	public final Setting<Boolean> unlimitedDuration = this.addBoolean("match.unlimited-duration", true, "The host can also choose a match without a time limit");
	public final Setting<String> killGoalChoices = this.addText("match.kill-goal-choices", "10, 15, 20, 25, 30, 35, 40, 45, 50", text -> MatchConfig.areNumbers(text, MatchConfig.MAX_KILL_GOAL), "Kill goals that the host can choose, in addition to none (1 to " + MatchConfig.MAX_KILL_GOAL + "). The first player who has this number of kills ends the match.");
	public final Setting<Double> afkDelay = this.addDouble("match.afk-delay", 5, 0, 600, "Minutes before a player who does nothing is removed, 0 for never. Never the host.");
	public final Setting<Double> afkWarning = this.addDouble("match.afk-warning", 30, 0, 3600, "Seconds before it is removed when the player is warned");
	public final Setting<Boolean> playersCanResetStats = this.addBoolean("match.players-can-reset-stats", true, "Players can put their own kills, deaths and damage back to 0. The host always can, and also for everyone.");
	public final Setting<Boolean> tellWeapons = this.addBoolean("match.kill-messages-tell-weapons", true, "The messages about kills tell what was used");
	public final Setting<Double> respawnDelay = this.addDouble("match.respawn-delay", 5, 0, 60, "Seconds before a dead player respawns");
	public final Setting<Double> spawnImmunity = this.addDouble("match.spawn-immunity", 2, 0, 60, "Seconds without taking damage after a spawn");
	public final Setting<Double> spawnDeathWeight = this.addDouble("match.spawn-death-weight", 1, 0, 1, "A respawn is far from the other players and from the death: 1 if both count the same, 0 to ignore the death");
	public final Setting<Boolean> selfDamage = this.addBoolean("match.self-damage", true, "Players can damage themselves");
	public final Setting<Boolean> attackDuringImmunity = this.addBoolean("match.attack-during-immunity", true, "Players can shoot and throw just after a spawn, while they take no damage");
	public final Setting<Boolean> damageNumbers = this.addBoolean("match.damage-numbers", true, "Players see the damage that they make, as numbers above their targets");
	public final Setting<Boolean> damageNumbersOnlyInView = this.addBoolean("match.damage-numbers-only-in-view", true, "Only for the targets that the player sees. If not, a blast behind a wall tells that someone is there.");
	public final Setting<Double> poisonNumberInterval = this.addDouble("match.poison-number-interval", 1, 0.1, 60, "Seconds between two damage numbers of a poison");

	public final Setting<Integer> smallMapWidth = this.addInt("map.small-width", 40, 20, 200, "Width of a small map, in tiles");
	public final Setting<Integer> smallMapHeight = this.addInt("map.small-height", 30, 20, 200, "Height of a small map, in tiles");
	public final Setting<Integer> mediumMapWidth = this.addInt("map.medium-width", 60, 20, 200, "Width of a medium map, in tiles");
	public final Setting<Integer> mediumMapHeight = this.addInt("map.medium-height", 45, 20, 200, "Height of a medium map, in tiles");
	public final Setting<Integer> largeMapWidth = this.addInt("map.large-width", 80, 20, 200, "Width of a large map, in tiles");
	public final Setting<Integer> largeMapHeight = this.addInt("map.large-height", 60, 20, 200, "Height of a large map, in tiles");
	public final Setting<Integer> randomMapWidthMin = this.addInt("map.random-width-min", 40, 20, 200, "Minimum width of a random map, in tiles");
	public final Setting<Integer> randomMapWidthMax = this.addInt("map.random-width-max", 80, 20, 200, "Maximum width of a random map, in tiles");
	public final Setting<Integer> randomMapHeightMin = this.addInt("map.random-height-min", 30, 20, 200, "Minimum height of a random map, in tiles");
	public final Setting<Integer> randomMapHeightMax = this.addInt("map.random-height-max", 60, 20, 200, "Maximum height of a random map, in tiles");
	public final Setting<Double> wallDensity = this.addDouble("map.wall-density", 8, 0, 15, "Percentage of the map covered by walls");
	public final Setting<Integer> wallLengthMin = this.addInt("map.wall-length-min", 3, 1, 50, "Minimum length of a wall, in tiles");
	public final Setting<Integer> wallLengthMax = this.addInt("map.wall-length-max", 5, 1, 50, "Maximum length of a wall, in tiles");
	public final Setting<Double> cornerWallChance = this.addDouble("map.corner-wall-chance", 25, 0, 100, "Percentage of the walls that have two parts, like an L");
	public final Setting<Integer> tileSize = this.addInt("map.tile-size", 40, 10, 200, "Side of a tile, in pixels");

	public final Setting<Integer> destructiblesHp = this.addInt("destructibles.hp", 75, 1, 100000, "Damage that a destructible takes before it is destroyed");
	public final Setting<Double> destructiblesStartingDensity = this.addDouble("destructibles.starting-density", 3, 0, 20, "Percentage of the map covered by destructibles at the start");
	public final Setting<Double> destructiblesMaximumDensity = this.addDouble("destructibles.maximum-density", 4, 0, 20, "No more of them appear above this percentage of the map");
	public final Setting<Double> destructiblesIntervalMin = this.addDouble("destructibles.interval-min", 5, 0.1, 3600, "Minimum seconds before new ones appear");
	public final Setting<Double> destructiblesIntervalMax = this.addDouble("destructibles.interval-max", 15, 0.1, 3600, "Maximum seconds before new ones appear");
	public final Setting<Integer> destructiblesAmountMin = this.addInt("destructibles.amount-min", 1, 0, 1000, "Minimum number of them that appear together");
	public final Setting<Integer> destructiblesAmountMax = this.addInt("destructibles.amount-max", 4, 0, 1000, "Maximum number of them that appear together");
	public final Setting<Double> destructiblesPlayerDistance = this.addDouble("destructibles.player-distance", 80, 0, 2000, "Pixels between a new one and the closest player");
	public final Setting<Boolean> destructiblesOnlyNextToWalls = this.addBoolean("destructibles.only-next-to-walls", false, "Destructibles only appear against a wall, the border of the map included");
	public final Setting<Boolean> destructiblesBlockVision = this.addBoolean("destructibles.block-vision", true, "Destructibles block the field of view");
	public final Setting<Boolean> destructiblesBlockBullets = this.addBoolean("destructibles.block-bullets", true, "Destructibles block bullets");

	public final Setting<Integer> playerHp = this.addInt("player.hp", 200, 1, 10000, "HP of a player");
	public final Setting<Integer> startingShield = this.addInt("player.starting-shield", 20, 0, 10000, "Shield after a spawn, up to player.maximum-shield");
	public final Setting<Integer> maximumShield = this.addInt("player.maximum-shield", 50, 0, 10000, "Maximum shield");
	public final Setting<Double> movementSpeed = this.addDouble("player.movement-speed", 300, 10, 2000, "Pixels per second");
	public final Setting<Integer> collisionSize = this.addInt("player.collision-size", 38, 10, 200, "Diameter of a player in pixels, smaller than map.tile-size to go through the gaps of one tile");
	public final Setting<Double> knockbackDuration = this.addDouble("player.knockback-duration", 0.15, 0.01, 2, "Seconds that the push of a hit takes");
	public final Setting<Boolean> shieldRegeneration = this.addBoolean("player.shield-regeneration", false, "The shield comes back over time");
	public final Setting<Integer> shieldRegenerationAmount = this.addInt("player.shield-regeneration-amount", 5, 1, 10000, "Shield that comes back each time, up to player.maximum-shield");
	public final Setting<Double> shieldRegenerationInterval = this.addDouble("player.shield-regeneration-interval", 5, 0.05, 600, "Seconds between two times");

	public final Setting<Integer> dodgeCharges = this.addInt("dodge.charges", 3, 0, 20, "Number of dodge charges");
	public final Setting<Double> dodgeCooldown = this.addDouble("dodge.cooldown", 3, 0, 60, "Seconds before a used charge comes back");
	public final Setting<Double> dodgeDistance = this.addDouble("dodge.distance", 160, 0, 2000, "Length of a dodge in pixels");
	public final Setting<Double> dodgeDuration = this.addDouble("dodge.duration", 0.15, 0.01, 2, "Seconds that a dodge takes");
	public final Setting<Boolean> dodgeInvulnerability = this.addBoolean("dodge.invulnerability", false, "No damage taken during a dodge");

	private final Map<GunType, GunSettings> guns = new EnumMap<GunType, GunSettings>(GunType.class);
	// Range, bullet speed, damage, knockback, falloff, fire rate, hold to fire, magazine, reload time, starting ammo,
	// pellets, spread, recoil, maximum recoil, recoil recovery, color, drop weight, ammo per batch, loudness
	public final GunSettings pistol = this.addGun(new GunSettings(this, GunType.PISTOL, 500, 1200, 25, 30, 50, 5, false, 12, 1.2, 60, 1, 1.5, 1.5, 6, 12, "#C9D1D9", 10, 24, 700));
	public final GunSettings assaultRifle = this.addGun(new GunSettings(this, GunType.ASSAULT_RIFLE, 750, 1500, 22, 15, 50, 9, true, 30, 2, 90, 1, 2, 1, 7, 6, "#5DBB63", 15, 30, 1000));
	public final GunSettings smg = this.addGun(new GunSettings(this, GunType.SMG, 400, 1200, 14, 8, 50, 14, true, 35, 1.6, 105, 1, 5, 0.6, 8, 6, "#3FC1D6", 20, 30, 700));
	public final GunSettings marksmanRifle = this.addGun(new GunSettings(this, GunType.MARKSMAN_RIFLE, 1000, 2000, 50, 35, 30, 3, false, 10, 2.2, 30, 1, 0.5, 4, 10, 8, "#FF8A3D", 12, 10, 1300));
	public final GunSettings sniper = this.addGun(new GunSettings(this, GunType.SNIPER, 1200, 2600, 130, 80, 20, 0.8, false, 5, 3, 15, 1, 0.2, 8, 8, 8, "#A987F0", 6, 5, 1600));
	public final GunSettings shotgun = this.addGun(new GunSettings(this, GunType.SHOTGUN, 320, 1100, 14, 10, 80, 1.2, false, 6, 2.4, 24, 8, 12, 4, 6, 6, "#F0605F", 17, 8, 1100));
	public final GunSettings machineGun = this.addGun(new GunSettings(this, GunType.MACHINE_GUN, 800, 1400, 20, 15, 50, 11, true, 80, 4.5, 160, 1, 3, 0.8, 9, 6, "#E573B5", 8, 40, 1200));

	private final Map<AccessoryType, AccessorySettings> accessories = new EnumMap<AccessoryType, AccessorySettings>(AccessoryType.class);
	// Strength, its maximum and description, guns, drop weight
	public final AccessorySettings aimingLine = this.addAccessory(new AccessorySettings(this, AccessoryType.AIMING_LINE, 100, 100, "length of its full part, in percent of the range of the gun", "PISTOL, ASSAULT_RIFLE, SMG, MARKSMAN_RIFLE, SNIPER, MACHINE_GUN", 12));
	public final Setting<Boolean> aimingLineBeyondRange = this.addBoolean("accessories.aiming-line-beyond-range", true, "Aiming Line: it goes on up to the first obstacle, but fainter where the bullets cannot go");
	public final AccessorySettings fastReload = this.addAccessory(new AccessorySettings(this, AccessoryType.FAST_RELOAD, 35, 100, "percentage of the reload time that is saved", "PISTOL, ASSAULT_RIFLE, SMG, MARKSMAN_RIFLE, SNIPER, SHOTGUN, MACHINE_GUN", 12));
	public final AccessorySettings bigMagazine = this.addAccessory(new AccessorySettings(this, AccessoryType.BIG_MAGAZINE, 50, 1000, "percentage of bullets added to a full magazine", "PISTOL, ASSAULT_RIFLE, SMG, MARKSMAN_RIFLE, SHOTGUN", 12));
	public final AccessorySettings stability = this.addAccessory(new AccessorySettings(this, AccessoryType.STABILITY, 40, 100, "percentage of the recoil that is removed", "ASSAULT_RIFLE, SMG, MARKSMAN_RIFLE, MACHINE_GUN", 12));
	public final AccessorySettings smallScope = this.addAccessory(new AccessorySettings(this, AccessoryType.SMALL_SCOPE, 25, 200, "how much more of the map it can show, and how much farther the player sees, in percent", "PISTOL, ASSAULT_RIFLE, SMG, MARKSMAN_RIFLE, SNIPER, MACHINE_GUN", 8));
	public final AccessorySettings mediumScope = this.addAccessory(new AccessorySettings(this, AccessoryType.MEDIUM_SCOPE, 50, 200, "how much more of the map it can show, and how much farther the player sees, in percent", "ASSAULT_RIFLE, MARKSMAN_RIFLE, SNIPER, MACHINE_GUN", 6));
	public final AccessorySettings largeScope = this.addAccessory(new AccessorySettings(this, AccessoryType.LARGE_SCOPE, 80, 200, "how much more of the map it can show, and how much farther the player sees, in percent", "MARKSMAN_RIFLE, SNIPER", 4));

	private final Map<EffectType, EffectSettings> effects = new EnumMap<EffectType, EffectSettings>(EffectType.class);
	// Strength, its maximum and description, duration, shown on the player, drop weight, then for the one to throw: drop weight, area radius and duration
	public final EffectSettings speed = this.addEffect(new EffectSettings(this, EffectType.SPEED, 30, 500, "how much faster the player walks, in percent", 10, true, 8, 4, 100, 5));
	public final EffectSettings healthBoost = this.addEffect(new EffectSettings(this, EffectType.HEALTH_BOOST, 50, 10000, "HP added to the maximum", 15, true, 8, 4, 100, 5));
	public final EffectSettings regeneration = this.addEffect(new EffectSettings(this, EffectType.REGENERATION, 5, 1000, "HP given back per second", 10, true, 8, 4, 100, 5));
	public final EffectSettings powerUp = this.addEffect(new EffectSettings(this, EffectType.POWER_UP, 30, 1000, "how much more damage the bullets do, in percent", 10, true, 8, 4, 100, 5));
	public final EffectSettings bulletSpeed = this.addEffect(new EffectSettings(this, EffectType.BULLET_SPEED, 50, 500, "how much faster the bullets fly, in percent", 10, true, 8, 4, 100, 5));
	public final EffectSettings fullView = this.addEffect(new EffectSettings(this, EffectType.FULL_VIEW, 0, 0, null, 10, false, 8, 4, 100, 5));
	public final EffectSettings invulnerability = this.addEffect(new EffectSettings(this, EffectType.INVULNERABILITY, 0, 0, null, 4, true, 4, 2, 80, 3));
	public final EffectSettings slowMotion = this.addEffect(new EffectSettings(this, EffectType.SLOW_MOTION, 40, 100, "how much slower the player walks, in percent", 5, true, 6, 5, 120, 5));
	public final EffectSettings freeze = this.addEffect(new EffectSettings(this, EffectType.FREEZE, 0, 0, null, 2, true, 6, 5, 100, 3));
	public final EffectSettings poison = this.addEffect(new EffectSettings(this, EffectType.POISON, 5, 1000, "HP lost per second", 8, true, 6, 5, 120, 5));
	public final EffectSettings blindness = this.addEffect(new EffectSettings(this, EffectType.BLINDNESS, 75, 99, "how much less far the player sees, in percent", 6, true, 6, 5, 120, 5));
	public final EffectSettings highlight = this.addEffect(new EffectSettings(this, EffectType.HIGHLIGHT, 0, 0, null, 10, true, 6, 5, 120, 5));

	public final Setting<Double> effectThrowRange = this.addDouble("effects.throw-range", 250, 10, 5000, "Farthest that a stored bonus / malus can be thrown, in pixels");
	public final Setting<Double> effectFlightSpeed = this.addDouble("effects.flight-speed", 700, 10, 5000, "Pixels per second of a thrown bonus / malus");
	public final Setting<Boolean> areasThroughWalls = this.addBoolean("effects.areas-through-walls", false, "The area of a thrown bonus / malus also works behind a wall");
	public final Setting<Boolean> areasOnThrower = this.addBoolean("effects.areas-on-thrower", true, "The area of a thrown bonus / malus also works on the player who threw it");
	public final Setting<Boolean> poisonThroughShield = this.addBoolean("effects.poison-through-shield", true, "The poison ignores the normal shield. If not, the shield absorbs it first.");
	public final Setting<Boolean> poisonCanKill = this.addBoolean("effects.poison-can-kill", true, "If not, the poison leaves 1 HP");
	public final Setting<Boolean> attackWhileFrozen = this.addBoolean("effects.attack-while-frozen", true, "Frozen players can shoot and throw");
	public final Setting<Boolean> attackWhileInvulnerable = this.addBoolean("effects.attack-while-invulnerable", false, "Players can shoot and throw during the invulnerability bonus");

	private final Map<ThrowableType, ThrowableSettings> throwables = new EnumMap<ThrowableType, ThrowableSettings>(ThrowableType.class);
	// Damage, blast radius, falloff, knockback, flight speed, duration and what ends it, range, trigger distance, arming delay, drop weight
	public final ThrowableSettings grenade = this.addThrowable(new ThrowableSettings(this, ThrowableType.GRENADE, 130, 150, 60, 80, 900, 1.5, "it explodes", 700, 0, 0, 12));
	public final ThrowableSettings flashbang = this.addThrowable(new ThrowableSettings(this, ThrowableType.FLASHBANG, 0, 400, 60, 0, 900, 1.2, "it explodes", 600, 0, 0, 10));
	public final ThrowableSettings ricochet = this.addThrowable(new ThrowableSettings(this, ThrowableType.RICOCHET, 90, 100, 50, 60, 700, 4, "it explodes, if it did not before", 0, 20, 0.3, 8));
	public final ThrowableSettings mine = this.addThrowable(new ThrowableSettings(this, ThrowableType.MINE, 110, 120, 50, 70, 700, 60, "it disappears", 350, 45, 1.5, 10));
	public final Setting<Double> throwableSize = this.addDouble("throwables.size", 14, 1, 200, "Diameter in pixels of everything that is thrown, not bigger than player.collision-size");
	public final Setting<Boolean> blastsThroughWalls = this.addBoolean("throwables.blasts-through-walls", false, "Nothing protects from a blast, not even a wall");
	public final Setting<Boolean> blastsThroughDestructibles = this.addBoolean("throwables.blasts-through-destructibles", true, "A destructible does not protect from a blast");
	public final Setting<Double> blastDestructibleDamage = this.addDouble("throwables.destructible-damage", 100, 0, 10000, "Damage of the blasts to the destructibles, in percent of their damage to the players");
	public final Setting<Boolean> triggeredByThrower = this.addBoolean("throwables.triggered-by-thrower", true, "Mines and ricochets also explode near the player who threw them");
	public final Setting<Double> flashDuration = this.addDouble("throwables.flashbang-flash-duration", 2.5, 0, 60, "Flashbang: seconds with a white screen, at the center of the blast");
	public final Setting<Double> flashFade = this.addDouble("throwables.flashbang-fade", 1, 0, 60, "Flashbang: seconds before the player sees normally again, after the white screen");
	public final Setting<Double> tonePitch = this.addDouble("throwables.flashbang-tone-pitch", 3500, 100, 15000, "Flashbang: pitch of its sound, in hertz");
	public final Setting<Double> toneDuration = this.addDouble("throwables.flashbang-tone-duration", 2.5, 0, 60, "Flashbang: seconds that its sound lasts");
	public final Setting<Integer> ricochetBounces = this.addInt("throwables.ricochet-bounces", 4, 0, 100, "Ricochet: how many times it bounces before it explodes");
	public final Setting<Boolean> flashShowsPlayer = this.addBoolean("throwables.flashbang-shows-player", true, "Flashbang: players still see themselves on the white screen");
	public final Setting<Double> ricochetLineLength = this.addDouble("throwables.ricochet-line-length", 200, 0, 5000, "Ricochet: length of the reflected part of its aim line, in pixels");

	public final Setting<Double> bulletSize = this.addDouble("guns.bullet-size", 8, 1, 100, "Diameter of all the bullets, in pixels");
	public final Setting<Boolean> autoReload = this.addBoolean("guns.auto-reload", true, "An empty gun reloads by itself");

	public final Setting<Double> switchCooldown = this.addDouble("switching.cooldown", 0.3, 0.05, 10, "Seconds before a player can shoot or switch again, after a switch, a drop, a pickup or a throw");
	public final Setting<Double> pickupDistance = this.addDouble("switching.pickup-distance", 60, 10, 500, "How far a gun can be picked up, in pixels");

	public final Setting<Double> fovAngle = this.addDouble("view.fov-angle", 100, 10, 360, "Width of the field of view in degrees, 360 to see all around");
	public final Setting<Double> fovDistance = this.addDouble("view.fov-distance", 900, 50, 10000, "How far a player sees, in pixels");
	public final Setting<Double> circleRadius = this.addDouble("view.circle-radius", 90, 0, 2000, "Radius of the small circle around a player where it also sees behind itself, in pixels, 0 for none");
	public final Setting<Double> darkness = this.addDouble("view.darkness", 60, 0, 100, "How dark it is outside the field of view, in percent, 100 for black");
	public final Setting<Double> memoryDuration = this.addDouble("view.memory-duration", 1.5, 0, 60, "Longest time that what has just been seen stays visible in the dark, in seconds, 0 for never. Each player can make it shorter.");
	public final Setting<Double> memoryFade = this.addDouble("view.memory-fade", 0.5, 0, 10, "Seconds that it then takes to disappear");
	public final Setting<Boolean> hideOutsideFov = this.addBoolean("view.hide-outside-fov", true, "Hide enemies, projectiles and items outside the field of view");

	public final Setting<Boolean> noises = this.addBoolean("noise.enabled", true, "Players hear what the others do, even when they do not see it. The loudness of each gun is with the guns.");
	public final Setting<Double> blastLoudness = this.addDouble("noise.blast-loudness", 1600, 0, 20000, "How far a blast is heard, in pixels, 0 for silent");
	public final Setting<Double> breakLoudness = this.addDouble("noise.destructible-loudness", 700, 0, 20000, "Same for a destructible that breaks");
	public final Setting<Double> dodgeLoudness = this.addDouble("noise.dodge-loudness", 350, 0, 20000, "Same for a dodge");
	public final Setting<Double> reloadLoudness = this.addDouble("noise.reload-loudness", 300, 0, 20000, "Same for the start of a reload");
	public final Setting<Double> switchLoudness = this.addDouble("noise.switch-loudness", 300, 0, 20000, "Same for a switch to another gun");
	public final Setting<Double> stepLoudness = this.addDouble("noise.step-loudness", 0, 0, 20000, "Same for the steps of a player who walks");
	public final Setting<Double> stepLength = this.addDouble("noise.step-length", 100, 10, 2000, "Pixels that a player walks between two steps");
	public final Setting<Boolean> ownNoiseAreas = this.addBoolean("noise.own-blast-areas", true, "The hidden blasts of a player's own grenades and mines, and the hidden destructibles that it breaks, also have an area on its screen. Without it, it only hears them.");
	public final Setting<Double> farVolume = this.addDouble("noise.far-volume", 8, 0, 100, "Volume of a noise that is nearly too far to be heard, in percent of the same one close to the player");
	public final Setting<Double> wallVolume = this.addDouble("noise.wall-volume", 55, 0, 100, "Volume of a noise behind a wall, in percent of the same one without the wall, 100 to change nothing");
	public final Setting<Double> noiseError = this.addDouble("noise.place-error", 150, 0, 5000, "The place of a hidden noise is wrong by this many pixels at most, when it is nearly too far to be heard. Less when it is closer.");
	public final Setting<Double> noiseDelay = this.addDouble("noise.time-error", 0.1, 0, 5, "A hidden noise is heard late by this many seconds at most. Else its time and a bullet in view would tell where the shooter is.");
	public final Setting<Double> noiseAreaRadius = this.addDouble("noise.area-radius", 160, 1, 5000, "Radius of the area that shows a hidden noise, in pixels, not less than noise.place-error. The real place is always inside.");
	public final Setting<Double> noiseAreaDuration = this.addDouble("noise.area-duration", 1, 0, 60, "Seconds that this area takes to disappear. The noises that a player makes in this time only have one area.");

	public final Setting<Integer> viewWidth = this.addInt("view.width", 1280, 320, 7680, "Width of the visible part of the map in pixels, the same on every screen");
	public final Setting<Integer> viewHeight = this.addInt("view.height", 720, 180, 4320, "Height of the visible part of the map in pixels");
	public final Setting<Double> cameraCursorPercentage = this.addDouble("view.camera-cursor-percentage", 40, 0, 80, "How far the camera goes from the player to the cursor");
	public final Setting<Double> cameraRangePercentage = this.addDouble("view.camera-range-percentage", 50, 0, 100, "Farthest the camera goes, compared to the range of the gun");

	public final Setting<Integer> ammoCategoriesMin = this.addInt("ammo.categories-per-batch-min", 2, 1, 20, "Minimum gun categories in an ammo batch");
	public final Setting<Integer> ammoCategoriesMax = this.addInt("ammo.categories-per-batch-max", 3, 1, 20, "Maximum gun categories in an ammo batch");
	public final Setting<Double> ammoCollectDistance = this.addDouble("ammo.collect-distance", 40, 10, 500, "How close a player must be to collect ammo, in pixels");

	public final Setting<Integer> dropsMin = this.addInt("drops.per-destructible-min", 1, 0, 20, "Minimum items dropped by a destructible");
	public final Setting<Integer> dropsMax = this.addInt("drops.per-destructible-max", 2, 0, 20, "Maximum items dropped by a destructible");
	public final Setting<Double> dropsGunFactor = this.addDouble("drops.gun-factor-without-guns", 2.5, 0, 1000, "How many times more often a destructible has a gun, when the player who breaks it only has pistols or no gun");
	public final Setting<Double> dropsAmmoWeight = this.addDouble("drops.ammo-weight", 110, 0, 10000, "How often an ammo batch is found, compared to the other items. The guns have their own weights.");
	public final Setting<Double> dropsHealWeight = this.addDouble("drops.heal-weight", 50, 0, 10000, "How often a heal is found, compared to the other items");
	public final Setting<Double> dropsShieldWeight = this.addDouble("drops.shield-weight", 35, 0, 10000, "How often a full shield is found, compared to the other items");
	public final Setting<Double> dropsUnbreakableShieldWeight = this.addDouble("drops.unbreakable-shield-weight", 10, 0, 10000, "How often an unbreakable shield is found, compared to the other items");
	public final Setting<Integer> healAmount = this.addInt("drops.heal-amount", 40, 1, 10000, "HP given by a heal, up to the maximum");
	public final Setting<Double> unbreakableShieldDuration = this.addDouble("drops.unbreakable-shield-duration", 5, 0.1, 600, "Seconds that an unbreakable shield lasts");
	public final Setting<Double> dropsCollectDistance = this.addDouble("drops.collect-distance", 40, 10, 500, "How close a player must be to collect a heal, a shield, a bonus, a malus, an accessory or a throwable, in pixels");
	public final Setting<Double> dropsLifetime = this.addDouble("drops.lifetime", 60, 1, 3600, "Seconds before something on the ground disappears");

	public final Setting<Boolean> deathDropGuns = this.addBoolean("death.drop-guns", true, "Drop guns on death");
	public final Setting<Boolean> deathDropAccessories = this.addBoolean("death.drop-accessories", false, "The guns dropped on death keep their accessories");
	public final Setting<Double> deathAmmoPercentage = this.addDouble("death.ammo-percentage", 50, 0, 100, "Percentage of ammo dropped on death");
	public final Setting<Integer> deathEffectCount = this.addInt("death.bonus-malus-count", 1, 0, 6, "Number of stored bonuses / maluses dropped on death, chosen at random");
	public final Setting<Boolean> deathDropThrowables = this.addBoolean("death.drop-throwables", false, "Drop throwables on death");
	public final Setting<Double> deathRecentHitWindow = this.addDouble("death.recent-hit-window", 5, 0, 60, "A menu respawn counts as a death this many seconds after a hit");

	public final Setting<String> trainingMap = this.addText("training.map", "training-ground", text -> text.matches("[A-Za-z0-9_-]+"), "Name of the map of the training ground, a file of assets/maps without .txt");
	public final Setting<Boolean> equipmentArrow = this.addBoolean("training.equipment-arrow", true, "An arrow shows where the equipment area is, when it is out of the screen");
	public final Setting<Double> trainingGunLifetime = this.addTrainingLifetime("gun", "a dropped gun");
	public final Setting<Double> trainingAmmoLifetime = this.addTrainingLifetime("ammo", "dropped ammo");
	public final Setting<Double> trainingAccessoryLifetime = this.addTrainingLifetime("accessory", "a dropped accessory");
	public final Setting<Double> trainingThrowableLifetime = this.addTrainingLifetime("throwable", "a dropped throwable");
	public final Setting<Double> trainingEffectLifetime = this.addTrainingLifetime("bonus-malus", "a dropped bonus or malus");
	public final Setting<Integer> targetHp = this.addInt("training.target-hp", 200, 1, 10000, "HP of a target");
	public final Setting<Double> targetReturnDelay = this.addDouble("training.target-return-delay", 3, 0.1, 600, "Seconds before a broken target comes back");
	public final Setting<Double> targetSpeed = this.addDouble("training.target-speed", 150, 0, 2000, "Speed of the targets that move, in pixels per second");
	public final Setting<Double> targetCircleRadius = this.addDouble("training.target-circle-radius", 80, 10, 2000, "Radius of the way of a target that moves in a circle, in pixels");
	public final Setting<Double> targetTurnMin = this.addDouble("training.target-turn-interval-min", 0.5, 0.05, 600, "Minimum seconds between two directions of a target that moves at random");
	public final Setting<Double> targetTurnMax = this.addDouble("training.target-turn-interval-max", 2, 0.05, 600, "Maximum seconds between two directions of a target that moves at random");
	public final Setting<Double> targetShownDuration = this.addDouble("training.target-shown-duration", 3, 0.1, 600, "Seconds that a target that hides can be seen, with its fade");
	public final Setting<Double> targetHiddenDuration = this.addDouble("training.target-hidden-duration", 2, 0, 600, "Seconds that it is hidden");
	public final Setting<Double> targetFadeDuration = this.addDouble("training.target-fade-duration", 0.5, 0, 600, "Seconds that it takes to fade out before it is hidden");
	public final Setting<Boolean> targetsTakeMaluses = this.addBoolean("training.targets-take-maluses", true, "Slow motion, freeze and poison work on the targets");
	private final Setting<String> targetStillColor = this.addTargetColor("still", "#F2F2F2");
	private final Setting<String> targetMovingColor = this.addTargetColor("moving", "#3D8BFF");
	private final Setting<String> targetRandomColor = this.addTargetColor("random", "#FF8A2B");
	private final Setting<String> targetHidingColor = this.addTargetColor("hiding", "#9B5CFF");

	public final Setting<Integer> networkPort = this.addInt("network.port", 46250, 1024, 65000, "Port of the server, or one of the 9 next ones if it is used. Must be the same for all the players.");
	public final Setting<Boolean> onlyThisComputer = this.addBoolean("network.only-this-computer", false, "To try several windows on one computer: the other ones are ignored");
	public final Setting<Integer> snapshotRate = this.addInt("network.tick-rate", 50, 10, 100, "Times per second that the host sends the positions of the players");
	public final Setting<Double> smoothingDelay = this.addDouble("network.smoothing-delay", 0.08, 0, 1, "Seconds of delay to show the other players: more is smoother on a bad network");
	public final Setting<Double> viewMargin = this.addDouble("network.view-margin", 30, 0, 180, "Degrees around the field of view where the enemies are already sent, but not shown: more is better for fast turns, less is safer against cheaters");
	public final Setting<Double> circleMargin = this.addDouble("network.circle-margin", 30, 0, 500, "Same around the small circle, in pixels");
	public final Setting<Double> viewLead = this.addDouble("network.view-lead", 0.1, 0, 1, "Same with the movements: seconds in advance to send what a moving player will see");
	public final Setting<Double> connectionTimeout = this.addDouble("network.connection-timeout", 5, 1, 60, "Seconds without an answer before giving up");

	public final Setting<GunType> startingGun = this.addChoice("inventory.starting-gun", GunType.PISTOL, "Gun of a player after a spawn");
	public final Setting<Integer> gunSlots = this.addInt("inventory.gun-slots", 2, 1, 2, "Number of gun slots");
	public final Setting<Boolean> sameGunTwice = this.addBoolean("inventory.same-gun-twice", false, "Players can hold two guns of the same category, with the same reserve of ammo. If not, the second one only gives its ammo and its accessories.");
	public final Setting<Integer> throwableSlots = this.addInt("inventory.throwable-slots", 2, 0, 2, "Number of throwable slots");
	public final Setting<Integer> throwableTotal = this.addInt("inventory.throwable-total", 5, 0, 100, "Maximum throwables carried, all kinds together");
	public final Setting<Integer> effectSlots = this.addInt("inventory.bonus-malus-slots", 6, 0, 6, "Number of stored bonuses / maluses");
	public final Setting<Boolean> bag = this.addBoolean("inventory.bag", true, "Players can open their bag, to see and drop everything they have");
	public final Setting<Boolean> bagMovesAccessories = this.addBoolean("inventory.bag-moves-accessories", true, "In their bag, players can move an accessory to their other gun");

// ======================================================================================================================================================

	public MatchConfig() {
		super("Match rules. When you host a game, they apply to every player.");
	}

	private Setting<Double> addTrainingLifetime(String kind, String title) {
		return this.addDouble("training." + kind + "-lifetime", 0, 0, 3600, "Seconds before " + title + " disappears on the training ground, 0 for at once");
	}

	private Setting<String> addTargetColor(String behavior, String color) {
		return this.addColor("training.target-" + behavior + "-color", color, "Color of the targets with this behavior");
	}

	private GunSettings addGun(GunSettings gun) {
		this.guns.put(gun.type, gun);
		return gun;
	}

	private AccessorySettings addAccessory(AccessorySettings accessory) {
		this.accessories.put(accessory.type, accessory);
		return accessory;
	}

	public AccessorySettings getAccessory(AccessoryType type) {
		return this.accessories.get(type);
	}

	private EffectSettings addEffect(EffectSettings effect) {
		this.effects.put(effect.type, effect);
		return effect;
	}

	private ThrowableSettings addThrowable(ThrowableSettings throwable) {
		this.throwables.put(throwable.type, throwable);
		return throwable;
	}

	public ThrowableSettings getThrowable(ThrowableType type) {
		return this.throwables.get(type);
	}

	// Like #F2F2F2
	public String getTargetColor(TargetType type) {
		switch(type) {
			case STILL:
				return this.targetStillColor.get();
			case RANDOM:
				return this.targetRandomColor.get();
			case HIDING:
				return this.targetHidingColor.get();
			default:
				return this.targetMovingColor.get();
		}
	}

	public EffectSettings getEffect(EffectType type) {
		return this.effects.get(type);
	}

	// How far a noise is heard, in pixels, 0 for silent. kind: name of a Noise.Kind, gun: only of a shot
	public double getLoudness(String kind, GunType gun) {
		switch(kind) {
			case "SHOT":
				return this.getGun(gun).loudness.get();
			case "BLAST":
				return this.blastLoudness.get();
			case "BREAK":
				return this.breakLoudness.get();
			case "DODGE":
				return this.dodgeLoudness.get();
			case "RELOAD":
				return this.reloadLoudness.get();
			case "SWITCH":
				return this.switchLoudness.get();
			case "STEP":
				return this.stepLoudness.get();
			default:
				throw new IllegalArgumentException("No loudness for " + kind);
		}
	}

	public GunSettings getGun(GunType type) {
		return this.guns.get(type);
	}

	// Everything that is thrown fits where a player fits
	public double getThrowableRadius() {
		return Math.min(this.throwableSize.get(), this.collisionSize.get()) / 2;
	}

	// From 1 to maximum, separated by commas
	private static boolean areNumbers(String text, int maximum) {
		return text.matches("\\d{1,3}(\\s*,\\s*\\d{1,3})*") && Arrays.stream(MatchConfig.parseNumbers(text)).allMatch(number -> number >= 1 && number <= maximum);
	}

	private static int[] parseNumbers(String text) {
		return Arrays.stream(text.split("\\s*,\\s*")).mapToInt(Integer::parseInt).toArray();
	}

	// In minutes. 0 at the end for an unlimited one, if it is allowed
	public int[] getDurationChoices() {
		int[] result = MatchConfig.parseNumbers(this.durationChoices.get());
		return this.unlimitedDuration.get() ? Arrays.copyOf(result, result.length + 1) : result;
	}

	// 0 first, for none
	public int[] getKillGoalChoices() {
		int[] goals = MatchConfig.parseNumbers(this.killGoalChoices.get());
		int[] result = new int[goals.length + 1];
		System.arraycopy(goals, 0, result, 1, goals.length);
		return result;
	}

	public static MatchConfig load() {
		MatchConfig result = new MatchConfig();
		result.load(GameFolder.getConfig().resolve(MatchConfig.FILE_NAME));
		return result;
	}

	// The port and the others depend on the network, not on the match
	@Override
	protected boolean isCopied(Setting<?> setting) {
		return !setting.getKey().startsWith("network.");
	}

	@Override
	protected void validate() {
		this.checkOrder(this.randomMapWidthMin, this.randomMapWidthMax);
		this.checkOrder(this.randomMapHeightMin, this.randomMapHeightMax);
		this.checkOrder(this.wallLengthMin, this.wallLengthMax);
		// A destroyed destructible can leave a gap of one tile
		if(this.collisionSize.get() >= this.tileSize.get()) {
			this.resetBoth(this.collisionSize, this.tileSize, "does not fit in one tile with");
		}
		this.checkOrder(this.destructiblesStartingDensity, this.destructiblesMaximumDensity);
		this.checkOrder(this.destructiblesIntervalMin, this.destructiblesIntervalMax);
		this.checkOrder(this.destructiblesAmountMin, this.destructiblesAmountMax);
		this.checkOrder(this.startingShield, this.maximumShield);
		this.checkOrder(this.ammoCategoriesMin, this.ammoCategoriesMax);
		this.checkOrder(this.dropsMin, this.dropsMax);
		this.checkOrder(this.targetTurnMin, this.targetTurnMax);
		this.checkOrder(this.noiseError, this.noiseAreaRadius);
	}
}
