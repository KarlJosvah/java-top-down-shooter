package ui;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.geom.Point2D;

import java.util.List;
import java.util.ArrayList;

import org.junit.Test;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.PlayerConfig;
import config.AccessoryType;
import config.ThrowableType;

import game.Match;
import game.Noise;
import game.Player;
import game.Weapon;
import game.GridMap;
import game.MapSize;
import game.MapFile;
import game.PlayerInput;
import game.EquipmentItem;

import net.TrainingClient;

import sound.Sound;
import sound.Sounds;

public class MatchSoundsTest {
	private static final double DELTA = 1E-6;

	private final MatchConfig config = new MatchConfig();
	// What is played, without any sound
	private final List<Sound> played = new ArrayList<Sound>();
	private double strength = 0;
	private double side = 0;
	private final Sounds sounds = new Sounds(new PlayerConfig(), this.config) {
		@Override
		public void play(Sound sound, double strength, double side) {
			MatchSoundsTest.this.played.add(sound);
			MatchSoundsTest.this.strength = strength;
			MatchSoundsTest.this.side = side;
		}
	};

	// Empty: only the walls around it
	private GridMap createMap() throws Exception {
		this.config.change(this.config.wallDensity, "0");
		this.config.change(this.config.destructiblesStartingDensity, "0");
		this.config.change(this.config.destructiblesMaximumDensity, "0");
		return new Match(this.config, MapSize.SMALL, 3).getMap();
	}

	private static Noise createNoise(Noise.Kind kind, Weapon weapon, double x, double y, Point2D realPlace) {
		return new Noise(1, kind, weapon, 1, x, y, realPlace, false, false);
	}

// ======================================================================================================================================================

	@Test
	public void everyNoiseHasASound() {
		for(Noise.Kind kind: Noise.Kind.values()) {
			if(kind == Noise.Kind.SHOT) {
				for(GunType type: GunType.values()) {
					assertEquals("SHOT_" + type, MatchSounds.getSound(MatchSoundsTest.createNoise(kind, Weapon.get(type), 0, 0, null)).name());
				}
			} else if(kind == Noise.Kind.BLAST) {
				for(ThrowableType type: ThrowableType.values()) {
					assertNotNull(MatchSounds.getSound(MatchSoundsTest.createNoise(kind, Weapon.get(type), 0, 0, null)));
				}
			} else {
				assertNotNull(MatchSounds.getSound(MatchSoundsTest.createNoise(kind, null, 0, 0, null)));
			}
		}
	}

	@Test
	public void farNoisesAreWeaker() throws Exception {
		MatchSounds match = new MatchSounds(this.sounds, this.config, this.createMap());
		assertEquals(1, match.getStrength(new Point2D.Double(600, 600), 600, 600, 700), MatchSoundsTest.DELTA);
		double last = 1;
		for(int distance = 100; distance < 700; distance += 100) {
			double now = match.getStrength(new Point2D.Double(600 + distance, 600), 600, 600, 700);
			assertTrue(distance + " " + now, now < last);
			last = now;
		}
		// Also if the error of the host puts it too far
		assertEquals(0.08, match.getStrength(new Point2D.Double(810, 600), 100, 600, 700), MatchSoundsTest.DELTA);
	}

	@Test
	public void wallsMakeNoisesWeaker() throws Exception {
		GridMap map = this.createMap();
		MatchSounds match = new MatchSounds(this.sounds, this.config, map);
		// Inside the wall on the left
		double behind = match.getStrength(new Point2D.Double(-50, 600), 100, 600, 1000);
		double free = match.getStrength(new Point2D.Double(250, 600), 100, 600, 1000);
		assertEquals(0.55, behind / free, MatchSoundsTest.DELTA);
	}

	@Test
	public void sideIsTheDirection() {
		assertEquals(1, MatchSounds.getSide(new Point2D.Double(900, 500), 500, 500), MatchSoundsTest.DELTA);
		assertEquals(-1, MatchSounds.getSide(new Point2D.Double(100, 500), 500, 500), MatchSoundsTest.DELTA);
		assertEquals(0, MatchSounds.getSide(new Point2D.Double(500, 900), 500, 500), MatchSoundsTest.DELTA);
		// Very close: nearly in the middle
		assertEquals(0.1, MatchSounds.getSide(new Point2D.Double(520, 500), 500, 500), MatchSoundsTest.DELTA);
	}

	@Test
	public void onlyWhatTheHostTellsIsUsed() throws Exception {
		Match match = new Match(this.config, MapSize.SMALL, 3);
		match.addPlayer(1);
		Player player = match.getPlayer(1);
		MatchSounds heard = new MatchSounds(this.sounds, this.config, this.createMap());
		heard.play(MatchSoundsTest.createNoise(Noise.Kind.DODGE, null, player.getX() + 250, player.getY(), null), player);
		assertEquals(1, this.side, MatchSoundsTest.DELTA);
		heard.play(MatchSoundsTest.createNoise(Noise.Kind.DODGE, null, player.getX() + 250, player.getY(), new Point2D.Double(player.getX() - 250, player.getY())), player);
		assertEquals(-1, this.side, MatchSoundsTest.DELTA);
		// Silent with these rules
		this.played.clear();
		heard.play(MatchSoundsTest.createNoise(Noise.Kind.STEP, null, player.getX(), player.getY(), null), player);
		assertTrue(this.played.isEmpty());
		assertTrue(this.strength > 0);
	}

	private static void walkToEquipment(TrainingClient client) {
		GridMap map = client.getMatch().getMap();
		Point2D center = map.getEquipmentCenter();
		for(int i = 0; i < 3000 && !map.isInEquipment(client.getMatch().getPlayer().getX(), client.getMatch().getPlayer().getY()); i++) {
			Player player = client.getMatch().getPlayer();
			client.play(new PlayerInput((int) Math.signum(Math.round((center.getX() - player.getX()) / 20)), (int) Math.signum(Math.round((center.getY() - player.getY()) / 20)), 0, false));
		}
		assertTrue(map.isInEquipment(client.getMatch().getPlayer().getX(), client.getMatch().getPlayer().getY()));
	}

	@Test
	public void pickupsAreHeardOnce() throws Exception {
		TrainingClient client = new TrainingClient(this.config, MapFile.load(this.config), 1, "Bob", 0x3DDC84);
		MatchSounds heard = new MatchSounds(this.sounds, this.config, client.getMatch().getMap());
		MatchSoundsTest.walkToEquipment(client);
		EquipmentItem[] items = {null, new EquipmentItem(GunType.SNIPER), new EquipmentItem(AccessoryType.FAST_RELOAD), new EquipmentItem(ThrowableType.GRENADE), new EquipmentItem(EffectType.SPEED)};
		for(EquipmentItem item: items) {
			this.played.clear();
			if(item != null) {
				Player player = client.getMatch().getPlayer();
				client.take(item, item.findSlot(this.config, player.getGunSlots(), player.getThrowables()));
			}
			for(int i = 0; i < 20; i++) {
				client.play(new PlayerInput(0, 0, 0, false));
				heard.tick(client.getMatch().getPlayer());
			}
			assertEquals("" + item, item == null ? "[]" : "[PICKUP]", "" + this.played);
		}
		// Shots and reloads are not pickups
		this.played.clear();
		for(int i = 0; i < 300; i++) {
			client.play(new PlayerInput(0, 0, 0, false, i < 100, i == 150));
			heard.tick(client.getMatch().getPlayer());
		}
		assertEquals("[]", "" + this.played);
	}
}
