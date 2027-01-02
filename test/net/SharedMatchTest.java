package net;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.net.InetAddress;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import game.Match;
import game.Noise;
import game.Player;
import game.Weapon;
import game.MapSize;
import game.PlayerInput;

import tools.Log;

import config.GunType;
import config.MatchConfig;

// Only inside this computer
public class SharedMatchTest {
	private static final int PORT = 47250;
	private static final double TIMEOUT = 5;
	private static final long MAX_WAIT_MILLIS = 5000;
	private static final PlayerInput STILL = new PlayerInput(0, 0, 0, false);

	private Server server = null;
	private final MatchConfig config = new MatchConfig();

	// The players can stand anywhere, and still know each other. Nothing is in the way.
	{
		this.config.save(this.config.hideOutsideFov, false);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.config.save(this.config.pistol.recoil, 0.0);
	}

	private final List<Client> clients = new ArrayList<Client>();

	@Before
	public void open() throws Exception {
		Log.setLevel(Log.LogLevel.ERROR);
		this.server = new Server(InetAddress.getLoopbackAddress(), SharedMatchTest.PORT, SharedMatchTest.TIMEOUT, new ServerSettings("Test", 1, MapSize.SMALL), 3);
	}

	@After
	public void closeAndCheckThatNoThreadIsLeft() throws Exception {
		for(Client client: this.clients) {
			client.close();
		}
		this.server.close();
		this.waitFor(() -> Thread.getAllStackTraces().keySet().stream().noneMatch(thread -> thread.getName().startsWith("net-")));
	}

	private Client join(String name) throws Exception {
		Client result = new Client("127.0.0.1", this.server.getPort(), SharedMatchTest.TIMEOUT, name, 0x123456);
		this.clients.add(result);
		this.waitFor(() -> result.getState() != Client.State.CONNECTING);
		return result;
	}

	private void tick(double elapsedSecond) {
		this.server.tick(elapsedSecond);
		for(Client client: this.clients) {
			client.tick(elapsedSecond);
			client.play(SharedMatchTest.STILL);
		}
	}

	private void waitFor(BooleanSupplier condition) throws Exception {
		long end = System.currentTimeMillis() + SharedMatchTest.MAX_WAIT_MILLIS;
		while(!condition.getAsBoolean()) {
			assertTrue("Waited for too long", System.currentTimeMillis() < end);
			this.tick(Match.TICK_SECOND);
			Thread.sleep(1);
		}
	}

	private static boolean sees(Client client, int nbOthers) {
		return client.getMatch() != null && client.getMatch().getPlayer() != null && client.getMatch().getOthers().size() == nbOthers;
	}

// ======================================================================================================================================================

	@Test
	public void everyoneSeesTheOthersMove() throws Exception {
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		assertEquals(null, bob.getMatch());
		// The rules of the host are used, not the ones of the players
		this.config.save(this.config.movementSpeed, 200.0);
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 1) && SharedMatchTest.sees(eve, 1));
		assertEquals(200, eve.getMatch().getConfig().movementSpeed.get(), 0);
		assertEquals(40, eve.getMatch().getMap().getWidth());

		double startX = bob.getMatch().getPlayer().getX();
		double startY = bob.getMatch().getPlayer().getY();
		// Toward the middle of the map, where there is room
		int direction = startX < 800 ? 1 : -1;
		for(int i = 0; i < 100; i++) {
			this.server.tick(Match.TICK_SECOND);
			bob.tick(Match.TICK_SECOND);
			eve.tick(Match.TICK_SECOND);
			bob.play(new PlayerInput(direction, 1, 1, false));
			eve.play(SharedMatchTest.STILL);
			Thread.sleep(1);
		}
		assertTrue(Math.hypot(bob.getMatch().getPlayer().getX() - startX, bob.getMatch().getPlayer().getY() - startY) > 20);
		this.waitFor(() -> bob.getMatch().getPendingInputs().size() < 5);
		for(int i = 0; i < 100; i++) {
			this.tick(Match.TICK_SECOND);
			Thread.sleep(1);
		}
		assertEquals(bob.getMatch().getPlayer().getX(), eve.getMatch().getOthers().get(bob.getPlayerId()).getX(), 0.01);
		assertEquals(bob.getMatch().getPlayer().getY(), eve.getMatch().getOthers().get(bob.getPlayerId()).getY(), 0.01);
		assertEquals("Bob", eve.getPlayer(bob.getPlayerId()).getName());
		assertEquals(0x123456, eve.getPlayer(bob.getPlayerId()).getColor());
	}

	@Test
	public void noisesAreHeardByTheOthers() throws Exception {
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.config.save(this.config.pistol.loudness, 20000.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 1) && SharedMatchTest.sees(eve, 1));
		for(int i = 0; i < 10; i++) {
			this.server.tick(Match.TICK_SECOND);
			bob.tick(Match.TICK_SECOND);
			eve.tick(Match.TICK_SECOND);
			bob.play(new PlayerInput(0, 0, 0, false, true, false));
			eve.play(SharedMatchTest.STILL);
		}
		Noise[] heard = new Noise[1];
		this.waitFor(() -> (heard[0] = eve.getMatch().pollNoise()) != null);
		assertEquals(Noise.Kind.SHOT, heard[0].kind);
		assertEquals(Weapon.get(GunType.PISTOL), heard[0].weapon);
		// Only its own, from its screen
		for(Noise noise = bob.getMatch().pollNoise(); noise != null; noise = bob.getMatch().pollNoise()) {
			assertTrue(noise.isOwn);
		}
	}

	@Test
	public void playersCanJoinAndLeaveDuringTheMatch() throws Exception {
		Client bob = this.join("Bob");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 0));
		Client eve = this.join("Eve");
		this.waitFor(() -> SharedMatchTest.sees(bob, 1) && SharedMatchTest.sees(eve, 1));
		assertEquals("Bob", eve.getPlayer(bob.getPlayerId()).getName());
		eve.close();
		this.clients.remove(eve);
		this.waitFor(() -> SharedMatchTest.sees(bob, 0) && bob.getPlayer(eve.getPlayerId()) == null);
	}

	@Test
	public void pingsAreMeasuredAndShared() throws Exception {
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		assertEquals(-1, bob.getPing(bob.getPlayerId()));
		this.server.start(this.config, 1);
		this.waitFor(() -> bob.getPing(eve.getPlayerId()) >= 0 && eve.getPing(eve.getPlayerId()) >= 0 && eve.getPing(bob.getPlayerId()) >= 0);
		// Inside one computer. Far more would mean that the ticks are counted too.
		assertTrue("" + eve.getPing(bob.getPlayerId()), eve.getPing(bob.getPlayerId()) < 100);
		assertEquals(-1, bob.getPing(99));
	}

	@Test
	public void onlyTheAnswerToTheLastPingCounts() throws Exception {
		RemotePlayer player = new RemotePlayer(1, "Bob", 0, null, 5);
		assertEquals(-1, player.getPing());
		long first = player.createPing().getSentNano();
		Thread.sleep(1);
		long second = player.createPing().getSentNano();
		player.receive(new Pong(5, first), first + 1000000);
		assertEquals(-1, player.getPing());
		player.receive(new Pong(5, second), second + 40000000);
		assertEquals(40, player.getPing());
		player.receive(new Pong(5, second), second + 900000000);
		assertEquals(40, player.getPing());
		long third = player.createPing().getSentNano();
		player.receive(new Pong(5, third), third + 140000000);
		assertEquals(70, player.getPing());
		for(int i = 0; i < 30; i++) {
			long sent = player.createPing().getSentNano();
			player.receive(new Pong(5, sent), sent + 60000000000L);
		}
		assertEquals(PingList.MAX_PING, player.getPing());
	}

	@Test
	public void joinAndLeaveAreToldDuringTheMatch() throws Exception {
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 1) && SharedMatchTest.sees(eve, 1));
		// Not for those who were here before the start
		assertEquals(null, bob.pollEvent());
		Client late = this.join("Late");
		this.waitFor(() -> SharedMatchTest.sees(bob, 2) && SharedMatchTest.sees(late, 2));
		late.close();
		this.clients.remove(late);
		this.waitFor(() -> bob.getPlayer(late.getPlayerId()) == null);
		assertEquals(null, late.pollEvent());
		PlayerEvent joined = bob.pollEvent();
		assertEquals(PlayerEvent.Type.JOINED, joined.getType());
		assertEquals("Late", joined.getPlayer().getName());
		PlayerEvent left = bob.pollEvent();
		assertEquals(PlayerEvent.Type.LEFT, left.getType());
		assertEquals("Late", left.getPlayer().getName());
		assertEquals(null, bob.pollEvent());
	}

	@Test
	public void killsAreCountedAndTold() throws Exception {
		// Bob can shoot Eve from anywhere
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.respawnDelay, 0.5);
		this.config.save(this.config.pistol.range, 5000.0);
		this.config.save(this.config.pistol.damage, 150);
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 1) && SharedMatchTest.sees(eve, 1));
		int bobId = bob.getPlayerId();
		int eveId = eve.getPlayerId();
		for(int i = 0; i < 2; i++) {
			Player from = bob.getMatch().getPlayer();
			Player to = bob.getMatch().getOthers().get(eveId);
			double angle = Math.atan2(to.getY() - from.getY(), to.getX() - from.getX());
			bob.play(new PlayerInput(0, 0, angle, false, true, false));
			int damage = i == 0 ? 150 : 220;
			this.waitFor(() -> eve.getScore(bobId).damage == damage && bob.getScore(bobId).damage == damage);
			for(int j = 0; j < 30; j++) {
				this.tick(Match.TICK_SECOND);
			}
		}
		this.waitFor(() -> eve.getMatch().getPlayer().getLife().spawnNumber == 1);
		for(Client client: this.clients) {
			assertEquals(1, client.getScore(bobId).kills);
			assertEquals(0, client.getScore(bobId).deaths);
			assertEquals(0, client.getScore(eveId).kills);
			assertEquals(1, client.getScore(eveId).deaths);
			PlayerEvent kill = client.pollEvent();
			assertEquals(PlayerEvent.Type.KILLED, kill.getType());
			assertEquals("Eve", kill.getPlayer().getName());
			assertEquals("Bob", kill.getKiller().getName());
			this.waitFor(() -> {
				PlayerEvent event = client.pollEvent();
				return event != null && event.getType() == PlayerEvent.Type.RESPAWNED;
			});
			assertEquals(null, client.pollEvent());
		}
		// Someone who comes later knows the scores too
		Client late = this.join("Late");
		this.waitFor(() -> late.getScore(bobId).kills == 1);
		assertEquals(0, late.getScore(late.getPlayerId()).kills);
	}

	private void restart(ServerSettings settings) throws Exception {
		this.server.close();
		this.server = new Server(InetAddress.getLoopbackAddress(), SharedMatchTest.PORT + 20, SharedMatchTest.TIMEOUT, settings, 3);
	}

	@Test
	public void waitingPlayersKnowTheServerAndTheOthers() throws Exception {
		this.restart(new ServerSettings("Room", ServerSettings.UNLIMITED, 15, MapSize.LARGE));
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.waitFor(() -> bob.getPlayers().size() == 2 && eve.getPlayers().size() == 2 && eve.getServerInfo() != null);
		assertEquals("Room", eve.getServerInfo().getSettings().getName());
		assertEquals(MapSize.LARGE, eve.getServerInfo().getSettings().getMapSize());
		assertEquals(3, eve.getServerInfo().getPlayerLimit());
		assertEquals(15, eve.getKillGoal());
		assertEquals("Bob", eve.getPlayers().iterator().next().getName());
		eve.close();
		this.clients.remove(eve);
		this.waitFor(() -> bob.getPlayers().size() == 1);
	}

	// Kills nobody: the scores are changed by the match of the host
	private void prepareShooting() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.respawnDelay, 0.1);
		this.config.save(this.config.pistol.range, 5000.0);
		this.config.save(this.config.pistol.damage, 10000);
	}

	private void shoot(Client from, Client to) throws Exception {
		int kills = from.getScore(from.getPlayerId()).kills;
		this.waitFor(() -> SharedMatchTest.sees(from, 1));
		this.waitFor(() -> {
			Player own = from.getMatch().getPlayer();
			Player target = from.getMatch().getOthers().get(to.getPlayerId());
			if(target != null) {
				from.play(new PlayerInput(0, 0, Math.atan2(target.getY() - own.getY(), target.getX() - own.getX()), false, true, false));
			}
			return from.getScore(from.getPlayerId()).kills > kills;
		});
	}

	@Test
	public void killGoalEndsAnUnlimitedMatch() throws Exception {
		this.restart(new ServerSettings("Test", ServerSettings.UNLIMITED, 2, MapSize.SMALL));
		this.prepareShooting();
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.server.start(this.config, 1);
		this.shoot(bob, eve);
		assertEquals(Double.POSITIVE_INFINITY, bob.getTimeLeft(), 0);
		assertEquals(Client.State.JOINED, bob.getState());
		PlayerEvent kill = bob.pollEvent();
		assertEquals(Weapon.get(GunType.PISTOL), kill.getWeapon());
		assertFalse(kill.isOwnKill());
		this.shoot(bob, eve);
		this.waitFor(() -> bob.getState() == Client.State.ENDED && eve.getState() == Client.State.ENDED);
		assertEquals(MatchEnd.Reason.GOAL_REACHED, eve.getEndReason());
		assertEquals(2, eve.getScore(bob.getPlayerId()).kills);
	}

	@Test
	public void statsGoBackToZero() throws Exception {
		this.prepareShooting();
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.server.setHostId(bob.getPlayerId());
		this.server.start(this.config, 1);
		this.shoot(bob, eve);
		this.waitFor(() -> eve.getScore(eve.getPlayerId()).deaths == 1 && eve.getScore(bob.getPlayerId()).kills == 1);
		// Only the host can do it for everyone: this does nothing
		eve.resetStats(true);
		// Only its own ones
		eve.resetStats(false);
		this.waitFor(() -> bob.getScore(eve.getPlayerId()).deaths == 0);
		assertEquals(1, bob.getScore(bob.getPlayerId()).kills);
		this.waitFor(() -> {
			PlayerEvent event = bob.pollEvent();
			return event != null && event.getType() == PlayerEvent.Type.RESET && event.getPlayer().getName().equals("Eve");
		});
		// The host too, even if the others cannot
		this.shoot(bob, eve);
		this.waitFor(() -> eve.getScore(eve.getPlayerId()).deaths == 1 && eve.getScore(bob.getPlayerId()).kills == 2);
		bob.resetStats(false);
		this.waitFor(() -> eve.getScore(bob.getPlayerId()).kills == 0 && eve.getScore(bob.getPlayerId()).damage == 0);
		assertEquals(1, eve.getScore(eve.getPlayerId()).deaths);
		this.waitFor(() -> {
			PlayerEvent event = eve.pollEvent();
			return event != null && event.getType() == PlayerEvent.Type.RESET && event.getPlayer() != null && event.getPlayer().getName().equals("Bob");
		});
		// Everyone's
		bob.resetStats(true);
		this.waitFor(() -> eve.getScore(eve.getPlayerId()).deaths == 0);
		this.waitFor(() -> {
			PlayerEvent event = eve.pollEvent();
			return event != null && event.getType() == PlayerEvent.Type.RESET && event.getPlayer() == null;
		});
		assertEquals(Client.State.JOINED, eve.getState());
	}

	@Test
	public void hostCanForbidTheReset() throws Exception {
		this.prepareShooting();
		this.config.save(this.config.playersCanResetStats, false);
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.server.setHostId(eve.getPlayerId());
		this.server.start(this.config, 1);
		this.shoot(bob, eve);
		bob.resetStats(false);
		for(int i = 0; i < 100; i++) {
			this.tick(Match.TICK_SECOND);
			Thread.sleep(1);
		}
		assertEquals(1, bob.getScore(bob.getPlayerId()).kills);
		assertEquals(Client.State.JOINED, bob.getState());
		// Never to the host
		eve.resetStats(false);
		this.waitFor(() -> bob.getScore(eve.getPlayerId()).deaths == 0);
		assertEquals(1, bob.getScore(bob.getPlayerId()).kills);
	}

	@Test
	public void playersWhoDoNothingAreRemoved() throws Exception {
		// 3 s, warned after 1 s
		this.config.save(this.config.afkDelay, 0.05);
		this.config.save(this.config.afkWarning, 2.0);
		Client host = this.join("Host");
		Client active = this.join("Active");
		Client idle = this.join("Idle");
		this.server.setHostId(host.getPlayerId());
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(idle, 2));
		assertTrue(idle.getAfkSecondsLeft() < 0);
		this.waitFor(() -> {
			active.setActive();
			return idle.getAfkSecondsLeft() >= 0;
		});
		assertEquals(2, idle.getAfkSecondsLeft(), 0.3);
		// It comes back, then leaves again
		this.waitFor(() -> {
			active.setActive();
			idle.setActive();
			return idle.getAfkSecondsLeft() < 0;
		});
		assertEquals(Client.State.JOINED, idle.getState());
		this.waitFor(() -> {
			active.setActive();
			return idle.getState() != Client.State.JOINED;
		});
		assertEquals(Client.State.ENDED, idle.getState());
		assertEquals(MatchEnd.Reason.AFK, idle.getEndReason());
		this.waitFor(() -> host.getPlayers().size() == 2);
		assertEquals(PlayerEvent.Type.REMOVED, host.pollEvent().getType());
		assertEquals(Client.State.JOINED, host.getState());
		assertEquals(Client.State.JOINED, active.getState());
		assertTrue(host.getAfkSecondsLeft() < 0 && active.getAfkSecondsLeft() < 0);
	}

	@Test
	public void matchEndsAfterItsDuration() throws Exception {
		Client bob = this.join("Bob");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 0));
		assertTrue("" + bob.getTimeLeft(), bob.getTimeLeft() > 50 && bob.getTimeLeft() <= 60);
		for(int i = 0; i < 3000; i++) {
			this.tick(Match.TICK_SECOND);
			if(i % 5 == 0) {
				Thread.sleep(1);
			}
		}
		// The time of the match, not the one since the player is here
		Client late = this.join("Late");
		this.waitFor(() -> SharedMatchTest.sees(late, 1));
		assertEquals(bob.getTimeLeft(), late.getTimeLeft(), 0.2);
		assertTrue("" + late.getTimeLeft(), late.getTimeLeft() < 30);
		int nbTicks = 0;
		while(late.getState() == Client.State.JOINED || bob.getState() == Client.State.JOINED) {
			assertTrue(nbTicks++ < 5000);
			this.tick(Match.TICK_SECOND);
			if(nbTicks % 5 == 0) {
				Thread.sleep(1);
			}
		}
		for(Client client: this.clients) {
			assertEquals(Client.State.ENDED, client.getState());
			assertEquals(MatchEnd.Reason.TIME_UP, client.getEndReason());
			assertTrue("" + client.getTimeLeft(), client.getTimeLeft() < 0.5);
			// For the scoreboard
			assertEquals(2, client.getPlayers().size());
		}
	}

	@Test
	public void everyoneIsToldThatTheHostQuits() throws Exception {
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 1) && SharedMatchTest.sees(eve, 1));
		this.server.close();
		this.waitFor(() -> bob.getState() != Client.State.JOINED && eve.getState() != Client.State.JOINED);
		for(Client client: this.clients) {
			assertEquals(Client.State.ENDED, client.getState());
			assertEquals(MatchEnd.Reason.HOST_QUIT, client.getEndReason());
			assertEquals(2, client.getPlayers().size());
		}
	}

	@Test
	public void fullServerRefuses() throws Exception {
		this.join("Bob");
		this.join("Eve");
		this.join("Joe");
		Client late = this.join("Late");
		assertEquals(Client.State.REFUSED, late.getState());
		assertEquals(JoinRefused.Reason.SERVER_FULL, late.getRefusal().getReason());
		this.clients.get(0).close();
		this.clients.remove(0);
		this.waitFor(() -> this.server.getPlayers().size() == 2);
		assertEquals(Client.State.JOINED, this.join("Next").getState());
	}

	@Test
	public void silentPlayerIsRemoved() throws Exception {
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 1) && SharedMatchTest.sees(eve, 1));
		// Its connection stays open, like when the Wi-Fi is lost
		this.clients.remove(eve);
		for(int i = 0; i < 12; i++) {
			this.tick(0.5);
			Thread.sleep(20);
		}
		assertEquals(1, this.server.getPlayers().size());
		assertEquals(Client.State.JOINED, bob.getState());
		this.clients.add(eve);
		this.waitFor(() -> eve.getState() == Client.State.DISCONNECTED);
	}

	@Test
	public void silentHostEndsTheMatch() throws Exception {
		Client bob = this.join("Bob");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 0));
		Thread.sleep(50);
		bob.tick(0);
		bob.tick(SharedMatchTest.TIMEOUT - 0.5);
		assertEquals(Client.State.JOINED, bob.getState());
		bob.tick(1);
		assertEquals(Client.State.DISCONNECTED, bob.getState());
	}

	@Test
	public void inputsWithoutTheKeyAreIgnored() throws Exception {
		Client bob = this.join("Bob");
		this.server.start(this.config, 1);
		this.waitFor(() -> SharedMatchTest.sees(bob, 0));
		double x = bob.getMatch().getPlayer().getX();
		double y = bob.getMatch().getPlayer().getY();
		try(DatagramSocket socket = new DatagramSocket(0, InetAddress.getLoopbackAddress())) {
			for(int i = 0; i < 50; i++) {
				byte[] bytes = Protocol.encode(new InputMessage(i, 1000 + i, List.of(new PlayerInput(1, 1, 0, false)), false));
				socket.send(new DatagramPacket(bytes, bytes.length, InetAddress.getLoopbackAddress(), this.server.getPort()));
				this.tick(Match.TICK_SECOND);
				Thread.sleep(1);
			}
		}
		for(int i = 0; i < 50; i++) {
			this.tick(Match.TICK_SECOND);
			Thread.sleep(1);
		}
		assertEquals(x, bob.getMatch().getPlayer().getX(), 0);
		assertEquals(y, bob.getMatch().getPlayer().getY(), 0);
	}

	private static String describe(Client client) {
		return client.getMatch().getMap().getDestructibles().stream().map(state -> state.x + " " + state.y + " " + state.hp).collect(Collectors.joining(", "));
	}

	@Test
	public void everyoneKnowsTheSameDestructibles() throws Exception {
		this.config.save(this.config.destructiblesMaximumDensity, 5.0);
		this.config.save(this.config.destructiblesIntervalMin, 0.1);
		this.config.save(this.config.destructiblesIntervalMax, 0.1);
		Client bob = this.join("Bob");
		this.server.start(this.config, 3);
		this.waitFor(() -> SharedMatchTest.sees(bob, 0) && bob.getMatch().getMap().getDestructibles().size() > 10);
		// Also those who join later, and what changes after
		Client eve = this.join("Eve");
		this.waitFor(() -> SharedMatchTest.sees(eve, 1) && bob.getMatch().getMap().getDestructibles().size() >= 53);
		this.waitFor(() -> SharedMatchTest.describe(bob).equals(SharedMatchTest.describe(eve)));
	}
}
