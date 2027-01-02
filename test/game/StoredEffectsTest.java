package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;

public class StoredEffectsTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.respawnDelay, 1.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		this.place(1, 400, 600);
		this.place(2, 1400, 600);
	}

	private Player get(int id) {
		return this.match.getPlayer(id);
	}

	private void place(int id, double x, double y) {
		PlayerState old = this.get(id).getState();
		this.get(id).setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0, old.effects, old.throwables, old.flashTicks));
	}

	private void give(EffectType... types) {
		for(EffectType type: types) {
			this.match.getGroundItems().addStoredEffect(type, this.get(1).getX(), this.get(1).getY(), null);
			this.match.tick();
		}
	}

	private void play(boolean isFiring, boolean isDropping, int slot, double aimDistance) {
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, isFiring, false, false, isDropping, 0, slot, aimDistance));
		this.match.tick();
	}

	private void wait(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.play(false, false, 0, 0);
		}
	}

	// Without it, a placed player seems to come from far away very fast, and the host also sends what is there
	private void stand(int id) {
		this.match.tickPlayer(id, ++this.inputNumber, new PlayerInput(0, 0, 0, false));
		assertEquals(this.get(id).getX(), this.get(id).getX(0), 0);
	}

	// key: from 1 to 6
	private void throwAt(int key, double distance) {
		this.play(false, false, key + 2, 0);
		this.wait(35);
		this.play(true, false, 0, distance);
	}

	private int getTicks(int id, EffectType type) {
		return this.get(id).getEffects().getTicksLeft(type);
	}

	private String describe() {
		ThrowableSlotsState slots = this.get(1).getThrowables();
		String result = "";
		for(int i = 0; i < slots.getNbEffectSlots(); i++) {
			result += (slots.getEffect(i) == null ? "-" : slots.getEffect(i).name()) + " ";
		}
		return result + slots.getSelectedEffect();
	}

// ======================================================================================================================================================

	@Test
	public void sixAreStoredWithoutWorking() {
		this.give(EffectType.SPEED, EffectType.SPEED, EffectType.FREEZE, EffectType.POISON, EffectType.HIGHLIGHT, EffectType.REGENERATION, EffectType.POWER_UP);
		assertEquals("SPEED SPEED FREEZE POISON HIGHLIGHT REGENERATION null", this.describe());
		// The seventh stays there
		assertEquals(1, this.match.getGroundItems().getAll().size());
		for(EffectType type: EffectType.values()) {
			assertFalse(this.get(1).getEffects().isActive(type));
		}
	}

	@Test
	public void slotsKeepTheirKeys() {
		this.give(EffectType.SPEED, EffectType.FREEZE, EffectType.POISON);
		this.play(false, false, 4, 0);
		assertEquals(EffectType.FREEZE, this.get(1).getSelectedEffect());
		assertFalse(this.get(1).isGunUsed());
		this.wait(35);
		this.play(false, true, 0, 0);
		assertEquals("SPEED - POISON - - - null", this.describe());
		assertTrue(this.get(1).isGunUsed());
		// Not taken again at once, and it does not work for who dropped it
		this.wait(35);
		assertEquals(1, this.match.getGroundItems().getAll().size());
		assertFalse(this.get(1).getEffects().isActive(EffectType.FREEZE));
		// An empty slot, then one that does not exist
		this.play(false, false, 4, 0);
		assertTrue(this.get(1).isGunUsed());
		this.play(false, false, 15, 0);
		assertTrue(this.get(1).isGunUsed());
	}

	@Test
	public void throwablesAndEffectsShareTheSelection() {
		this.give(EffectType.SPEED);
		this.match.getGroundItems().addThrowable(ThrowableType.GRENADE, 400, 600, null);
		this.match.tick();
		this.play(false, false, 1, 0);
		assertEquals("GRENADE null", this.get(1).getSelectedThrowable() + " " + this.get(1).getSelectedEffect());
		this.wait(35);
		this.play(false, false, 3, 0);
		assertEquals("null SPEED", this.get(1).getSelectedThrowable() + " " + this.get(1).getSelectedEffect());
	}

	@Test
	public void areaAffectsEveryoneInsideOnce() {
		this.config.save(this.config.freeze.duration, 1.0);
		this.give(EffectType.FREEZE);
		this.match.addPlayer(3);
		// 90 and 110 pixels from their border, for a radius of 100
		this.place(2, 600 + 90 + 19, 600);
		this.place(3, 600, 600 + 110 + 19);
		this.throwAt(1, 200);
		assertEquals("- - - - - - null", this.describe());
		// It flies during 200 / 700 seconds
		this.wait(26);
		assertEquals(0, this.getTicks(2, EffectType.FREEZE));
		this.wait(4);
		assertTrue(this.getTicks(2, EffectType.FREEZE) > 90);
		assertEquals(0, this.getTicks(3, EffectType.FREEZE));
		assertEquals(0, this.getTicks(1, EffectType.FREEZE));
		// Only once, even if the player stays there
		this.wait(110);
		assertEquals(0, this.getTicks(2, EffectType.FREEZE));
		// Someone who comes later
		this.place(3, 600, 600);
		this.wait(1);
		assertTrue(this.getTicks(3, EffectType.FREEZE) > 90);
		// The thrower too, but the area is over
		this.wait(400);
		assertTrue(this.match.getProjectiles().getAll().isEmpty());
		this.place(1, 600, 600);
		this.wait(1);
		assertEquals(0, this.getTicks(1, EffectType.FREEZE));
		assertEquals(null, this.match.pollExplosion());
	}

	@Test
	public void throwAtItsFeetWorksForTheThrower() {
		this.give(EffectType.HEALTH_BOOST);
		this.throwAt(1, 0);
		this.wait(3);
		assertEquals(250, this.get(1).getLife().hp);
	}

	@Test
	public void wallsStopTheArea() {
		this.give(EffectType.SLOW_MOTION);
		for(int y = 13; y < 18; y++) {
			this.match.getMap().addWall(16, y);
		}
		this.place(2, 701, 600);
		this.throwAt(1, 240);
		this.wait(60);
		assertEquals(1, this.match.getProjectiles().getAreas().size());
		assertEquals(640 - 7, this.match.getProjectiles().getAreas().get(0).getX(), 0.001);
		assertEquals(0, this.getTicks(2, EffectType.SLOW_MOTION));
	}

	@Test
	public void newPlayerIsProtected() {
		this.give(EffectType.BLINDNESS);
		PlayerState old = this.get(2).getState();
		this.get(2).setState(new PlayerState(600, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, new LifeState(200, 20, 0, 1.5, 0, 0, 0, 0), 0, 0));
		this.throwAt(1, 200);
		this.wait(60);
		assertEquals(0, this.getTicks(2, EffectType.BLINDNESS));
		// Still inside at the end of its immunity
		this.wait(80);
		assertTrue(this.getTicks(2, EffectType.BLINDNESS) > 0);
	}

	@Test
	public void throwerOfThePoisonGetsTheKill() {
		this.give(EffectType.POISON);
		this.match.hit(2, 2, 1, 210, 0, 0, null);
		this.place(2, 600, 600);
		this.throwAt(1, 200);
		this.wait(240);
		assertTrue(this.get(2).getLife().isDead());
		MatchEvent event = this.match.pollEvent();
		assertEquals("KILLED 2 1", event.type + " " + event.playerId + " " + event.killerId);
		assertEquals("1 0 10", this.match.getScores().get(1).kills + " " + this.match.getScores().get(1).deaths + " " + this.match.getScores().get(1).damage);
	}

	@Test
	public void poisonOfTheGroundHasNoKiller() {
		this.give(EffectType.POISON);
		this.place(2, 600, 600);
		this.throwAt(1, 200);
		this.wait(60);
		this.match.hit(2, 2, 1, 1000, 0, 0, null);
		while(this.match.pollEvent() != null) {
			// Nothing to check yet
		}
		this.wait(110);
		this.match.hit(2, 2, 1, 215, 0, 0, null);
		this.match.getGroundItems().addEffect(EffectType.POISON, this.get(2).getX(), this.get(2).getY());
		this.wait(130);
		this.match.pollEvent();
		MatchEvent event = this.match.pollEvent();
		assertEquals("KILLED 2 2", event.type + " " + event.playerId + " " + event.killerId);
		assertEquals(0, this.match.getScores().get(1).kills);
	}

	@Test
	public void ownPoisonFollowsTheSelfDamageSetting() {
		this.give(EffectType.POISON, EffectType.POISON);
		this.config.save(this.config.selfDamage, false);
		this.throwAt(1, 0);
		this.wait(10);
		assertEquals(0, this.getTicks(1, EffectType.POISON));
		this.config.save(this.config.selfDamage, true);
		this.wait(10);
		assertTrue(this.getTicks(1, EffectType.POISON) > 0);
	}

	@Test
	public void nothingIsThrownDuringTheInvulnerability() {
		this.give(EffectType.SPEED);
		this.match.getGroundItems().addEffect(EffectType.INVULNERABILITY, 400, 600);
		this.throwAt(1, 100);
		assertEquals("SPEED - - - - - SPEED", this.describe());
	}

	@Test
	public void deadPlayerDropsSomeOfThem() {
		this.give(EffectType.SPEED, EffectType.FREEZE, EffectType.POISON);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		// With the gun and its ammo
		assertEquals(3, this.match.getGroundItems().getAll().size());
		assertEquals(1, this.match.getGroundItems().getAll().stream().filter(item -> item instanceof GroundEffect && ((GroundEffect) item).isStored).count());
		this.wait(110);
		assertEquals("- - - - - - null", this.describe());
		this.config.save(this.config.deathEffectCount, 6);
		this.place(1, 800, 300);
		this.give(EffectType.SPEED, EffectType.FREEZE, EffectType.POISON);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		assertEquals(3 + 2 + 3, this.match.getGroundItems().getAll().size());
	}

	@Test
	public void borderOfAnAreaIsEnoughToSeeIt() {
		this.give(EffectType.HIGHLIGHT);
		this.throwAt(1, 200);
		this.wait(60);
		// It is at 600, 600. The player 2 looks to the right
		this.place(2, 700, 600);
		this.stand(2);
		assertEquals(1, this.match.createSnapshot(2, 0, null).getProjectiles().size());
		// Also out of the small circle
		this.place(2, 900, 600);
		this.stand(2);
		assertEquals(0, this.match.createSnapshot(2, 0, null).getProjectiles().size());
	}

	@Test
	public void poisonStaysWhenItsThrowerLeaves() {
		this.give(EffectType.POISON);
		this.match.hit(2, 2, 1, 210, 0, 0, null);
		this.place(2, 600, 600);
		this.throwAt(1, 200);
		this.wait(100);
		this.match.removePlayer(1);
		for(int i = 0; i < 300 && !this.get(2).getLife().isDead(); i++) {
			this.match.tick();
		}
		assertTrue(this.get(2).getLife().isDead());
		assertEquals(1, this.match.getScores().size());
		assertEquals(1, this.match.getScores().get(2).deaths);
	}
}
