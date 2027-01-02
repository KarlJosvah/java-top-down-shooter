package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.Set;
import java.util.List;
import java.util.HashSet;
import java.util.ArrayList;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;

public class NoisesTest {
	private static final PlayerInput NOTHING = new PlayerInput(0, 0, 0, false);
	private static final PlayerInput SHOOT = new PlayerInput(0, 0, Math.PI, false, true, false);
	private static final PlayerInput RELOAD = new PlayerInput(0, 0, 0, false, false, true);
	private static final PlayerInput DODGE = new PlayerInput(0, 1, 0, true);
	private static final PlayerInput WALK = new PlayerInput(0, 1, 0, false);

	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		// Except in their own test
		this.config.save(this.config.noiseDelay, 0.0);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		// Looks to the right, and the other one is behind
		this.place(1, 1000, 600);
		this.place(2, 500, 600);
		this.play(2, NoisesTest.NOTHING);
	}

	private Player get(int id) {
		return this.match.getPlayer(id);
	}

	private void place(int id, double x, double y) {
		PlayerState old = this.get(id).getState();
		this.get(id).setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0, old.effects, old.throwables, old.flashTicks));
		this.get(id).setOldPosition(x, y);
	}

	// Returns what the first player hears
	private List<Noise> play(int id, PlayerInput input) {
		this.match.tickPlayer(id, ++this.inputNumber, input);
		this.match.tick();
		return this.match.takeNoises(1);
	}

	private List<Noise> waitFor(double seconds) {
		for(int i = 0; i < seconds * Match.TICK_SPEED; i++) {
			this.match.tick();
		}
		return this.match.takeNoises(1);
	}

	private Noise shoot() {
		this.fillMagazine();
		List<Noise> result = this.play(2, NoisesTest.SHOOT);
		assertEquals(1, result.size());
		return result.get(0);
	}

	// Ready to shoot
	private void fillMagazine() {
		this.play(2, NoisesTest.NOTHING);
		Player shooter = this.get(2);
		PlayerState old = shooter.getState();
		GunState gun = new GunState(GunType.PISTOL, 12, 60, 0, 0, 0, false);
		shooter.setState(new PlayerState(old.x, old.y, 0, 0, 0, old.getDodgeCooldowns(), new GunSlotsState(new GunState[] {gun, null}, 0, 0), old.life, 0, 0, old.effects, old.throwables, old.flashTicks));
	}

	private static String describe(List<Noise> noises) {
		StringBuilder result = new StringBuilder();
		noises.forEach(noise -> result.append(noise.kind).append(noise.weapon == null ? "" : ":" + noise.weapon.getTitle()).append(' '));
		return result.toString();
	}

// ======================================================================================================================================================

	@Test
	public void eachActivityHasItsNoise() {
		assertEquals("SHOT:Pistol ", NoisesTest.describe(List.of(this.shoot())));
		this.place(2, 800, 600);
		assertEquals("RELOAD ", NoisesTest.describe(this.play(2, NoisesTest.RELOAD)));
		// Only when it starts
		assertEquals("", NoisesTest.describe(this.play(2, NoisesTest.RELOAD)));
		assertEquals("DODGE ", NoisesTest.describe(this.play(2, NoisesTest.DODGE)));
		assertEquals("", NoisesTest.describe(this.play(2, NoisesTest.DODGE)));
	}

	@Test
	public void screenKnowsItsOwnNoisesAtOnce() {
		MatchView view = new MatchView(2, this.config, this.match.getMap());
		this.fillMagazine();
		view.addSnapshot(this.match.createSnapshot(2, 0, null));
		assertEquals("", this.playOn(view, NoisesTest.NOTHING));
		assertEquals("SHOT:Pistol ", this.playOn(view, NoisesTest.SHOOT));
		assertEquals("RELOAD ", this.playOn(view, NoisesTest.RELOAD));
		// Only its start
		assertEquals("", this.playOn(view, NoisesTest.RELOAD));
		assertEquals("DODGE ", this.playOn(view, NoisesTest.DODGE));
		// The host does the same things again, without another noise
		view.addSnapshot(this.match.createSnapshot(2, 0, null));
		assertEquals("", this.playOn(view, NoisesTest.NOTHING));
	}

	private String playOn(MatchView view, PlayerInput input) {
		view.tick(input);
		List<Noise> result = new ArrayList<Noise>();
		for(Noise noise = view.pollNoise(); noise != null; noise = view.pollNoise()) {
			assertTrue(noise.isOwn);
			result.add(noise);
		}
		return NoisesTest.describe(result);
	}

	@Test
	public void switchIsHeardOnlyIfTheGunChanges() {
		this.place(2, 800, 600);
		PlayerInput change = new PlayerInput(0, 0, 0, false, false, false, true, false, 0, 0, 0);
		assertEquals("", NoisesTest.describe(this.play(2, change)));
		this.play(2, NoisesTest.NOTHING);
		this.get(2).pickUp(new GunState(GunType.SMG, 35, 0, 0, 0, 0, false));
		assertEquals("SWITCH ", NoisesTest.describe(this.play(2, change)));
	}

	@Test
	public void stepsAreSilentByDefault() {
		this.place(2, 800, 600);
		for(int i = 0; i < 100; i++) {
			assertEquals("", NoisesTest.describe(this.play(2, NoisesTest.WALK)));
		}
		this.place(2, 800, 600);
		this.config.save(this.config.stepLoudness, 1000.0);
		int nbSteps = 0;
		// 300 pixels, one each 100
		for(int i = 0; i < 101; i++) {
			nbSteps += this.play(2, NoisesTest.WALK).size();
		}
		assertEquals(3, nbSteps);
		for(int i = 0; i < 200; i++) {
			assertEquals(0, this.play(2, NoisesTest.NOTHING).size());
		}
	}

	@Test
	public void blastsAndDestructiblesAreHeard() {
		this.match.getMap().setDestructible(11, 14, 1);
		this.get(2).addThrowable(ThrowableType.GRENADE);
		this.play(2, new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 1, 0));
		// The cooldown of the switch
		for(int i = 0; i < 40; i++) {
			this.play(2, NoisesTest.NOTHING);
		}
		this.play(2, new PlayerInput(0, 0, 0, false, true, false, false, false, 0, 0, 50));
		this.play(2, NoisesTest.NOTHING);
		assertEquals("BLAST:Grenade BREAK ", NoisesTest.describe(this.waitFor(3)));
		// The one who did it cannot know when it explodes
		List<Noise> own = this.match.takeNoises(2);
		assertEquals("BLAST:Grenade BREAK ", NoisesTest.describe(own));
		assertTrue(own.stream().allMatch(noise -> noise.isOwn));
	}

	@Test
	public void ownNoisesAndThoseFromTooFarAreNotTold() {
		this.shoot();
		assertTrue(this.match.takeNoises(2).isEmpty());
		// 700 for a pistol
		this.place(2, 1000 - 699, 600);
		this.shoot();
		this.place(2, 1000 - 701, 600);
		this.play(2, NoisesTest.NOTHING);
		assertEquals("", NoisesTest.describe(this.play(2, NoisesTest.SHOOT)));
	}

	@Test
	public void deadPlayersHearNothing() {
		this.match.hit(1, 2, 1, 100000, 0, 0, null);
		this.play(2, NoisesTest.NOTHING);
		assertEquals("", NoisesTest.describe(this.play(2, NoisesTest.SHOOT)));
	}

	@Test
	public void noisesCanBeDisabled() {
		this.config.save(this.config.noises, false);
		this.play(2, NoisesTest.NOTHING);
		assertEquals("", NoisesTest.describe(this.play(2, NoisesTest.SHOOT)));
	}

// ======================================================================================================================================================

	@Test
	public void hiddenPlaceIsWrongButInTheArea() {
		Set<Double> distances = new HashSet<Double>();
		double total = 0;
		for(int i = 0; i < 200; i++) {
			// Another place each time, for another error
			this.place(2, 500, i % 2 == 0 ? 400 : 800);
			Noise noise = this.shoot();
			assertEquals(null, noise.realPlace);
			assertFalse(noise.isHighlighted);
			double error = Math.hypot(noise.x - 500, noise.y - this.get(2).getY());
			// 150 at 700 pixels
			assertTrue("error " + error, error <= 150 * Math.hypot(500, 200) / 700 + 1E-6);
			distances.add(error);
			total += error;
		}
		assertEquals(200, distances.size());
		// 2 / 3 of the longest one on average
		assertEquals(77, total / 200, 10);
	}

	// Else the average of many shots would be the real place
	@Test
	public void errorStaysTheSameWhileTheOtherOneStaysAround() {
		Noise first = this.shoot();
		for(int i = 0; i < 20; i++) {
			// Also after a long time, which makes another area
			this.waitFor(i % 2 == 0 ? 0.1 : 2);
			this.place(2, 500 + i * 5, 600);
			Noise noise = this.shoot();
			assertEquals(first.x + i * 5, noise.x, 1E-6);
			assertEquals(first.y, noise.y, 1E-6);
		}
		this.place(2, 500, 800);
		assertTrue(Math.abs(this.shoot().x - first.x) > 1E-6);
	}

	// The time of a shot and its bullet would tell how far the shooter is
	@Test
	public void hiddenNoisesAreLateButKeepTheirRhythm() {
		this.config.save(this.config.noiseDelay, 0.5);
		Set<Integer> delays = new HashSet<Integer>();
		for(int i = 0; i < 20; i++) {
			this.place(2, 500, i % 2 == 0 ? 400 : 800);
			int delay = this.countDelay();
			assertTrue(delay >= 0 && delay <= 50);
			assertEquals(delay, this.countDelay());
			delays.add(delay);
		}
		assertTrue(delays.size() > 5);
		this.place(2, 1300, 600);
		assertEquals(0, this.countDelay());
	}

	// In ticks, of one shot
	private int countDelay() {
		this.fillMagazine();
		List<Noise> heard = this.play(2, NoisesTest.SHOOT);
		int result = 0;
		while(heard.isEmpty() && result <= 100) {
			result++;
			heard = this.play(2, NoisesTest.NOTHING);
		}
		return result;
	}

	@Test
	public void noisesOfAShortTimeHaveOneArea() {
		int first = this.shoot().areaNumber;
		this.waitFor(0.8);
		assertEquals(first, this.shoot().areaNumber);
		this.waitFor(0.8);
		assertEquals(first, this.shoot().areaNumber);
		this.waitFor(1.1);
		assertEquals(first + 1, this.shoot().areaNumber);
	}

	@Test
	public void realPlaceIsToldOnlyWhenItIsInView() {
		Noise hidden = this.shoot();
		this.place(2, 1300, 600);
		Noise seen = this.shoot();
		assertNotNull(seen.realPlace);
		assertEquals(1300, seen.realPlace.getX(), 1E-6);
		assertEquals(600, seen.realPlace.getY(), 1E-6);
		assertEquals(hidden.areaNumber, seen.areaNumber);
		// The error was told with it: another one as soon as it is hidden, even without moving
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, Math.PI, false));
		Noise hiddenAgain = this.shoot();
		assertEquals(null, hiddenAgain.realPlace);
		assertTrue(Math.hypot(hiddenAgain.x - seen.x, hiddenAgain.y - seen.y) > 1E-6);
	}

	@Test
	public void highlightedPlayerIsNotHidden() {
		this.get(2).start(EffectType.HIGHLIGHT, 0);
		Noise noise = this.shoot();
		assertTrue(noise.isHighlighted);
		assertEquals(500, noise.realPlace.getX(), 1E-6);
		// A flash hides everything, but it does not make anyone deaf
		this.get(1).startFlash(2);
		noise = this.shoot();
		assertFalse(noise.isHighlighted);
		assertEquals(null, noise.realPlace);
	}

	@Test
	public void playerWhoLeftIsForgotten() {
		this.shoot();
		this.match.tickPlayer(2, ++this.inputNumber, NoisesTest.NOTHING);
		this.match.tickPlayer(2, ++this.inputNumber, NoisesTest.SHOOT);
		this.match.removePlayer(2);
		this.match.tick();
		this.match.takeNoises(1);
		this.match.removePlayer(1);
		this.match.tick();
		assertTrue(this.match.takeNoises(1).isEmpty());
	}
}
