package game;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;

public class DamageNumbersTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.shieldRegeneration, false);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		// Looks to the right, at the other one
		this.place(1, 400, 600);
		this.place(2, 600, 600);
	}

	private Player get(int id) {
		return this.match.getPlayer(id);
	}

	private void place(int id, double x, double y) {
		PlayerState old = this.get(id).getState();
		this.get(id).setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0, old.effects, old.throwables, old.flashTicks));
		this.stand();
	}

	private void stand() {
		for(int id = 1; id <= 2; id++) {
			if(this.get(id) != null) {
				this.match.tickPlayer(id, ++this.inputNumber, new PlayerInput(0, 0, 0, false));
			}
		}
	}

	private void wait(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.match.tick();
		}
	}

	// Like "1>2:30 "
	private String poll() {
		String result = "";
		DamageNumber number = null;
		while((number = this.match.pollDamage()) != null) {
			result += number.attackerId + ">" + number.targetId + ":" + number.damage + " ";
		}
		return result;
	}

	private void hit(int targetId, int attackerId, int damage) {
		this.match.hit(targetId, attackerId, ++this.inputNumber, damage, 0, 0, null);
	}

// ======================================================================================================================================================

	@Test
	public void realDamageIsToldToTheAttacker() {
		this.hit(2, 1, 30);
		assertEquals("1>2:30 ", this.poll());
		// What is left, not more
		int left = this.get(2).getLife().getTotal();
		this.hit(2, 1, 100000);
		assertEquals("1>2:" + left + " ", this.poll());
		assertEquals(30 + left, this.match.getScores().get(1).damage);
	}

	@Test
	public void ownDamageIsNotShown() {
		this.hit(1, 1, 30);
		assertEquals("", this.poll());
	}

	@Test
	public void protectedTargetShowsZero() {
		this.get(2).start(EffectType.INVULNERABILITY, 0);
		this.hit(2, 1, 30);
		assertEquals("1>2:0 ", this.poll());
	}

	// It only pushes
	@Test
	public void hitWithoutDamageShowsNothing() {
		this.hit(2, 1, 0);
		assertEquals("", this.poll());
	}

	@Test
	public void attackerWhoLeftIsNotTold() {
		this.match.removePlayer(1);
		this.hit(2, 1, 30);
		assertEquals("", this.poll());
	}

	@Test
	public void onlyTheTargetsInViewAreTold() {
		this.place(2, 200, 600);
		this.hit(2, 1, 10);
		assertEquals("", this.poll());
		this.get(2).start(EffectType.HIGHLIGHT, 0);
		// Also when it dies from it
		this.hit(2, 1, 100000);
		assertEquals("1>2:" + (this.match.getScores().get(1).damage - 10) + " ", this.poll());
	}

	@Test
	public void viewCanBeIgnored() {
		this.config.save(this.config.damageNumbersOnlyInView, false);
		this.place(2, 200, 600);
		this.hit(2, 1, 10);
		assertEquals("1>2:10 ", this.poll());
	}

	@Test
	public void numbersCanBeDisabled() {
		this.config.save(this.config.damageNumbers, false);
		this.hit(2, 1, 10);
		this.get(2).start(EffectType.POISON, 1);
		this.wait(200);
		assertEquals("", this.poll());
	}

	@Test
	public void pelletsOfTheSameTickAreAddedTogether() {
		GunState shotgun = new GunState(GunType.SHOTGUN, 5, 0, 0, 0, 0, false);
		this.config.save(this.config.getGun(GunType.SHOTGUN).spread, 0.0);
		PlayerState old = this.get(1).getState();
		this.get(1).setState(new PlayerState(400, 600, 0, 0, 0, old.getDodgeCooldowns(), new GunSlotsState(new GunState[] {shotgun, null}, 0, 0), old.life, 0, 0));
		int total = this.get(2).getLife().getTotal();
		this.match.tickPlayer(1, 500, new PlayerInput(0, 0, 0, false, true, false));
		this.wait(60);
		int damage = this.config.getGun(GunType.SHOTGUN).pellets.get() * this.config.getGun(GunType.SHOTGUN).damage.get();
		assertEquals("1>2:" + Math.min(total, damage) + " ", this.poll());
	}

	@Test
	public void blastHasOneNumberForEachTarget() {
		this.match.addPlayer(3);
		PlayerState old = this.get(3).getState();
		this.get(3).setState(new PlayerState(600, 660, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		this.get(1).addThrowable(ThrowableType.GRENADE);
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 1, 0));
		for(int i = 0; i < 40; i++) {
			this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false));
			this.match.tick();
		}
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, true, false, false, false, 0, 0, 200));
		this.wait(400);
		String numbers = this.poll();
		assertEquals(numbers, 2, numbers.split(" ").length);
		assertEquals(numbers, 1, numbers.split("1>2:", -1).length - 1);
		assertEquals(numbers, 1, numbers.split("1>3:", -1).length - 1);
	}

	@Test
	public void poisonIsAddedTogether() {
		this.config.save(this.config.poison.duration, 2.5);
		this.get(2).start(EffectType.POISON, 1);
		int old = this.get(2).getLife().getTotal();
		this.wait(99);
		assertEquals("", this.poll());
		this.wait(1);
		assertEquals("1>2:5 ", this.poll());
		this.wait(400);
		String end = this.poll();
		assertEquals("1>2:5 1>2:" + (old - 10 - this.get(2).getLife().getTotal()) + " ", end);
		assertEquals(old - this.get(2).getLife().getTotal(), this.match.getScores().get(1).damage);
	}

	@Test
	public void deathByPoisonIsToldAtOnce() {
		this.hit(2, 1, this.get(2).getLife().getTotal() - 2);
		this.poll();
		this.get(2).start(EffectType.POISON, 1);
		this.wait(45);
		assertEquals(true, this.get(2).getLife().isDead());
		assertEquals("1>2:2 ", this.poll());
		this.wait(200);
		assertEquals("", this.poll());
	}

	@Test
	public void poisonFromTheGroundOrFromItselfIsNotShown() {
		this.get(2).start(EffectType.POISON, 0);
		this.get(1).start(EffectType.POISON, 1);
		this.wait(300);
		assertEquals("", this.poll());
	}

	@Test
	public void anotherPoisonerGetsOnlyItsOwnDamage() {
		this.match.addPlayer(3);
		this.config.save(this.config.damageNumbersOnlyInView, false);
		this.get(2).start(EffectType.POISON, 1);
		this.wait(50);
		this.get(2).start(EffectType.POISON, 3);
		this.wait(100);
		assertEquals(List.of("1>2:2", "3>2:5"), List.of(this.poll().trim().split(" ")));
	}
}
