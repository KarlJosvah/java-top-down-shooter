package net;

import java.io.IOException;

import java.net.Socket;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.BindException;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;

import java.util.List;
import java.util.Random;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Logger;

import tools.Log;

import config.PlayerConfig;

// Host side: accepts the clients and talks to them. Only one thread waits for new connections,
// everything else happens in tick, called by the game loop.
public class Server {
	private static final Logger LOGGER = Log.get(Server.class);

	// Connections that did not ask to join yet
	private static final int MAX_GUESTS = 50;

	// Several servers can run on the same computer, on ports that follow each other
	static final int NB_PORTS = 10;

	private static class Guest {
		private final Connection connection;
		private double waitedSecond = 0;

		private Guest(Connection connection) {
			this.connection = connection;
		}
	}

	private final ServerSettings settings;
	private final int playerLimit;
	private final long id = new Random().nextLong();
	private final ServerSocket serverSocket;
	private final Announcer announcer;
	private final double timeoutSecond;
	private final ConcurrentLinkedQueue<Socket> newSockets = new ConcurrentLinkedQueue<Socket>();

	private final List<Guest> guests = new ArrayList<Guest>();
	private final List<RemotePlayer> players = new ArrayList<RemotePlayer>();
	private int nextPlayerId = 1;

	// address: null to accept the other computers. port: the first one to try.
	public Server(InetAddress address, int port, double timeoutSecond, ServerSettings settings, int playerLimit) throws IOException {
		this.timeoutSecond = timeoutSecond;
		this.settings = settings;
		this.playerLimit = playerLimit;
		ServerSocket tcpSocket = null;
		DatagramSocket udpSocket = null;
		for(int i = 0; udpSocket == null; i++) {
			try {
				// The same number for both: TCP for the players, UDP to be found
				tcpSocket = new ServerSocket(port + i, Server.MAX_GUESTS, address);
				udpSocket = new DatagramSocket(new InetSocketAddress(address, port + i));
			} catch(BindException e) {
				if(tcpSocket != null) {
					tcpSocket.close();
				}
				if(i == Server.NB_PORTS - 1) {
					throw e;
				}
			}
		}
		this.serverSocket = tcpSocket;
		this.announcer = new Announcer(udpSocket, this.createInfo());
		Thread acceptThread = new Thread(this::acceptClients, "net-accept");
		acceptThread.setDaemon(true);
		acceptThread.start();
		LOGGER.info("Server open on the port " + this.getPort());
	}

	private ServerInfo createInfo() {
		return new ServerInfo(Protocol.VERSION, this.id, this.getPort(), this.players.size(), this.playerLimit, this.settings);
	}

	private void acceptClients() {
		while(!this.serverSocket.isClosed()) {
			try {
				this.newSockets.add(this.serverSocket.accept());
			} catch(IOException e) {
				if(this.serverSocket.isClosed()) {
					return;
				}
				LOGGER.warning("Could not accept a client: " + e);
				try {
					// If it goes on, do not fill the log
					Thread.sleep(1000);
				} catch(InterruptedException interrupted) {
					return;
				}
			}
		}
	}

// ======================================================================================================================================================

	public void tick(double elapsedSecond) {
		Socket socket = null;
		while((socket = this.newSockets.poll()) != null) {
			Connection connection = new Connection(socket);
			if(this.guests.size() >= Server.MAX_GUESTS) {
				connection.close();
				continue;
			}
			this.guests.add(new Guest(connection));
		}
		int nbPlayers = this.players.size();
		this.tickGuests(elapsedSecond);
		this.tickPlayers();
		if(this.players.size() != nbPlayers) {
			this.announcer.setInfo(this.createInfo());
		}
	}

	private void tickGuests(double elapsedSecond) {
		Iterator<Guest> iterator = this.guests.iterator();
		while(iterator.hasNext()) {
			Guest guest = iterator.next();
			boolean isClosed = guest.connection.isClosed();
			Message message = guest.connection.poll();
			guest.waitedSecond += elapsedSecond;
			if(message != null) {
				iterator.remove();
				this.answer(guest.connection, message);
			} else if(isClosed || guest.waitedSecond > this.timeoutSecond) {
				iterator.remove();
				guest.connection.close();
			}
		}
	}

	private void answer(Connection connection, Message message) {
		if(!(message instanceof JoinRequest)) {
			connection.close();
			return;
		}
		JoinRequest request = (JoinRequest) message;
		// TODO Phase 2: also refuse when the server is full or the name is taken
		if(request.getVersion() != Protocol.VERSION) {
			this.refuse(connection, JoinRefused.Reason.OTHER_VERSION);
		} else if(!PlayerConfig.isValidName(request.getName())) {
			this.refuse(connection, JoinRefused.Reason.INVALID_REQUEST);
		} else {
			RemotePlayer player = new RemotePlayer(this.nextPlayerId++, request.getName(), request.getColor(), connection);
			this.players.add(player);
			connection.send(new JoinAccepted(player.getId()));
			LOGGER.info(player.getName() + " joined from " + connection);
		}
	}

	private void refuse(Connection connection, JoinRefused.Reason reason) {
		LOGGER.info("Refused " + connection + ": " + reason);
		connection.send(new JoinRefused(reason));
		connection.end();
	}

	private void tickPlayers() {
		Iterator<RemotePlayer> iterator = this.players.iterator();
		while(iterator.hasNext()) {
			RemotePlayer player = iterator.next();
			// Read before the messages: the last ones can arrive just before it closes
			boolean isClosed = player.getConnection().isClosed();
			Message message = null;
			while((message = player.getConnection().poll()) != null) {
				// TODO Phase 2: the inputs of the player. For now, nothing is expected here.
				LOGGER.warning("Unexpected " + message.getType() + " from " + player.getName());
				player.getConnection().close();
				isClosed = true;
			}
			if(isClosed) {
				iterator.remove();
				LOGGER.info(player.getName() + " left");
			}
		}
	}

// ======================================================================================================================================================

	public ServerSettings getSettings() {
		return this.settings;
	}

	public int getPort() {
		return this.serverSocket.getLocalPort();
	}

	public List<RemotePlayer> getPlayers() {
		return Collections.unmodifiableList(this.players);
	}

	// Does not wait: what is already sent still leaves in the background
	public void close() {
		this.announcer.close();
		try {
			this.serverSocket.close();
		} catch(IOException e) {
			LOGGER.warning("Could not close the server: " + e);
		}
		Socket socket = null;
		while((socket = this.newSockets.poll()) != null) {
			new Connection(socket).close();
		}
		for(Guest guest: this.guests) {
			guest.connection.close();
		}
		for(RemotePlayer player: this.players) {
			player.getConnection().end();
		}
		this.guests.clear();
		this.players.clear();
	}
}
