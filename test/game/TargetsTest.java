package game;

import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.io.IOException;

import java.util.List;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;

import config.EffectType;
import config.MatchConfig;
import config.TargetType;
import config.ThrowableType;

public class TargetsTest {
	private static final int ID = 1;

	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void setUp() {
		this.config.save(this.config.spawnImmunity, 0.0);
	}

	// The player spawns at the second tile of the third line, 5 tiles at the left of the target, and looks at it
	private Target start(char target) throws IOException {
		this.start("###############", "#.............#", "#S....x.......#".replace('x', target), "#.............#", "#.............#", "###############");
		return this.match.getTargets().get(-1);
	}

	private void start(String... lines) throws IOException {
		this.match = Match.createTraining(this.config, new MapFile("test", List.of(lines)), 1);
		this.match.addPlayer(TargetsTest.ID);
	}

	private void play(int nbTicks, PlayerInput input) {
		for(int i = 0; i < nbTicks; i++) {
			this.match.tickPlayer(TargetsTest.ID, ++this.inputNumber, input);
			this.match.tick();
		}
	}

	private void wait(int nbTicks) {
		this.play(nbTicks, new PlayerInput(0, 0, 0, false));
	}

	private void hit(Target target, int damage) {
		this.match.hit(target.getId(), TargetsTest.ID, ++this.inputNumber, damage, 50, 0, null);
	}

	private void explode(ThrowableType type, double x, double y) {
		// At its feet, without any flight
		this.match.getProjectiles().add(new Projectile(this.config, this.match.getMap(), TargetsTest.ID, ++this.inputNumber, type, x, y, 0, 0));
	}

	private void spread(EffectType type, Target target) {
		this.match.getProjectiles().add(new Projectile(this.config, this.match.getMap(), TargetsTest.ID, ++this.inputNumber, type, target.getX(), target.getY(), 0, 0));
		this.wait(2);
	}

	// Like "30 5 "
	private String pollDamages() {
		String result = "";
		DamageNumber number = null;
		while((number = this.match.pollDamage()) != null) {
			result += number.damage + " ";
		}
		return result;
	}

// ======================================================================================================================================================

	@Test
	public void trainingGroundHasEveryTarget() throws IOException {
		Match training = Match.createTraining(this.config, MapFile.load(this.config), 1);
		for(TargetType type: TargetType.values()) {
			assertTrue("" + type, training.getTargets().getAll().stream().anyMatch(target -> target.getState().type == type));
		}
		// A long time, everywhere
		for(int i = 0; i < 6000; i++) {
			training.tick();
			for(Target target: training.getTargets().getAll()) {
				int size = training.getMap().getTileSize();
				double r = target.getRadius() * 0.7;
				for(double[] side: new double[][] {{0, 0}, {r, r}, {-r, r}, {r, -r}, {-r, -r}}) {
					assertFalse("" + target.getState().type, training.getMap().isWall((int) ((target.getX() + side[0]) / size), (int) ((target.getY() + side[1]) / size)));
				}
			}
		}
	}

	@Test
	public void generatedMapHasNoTarget() {
		assertEquals(0, new Match(this.config, MapSize.SMALL, 1).getTargets().getAll().size());
	}

	@Test
	public void stillTargetStays() throws IOException {
		for(char type: new char[] {'T', 'H'}) {
			Target target = this.start(type);
			this.wait(500);
			assertEquals("260.0 100.0", target.getX() + " " + target.getY());
		}
	}

	@Test
	public void wallMakesItTurnBack() throws IOException {
		for(char type: new char[] {'-', '|'}) {
			Target target = this.start(type);
			boolean isVertical = type == '|';
			double min = Double.POSITIVE_INFINITY;
			double max = 0;
			for(int i = 0; i < 1000; i++) {
				this.wait(1);
				double along = isVertical ? target.getY() : target.getX();
				min = Math.min(min, along);
				max = Math.max(max, along);
				assertEquals(isVertical ? 260 : 100, isVertical ? target.getX() : target.getY(), 1E-6);
			}
			// Up to the walls, less than one step from them
			assertEquals(40 + 19, min, 1.5);
			assertEquals((isVertical ? 200 : 560) - 19, max, 1.5);
		}
	}

	@Test
	public void circleStaysAtTheSameDistance() throws IOException {
		this.config.save(this.config.targetCircleRadius, 30.0);
		Target target = this.start('O');
		double minX = 1000;
		for(int i = 0; i < 300; i++) {
			this.wait(1);
			assertEquals(30, Math.hypot(target.getX() - 260, target.getY() - 100), 1E-6);
			minX = Math.min(minX, target.getX());
		}
		assertEquals(230, minX, 1);
	}

	@Test
	public void randomTargetChangesItsDirection() throws IOException {
		Target target = this.start('R');
		int nbTurns = 0;
		double lastAngle = 0;
		for(int i = 0; i < 2000; i++) {
			TargetState old = target.getState();
			this.wait(1);
			double angle = Math.atan2(target.getY() - old.y, target.getX() - old.x);
			nbTurns += Math.abs(Math.IEEEremainder(angle - lastAngle, Math.PI * 2)) > 0.01 ? 1 : 0;
			lastAngle = angle;
		}
		// 20 seconds, from 0.5 to 2 seconds each time. The walls too.
		assertTrue("" + nbTurns, nbTurns >= 10 && nbTurns < 150);
	}

	@Test
	public void circleThatTouchesAWallIsRefused() throws IOException {
		String[] lines = {"##########", "#S.......#", "#........#", "#........#", "#...O....#", "#........#", "#........#", "#........#", "##########"};
		MapFile file = new MapFile("test", Arrays.asList(lines));
		file.checkCircles(this.config);
		this.config.save(this.config.targetCircleRadius, 130.0);
		try {
			file.checkCircles(this.config);
			fail();
		} catch(IOException e) {
			assertEquals("Map test: line 5, character 5: the circle of this target touches a wall", e.getMessage());
		}
		this.config.save(this.config.targetCircleRadius, 1000.0);
		try {
			file.checkCircles(this.config);
			fail();
		} catch(IOException e) {
			assertEquals("Map test: line 5, character 5: the circle of this target goes out of the map", e.getMessage());
		}
	}

// ======================================================================================================================================================

	@Test
	public void bulletHurtsItWithoutPushingIt() throws IOException {
		Target target = this.start('T');
		this.play(1, new PlayerInput(0, 0, 0, false, true, false));
		this.wait(60);
		assertEquals(200 - this.config.pistol.damage.get(), target.getState().hp);
		assertEquals(260, target.getX(), 0);
		assertEquals(this.config.pistol.damage.get() + " ", this.pollDamages());
		// It does not count
		assertEquals(0, this.match.getScores().get(TargetsTest.ID).damage);
	}

	@Test
	public void brokenTargetComesBackAtItsFirstPlace() throws IOException {
		Target target = this.start('-');
		this.wait(50);
		assertTrue(target.getX() > 300);
		this.hit(target, 150);
		this.hit(target, 150);
		assertEquals("150 50 ", this.pollDamages());
		assertEquals(0, this.match.getScores().get(TargetsTest.ID).kills);
		assertFalse(target.isTouchable());
		assertEquals(0, this.match.createTargetStates(TargetsTest.ID).size());
		this.wait(299);
		assertFalse(target.isTouchable());
		this.wait(2);
		assertTrue(target.isTouchable());
		assertEquals(200, target.getState().hp);
		assertEquals(260, target.getX(), 2);
	}

	@Test
	public void hiddenTargetCannotBeTouched() throws IOException {
		Target target = this.start('H');
		this.wait(240);
		assertEquals(1, target.getState().opacity, 0);
		this.wait(35);
		assertEquals(0.5, target.getState().opacity, 0.02);
		this.wait(30);
		assertFalse(target.isTouchable());
		assertEquals(0, this.match.createTargetStates(TargetsTest.ID).size());
		this.play(1, new PlayerInput(0, 0, 0, false, true, false));
		this.explode(ThrowableType.GRENADE, 260, 100);
		this.wait(150);
		assertEquals(200, target.getState().hp);
		assertEquals("", this.pollDamages());
		this.wait(60);
		assertTrue(target.isTouchable());
		assertEquals(1, this.match.createTargetStates(TargetsTest.ID).size());
	}

	@Test
	public void blastHurtsItAndTheFlashbangDoesNothing() throws IOException {
		Target target = this.start('T');
		this.explode(ThrowableType.FLASHBANG, 260, 100);
		this.wait(400);
		assertEquals(200, target.getState().hp);
		assertEquals("", this.pollDamages());
		this.explode(ThrowableType.GRENADE, 260, 100);
		this.wait(400);
		// Broken or not: the damage was told
		assertEquals(Math.min(200, this.config.getThrowable(ThrowableType.GRENADE).damage.get()) + " ", this.pollDamages());
	}

	@Test
	public void targetTriggersMinesAndRicochets() throws IOException {
		Target target = this.start('T');
		for(ThrowableType type: new ThrowableType[] {ThrowableType.MINE, ThrowableType.RICOCHET}) {
			this.hit(target, 200);
			this.wait(302);
			this.pollDamages();
			while(this.match.pollExplosion() != null) {
			}
			this.explode(type, 200, 100);
			this.wait(300);
			Explosion explosion = this.match.pollExplosion();
			assertEquals(type, explosion.type);
			assertFalse(this.pollDamages().isEmpty());
		}
	}

	@Test
	public void freezeAndSlowMotionChangeItsSpeed() throws IOException {
		Target target = this.start('-');
		this.spread(EffectType.FREEZE, target);
		double x = target.getX();
		this.wait(50);
		assertEquals(x, target.getX(), 0);
		assertEquals(EffectType.FREEZE, target.getState().shownEffect);
		target = this.start('-');
		this.spread(EffectType.SLOW_MOTION, target);
		x = target.getX();
		this.wait(50);
		assertEquals(150 * 0.6 * 0.5, target.getX() - x, 1E-6);
	}

	@Test
	public void poisonShowsANumberEachSecond() throws IOException {
		Target target = this.start('T');
		this.spread(EffectType.POISON, target);
		this.wait(1000);
		assertEquals("5 5 5 5 5 5 5 5 ", this.pollDamages());
		assertEquals(160, target.getState().hp);
	}

	@Test
	public void poisonCanBreakIt() throws IOException {
		Target target = this.start('T');
		this.hit(target, 193);
		this.pollDamages();
		this.spread(EffectType.POISON, target);
		this.wait(200);
		assertEquals("5 2 ", this.pollDamages());
		assertFalse(target.isTouchable());
	}

	@Test
	public void otherEffectsDoNothing() throws IOException {
		for(EffectType type: EffectType.values()) {
			Target target = this.start('T');
			this.spread(type, target);
			boolean isUseful = type == EffectType.SLOW_MOTION || type == EffectType.FREEZE || type == EffectType.POISON;
			assertEquals("" + type, isUseful ? type : null, target.getState().shownEffect);
		}
		this.config.save(this.config.targetsTakeMaluses, false);
		Target target = this.start('T');
		this.spread(EffectType.POISON, target);
		assertEquals(null, target.getState().shownEffect);
	}

	@Test
	public void targetOutOfTheFieldOfViewIsNotSent() throws IOException {
		this.start('T');
		this.wait(1);
		assertEquals(1, this.match.createTargetStates(TargetsTest.ID).size());
		this.play(1, new PlayerInput(0, 0, Math.PI, false));
		assertEquals(0, this.match.createTargetStates(TargetsTest.ID).size());
		// Behind a wall
		this.start("###############", "#.............#", "#S............#", "#....#........#", "#....#..T.....#", "#....#........#", "#....#........#", "#.............#", "#.............#", "###############");
		this.play(1, new PlayerInput(0, 0, Math.toRadians(35), false));
		assertEquals(0, this.match.createTargetStates(TargetsTest.ID).size());
	}

	@Test
	public void targetsDoNotBlockThePlayer() throws IOException {
		this.start('T');
		this.play(120, new PlayerInput(1, 0, 0, false));
		assertTrue(this.match.getPlayer(TargetsTest.ID).getX() > 350);
	}
}
