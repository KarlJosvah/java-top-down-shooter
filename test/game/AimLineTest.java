package game;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import config.GunType;
import config.MatchConfig;

public class AimLineTest {
	private static final double DELTA = 1E-6;

	private final MatchConfig config = new MatchConfig();
	// 60 tiles of 40 pixels between the two walls
	private final GridMap map;

	public AimLineTest() throws Exception {
		String wall = "#".repeat(62);
		this.map = new MapFile("test", List.of(wall, "#S" + ".".repeat(59) + "#", "#" + ".".repeat(60) + "#", "#" + ".".repeat(60) + "#", wall)).createMap(40);
		this.config.save(this.config.pistol.range, 600.0);
	}

	// From the first free tile, to the right
	private void check(double fullLength, double length) {
		AimLine line = AimLine.create(this.config, this.map, GunType.PISTOL, 60, 60, 0);
		assertEquals(fullLength, line.fullLength, AimLineTest.DELTA);
		assertEquals(length, line.length, AimLineTest.DELTA);
	}

	@Test
	public void lineGoesToTheWallBeyondTheRange() {
		this.check(600, 61 * 40 - 60);
	}

	@Test
	public void nearWallStopsTheFullPart() {
		AimLine line = AimLine.create(this.config, this.map, GunType.PISTOL, 60, 60, Math.PI);
		assertEquals(20, line.fullLength, AimLineTest.DELTA);
		assertEquals(20, line.length, AimLineTest.DELTA);
	}

	@Test
	public void destructibleStopsItOnlyIfItStopsTheBullets() {
		this.map.setDestructible(20, 1, 50);
		this.check(600, 20 * 40 - 60);
		this.map.setDestructible(10, 1, 50);
		this.check(10 * 40 - 60, 10 * 40 - 60);
		this.config.save(this.config.destructiblesBlockBullets, false);
		this.check(600, 61 * 40 - 60);
	}

	@Test
	public void hostChoosesItsLength() {
		this.config.save(this.config.aimingLineBeyondRange, false);
		this.check(600, 600);
		this.config.save(this.config.aimingLine.strength, 50.0);
		this.check(300, 300);
		this.config.save(this.config.aimingLineBeyondRange, true);
		this.check(300, 61 * 40 - 60);
	}
}
