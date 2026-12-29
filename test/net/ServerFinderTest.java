package net;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.net.InetAddress;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

import java.util.List;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import game.MapSize;

import tools.Log;

// Only inside this computer: the other ones are never asked
public class ServerFinderTest {
	// Not the ports of the game, which can be running
	private static final int PORT = 47100;
	private static final long MAX_WAIT_MILLIS = 5000;

	private final List<Server> servers = new ArrayList<Server>();
	private ServerFinder finder = null;

	@Before
	public void open() throws Exception {
		Log.setLevel(Log.LogLevel.ERROR);
		this.finder = new ServerFinder(ServerFinderTest.PORT, true);
	}

	@After
	public void closeAndCheckThatNoThreadIsLeft() throws Exception {
		this.finder.close();
		for(Server server: this.servers) {
			server.close();
		}
		this.waitFor(() -> Thread.getAllStackTraces().keySet().stream().noneMatch(thread -> thread.getName().startsWith("net-")));
	}

	private Server host(String name, int durationMinutes, MapSize mapSize) throws Exception {
		Server result = new Server(InetAddress.getLoopbackAddress(), ServerFinderTest.PORT, 5, new ServerSettings(name, durationMinutes, mapSize), 10);
		this.servers.add(result);
		return result;
	}

	private void waitFor(BooleanSupplier condition) throws Exception {
		long end = System.currentTimeMillis() + ServerFinderTest.MAX_WAIT_MILLIS;
		while(!condition.getAsBoolean()) {
			assertTrue("Waited for too long", System.currentTimeMillis() < end);
			this.finder.tick(0);
			for(Server server: this.servers) {
				server.tick(0);
			}
			Thread.sleep(1);
		}
	}

// ======================================================================================================================================================

	@Test
	public void severalServersOfOneComputerAreFound() throws Exception {
		this.host("One", 5, MapSize.SMALL);
		this.host("Tw\u00F6", 30, MapSize.RANDOM);
		this.host("Three", 10, MapSize.LARGE);
		this.waitFor(() -> this.finder.getServers().size() == 3);

		for(FoundServer found: this.finder.getServers()) {
			ServerInfo info = found.getInfo();
			Server server = this.servers.stream().filter(each -> each.getPort() == info.getPort()).findFirst().get();
			assertEquals(server.getSettings().getName(), info.getSettings().getName());
			assertEquals(server.getSettings().getDurationMinutes(), info.getSettings().getDurationMinutes());
			assertEquals(server.getSettings().getMapSize(), info.getSettings().getMapSize());
			assertEquals(10, info.getPlayerLimit());
			assertTrue(info.isSameVersion());
			assertEquals("127.0.0.1", found.getAddress());
		}
	}

	@Test
	public void foundServerCanBeJoinedAndItsPlayersAreCounted() throws Exception {
		this.host("One", 5, MapSize.SMALL);
		this.waitFor(() -> this.finder.getServers().size() == 1);
		FoundServer found = this.finder.getServers().get(0);
		assertEquals(0, found.getInfo().getNbPlayers());

		Client client = new Client(found.getAddress(), found.getInfo().getPort(), 5, "Bob", 0);
		this.waitFor(() -> this.finder.getServers().get(0).getInfo().getNbPlayers() == 1);
		client.close();
		client.tick(0);
		this.waitFor(() -> this.finder.getServers().get(0).getInfo().getNbPlayers() == 0);
	}

	@Test
	public void closedServerLeavesTheList() throws Exception {
		Server server = this.host("One", 5, MapSize.SMALL);
		this.waitFor(() -> this.finder.getServers().size() == 1);
		server.close();
		Thread.sleep(100);
		this.finder.tick(3);
		assertEquals(1, this.finder.getServers().size());
		this.finder.tick(1);
		assertEquals(0, this.finder.getServers().size());
	}

	@Test
	public void otherVersionsAreShownAndBadAnswersIgnored() throws Exception {
		try(DatagramSocket socket = new DatagramSocket(ServerFinderTest.PORT + 1, InetAddress.getLoopbackAddress())) {
			socket.setSoTimeout((int) ServerFinderTest.MAX_WAIT_MILLIS);
			DatagramPacket query = new DatagramPacket(new byte[100], 100);
			socket.receive(query);
			byte[] garbage = {4, 1, 2, 3};
			socket.send(new DatagramPacket(garbage, garbage.length, query.getSocketAddress()));
			byte[] other = Protocol.encode(new ServerInfo(99, 5, 1234, 1, 1, new ServerSettings("Newer", 1, MapSize.SMALL)));
			socket.send(new DatagramPacket(other, other.length, query.getSocketAddress()));
			this.waitFor(() -> this.finder.getServers().size() == 1);
		}
		assertFalse(this.finder.getServers().get(0).getInfo().isSameVersion());
		assertEquals("Newer", this.finder.getServers().get(0).getInfo().getSettings().getName());
	}

	@Test
	public void serverStillAnswersAfterGarbage() throws Exception {
		Server server = this.host("One", 5, MapSize.SMALL);
		try(DatagramSocket socket = new DatagramSocket(0, InetAddress.getLoopbackAddress())) {
			for(int length = 0; length < 2000; length += 50) {
				socket.send(new DatagramPacket(new byte[length], length, InetAddress.getLoopbackAddress(), server.getPort()));
			}
		}
		this.waitFor(() -> this.finder.getServers().size() == 1);
	}

	@Test
	public void everyNetworkIsAsked() {
		assertEquals(1, ServerFinder.getTargets(true).size());
		assertTrue(ServerFinder.getTargets(false).contains(InetAddress.getLoopbackAddress()));
		assertTrue(ServerFinder.getTargets(false).stream().anyMatch(address -> address.getHostAddress().equals("255.255.255.255")));
	}
}
