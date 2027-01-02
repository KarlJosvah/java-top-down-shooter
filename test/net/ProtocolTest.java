package net;

import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.io.IOException;

import java.awt.geom.Point2D;

import java.util.Map;
import java.util.List;
import java.util.Arrays;
import java.util.Random;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Collections;

import org.junit.Test;

import game.Hit;
import game.Flight;
import game.Score;
import game.Weapon;
import game.Match;
import game.GunState;
import game.GroundGun;
import game.GroundAmmo;
import game.GroundItem;
import game.GroundPickup;
import game.GroundEffect;
import game.EffectsState;
import game.Explosion;
import game.GroundThrowable;
import game.ProjectileState;
import game.ThrowableSlotsState;
import game.GroundAccessory;
import game.PickupType;
import game.GunSlotsState;
import game.LifeState;
import game.MapSize;
import game.Snapshot;
import game.GridMap;
import game.DestructibleState;
import game.MatchView;
import game.BagAction;
import game.Noise;
import game.DamageNumber;
import game.PlayerInput;
import game.PlayerState;

import config.GunType;
import config.MatchConfig;
import config.EffectType;
import config.AccessoryType;
import config.ThrowableType;

public class ProtocolTest {
	private static InputMessage createInputs() {
		return new InputMessage(-5, 7, List.of(new PlayerInput(-1, 1, 2.5, true), new PlayerInput(1, 0, -1, false), new PlayerInput(0, -1, 0, false), new PlayerInput(1, 1, 0, true, true, false), new PlayerInput(-1, -1, 0, false, false, true), new PlayerInput(0, 0, 0, false, false, false, true, false, 0), new PlayerInput(0, 0, 0, false, false, false, false, true, -70000)), true);
	}

	private static SnapshotMessage createSnapshot() {
		PlayerState own = new PlayerState(100.1, 200.2, 0.3, 0.4, 0.5, new double[] {0.6, 0}, new GunSlotsState(new GunState[] {null, new GunState(GunType.SMG, 7, 50, 0.1, 0.2, 2.3, true, List.of(AccessoryType.STABILITY, AccessoryType.FAST_RELOAD))}, 1, 0.15), new LifeState(150, 12, 3.5, 1.5, 2.5, 4, 6, 0.75), 1.1, -2.2, new EffectsState(new int[] {0, 10, 0, 0, 0, 0, 60000, 0, 0, 0, 0, 0}), new ThrowableSlotsState(new ThrowableType[] {null, ThrowableType.MINE}, new int[] {0, 3}, new EffectType[] {null, EffectType.HIGHLIGHT, EffectType.SPEED}, 1, true), 321);
		return new SnapshotMessage(new Snapshot(8, 9, own, Map.of(3, new Snapshot.Position(10, 20, 0.5, true, false, 5, EffectType.INVULNERABILITY, false), 4, new Snapshot.Position(10, 20, 0.5, false, true, 63, EffectType.HIGHLIGHT, true)), List.of(new Hit(3, 44, 2, 7, 12.5))));
	}

	private static int[] createAllEffects() {
		int[] result = new int[EffectType.values().length];
		Arrays.fill(result, 1);
		return result;
	}

	@Test
	public void bonusesAreTheSameAfterTheNetwork() throws Exception {
		Snapshot snapshot = ((SnapshotMessage) Protocol.decode(Protocol.encode(ProtocolTest.createSnapshot()))).getSnapshot();
		EffectsState effects = snapshot.getOwnState().effects;
		for(EffectType type: EffectType.values()) {
			assertEquals(type == EffectType.HEALTH_BOOST ? 10 : type == EffectType.INVULNERABILITY ? 60000 : 0, effects.getTicksLeft(type));
		}
		assertEquals(EffectType.INVULNERABILITY, snapshot.getOthers().get(3).shownEffect);
		assertEquals(EffectType.HIGHLIGHT, snapshot.getOthers().get(4).shownEffect);
		assertEquals(false, snapshot.getOthers().get(3).isHighlighted);
		assertEquals(true, snapshot.getOthers().get(4).isHighlighted);
	}

	@Test
	public void throwablesAreTheSameAfterTheNetwork() throws Exception {
		PlayerState own = ((SnapshotMessage) Protocol.decode(Protocol.encode(ProtocolTest.createSnapshot()))).getSnapshot().getOwnState();
		assertEquals("null 0 MINE 3 1 true 321", own.throwables.getType(0) + " " + own.throwables.getCount(0) + " " + own.throwables.getType(1) + " " + own.throwables.getCount(1) + " " + own.throwables.selected + " " + own.throwables.isButtonUsed + " " + own.flashTicks);
		assertEquals("3 null HIGHLIGHT SPEED", own.throwables.getNbEffectSlots() + " " + own.throwables.getEffect(0) + " " + own.throwables.getEffect(1) + " " + own.throwables.getEffect(2));
		GroundEffect effect = (GroundEffect) ((GroundItemList) Protocol.decode(Protocol.encode(new GroundItemList(List.of(new GroundEffect(9, EffectType.FREEZE, true, 1, 2)))))).getItems().get(0);
		assertEquals("9 FREEZE true", effect.id + " " + effect.type + " " + effect.isStored);
		List<PlayerInput> inputs = List.of(new PlayerInput(0, 0, 0, false, true, false, false, false, 0, 0, 432.4), new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 2, 0), new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 8, 1E9));
		String text = "";
		for(PlayerInput input: ((InputMessage) Protocol.decode(Protocol.encode(new InputMessage(1, 1, inputs, false)))).getInputs()) {
			text += input.getThrowableSlot() + " " + input.getAimDistance() + ", ";
		}
		assertEquals("0 432, 2 0, 8 65535, ", text);
		ProjectileList list = (ProjectileList) Protocol.decode(Protocol.encode(new ProjectileList(77, List.of(new ProjectileState(3, 90000, ThrowableType.RICOCHET, null, 1.5, 2.5, false), new ProjectileState(4, 5, ThrowableType.MINE, null, 3, 4, true), new ProjectileState(4, 6, null, EffectType.HIGHLIGHT, 3, 4, true)))));
		text = list.getTick() + "";
		for(ProjectileState state: list.getProjectiles()) {
			text += ", " + state.throwerId + " " + state.inputNumber + " " + state.type + " " + state.effect + " " + state.x + " " + state.y + " " + state.isLanded;
		}
		assertEquals("77, 3 90000 RICOCHET null 1.5 2.5 false, 4 5 MINE null 3.0 4.0 true, 4 6 null HIGHLIGHT 3.0 4.0 true", text);
		Explosion explosion = ((ExplosionMessage) Protocol.decode(Protocol.encode(new ExplosionMessage(new Explosion(3, 4, ThrowableType.FLASHBANG, 5, 6.5, 7))))).getExplosion();
		assertEquals("3 4 FLASHBANG 5 6.5 7.0", explosion.throwerId + " " + explosion.inputNumber + " " + explosion.type + " " + explosion.tick + " " + explosion.x + " " + explosion.y);
		GroundThrowable item = (GroundThrowable) ((GroundItemList) Protocol.decode(Protocol.encode(new GroundItemList(List.of(new GroundThrowable(9, ThrowableType.FLASHBANG, 1, 2)))))).getItems().get(0);
		assertEquals("9 FLASHBANG 1.0 2.0", item.id + " " + item.type + " " + item.x + " " + item.y);
	}

	private static void checkRefused(byte[] bytes) {
		try {
			Protocol.decode(bytes);
		} catch(IOException e) {
			return;
		}
		fail("Accepted: " + Arrays.toString(bytes));
	}

// ======================================================================================================================================================

	@Test
	public void messagesAreTheSameAfterTheNetwork() throws Exception {
		JoinRequest request = (JoinRequest) Protocol.decode(Protocol.encode(new JoinRequest("Zo\u00E9 \u4E2D", 0x37C2FF)));
		assertEquals("Zo\u00E9 \u4E2D", request.getName());
		assertEquals(0x37C2FF, request.getColor());
		assertEquals(Protocol.VERSION, request.getVersion());

		assertEquals(1234567, ((JoinAccepted) Protocol.decode(Protocol.encode(new JoinAccepted(1234567, 1)))).getPlayerId());

		for(JoinRefused.Reason reason: JoinRefused.Reason.values()) {
			JoinRefused refused = (JoinRefused) Protocol.decode(Protocol.encode(new JoinRefused(reason)));
			assertEquals(reason, refused.getReason());
			assertEquals(Protocol.VERSION, refused.getHostVersion());
		}
	}

	@Test
	public void matchMessagesAreTheSameAfterTheNetwork() throws Exception {
		InputMessage inputs = (InputMessage) Protocol.decode(Protocol.encode(ProtocolTest.createInputs()));
		assertEquals(-5, inputs.getKey());
		assertEquals(7, inputs.getFirstNumber());
		String text = "";
		for(PlayerInput input: inputs.getInputs()) {
			text += input.getDirectionX() + " " + input.getDirectionY() + " " + input.getAimAngle() + " " + input.isDodging() + " " + input.isFiring() + " " + input.isReloading() + " " + input.isSwitching() + " " + input.isDropping() + " " + input.getPickedGun() + ", ";
		}
		assertEquals("-1 1 2.5 true false false false false 0, 1 0 -1.0 false false false false false 0, 0 -1 0.0 false false false false false 0, 1 1 0.0 true true false false false 0, -1 -1 0.0 false false true false false 0, "
			+ "0 0 0.0 false false false true false 0, 0 0 0.0 false false false false true -70000, ", text);

		Snapshot snapshot = ((SnapshotMessage) Protocol.decode(Protocol.encode(ProtocolTest.createSnapshot()))).getSnapshot();
		assertEquals(8, snapshot.getTick());
		assertEquals(9, snapshot.getLastInput());
		assertEquals(100.1, snapshot.getOwnState().x, 0);
		assertEquals(0.5, snapshot.getOwnState().dodgeDirectionY, 0);
		assertEquals("[0.6, 0.0]", Arrays.toString(snapshot.getOwnState().getDodgeCooldowns()));
		assertEquals(20, snapshot.getOthers().get(3).y, 0);
		assertTrue(snapshot.getOthers().get(3).isImmune);
		assertEquals(5, snapshot.getOthers().get(3).spawnNumber);
		assertTrue(!snapshot.getOthers().get(3).isUnbreakable);
		Snapshot.Position other = snapshot.getOthers().get(4);
		assertEquals("false true 63", other.isImmune + " " + other.isUnbreakable + " " + other.spawnNumber);
		LifeState life = snapshot.getOwnState().life;
		assertEquals("150 12 3.5 1.5 2.5 4 6 0.75", life.hp + " " + life.shield + " " + life.respawnLeft + " " + life.immunityLeft + " " + life.unbreakableLeft + " " + life.spawnNumber + " " + life.hitNumber + " " + life.hitAngle);
		assertEquals(1.1, snapshot.getOwnState().pushX, 0);
		assertEquals(-2.2, snapshot.getOwnState().pushY, 0);
		GunSlotsState guns = snapshot.getOwnState().guns;
		assertEquals(2, guns.getNbSlots());
		assertEquals(null, guns.getGun(0));
		assertEquals(0.15, guns.switchLeft, 0);
		GunState gun = guns.getSelectedGun();
		assertEquals("SMG 7 50 0.1 0.2 2.3 true [FAST_RELOAD, STABILITY]", gun.type + " " + gun.magazine + " " + gun.ammo + " " + gun.cooldown + " " + gun.reloadLeft + " " + gun.recoil + " " + gun.wasTriggerHeld + " " + gun.accessories);
		FlightList flights = (FlightList) Protocol.decode(Protocol.encode(new FlightList(8, List.of(new Flight(65535, 6.25, GunType.MACHINE_GUN, true, 1.5, 2.5, 0.25, 4.5, true), new Flight(0, -17, GunType.PISTOL, false, 1, 2, 3, Flight.NO_END, false)))));
		assertEquals(8, flights.getTick());
		Flight flight = flights.getFlights().get(0);
		assertEquals("65535 6.25 MACHINE_GUN true 1.5 2.5 0.25 true 4.5 true", flight.number + " " + flight.tick + " " + flight.gun + " " + flight.isFast + " " + flight.x + " " + flight.y + " " + flight.angle + " " + flight.isOver() + " " + flight.end + " " + flight.isStoppedByObject);
		flight = flights.getFlights().get(1);
		assertEquals("0 -17.0 PISTOL false false false", flight.number + " " + flight.tick + " " + flight.gun + " " + flight.isFast + " " + flight.isOver() + " " + flight.isStoppedByObject);
		Hit hit = snapshot.getHits().get(0);
		assertEquals("3 44 2 7 12.5", hit.shooterId + " " + hit.inputNumber + " " + hit.pellet + " " + hit.tick + " " + hit.distance);

		assertEquals(-7, ((Ping) Protocol.decode(Protocol.encode(new Ping(-7)))).getSentNano());
		Pong pong = (Pong) Protocol.decode(Protocol.encode(new Pong(-5, -7)));
		assertEquals(-5, pong.getKey());
		assertEquals(-7, pong.getSentNano());
		Map<Integer, Integer> pings = Map.of(1, 0, 2, PingList.MAX_PING);
		assertEquals(pings, ((PingList) Protocol.decode(Protocol.encode(new PingList(pings)))).getPings());

		Score score = ((ScoreList) Protocol.decode(Protocol.encode(new ScoreList(Map.of(3, new Score(4, 5, 600)))))).getScores().get(3);
		assertEquals("4 5 600", score.kills + " " + score.deaths + " " + score.damage);
		PlayerKilled kill = (PlayerKilled) Protocol.decode(Protocol.encode(new PlayerKilled(1, 2, Weapon.get(GunType.SMG))));
		assertEquals("1 2 SMG", kill.getId() + " " + kill.getKillerId() + " " + kill.getWeapon().getTitle());
		for(int i = 0; Weapon.get(i) != null; i++) {
			assertEquals(i, Weapon.get(i).getNumber());
			assertEquals(Weapon.get(i), ((PlayerKilled) Protocol.decode(Protocol.encode(new PlayerKilled(1, 2, Weapon.get(i))))).getWeapon());
		}
		assertEquals(null, ((PlayerKilled) Protocol.decode(Protocol.encode(new PlayerKilled(1, 2, null)))).getWeapon());
		assertTrue(((PlayerLeft) Protocol.decode(Protocol.encode(new PlayerLeft(1, true)))).isRemoved());
		ServerSettings settings = ((ServerInfo) Protocol.decode(Protocol.encode(new ServerInfo(Protocol.VERSION, 1, 2, 3, 4, new ServerSettings("Test", 0, 50, MapSize.LARGE))))).getSettings();
		assertEquals("Test 0 50 LARGE", settings.getName() + " " + settings.getDurationMinutes() + " " + settings.getKillGoal() + " " + settings.getMapSize());
		assertEquals(3, ((PlayerRespawned) Protocol.decode(Protocol.encode(new PlayerRespawned(3)))).getId());

		MatchConfig config = new MatchConfig();
		config.save(config.movementSpeed, 123.4);
		MatchStart start = (MatchStart) Protocol.decode(Protocol.encode(new MatchStart(config, new Match(config, MapSize.SMALL, 1).getMap(), 90)));
		assertEquals(config.getValues(), start.getConfig().getValues());
		assertEquals(90, start.getDurationSecond());
		GridMap map = new Match(config, MapSize.SMALL, 1).getMap();
		assertEquals(32, start.getMap().getDestructibles().size());
		for(DestructibleState destructible: map.getDestructibles()) {
			assertEquals(75, start.getMap().getDestructibleHp(destructible.x, destructible.y));
		}
		DestructibleState change = ((DestructibleChange) Protocol.decode(Protocol.encode(new DestructibleChange(new DestructibleState(199, 3, 50))))).getState();
		assertEquals("199 3 50", change.x + " " + change.y + " " + change.hp);
		List<GroundItem> items = ((GroundItemList) Protocol.decode(Protocol.encode(new GroundItemList(List.of(new GroundGun(5, GunType.SNIPER, List.of(AccessoryType.AIMING_LINE), 10.5, 20), new GroundAmmo(6, List.of(GunType.SMG, GunType.SHOTGUN), 1, 2.5), new GroundPickup(7, PickupType.UNBREAKABLE_SHIELD, 3, 4), new GroundAccessory(8, AccessoryType.BIG_MAGAZINE, 5, 6), new GroundEffect(9, EffectType.FULL_VIEW, false, 7, 8)))))).getItems();
		GroundGun gun2 = (GroundGun) items.get(0);
		GroundAmmo ammo = (GroundAmmo) items.get(1);
		GroundPickup pickup = (GroundPickup) items.get(2);
		assertEquals("7 UNBREAKABLE_SHIELD 3.0 4.0", pickup.id + " " + pickup.type + " " + pickup.x + " " + pickup.y);
		GroundEffect effect = (GroundEffect) items.get(4);
		assertEquals("9 FULL_VIEW 7.0 8.0", effect.id + " " + effect.type + " " + effect.x + " " + effect.y);
		GroundAccessory accessory = (GroundAccessory) items.get(3);
		assertEquals("8 BIG_MAGAZINE 5.0 6.0", accessory.id + " " + accessory.type + " " + accessory.x + " " + accessory.y);
		assertEquals("6 [SMG, SHOTGUN] 1.0 2.5", ammo.id + " " + ammo.types + " " + ammo.x + " " + ammo.y);
		assertEquals("5 SNIPER [AIMING_LINE] 10.5 20.0", gun2.id + " " + gun2.type + " " + gun2.accessories + " " + gun2.x + " " + gun2.y);
		for(MatchEnd.Reason reason: MatchEnd.Reason.values()) {
			assertEquals(reason, ((MatchEnd) Protocol.decode(Protocol.encode(new MatchEnd(reason)))).getReason());
		}
	}

	@Test
	public void damageIsTheSameAfterTheNetwork() throws Exception {
		DamageNumber number = ((DamageMessage) Protocol.decode(Protocol.encode(new DamageMessage(new DamageNumber(1, 90000, 3, 4, 5.5, 6.5, 0, true))))).getNumber();
		assertEquals("1 90000 3 4 5.5 6.5 0 true", number.attackerId + " " + number.inputNumber + " " + number.targetId + " " + number.tick + " " + number.x + " " + number.y + " " + number.damage + " " + number.isHighlighted);
	}

	@Test
	public void noiseIsTheSameAfterTheNetwork() throws Exception {
		Noise noise = ((NoiseMessage) Protocol.decode(Protocol.encode(new NoiseMessage(new Noise(7, Noise.Kind.SHOT, Weapon.get(GunType.SNIPER), 90000, 4.5, 5.5, null, false, false))))).getNoise();
		assertEquals("7 SHOT 90000 4.5 5.5 null false", noise.areaNumber + " " + noise.kind + " " + noise.tick + " " + noise.x + " " + noise.y + " " + noise.realPlace + " " + noise.isHighlighted);
		assertEquals(Weapon.get(GunType.SNIPER), noise.weapon);
		noise = ((NoiseMessage) Protocol.decode(Protocol.encode(new NoiseMessage(new Noise(7, Noise.Kind.STEP, null, 1, 4, 5, new Point2D.Double(6.5, 7.5), true, true))))).getNoise();
		assertTrue(noise.isOwn);
		assertEquals("STEP null 6.5 7.5 true", noise.kind + " " + noise.weapon + " " + noise.realPlace.getX() + " " + noise.realPlace.getY() + " " + noise.isHighlighted);
	}

	@Test
	public void noiseWithoutItsWeaponIsRefused() throws Exception {
		for(Noise.Kind kind: new Noise.Kind[] {Noise.Kind.SHOT, Noise.Kind.BLAST}) {
			for(Weapon weapon: new Weapon[] {null, Weapon.POISON}) {
				try {
					Protocol.decode(Protocol.encode(new NoiseMessage(new Noise(1, kind, weapon, 1, 4, 5, null, false, false))));
				} catch(IOException e) {
					continue;
				}
				throw new AssertionError("" + kind);
			}
		}
	}

	@Test
	public void bagActionsAreTheSameAfterTheNetwork() throws Exception {
		List<BagAction> actions = new ArrayList<BagAction>();
		List<PlayerInput> inputs = new ArrayList<PlayerInput>();
		for(BagAction.Kind kind: BagAction.Kind.values()) {
			actions.add(new BagAction(kind, 5, kind.getNbItems() - 1));
			inputs.add(new PlayerInput(1, 0, 0, true, true, true, true, false, 0, 8, 500, actions.get(actions.size() - 1)));
		}
		List<PlayerInput> read = ((InputMessage) Protocol.decode(Protocol.encode(new InputMessage(1, 1, inputs, false)))).getInputs();
		for(int i = 0; i < actions.size(); i++) {
			assertEquals(actions.get(i), read.get(i).getBagAction());
			assertEquals("8 500", read.get(i).getThrowableSlot() + " " + read.get(i).getAimDistance());
		}
		// The kind, then the item, are the last bytes
		byte[] bytes = Protocol.encode(new InputMessage(1, 1, List.of(new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 0, 0, actions.get(0))), false));
		byte[] unknownItem = bytes.clone();
		unknownItem[bytes.length - 1] = 100;
		ProtocolTest.checkRefused(unknownItem);
		byte[] unknownKind = bytes.clone();
		unknownKind[bytes.length - 2] = 7;
		ProtocolTest.checkRefused(unknownKind);
	}

	// The biggest ones that the game can send
	@Test
	public void messagesFitInTheirLimits() {
		InputMessage inputs = new InputMessage(1, 1, Collections.nCopies(MatchView.MAX_PENDING_INPUTS, new PlayerInput(0, 0, 0, false, true, false, false, false, 5, 1, 500)), false);
		ProjectileList projectiles = new ProjectileList(1, Collections.nCopies(200, new ProjectileState(1, 1, ThrowableType.MINE, null, 1, 1, true)));
		assertEquals(ProjectileList.MAX_PROJECTILES, projectiles.getProjectiles().size());
		assertTrue(Protocol.encode(projectiles).length <= Protocol.MAX_PACKET_BYTES);
		assertTrue(Protocol.encode(inputs).length <= Protocol.MAX_PACKET_BYTES);
		InputMessage bagInputs = new InputMessage(1, 1, Collections.nCopies(MatchView.MAX_PENDING_INPUTS, new PlayerInput(0, 0, 0, false, true, false, false, false, 0, 1, 500, BagAction.drop(0, GunType.SMG))), false);
		assertTrue(Protocol.encode(bagInputs).length <= Protocol.MAX_PACKET_BYTES);
		Map<Integer, Snapshot.Position> others = new HashMap<Integer, Snapshot.Position>();
		for(int i = 0; i < 9; i++) {
			others.put(i, new Snapshot.Position(0, 0, 0));
		}
		SnapshotMessage snapshot = new SnapshotMessage(new Snapshot(1, 1, new PlayerState(0, 0, 0, 0, 0, new double[20], new GunSlotsState(Collections.nCopies(2, new GunState(GunType.SMG, 1, 1, 1, 1, 1, true)).toArray(new GunState[0]), 0, 1), new LifeState(1, 1, 1, 1, 1, 1, 1, 1), 1, 1, new EffectsState(ProtocolTest.createAllEffects()), new ThrowableSlotsState(new ThrowableType[] {ThrowableType.GRENADE, ThrowableType.MINE}, new int[] {1, 1}, new EffectType[6], 0, true), 1), others, Collections.nCopies(Match.MAX_HITS, new Hit(1, 1, 1, 1, 1))));
		FlightList flights = new FlightList(1, Collections.nCopies(200, new Flight(1, 1, GunType.PISTOL, false, 1, 1, 1, 1, true)));
		assertEquals(FlightList.MAX_FLIGHTS, flights.getFlights().size());
		assertTrue(Protocol.encode(flights).length <= Protocol.MAX_PACKET_BYTES);
		assertTrue(Protocol.encode(snapshot).length <= Protocol.MAX_PACKET_BYTES);
		MatchConfig config = new MatchConfig();
		config.save(config.destructiblesMaximumDensity, 20.0);
		config.save(config.destructiblesStartingDensity, 20.0);
		config.save(config.largeMapWidth, 200);
		config.save(config.largeMapHeight, 200);
		assertTrue(Protocol.encode(new MatchStart(config, new Match(config, MapSize.LARGE, 1).getMap(), 90)).length <= Protocol.MAX_MESSAGE_BYTES);
	}

	@Test
	public void joinMessagesKeepTheirBytesInEveryVersion() {
		// If this fails, the other versions of the game cannot be told why they are refused
		assertEquals("[0, 76, 65, 78, 83, 0, 0, 0, 9", Arrays.toString(Protocol.encode(new JoinRequest(9, "A", 1))).substring(0, 30));
		assertEquals("[1, 0, 0, 0, " + Protocol.VERSION + ", 0]", Arrays.toString(Protocol.encode(new JoinRefused(JoinRefused.Reason.OTHER_VERSION))));
		assertEquals("[3, 76, 65, 78, 83]", Arrays.toString(Protocol.encode(new ServerQuery())));
		byte[] info = Protocol.encode(new ServerInfo(9, 7, 258, 1, 1, new ServerSettings("A", 1, MapSize.SMALL)));
		assertEquals("[4, 76, 65, 78, 83, 0, 0, 0, 9, 0, 0, 0, 0, 0, 0, 0, 7, 0, 1, 65, 1, 2]", Arrays.toString(Arrays.copyOf(info, 22)));
	}

	@Test
	public void requestOfAnotherVersionCanHaveAnotherContent() throws Exception {
		byte[] bytes = {0, 76, 65, 78, 83, 0, 0, 0, 99, 1, 2, 3};
		assertEquals(99, ((JoinRequest) Protocol.decode(bytes)).getVersion());
		assertEquals(99, ((JoinRequest) Protocol.decode(Arrays.copyOf(bytes, 9))).getVersion());
	}

	@Test
	public void cutOrTooLongMessagesAreRefused() {
		for(Message message: new Message[] {new JoinRequest("Bob", 1), new JoinAccepted(1, 2), new JoinRefused(JoinRefused.Reason.INVALID_REQUEST), new ServerQuery(), new ServerInfo(Protocol.VERSION, 1, 2, 3, 4, new ServerSettings("Test", 5, MapSize.LARGE)), new PlayerInfo(1, "Bob", 2), new PlayerLeft(1, true), new ResetScores(1), new AfkWarning(2), new Ping(1), new Pong(1, 2), new PingList(Map.of(1, 20)), new ScoreList(Map.of(1, new Score(1, 2, 3))), new PlayerKilled(1, 2, Weapon.get(GunType.SMG)), new PlayerRespawned(1), new NoiseMessage(new Noise(1, Noise.Kind.SHOT, Weapon.get(GunType.SMG), 2, 3, 4, new Point2D.Double(5, 6), false, false)), new DestructibleChange(new DestructibleState(1, 2, 3)), new MatchEnd(MatchEnd.Reason.HOST_QUIT), new GroundItemList(List.of(new GroundGun(1, GunType.SMG, 2, 3), new GroundAmmo(2, List.of(GunType.SMG), 2, 3), new GroundPickup(3, PickupType.HEAL, 2, 3), new GroundAccessory(4, AccessoryType.STABILITY, 2, 3), new GroundEffect(5, EffectType.SPEED, false, 2, 3))), ProtocolTest.createInputs(), ProtocolTest.createSnapshot(), new FlightList(1, List.of(new Flight(1, 1, GunType.PISTOL, false, 1, 1, 1, 1, true))), new MatchStart(new MatchConfig(), new Match(new MatchConfig(), MapSize.SMALL, 1).getMap(), 90)}) {
			byte[] bytes = Protocol.encode(message);
			for(int length = 0; length < bytes.length; length++) {
				ProtocolTest.checkRefused(Arrays.copyOf(bytes, length));
			}
			ProtocolTest.checkRefused(Arrays.copyOf(bytes, bytes.length + 1));
		}
	}

	@Test
	public void randomBytesOnlyGiveIOExceptions() {
		Random random = new Random(1);
		for(int i = 0; i < 200000; i++) {
			byte[] bytes = new byte[random.nextInt(40)];
			random.nextBytes(bytes);
			if(bytes.length > 9 && i % 2 == 0) {
				// Also after a good start
				System.arraycopy(new byte[] {0, 76, 65, 78, 83, 0, 0, 0, Protocol.VERSION}, 0, bytes, 0, 9);
			}
			try {
				Protocol.decode(bytes);
			} catch(IOException e) {
				// Expected most of the time
			}
		}
	}

	@Test
	public void respawnIsSent() throws IOException {
		InputMessage message = new InputMessage(1, 1, List.of(new PlayerInput(1, 1, 0, false), PlayerInput.respawn(1.5), new PlayerInput(1, 1, 0, true)), false);
		byte[] bytes = Protocol.encode(message);
		List<PlayerInput> read = ((InputMessage) Protocol.decode(bytes)).getInputs();
		assertEquals(3, read.size());
		assertTrue(!read.get(0).isRespawning() && read.get(1).isRespawning() && !read.get(2).isRespawning());
		assertEquals(1.5, read.get(1).getAimAngle(), 0);
		assertEquals(0, read.get(1).getDirectionX());
	}
}
