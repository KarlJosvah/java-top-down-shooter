package ui;

import java.awt.geom.Point2D;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;

import game.Noise;
import game.Player;
import game.GridMap;
import game.GunState;
import game.LifeState;
import game.EffectsState;
import game.GunSlotsState;
import game.ThrowableSlotsState;

import sound.Sound;
import sound.Sounds;

// What the player hears during a match, with its distance and its side
class MatchSounds {
	// Closer than this, in pixels, a sound goes little by little to the middle
	private static final double SIDE_DISTANCE = 200;
	// Seconds: less is only a correction of the host
	private static final double EFFECT_MARGIN = 0.5;

	private final Sounds sounds;
	private final MatchConfig config;
	private final GridMap map;
	// At the last tick. Null before the first one
	private LifeState lastLife = null;
	private GunSlotsState lastGuns = null;
	private EffectsState lastEffects = null;
	private ThrowableSlotsState lastThrowables = null;

	// config: the one of the host
	MatchSounds(Sounds sounds, MatchConfig config, GridMap map) {
		this.sounds = sounds;
		this.config = config;
		this.map = map;
	}

// ======================================================================================================================================================

	// What does not come from a place
	void play(Sound sound) {
		this.sounds.play(sound);
	}

	void play(Noise noise, Player player) {
		if(noise.kind == Noise.Kind.THROW) {
			// Only for the one who throws
			this.play(Sound.THROW);
			return;
		}
		double loudness = this.config.getLoudness(noise.kind.name(), noise.weapon == null ? null : noise.weapon.gun);
		if(loudness <= 0) {
			return;
		}
		// The area of a hidden one is what the player knows: its real place is not sent
		Point2D place = noise.realPlace == null ? new Point2D.Double(noise.x, noise.y) : noise.realPlace;
		double strength = this.getStrength(place, player.getX(), player.getY(), loudness);
		this.sounds.play(MatchSounds.getSound(noise), strength, MatchSounds.getSide(place, player.getX(), player.getY()));
	}

	static Sound getSound(Noise noise) {
		switch(noise.kind) {
			case SHOT:
				return Sound.getShot(noise.weapon.gun);
			case BLAST:
				return Sound.getBlast(noise.weapon.throwable);
			default:
				return Sound.valueOf(noise.kind.name());
		}
	}

	// From 0 to 1. x, y: of the player
	double getStrength(Point2D place, double x, double y, double loudness) {
		double distance = place.distance(x, y);
		// With its error, a hidden one can be a bit too far to be heard
		double closeness = Math.max(0, 1 - distance / loudness);
		double far = this.config.farVolume.get() / 100;
		double result = far + (1 - far) * closeness * closeness;
		boolean isBehindWall = distance > 0 && this.map.getWallDistance(x, y, (place.getX() - x) / distance, (place.getY() - y) / distance, distance) < distance;
		return isBehindWall ? result * this.config.wallVolume.get() / 100 : result;
	}

	// From -1 on the left to 1 on the right
	static double getSide(Point2D place, double x, double y) {
		return (place.getX() - x) / Math.max(MatchSounds.SIDE_DISTANCE, place.distance(x, y));
	}

// ======================================================================================================================================================

	// Once per tick: what has just happened to the player
	void tick(Player player) {
		LifeState life = player.getLife();
		if(this.lastLife != null && !this.lastLife.isDead()) {
			if(life.isDead()) {
				this.play(Sound.DEATH);
			} else if(life.spawnNumber == this.lastLife.spawnNumber) {
				if(life.hitNumber != this.lastLife.hitNumber) {
					this.play(Sound.HURT);
				}
				if(this.hasPickedUp(player)) {
					this.play(Sound.PICKUP);
				}
			}
		}
		this.lastLife = life;
		this.lastGuns = player.getGunSlots();
		this.lastEffects = player.getEffects();
		this.lastThrowables = player.getThrowables();
	}

	private boolean hasPickedUp(Player player) {
		LifeState life = player.getLife();
		boolean isHealed = life.hp > this.lastLife.hp && !player.getEffects().isActive(EffectType.REGENERATION) && !this.lastEffects.isActive(EffectType.REGENERATION);
		if(isHealed || life.shield > this.lastLife.shield || life.isUnbreakable() && !this.lastLife.isUnbreakable()) {
			return true;
		}
		for(EffectType type: EffectType.values()) {
			if(!type.isMalus() && player.getEffects().getSecondsLeft(type) > this.lastEffects.getSecondsLeft(type) + MatchSounds.EFFECT_MARGIN) {
				return true;
			}
		}
		for(ThrowableType type: ThrowableType.values()) {
			if(player.getThrowables().count(type) > this.lastThrowables.count(type)) {
				return true;
			}
		}
		if(MatchSounds.countEffects(player.getThrowables()) > MatchSounds.countEffects(this.lastThrowables) || MatchSounds.countAccessories(player.getGunSlots()) > MatchSounds.countAccessories(this.lastGuns)) {
			return true;
		}
		// In all the slots together: the bag can move the guns, and a reload moves the bullets
		for(GunType type: GunType.values()) {
			if(MatchSounds.countGuns(player.getGunSlots(), type) > MatchSounds.countGuns(this.lastGuns, type) || MatchSounds.countAmmo(player.getGunSlots(), type) > MatchSounds.countAmmo(this.lastGuns, type)) {
				return true;
			}
		}
		return false;
	}

	private static int countEffects(ThrowableSlotsState throwables) {
		int result = 0;
		for(int i = 0; i < throwables.getNbEffectSlots(); i++) {
			result += throwables.getEffect(i) == null ? 0 : 1;
		}
		return result;
	}

	private static int countAccessories(GunSlotsState guns) {
		int result = 0;
		for(int i = 0; i < guns.getNbSlots(); i++) {
			result += guns.getGun(i) == null ? 0 : guns.getGun(i).accessories.size();
		}
		return result;
	}

	private static int countGuns(GunSlotsState guns, GunType type) {
		int result = 0;
		for(int i = 0; i < guns.getNbSlots(); i++) {
			result += guns.getGun(i) != null && guns.getGun(i).type == type ? 1 : 0;
		}
		return result;
	}

	private static int countAmmo(GunSlotsState guns, GunType type) {
		int result = 0;
		for(int i = 0; i < guns.getNbSlots(); i++) {
			GunState gun = guns.getGun(i);
			result += gun != null && gun.type == type ? gun.magazine + gun.ammo : 0;
		}
		return result;
	}
}
