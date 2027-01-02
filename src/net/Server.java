package net;

import java.io.IOException;

import java.security.SecureRandom;

import java.net.Socket;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.BindException;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Logger;

import tools.Log;

import config.MatchConfig;
import config.PlayerConfig;

import game.Match;
import game.Noise;
import game.GridMap;
import game.Snapshot;
import game.Explosion;
import game.MatchEvent;
import game.DamageNumber;
import game.PlayerInput;
import game.DestructibleState;

// Host side: accepts the clients and talks to them. Only one thread waits for new connections,
// everything else happens in tick, called by the game loop.
public class Server {
	private static final Logger LOGGER = Log.get(Server.class);

	// Connections that did not ask to join yet
	private static final int MAX_GUESTS = 50;
	private static final double PING_INTERVAL_SECOND = 1;
	private static final double SCORE_INTERVAL_SECOND = 0.2;
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;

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
	private final HostPackets packets;
	private final double timeoutSecond;
	private final ConcurrentLinkedQueue<Socket> newSockets = new ConcurrentLinkedQueue<Socket>();

	private final List<Guest> guests = new ArrayList<Guest>();
	private final List<RemotePlayer> players = new ArrayList<RemotePlayer>();
	private int nextPlayerId = 1;
	// 0 if it is not known yet
	private int hostId = 0;
	private final SecureRandom keyRandom = new SecureRandom();

	// Null before the start
	private Match match = null;
	private boolean isMatchOver = false;
	private double snapshotProgress = 0;
	private double pingSecond = 0;
	private double scoreSecond = 0;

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
		this.packets = new HostPackets(udpSocket, this.createInfo());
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

	// Does nothing after the end of the match: only close is left to call
	public void tick(double elapsedSecond) {
		if(this.isMatchOver) {
			return;
		}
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
		if(this.match != null) {
			this.tickMatch(elapsedSecond);
		}
		if(this.players.size() != nbPlayers) {
			this.packets.setInfo(this.createInfo());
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
		if(request.getVersion() != Protocol.VERSION) {
			this.refuse(connection, JoinRefused.Reason.OTHER_VERSION);
		} else if(!PlayerConfig.isValidName(request.getName())) {
			this.refuse(connection, JoinRefused.Reason.INVALID_REQUEST);
		} else if(this.players.size() >= this.playerLimit) {
			this.refuse(connection, JoinRefused.Reason.SERVER_FULL);
		} else {
			RemotePlayer player = new RemotePlayer(this.nextPlayerId++, this.createFreeName(request.getName()), request.getColor(), connection, this.keyRandom.nextLong());
			connection.send(new JoinAccepted(player.getId(), player.getKey()));
			connection.send(this.createInfo());
			for(RemotePlayer other: this.players) {
				connection.send(other.createInfo());
			}
			this.players.add(player);
			this.sendToAll(player.createInfo());
			if(this.match != null) {
				this.match.addPlayer(player.getId());
				connection.send(new MatchStart(this.match.getConfig(), this.match.getMap(), this.getDurationSecond()));
			}
			LOGGER.info(player.getName() + " joined from " + connection);
		}
	}

	// Two players never have the same name: the second Bob becomes Bob 2
	private String createFreeName(String wantedName) {
		String name = wantedName.trim();
		String result = name;
		for(int number = 2; this.isNameTaken(result); number++) {
			String end = " " + number;
			int length = Math.min(name.length(), PlayerConfig.MAX_NAME_LENGTH - end.length());
			result = name.substring(0, length).trim() + end;
		}
		return result;
	}

	private boolean isNameTaken(String name) {
		for(RemotePlayer player: this.players) {
			if(player.getName().equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	private void sendToAll(Message message) {
		for(RemotePlayer player: this.players) {
			player.getConnection().send(message);
		}
	}

	private void refuse(Connection connection, JoinRefused.Reason reason) {
		LOGGER.info("Refused " + connection + ": " + reason);
		connection.send(new JoinRefused(reason));
		connection.end();
	}

	private void tickPlayers() {
		List<RemotePlayer> gone = new ArrayList<RemotePlayer>();
		Iterator<RemotePlayer> iterator = this.players.iterator();
		while(iterator.hasNext()) {
			RemotePlayer player = iterator.next();
			// Read before the messages: the last ones can arrive just before it closes
			boolean isClosed = player.getConnection().isClosed();
			Message message = null;
			while((message = player.getConnection().poll()) != null) {
				if(message instanceof ResetScores && this.match != null) {
					this.resetScores(player.getId(), ((ResetScores) message).getPlayerId() == ResetScores.ALL);
					continue;
				}
				// The inputs come on UDP: nothing else is expected here
				LOGGER.warning("Unexpected " + message.getType() + " from " + player.getName());
				player.getConnection().close();
				isClosed = true;
			}
			if(isClosed) {
				iterator.remove();
				gone.add(player);
			}
		}
		gone.forEach(player -> this.forget(player, false));
	}

	// The player is not in the list anymore. isRemoved: see PlayerLeft
	private void forget(RemotePlayer player, boolean isRemoved) {
		LOGGER.info(player.getName() + (isRemoved ? " was removed: it did nothing" : " left"));
		this.sendToAll(new PlayerLeft(player.getId(), isRemoved));
		if(this.match != null) {
			this.match.removePlayer(player.getId());
		}
	}

	// Everyone can do it for themselves, only the host for everyone. Nothing is told if nothing changes.
	private void resetScores(int playerId, boolean isForAll) {
		if(playerId != this.hostId && (isForAll || !this.match.getConfig().playersCanResetStats.get())) {
			return;
		}
		if(isForAll ? this.match.resetScores() : this.match.resetScore(playerId)) {
			this.sendEvents(0);
			this.sendToAll(new ResetScores(isForAll ? ResetScores.ALL : playerId));
			this.sendToAll(new ScoreList(this.match.getScores()));
		}
	}

	// Those who do nothing are warned, then removed. Never the host: the match would end.
	private void tickAfk(double elapsedSecond) {
		double delay = this.match.getConfig().afkDelay.get() * 60;
		List<RemotePlayer> removed = new ArrayList<RemotePlayer>();
		for(RemotePlayer player: this.players) {
			double secondsLeft = delay - player.addIdle(elapsedSecond);
			if(delay == 0 || player.getId() == this.hostId) {
				continue;
			}
			player.warn(secondsLeft <= this.match.getConfig().afkWarning.get(), Math.max(0, secondsLeft));
			if(secondsLeft <= 0) {
				removed.add(player);
			}
		}
		for(RemotePlayer player: removed) {
			player.getConnection().send(new ScoreList(this.match.getScores()));
			player.getConnection().send(new MatchEnd(MatchEnd.Reason.AFK));
			player.getConnection().end();
			this.players.remove(player);
			this.forget(player, true);
		}
	}

// ======================================================================================================================================================

	// Everyone here enters the match, and also those who join later. Does nothing if it is already started.
	public void start(MatchConfig config, long seed) {
		if(this.match != null) {
			return;
		}
		this.match = new Match(config, this.settings.getMapSize(), seed);
		GridMap map = this.match.getMap();
		LOGGER.info("Match started: map of " + map.getWidth() + " x " + map.getHeight() + " tiles, seed " + seed);
		for(RemotePlayer player: this.players) {
			this.match.addPlayer(player.getId());
		}
		this.sendToAll(new MatchStart(config, map, this.getDurationSecond()));
	}

	// 0 if there is no limit
	private int getDurationSecond() {
		return this.settings.getDurationMinutes() * 60;
	}

	private void endMatch(MatchEnd.Reason reason) {
		LOGGER.info("Match over: " + reason);
		this.isMatchOver = true;
		this.sendToAll(new ScoreList(this.match.getScores()));
		this.sendToAll(new MatchEnd(reason));
	}

	private void handlePacket(HostPackets.Received received) {
		for(RemotePlayer player: this.players) {
			if(received.message instanceof InputMessage && ((InputMessage) received.message).getKey() == player.getKey()) {
				player.receive((InputMessage) received.message, received.from);
			} else if(received.message instanceof Pong && ((Pong) received.message).getKey() == player.getKey()) {
				player.receive((Pong) received.message, received.nanoTime);
			}
		}
	}

	// Tells the last pings to everyone, and measures the next ones
	private void tickPings(double elapsedSecond) {
		this.pingSecond += elapsedSecond;
		if(this.pingSecond < Server.PING_INTERVAL_SECOND) {
			return;
		}
		this.pingSecond = 0;
		Map<Integer, Integer> pings = new LinkedHashMap<Integer, Integer>();
		for(RemotePlayer player: this.players) {
			if(player.getPing() >= 0) {
				pings.put(player.getId(), player.getPing());
			}
			if(player.getPacketAddress() != null) {
				this.packets.send(player.createPing(), player.getPacketAddress());
			}
		}
		this.sendToAll(new PingList(pings));
	}

	// A kill is told at once with its score. The damage changes more often, so it can wait a bit.
	private void sendEvents(double elapsedSecond) {
		this.scoreSecond += elapsedSecond;
		MatchEvent event = null;
		while((event = this.match.pollEvent()) != null) {
			if(event.type == MatchEvent.Type.KILLED) {
				this.sendToAll(new PlayerKilled(event.playerId, event.killerId, event.weapon));
				this.scoreSecond = Server.SCORE_INTERVAL_SECOND;
			} else {
				this.sendToAll(new PlayerRespawned(event.playerId));
			}
		}
		Explosion explosion = null;
		while((explosion = this.match.pollExplosion()) != null) {
			for(RemotePlayer player: this.players) {
				if(this.match.isTold(player.getId(), explosion)) {
					player.getConnection().send(new ExplosionMessage(explosion));
				}
			}
		}
		DamageNumber damage = null;
		while((damage = this.match.pollDamage()) != null) {
			for(RemotePlayer player: this.players) {
				if(player.getId() == damage.attackerId) {
					player.getConnection().send(new DamageMessage(damage));
				}
			}
		}
		for(RemotePlayer player: this.players) {
			for(Noise noise: this.match.takeNoises(player.getId())) {
				player.getConnection().send(new NoiseMessage(noise));
			}
		}
		DestructibleState destructible = null;
		while((destructible = this.match.pollDestructibleChange()) != null) {
			this.sendToAll(new DestructibleChange(destructible));
		}
		if(this.scoreSecond >= Server.SCORE_INTERVAL_SECOND && this.match.takeScoreChange()) {
			this.scoreSecond = 0;
			this.sendToAll(new ScoreList(this.match.getScores()));
		}
	}

	private boolean isGoalReached() {
		int goal = this.settings.getKillGoal();
		return goal != ServerSettings.NO_GOAL && this.match.getScores().values().stream().anyMatch(score -> score.kills >= goal);
	}

	private void tickMatch(double elapsedSecond) {
		HostPackets.Received received = null;
		while((received = this.packets.poll()) != null) {
			this.handlePacket(received);
		}

		for(RemotePlayer player: this.players) {
			int inputNumber = player.getInputs().getLastInput() + 1;
			for(PlayerInput playerInput: player.getInputs().take()) {
				this.match.tickPlayer(player.getId(), inputNumber++, playerInput);
			}
			if(player.addSilence(elapsedSecond) > this.timeoutSecond) {
				// Removed at the next tick
				LOGGER.info(player.getName() + " does not answer anymore");
				player.getConnection().close();
			}
		}
		this.match.tick();
		this.sendEvents(elapsedSecond);
		if(this.isGoalReached()) {
			this.endMatch(MatchEnd.Reason.GOAL_REACHED);
			return;
		}
		if(this.getDurationSecond() > 0 && this.match.getElapsedSecond() >= this.getDurationSecond() - Server.EPSILON) {
			this.endMatch(MatchEnd.Reason.TIME_UP);
			return;
		}
		this.tickAfk(elapsedSecond);
		this.tickPings(elapsedSecond);

		this.snapshotProgress += Match.TICK_SECOND * this.match.getConfig().snapshotRate.get();
		if(this.snapshotProgress >= 1 - Server.EPSILON) {
			this.snapshotProgress -= 1;
			for(RemotePlayer player: this.players) {
				if(player.getPacketAddress() != null) {
					Snapshot snapshot = this.match.createSnapshot(player.getId(), player.getInputs().getLastInput(), player.getInputs().getNewest());
					this.packets.send(new SnapshotMessage(snapshot), player.getPacketAddress());
					this.packets.send(new ProjectileList(snapshot.getTick(), snapshot.getProjectiles()), player.getPacketAddress());
					if(!snapshot.getFlights().isEmpty()) {
						this.packets.send(new FlightList(snapshot.getTick(), snapshot.getFlights()), player.getPacketAddress());
					}
					player.sendGroundItems(snapshot.getGroundItems());
				}
			}
		}
	}

// ======================================================================================================================================================

	// The player of this computer: it has more rights than the others. 0 if it has not joined yet
	public void setHostId(int playerId) {
		this.hostId = playerId;
	}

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
		if(this.match != null && !this.isMatchOver) {
			this.endMatch(MatchEnd.Reason.HOST_QUIT);
		}
		this.packets.close();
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
