package net;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import config.GunType;
import config.MatchConfig;

import game.BagAction;
import game.EquipmentItem;
import game.MapFile;
import game.Player;
import game.GroundGun;
import game.PlayerInput;

public class TrainingClientTest {
	private final MatchConfig config = new MatchConfig();
	private final TrainingClient client;

	public TrainingClientTest() throws Exception {
		this.config.save(this.config.respawnDelay, 0.5);
		this.client = new TrainingClient(this.config, MapFile.load(this.config), 1, "Bob", 0x3DDC84);
	}

	private void play(int nbTicks, PlayerInput input) {
		for(int i = 0; i < nbTicks; i++) {
			this.client.tick(0.01);
			this.client.play(input);
		}
	}

	private Player getPlayer() {
		return this.client.getMatch().getPlayer();
	}

	@Test
	public void playerIsThereAtOnce() {
		assertEquals(Client.State.JOINED, this.client.getState());
		assertEquals("Bob", this.client.getPlayer(this.client.getPlayerId()).getName());
		assertTrue(this.getPlayer() != null && !this.getPlayer().getLife().isDead());
		assertEquals(Double.POSITIVE_INFINITY, this.client.getTimeLeft(), 0);
	}

	// The same as alone, without any correction
	@Test
	public void playerMovesSmoothly() {
		double startX = this.getPlayer().getX();
		double step = this.config.movementSpeed.get() * 0.01;
		for(int i = 1; i <= 40; i++) {
			this.play(1, new PlayerInput(0, 1, 0, false));
			assertEquals(startX, this.getPlayer().getX(), 1E-6);
			assertEquals(step, this.getPlayer().getY(1) - this.getPlayer().getY(0), 1E-6);
		}
		assertTrue(this.client.getMatch().getPendingInputs().size() <= 1);
	}

	@Test
	public void playerTakesEquipmentOnlyInTheArea() {
		EquipmentItem sniper = new EquipmentItem(GunType.SNIPER);
		this.client.take(sniper, 1);
		this.play(2, new PlayerInput(0, 0, 0, false));
		assertEquals(null, this.getPlayer().getGunSlots().getGun(1));
		// To the middle of the area
		for(int i = 0; i < 1000 && !this.client.getMatch().getMap().isInEquipment(this.getPlayer().getX(), this.getPlayer().getY()); i++) {
			double x = 40 * 40 - this.getPlayer().getX();
			double y = 29.5 * 40 - this.getPlayer().getY();
			this.play(1, new PlayerInput(Math.abs(x) < 10 ? 0 : (int) Math.signum(x), Math.abs(y) < 10 ? 0 : (int) Math.signum(y), 0, false));
		}
		this.client.take(sniper, 1);
		this.play(2, new PlayerInput(0, 0, 0, false));
		assertEquals(GunType.SNIPER, this.getPlayer().getGunSlots().getGun(1).type);
	}

	// It can be taken again in the equipment area
	@Test
	public void droppedItemsDisappearAtOnce() {
		this.play(1, new PlayerInput(0, 0, 0, false, false, false, false, true, 0));
		this.play(1, new PlayerInput(0, 0, 0, false));
		assertEquals(null, this.getPlayer().getGunState());
		assertEquals(0, this.client.getMatch().getGroundItems().size());
	}

	@Test
	public void playerShootsAndUsesItsBag() {
		this.config.save(this.config.trainingGunLifetime, 60.0);
		int magazine = this.getPlayer().getGunState().magazine;
		Set<Object> bullets = new HashSet<Object>();
		for(int i = 0; i < 20; i++) {
			this.play(1, new PlayerInput(0, 0, 0, false, i < 3, false));
			this.client.getMatch().getBullets().forEach(view -> bullets.add(view.getBullet()));
		}
		assertEquals(1, bullets.size());
		assertEquals(magazine - 1, this.getPlayer().getGunState().magazine);
		this.play(1, new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 0, 0, BagAction.drop(0, GunType.PISTOL)));
		this.play(2, new PlayerInput(0, 0, 0, false));
		assertEquals(null, this.getPlayer().getGunState());
		GroundGun gun = this.client.getMatch().getGunToPickUp();
		assertEquals(GunType.PISTOL, gun.type);
		this.play(1, new PlayerInput(0, 0, 0, false, false, false, false, false, gun.id));
		this.play(2, new PlayerInput(0, 0, 0, false));
		assertEquals(GunType.PISTOL, this.getPlayer().getGunState().type);
	}

	@Test
	public void playerRespawnsFromTheMenu() {
		int spawnNumber = this.getPlayer().getLife().spawnNumber;
		this.play(1, PlayerInput.respawn(0));
		this.play(1, new PlayerInput(0, 0, 0, false));
		assertTrue(this.getPlayer().getLife().isDead());
		assertEquals(null, this.client.pollEvent());
		// 0.5 s
		this.play(60, new PlayerInput(0, 0, 0, false));
		assertEquals(spawnNumber + 1, this.getPlayer().getLife().spawnNumber);
		assertEquals(PlayerEvent.Type.RESPAWNED, this.client.pollEvent().getType());
		assertEquals(0, this.client.getScore(this.client.getPlayerId()).deaths);
	}
}
