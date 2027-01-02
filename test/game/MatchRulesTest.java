package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;

// The rules that a host can change, when they do not have their default value
public class MatchRulesTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.match = this.newMatch();
	}

	private Match newMatch() {
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		this.place(1, 400, 600);
		this.place(2, 1400, 600);
		return this.match;
	}

	private Player get(int id) {
		return this.match.getPlayer(id);
	}

	private void place(int id, double x, double y) {
		PlayerState old = this.get(id).getState();
		this.get(id).setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0, old.effects, old.throwables, old.flashTicks));
	}

	private void setLife(int id, int hp, int shield, double immunityLeft) {
		PlayerState old = this.get(id).getState();
		this.get(id).setState(new PlayerState(old.x, old.y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, new LifeState(hp, shield, 0, immunityLeft, 0, 0, 0, 0), 0, 0, old.effects, old.throwables, old.flashTicks));
	}

	// Returns true if player 1 shoots
	private boolean play(boolean isFiring, int slot, double aimDistance) {
		int magazine = this.getMagazine();
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, isFiring, false, false, false, 0, slot, aimDistance));
		boolean isShooting = this.getMagazine() < magazine;
		this.match.tick();
		return isShooting;
	}

	private int getMagazine() {
		return this.get(1).getGunSlots().getGun(0).magazine;
	}

	private void wait(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.play(false, 0, 0);
		}
	}

	private void throwAt(int slot, double distance) {
		this.play(false, slot, 0);
		this.wait(35);
		this.play(true, 0, distance);
	}

	private void throwAt(ThrowableType type, double distance) {
		this.match.getGroundItems().addThrowable(type, this.get(1).getX(), this.get(1).getY(), null);
		this.wait(1);
		this.throwAt(1, distance);
	}

	private void throwAt(EffectType type, double distance) {
		this.match.getGroundItems().addStoredEffect(type, this.get(1).getX(), this.get(1).getY(), null);
		this.wait(1);
		this.throwAt(3, distance);
	}

	private void addWall(int tileX) {
		for(int y = 13; y < 18; y++) {
			this.match.getMap().addWall(tileX, y);
		}
	}

	private boolean isHurt(int id) {
		return this.get(id).getLife().getTotal() < 220;
	}

// ======================================================================================================================================================

	@Test
	public void shieldComesBack() {
		this.setLife(1, 100, 20, 0);
		this.wait(600);
		assertEquals(20, this.get(1).getLife().shield);
		this.config.save(this.config.shieldRegeneration, true);
		this.config.save(this.config.shieldRegenerationAmount, 12);
		this.config.save(this.config.shieldRegenerationInterval, 2.0);
		this.wait(199);
		assertEquals(20, this.get(1).getLife().shield);
		this.wait(1);
		assertEquals(32, this.get(1).getLife().shield);
		this.wait(400);
		assertEquals(50, this.get(1).getLife().shield);
		assertEquals(100, this.get(1).getLife().hp);
		// A full time again after a loss
		this.wait(150);
		this.match.hit(1, 2, 1, 10, 0, 0, null);
		this.wait(199);
		assertEquals(40, this.get(1).getLife().shield);
		this.wait(1);
		assertEquals(50, this.get(1).getLife().shield);
	}

	@Test
	public void deadPlayerHasNoShieldBack() {
		this.config.save(this.config.shieldRegeneration, true);
		this.config.save(this.config.shieldRegenerationInterval, 0.5);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		this.wait(200);
		assertTrue(this.get(1).getLife().isDead());
		assertEquals(0, this.get(1).getLife().shield);
	}

	@Test
	public void wallsHaveTheAskedLength() {
		this.config.save(this.config.wallDensity, 8.0);
		this.config.save(this.config.wallLengthMin, 1);
		this.config.save(this.config.wallLengthMax, 1);
		for(int seed = 0; seed < 20; seed++) {
			GridMap map = MapGenerator.generate(this.config, MapSize.MEDIUM, seed);
			int nbWalls = 0;
			for(int x = 1; x < map.getWidth() - 1; x++) {
				for(int y = 1; y < map.getHeight() - 1; y++) {
					nbWalls += map.isWall(x, y) ? 1 : 0;
					// Each of them is alone
					assertFalse(map.isWall(x, y) && (map.isWall(x + 1, y) || map.isWall(x, y + 1)));
				}
			}
			assertTrue(nbWalls > 50);
		}
	}

	@Test
	public void cornerWallsFollowTheirChance() {
		this.config.save(this.config.wallDensity, 8.0);
		for(double chance: new double[] {0, 100}) {
			this.config.save(this.config.cornerWallChance, chance);
			for(int seed = 0; seed < 20; seed++) {
				GridMap map = MapGenerator.generate(this.config, MapSize.MEDIUM, seed);
				int nbCorners = 0;
				int nbEnds = 0;
				for(int x = 1; x < map.getWidth() - 1; x++) {
					for(int y = 1; y < map.getHeight() - 1; y++) {
						int nbHorizontal = (map.isWall(x - 1, y) ? 1 : 0) + (map.isWall(x + 1, y) ? 1 : 0);
						int nbVertical = (map.isWall(x, y - 1) ? 1 : 0) + (map.isWall(x, y + 1) ? 1 : 0);
						nbCorners += map.isWall(x, y) && nbHorizontal == 1 && nbVertical == 1 ? 1 : 0;
						nbEnds += map.isWall(x, y) && nbHorizontal + nbVertical == 1 ? 1 : 0;
					}
				}
				// Each wall has two ends
				assertEquals(chance == 0 ? 0 : nbEnds / 2, nbCorners);
				assertTrue(nbEnds > 10);
			}
		}
	}

	@Test
	public void longWallsFitInTheMap() {
		this.config.save(this.config.wallDensity, 15.0);
		this.config.save(this.config.wallLengthMin, 50);
		this.config.save(this.config.wallLengthMax, 50);
		MapGenerator.generate(this.config, MapSize.SMALL, 1);
	}

	@Test
	public void biggerBulletsTouchMore() {
		// 19 + 4 pixels by default
		this.place(2, 700, 624);
		this.play(true, 0, 0);
		this.wait(60);
		assertFalse(this.isHurt(2));
		this.config.save(this.config.bulletSize, 12.0);
		this.play(true, 0, 0);
		this.wait(60);
		assertTrue(this.isHurt(2));
	}

	@Test
	public void biggerThrowsStopFartherFromTheWalls() {
		this.addWall(20);
		this.config.save(this.config.throwableSize, 30.0);
		assertEquals(400 - 15, Projectile.getLandingDistance(this.config, this.match.getMap(), ThrowableType.GRENADE, 400, 600, 0, 700), 0.001);
		// Not bigger than a player
		this.config.save(this.config.throwableSize, 200.0);
		assertEquals(400 - 19, Projectile.getLandingDistance(this.config, this.match.getMap(), ThrowableType.GRENADE, 400, 600, 0, 700), 0.001);
	}

	@Test
	public void noAttackDuringTheImmunity() {
		this.setLife(1, 200, 20, 0.5);
		assertTrue(this.play(true, 0, 0));
		this.config.save(this.config.attackDuringImmunity, false);
		this.setLife(1, 200, 20, 0.5);
		this.wait(30);
		assertFalse(this.play(true, 0, 0));
		this.wait(20);
		assertTrue(this.play(true, 0, 0));
		this.match.getGroundItems().addThrowable(ThrowableType.GRENADE, 400, 600, null);
		this.wait(1);
		this.setLife(1, 200, 20, 1);
		this.throwAt(1, 200);
		assertEquals(1, this.get(1).getThrowables().getCount(0));
	}

	@Test
	public void emptyGunWaitsForTheKey() {
		this.config.save(this.config.autoReload, false);
		while(this.getMagazine() > 0) {
			this.play(true, 0, 0);
			this.wait(1);
		}
		this.wait(500);
		assertEquals(0, this.getMagazine());
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, false, true, false, false, 0));
		this.wait(500);
		assertEquals((int) this.config.pistol.magazine.get(), this.getMagazine());
	}

	// The grenade stops at 633, before what is at 640
	private boolean isHurtBehind(boolean isWall) {
		this.newMatch();
		if(isWall) {
			this.addWall(16);
		} else {
			this.match.getMap().setDestructible(16, 15, 1000);
		}
		this.place(2, 720, 610);
		this.throwAt(ThrowableType.GRENADE, 400);
		this.wait(200);
		return this.isHurt(2);
	}

	@Test
	public void blastsFollowTheirSettings() {
		assertFalse(this.isHurtBehind(true));
		assertTrue(this.isHurtBehind(false));
		this.config.save(this.config.blastsThroughDestructibles, false);
		assertFalse(this.isHurtBehind(false));
		// It is damaged itself
		assertTrue(this.match.getMap().getDestructibleHp(16, 15) < 1000);
		this.config.save(this.config.blastsThroughWalls, true);
		assertTrue(this.isHurtBehind(true));
	}

	@Test
	public void destroyedOneProtectsFromTheSameBlast() {
		this.config.save(this.config.blastsThroughDestructibles, false);
		this.match.getMap().setDestructible(16, 15, 1);
		this.match.getMap().setDestructible(17, 15, 75);
		this.place(2, 740, 610);
		this.throwAt(ThrowableType.GRENADE, 400);
		this.wait(200);
		assertEquals(0, this.match.getMap().getDestructibleHp(16, 15));
		assertEquals(75, this.match.getMap().getDestructibleHp(17, 15));
		assertFalse(this.isHurt(2));
	}

	@Test
	public void blastsDamageTheDestructiblesByTheirPercentage() {
		int[] lost = new int[3];
		double[] percentages = {100, 50, 0};
		for(int i = 0; i < lost.length; i++) {
			this.config.save(this.config.blastDestructibleDamage, percentages[i]);
			this.newMatch();
			this.match.getMap().setDestructible(16, 15, 1000);
			this.throwAt(ThrowableType.GRENADE, 400);
			this.wait(200);
			lost[i] = 1000 - this.match.getMap().getDestructibleHp(16, 15);
		}
		assertTrue(lost[0] > 100);
		assertEquals(lost[0] / 2.0, lost[1], 1);
		assertEquals(0, lost[2]);
	}

	@Test
	public void ownMineCanBeSafe() {
		this.config.save(this.config.triggeredByThrower, false);
		this.throwAt(ThrowableType.MINE, 0);
		this.wait(300);
		assertEquals(null, this.match.pollExplosion());
		this.place(2, 440, 600);
		this.wait(2);
		assertEquals(ThrowableType.MINE, this.match.pollExplosion().type);
	}

	@Test
	public void areasFollowTheirSettings() {
		this.config.save(this.config.areasOnThrower, false);
		this.throwAt(EffectType.SPEED, 0);
		this.place(2, 440, 600);
		this.wait(10);
		assertFalse(this.get(1).getEffects().isActive(EffectType.SPEED));
		assertTrue(this.get(2).getEffects().isActive(EffectType.SPEED));

		this.config.save(this.config.areasThroughWalls, true);
		this.newMatch();
		this.addWall(16);
		this.place(2, 701, 600);
		this.throwAt(EffectType.SLOW_MOTION, 240);
		this.wait(60);
		assertTrue(this.get(2).getEffects().isActive(EffectType.SLOW_MOTION));
	}

	private void poison(int hp, int shield) {
		this.setLife(1, hp, shield, 0);
		this.match.getGroundItems().addEffect(EffectType.POISON, this.get(1).getX(), this.get(1).getY());
		this.wait(810);
	}

	@Test
	public void shieldCanStopThePoison() {
		this.poison(100, 20);
		assertEquals("60 20", this.get(1).getLife().hp + " " + this.get(1).getLife().shield);
		this.config.save(this.config.poisonThroughShield, false);
		this.poison(100, 20);
		assertEquals("80 0", this.get(1).getLife().hp + " " + this.get(1).getLife().shield);
	}

	@Test
	public void poisonCanLeaveOneHp() {
		this.config.save(this.config.poisonCanKill, false);
		this.poison(10, 0);
		assertEquals(1, this.get(1).getLife().hp);
		assertEquals(null, this.match.pollEvent());
		this.match.hit(1, 2, 1, 1, 0, 0, null);
		assertTrue(this.get(1).getLife().isDead());
	}

	@Test
	public void attackFollowsTheEffects() {
		for(EffectType type: new EffectType[] {EffectType.FREEZE, EffectType.INVULNERABILITY}) {
			for(boolean isAllowed: new boolean[] {false, true}) {
				this.config.save(this.config.attackWhileFrozen, isAllowed);
				this.config.save(this.config.attackWhileInvulnerable, isAllowed);
				this.newMatch();
				this.match.getGroundItems().addEffect(type, 400, 600);
				this.wait(1);
				assertTrue(this.get(1).getEffects().isActive(type));
				assertEquals(isAllowed, this.play(true, 0, 0));
			}
		}
	}

	@Test
	public void nothingStoredIsDroppedOnDeath() {
		this.config.save(this.config.deathEffectCount, 0);
		this.match.getGroundItems().addStoredEffect(EffectType.SPEED, 400, 600, null);
		this.wait(1);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		assertTrue(this.match.getGroundItems().getAll().stream().noneMatch(item -> item instanceof GroundEffect));
	}
}
