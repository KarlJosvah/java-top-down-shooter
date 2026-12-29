package net;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.net.Socket;
import java.net.InetAddress;
import java.net.ServerSocket;

import java.util.List;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import game.MapSize;

import tools.Log;

// Real connections, but only inside this computer
public class ServerTest {
	// Not the ports of the game, which can be running
	private static final int PORT = 47200;
	private static final double TIMEOUT = 5;
	private static final long MAX_WAIT_MILLIS = 5000;

	private Server server = null;
	private final List<Client> clients = new ArrayList<Client>();

	@Before
	public void open() throws Exception {
		// The bad clients of these tests are expected
		Log.setLevel(Log.LogLevel.ERROR);
		this.server = new Server(InetAddress.getLoopbackAddress(), ServerTest.PORT, ServerTest.TIMEOUT, new ServerSettings("Test", 10, MapSize.RANDOM), 10);
	}

	@After
	public void closeAndCheckThatNoThreadIsLeft() throws Exception {
		for(Client client: this.clients) {
			client.close();
		}
		this.server.close();
		this.waitFor(() -> Thread.getAllStackTraces().keySet().stream().noneMatch(thread -> thread.getName().startsWith("net-")));
	}

	private Client join(String name) {
		Client result = new Client("127.0.0.1", this.server.getPort(), ServerTest.TIMEOUT, name, 0x123456);
		this.clients.add(result);
		return result;
	}

	private Socket openSocket() throws Exception {
		Socket result = new Socket(InetAddress.getLoopbackAddress(), this.server.getPort());
		result.setSoTimeout((int) ServerTest.MAX_WAIT_MILLIS);
		return result;
	}

	// Ticks without making the time of the game go on, so that no timeout can happen here
	private void waitFor(BooleanSupplier condition) throws Exception {
		long end = System.currentTimeMillis() + ServerTest.MAX_WAIT_MILLIS;
		while(!condition.getAsBoolean()) {
			assertTrue("Waited for too long", System.currentTimeMillis() < end);
			this.server.tick(0);
			for(Client client: this.clients) {
				client.tick(0);
			}
			Thread.sleep(1);
		}
	}

// ======================================================================================================================================================

	@Test
	public void clientsJoin() throws Exception {
		for(int i = 0; i < 10; i++) {
			this.join("Player " + i);
		}
		this.waitFor(() -> this.clients.stream().allMatch(client -> client.getState() == Client.State.JOINED));

		assertEquals(10, this.server.getPlayers().size());
		HashSet<Integer> ids = new HashSet<Integer>();
		for(RemotePlayer player: this.server.getPlayers()) {
			int index = Integer.parseInt(player.getName().substring(7));
			assertEquals(this.clients.get(index).getPlayerId(), player.getId());
			assertEquals(0x123456, player.getColor());
			ids.add(player.getId());
		}
		assertEquals(10, ids.size());
	}

	@Test
	public void sameNamesGetANumber() throws Exception {
		String[] wanted = {"Bob", "bob", " Bob ", "Bob 2", "Abcdefghijklmnop", "Abcdefghijklmnop", "Abcdefghijklm op", "abcdefghijklm op"};
		String[] given = {"Bob", "bob 2", "Bob 3", "Bob 2 2", "Abcdefghijklmnop", "Abcdefghijklmn 2", "Abcdefghijklm op", "abcdefghijklm 2"};
		for(int i = 0; i < wanted.length; i++) {
			Client client = this.join(wanted[i]);
			// Also told to the player
			this.waitFor(() -> client.getPlayer(client.getPlayerId()) != null);
			assertEquals(given[i], client.getPlayer(client.getPlayerId()).getName());
		}
		// A name is free again when its player leaves
		this.clients.get(0).close();
		this.waitFor(() -> this.server.getPlayers().size() == wanted.length - 1);
		Client next = this.join("Bob");
		this.waitFor(() -> next.getPlayer(next.getPlayerId()) != null);
		assertEquals("Bob", next.getPlayer(next.getPlayerId()).getName());
	}

	@Test
	public void nothingChangesOutsideOfTheTicks() throws Exception {
		Client client = this.join("Bob");
		this.waitFor(() -> this.server.getPlayers().size() == 1);
		// The answer has the time to arrive, but only the tick of the client may use it
		Client late = new Client("127.0.0.1", this.server.getPort(), ServerTest.TIMEOUT, "Late", 0);
		Thread.sleep(200);
		assertEquals(1, this.server.getPlayers().size());
		this.server.tick(0);
		this.waitFor(() -> this.server.getPlayers().size() == 2);
		Thread.sleep(200);
		assertEquals(Client.State.CONNECTING, late.getState());
		late.tick(0);
		assertEquals(Client.State.JOINED, late.getState());
		late.close();
		this.waitFor(() -> client.getState() == Client.State.JOINED);
	}

	@Test
	public void clientThatLeavesIsRemoved() throws Exception {
		Client bob = this.join("Bob");
		Client eve = this.join("Eve");
		this.waitFor(() -> this.server.getPlayers().size() == 2);
		bob.close();
		this.waitFor(() -> this.server.getPlayers().size() == 1);
		assertEquals("Eve", this.server.getPlayers().get(0).getName());
		this.waitFor(() -> eve.getState() == Client.State.JOINED);
	}

	@Test
	public void joinCanBeCancelled() throws Exception {
		for(int i = 0; i < 20; i++) {
			this.join("Bob").close();
		}
		// Even if a request already left, nobody stays
		this.join("Eve");
		this.waitFor(() -> this.server.getPlayers().size() == 1 && this.server.getPlayers().get(0).getName().equals("Eve"));
	}

	@Test
	public void clientsKnowThatTheHostLeft() throws Exception {
		Client client = this.join("Bob");
		this.waitFor(() -> client.getState() == Client.State.JOINED);
		this.server.close();
		this.waitFor(() -> client.getState() == Client.State.DISCONNECTED);
	}

	@Test
	public void otherVersionIsToldWhy() throws Exception {
		try(Socket socket = this.openSocket()) {
			Protocol.writeFrame(new DataOutputStream(socket.getOutputStream()), new byte[] {0, 76, 65, 78, 83, 0, 0, 0, 99, 1, 2, 3});
			DataInputStream input = new DataInputStream(socket.getInputStream());
			this.waitFor(() -> {
				try {
					return input.available() >= 10;
				} catch(Exception e) {
					throw new IllegalStateException(e);
				}
			});
			JoinRefused refused = (JoinRefused) Protocol.decode(Protocol.readFrame(input));
			assertEquals(JoinRefused.Reason.OTHER_VERSION, refused.getReason());
			assertEquals(Protocol.VERSION, refused.getHostVersion());
			assertEquals(-1, input.read());
		}
		assertEquals(0, this.server.getPlayers().size());
	}

	@Test
	public void invalidNameIsRefused() throws Exception {
		Client client = this.join("<b>");
		this.waitFor(() -> client.getState() == Client.State.REFUSED);
		assertEquals(JoinRefused.Reason.INVALID_REQUEST, client.getRefusal().getReason());
	}

	@Test
	public void badDataOnlyClosesItsConnection() throws Exception {
		Client client = this.join("Bob");
		this.waitFor(() -> client.getState() == Client.State.JOINED);
		byte[][] attempts = {
			"GET / HTTP/1.1\r\n\r\n".getBytes("US-ASCII")
			,{127, -1, -1, -1}
			,{-1, -1, -1, -1}
			,{0, 0, 0, 0}
			,{0, 0, 0, 1, 99}
			// The answers of a host, sent by a client
			,{0, 0, 0, 13, 2, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1}
		};
		for(byte[] attempt: attempts) {
			try(Socket socket = this.openSocket()) {
				socket.getOutputStream().write(attempt);
				boolean[] isClosed = {false};
				Thread reader = new Thread(() -> {
					try {
						isClosed[0] = socket.getInputStream().read() == -1;
					} catch(Exception e) {
						isClosed[0] = !(e instanceof java.net.SocketTimeoutException);
					}
				});
				reader.start();
				this.waitFor(() -> !reader.isAlive());
				assertTrue(isClosed[0]);
			}
		}
		assertEquals(1, this.server.getPlayers().size());
		assertEquals(Client.State.JOINED, client.getState());
	}

	@Test
	public void silentClientIsClosed() throws Exception {
		try(Socket socket = this.openSocket()) {
			Thread.sleep(100);
			this.server.tick(0);
			this.server.tick(ServerTest.TIMEOUT - 0.1);
			assertEquals(0, socket.getInputStream().available());
			this.server.tick(0.2);
			assertEquals(-1, socket.getInputStream().read());
		}
	}

	@Test
	public void silentHostIsAFailure() throws Exception {
		try(ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			Client client = new Client("127.0.0.1", silent.getLocalPort(), ServerTest.TIMEOUT, "Bob", 0);
			client.tick(ServerTest.TIMEOUT - 0.1);
			assertEquals(Client.State.CONNECTING, client.getState());
			client.tick(0.2);
			assertEquals(Client.State.FAILED, client.getState());
		}
	}

	@Test
	public void missingHostIsAFailure() throws Exception {
		int port = 0;
		try(ServerSocket closed = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			port = closed.getLocalPort();
		}
		Client client = new Client("127.0.0.1", port, ServerTest.TIMEOUT, "Bob", 0);
		this.clients.add(client);
		this.waitFor(() -> client.getState() == Client.State.FAILED);
	}

	@Test
	public void messagesArriveCompleteAndInOrder() throws Exception {
		try(ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			Connection from = new Connection("127.0.0.1", listener.getLocalPort(), 1000);
			Connection to = new Connection(listener.accept());
			int nbReceived = 0;
			int nbSent = 0;
			long end = System.currentTimeMillis() + ServerTest.MAX_WAIT_MILLIS;
			while(nbReceived < 50000) {
				assertTrue("Only " + nbReceived, System.currentTimeMillis() < end);
				for(int i = 0; i < 500 && nbSent < 50000 && nbSent - nbReceived < 5000; i++) {
					from.send(new JoinAccepted(nbSent++, 0));
				}
				if(nbSent == 50000) {
					// What is waiting must still arrive
					from.end();
				}
				Message message = null;
				while((message = to.poll()) != null) {
					assertEquals(nbReceived++, ((JoinAccepted) message).getPlayerId());
				}
			}
			to.close();
			from.close();
		}
	}

	@Test
	public void slowConnectionNeverBlocksTheGame() throws Exception {
		try(ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			Connection connection = new Connection("127.0.0.1", listener.getLocalPort(), 1000);
			// Accepts, then never reads
			try(Socket stuck = listener.accept()) {
				String bigName = new String(new char[60000]).replace('\0', 'a');
				Message message = new JoinRequest(bigName, 0);
				long worst = 0;
				for(int i = 0; i < 30000 && !connection.isClosed(); i++) {
					long start = System.nanoTime();
					connection.send(message);
					worst = Math.max(worst, System.nanoTime() - start);
				}
				assertTrue(connection.isClosed());
				assertFalse("Waited " + worst / 1000000 + " ms", worst > 500 * 1000000L);
			}
		}
	}
}
