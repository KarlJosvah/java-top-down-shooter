package net;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.net.InetAddress;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import game.Match;
import game.Player;
import game.MapSize;

import tools.Log;

import config.MatchConfig;

// A full match on the largest map, with the real rules. Only inside this computer, and faster than a real one.
public class TenPlayersTest {
	private static final int PORT = 47270;
	private static final double TIMEOUT = 5;
	private static final int NB_PLAYERS = 10;
	private static final long MAX_WAIT_MILLIS = 5000;

	private Server server = null;
	private final MatchConfig config = new MatchConfig();
	private int nbTicks = 0;
	private final List<Bot> bots = new ArrayList<Bot>();

	@Before
	public void open() throws Exception {
		Log.setLevel(Log.LogLevel.ERROR);
		this.server = new Server(InetAddress.getLoopbackAddress(), TenPlayersTest.PORT, TenPlayersTest.TIMEOUT, new ServerSettings("Test", 5, MapSize.LARGE), this.config.playerLimit.get());
	}

	@After
	public void closeAndCheckThatNoThreadIsLeft() throws Exception {
		this.bots.forEach(bot -> bot.getClient().close());
		this.server.close();
		this.waitFor(() -> Thread.getAllStackTraces().keySet().stream().noneMatch(thread -> thread.getName().startsWith("net-")));
	}

	private Client join(int number) throws Exception {
		Client result = new Client("127.0.0.1", this.server.getPort(), TenPlayersTest.TIMEOUT, "Bot " + number, number);
		this.bots.add(new Bot(result, number));
		this.waitFor(() -> result.getState() != Client.State.CONNECTING);
		return result;
	}

	private void tick() throws Exception {
		this.server.tick(Match.TICK_SECOND);
		this.bots.forEach(bot -> bot.tick(Match.TICK_SECOND));
		// Time for the network, but not at each tick: a sleep is long on some computers
		if(this.nbTicks++ % 4 == 0) {
			Thread.sleep(1);
		}
	}

	private void play(double seconds) throws Exception {
		for(int i = 0; i < seconds * Match.TICK_SPEED; i++) {
			this.tick();
		}
	}

	private void waitFor(BooleanSupplier condition) throws Exception {
		long end = System.currentTimeMillis() + TenPlayersTest.MAX_WAIT_MILLIS;
		while(!condition.getAsBoolean()) {
			assertTrue("Waited for too long", System.currentTimeMillis() < end);
			this.tick();
		}
	}

	private void checkThatEveryoneIsHere() {
		assertEquals(TenPlayersTest.NB_PLAYERS, this.server.getPlayers().size());
		for(Bot bot: this.bots) {
			assertEquals(Client.State.JOINED, bot.getClient().getState());
			assertEquals(TenPlayersTest.NB_PLAYERS, bot.getClient().getPlayers().size());
		}
	}

	// The scores and the destructibles, as this player knows them
	private String describe(Client client) {
		String scores = this.bots.stream().map(bot -> client.getScore(bot.getClient().getPlayerId())).map(score -> score.kills + " " + score.deaths + " " + score.damage).collect(Collectors.joining(", "));
		return scores + " / " + client.getMatch().getMap().getDestructibles().stream().map(state -> state.x + " " + state.y + " " + state.hp).collect(Collectors.joining(", "));
	}

// ======================================================================================================================================================

	@Test
	public void everyoneAgreesAfterAFight() throws Exception {
		for(int i = 1; i <= TenPlayersTest.NB_PLAYERS; i++) {
			this.join(i);
		}
		assertEquals(Client.State.REFUSED, this.join(99).getState());
		this.bots.remove(TenPlayersTest.NB_PLAYERS);
		this.server.start(this.config, 1);
		this.play(40);
		this.checkThatEveryoneIsHere();

		// Others leave and arrive in the middle of the fight
		for(int i = 0; i < 8; i++) {
			this.bots.remove(0).getClient().close();
			this.waitFor(() -> this.server.getPlayers().size() == TenPlayersTest.NB_PLAYERS - 1);
			this.join(20 + i);
			this.play(2);
		}
		this.waitFor(() -> this.bots.stream().allMatch(bot -> bot.getClient().getPlayers().size() == TenPlayersTest.NB_PLAYERS));
		this.checkThatEveryoneIsHere();

		// The host now tells where everyone is
		this.config.save(this.config.hideOutsideFov, false);
		// Time for the last poison, the last mine and the last respawn
		this.bots.forEach(bot -> bot.setStill(true));
		this.play(15);
		this.waitFor(() -> this.bots.stream().map(bot -> this.describe(bot.getClient())).distinct().count() == 1);
		int nbDeaths = 0;
		int nbSeen = 0;
		for(Bot bot: this.bots) {
			nbDeaths += bot.getClient().getScore(bot.getClient().getPlayerId()).deaths;
			for(Bot other: this.bots) {
				Player seen = bot.getClient().getMatch().getOthers().get(other.getClient().getPlayerId());
				if(seen != null) {
					Player player = other.getClient().getMatch().getPlayer();
					assertEquals(player.getX(), seen.getX(), 0.01);
					assertEquals(player.getY(), seen.getY(), 0.01);
					nbSeen++;
				}
			}
		}
		assertTrue("deaths " + nbDeaths, nbDeaths > 0);
		assertEquals(TenPlayersTest.NB_PLAYERS * (TenPlayersTest.NB_PLAYERS - 1), nbSeen);

		this.server.close();
		this.waitFor(() -> this.bots.stream().allMatch(bot -> bot.getClient().getEndReason() == MatchEnd.Reason.HOST_QUIT));
	}
}
