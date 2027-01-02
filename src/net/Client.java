package net;

import java.io.IOException;

import java.util.Map;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import tools.Log;

import game.Score;
import game.Snapshot;
import game.MatchView;
import game.PlayerInput;
import game.EquipmentItem;

// Client side: joins a host and talks to it. Everything happens in tick, called by the game loop.
public class Client implements MatchClient {
	private static final Logger LOGGER = Log.get(Client.class);

	public enum State {
		CONNECTING,
		JOINED,
		// The host answered no: see getRefusal
		REFUSED,
		// The host did not answer, or is not this game
		FAILED,
		// The host ended the match: see getEndReason
		ENDED,
		// The connection was lost after joining
		DISCONNECTED
	}

	private final Connection connection;
	private final int port;
	private final double timeoutSecond;

	private State state = State.CONNECTING;
	private double waitedSecond = 0;
	private int playerId = 0;
	private long key = 0;
	private JoinRefused refusal = null;
	private MatchEnd.Reason endReason = null;
	// By player id
	private final Map<Integer, PlayerInfo> players = new LinkedHashMap<Integer, PlayerInfo>();

	// Null before the start
	private MatchView match = null;
	private int durationSecond = 0;
	private ClientPackets packets = null;
	private double silentSecond = 0;
	private Map<Integer, Integer> pings = Map.of();
	private Map<Integer, Score> scores = Map.of();
	private final ArrayDeque<PlayerEvent> events = new ArrayDeque<PlayerEvent>();
	// Null until the host tells it, just after joining
	private ServerInfo serverInfo = null;
	private boolean isActive = false;
	// Before the host removes this player because it does nothing, or negative
	private double afkSecondsLeft = -1;

	// color: 0xRRGGBB
	public Client(String host, int port, double timeoutSecond, String name, int color) {
		this.port = port;
		this.timeoutSecond = timeoutSecond;
		this.connection = new Connection(host, port, Math.max(1, (int) (timeoutSecond * 1000)));
		this.connection.send(new JoinRequest(name, color));
	}

// ======================================================================================================================================================

	@Override
	public void tick(double elapsedSecond) {
		if(this.state != State.CONNECTING && this.state != State.JOINED) {
			return;
		}
		// Read before the messages: the last ones can arrive just before it closes
		boolean isClosed = this.connection.isClosed();
		Message message = null;
		while((message = this.connection.poll()) != null) {
			this.handle(message);
		}
		if(this.state == State.CONNECTING) {
			this.waitedSecond += elapsedSecond;
			if(isClosed || this.waitedSecond > this.timeoutSecond) {
				this.stop(State.FAILED);
			}
		} else if(this.state == State.JOINED && isClosed) {
			this.stop(State.DISCONNECTED);
		} else if(this.match != null) {
			this.receiveSnapshots(elapsedSecond);
		}
	}

	private void receiveSnapshots(double elapsedSecond) {
		this.silentSecond += elapsedSecond;
		// The host decides when it is over
		this.afkSecondsLeft = this.afkSecondsLeft < 0 ? -1 : Math.max(0, this.afkSecondsLeft - elapsedSecond);
		Snapshot snapshot = null;
		while((snapshot = this.packets.poll()) != null) {
			this.match.addSnapshot(snapshot);
			this.silentSecond = 0;
		}
		ProjectileList projectiles = null;
		while((projectiles = this.packets.pollProjectiles()) != null) {
			this.match.addProjectiles(projectiles.getTick(), projectiles.getProjectiles());
		}
		FlightList flights = null;
		while((flights = this.packets.pollFlights()) != null) {
			this.match.addFlights(flights.getTick(), flights.getFlights());
		}
		// A lost network does not close the connection
		if(this.silentSecond > this.timeoutSecond) {
			LOGGER.info("The host does not answer anymore");
			this.stop(State.DISCONNECTED);
		}
	}

	private void handle(Message message) {
		if(this.state == State.CONNECTING && message instanceof JoinAccepted) {
			this.playerId = ((JoinAccepted) message).getPlayerId();
			this.key = ((JoinAccepted) message).getKey();
			this.state = State.JOINED;
		} else if(this.state == State.CONNECTING && message instanceof JoinRefused) {
			this.refusal = (JoinRefused) message;
			this.stop(State.REFUSED);
		} else if(this.state == State.CONNECTING) {
			this.stop(State.FAILED);
		} else if(this.state == State.JOINED) {
			this.handleJoined(message);
		}
	}

	private void handleJoined(Message message) {
		if(message instanceof PlayerInfo) {
			this.players.put(((PlayerInfo) message).getId(), (PlayerInfo) message);
			this.addEvent(PlayerEvent.Type.JOINED, (PlayerInfo) message);
		} else if(message instanceof ServerInfo) {
			this.serverInfo = (ServerInfo) message;
		} else if(message instanceof PlayerLeft) {
			PlayerInfo player = this.players.remove(((PlayerLeft) message).getId());
			this.addEvent(((PlayerLeft) message).isRemoved() ? PlayerEvent.Type.REMOVED : PlayerEvent.Type.LEFT, player);
		} else if(message instanceof PingList) {
			this.pings = ((PingList) message).getPings();
		} else if(message instanceof ScoreList) {
			this.scores = ((ScoreList) message).getScores();
		} else if(message instanceof PlayerKilled) {
			this.addKill((PlayerKilled) message);
		} else if(message instanceof PlayerRespawned) {
			this.addEvent(PlayerEvent.Type.RESPAWNED, this.players.get(((PlayerRespawned) message).getId()));
		} else if(message instanceof ResetScores && ((ResetScores) message).getPlayerId() == ResetScores.ALL) {
			this.events.add(new PlayerEvent(PlayerEvent.Type.RESET, null));
		} else if(message instanceof ResetScores) {
			this.addEvent(PlayerEvent.Type.RESET, this.players.get(((ResetScores) message).getPlayerId()));
		} else if(message instanceof AfkWarning) {
			this.afkSecondsLeft = ((AfkWarning) message).getSecondsLeft();
		} else if(message instanceof DestructibleChange && this.match != null && this.match.setDestructible(((DestructibleChange) message).getState())) {
			// Nothing more to do
			return;
		} else if(message instanceof GroundItemList && this.match != null) {
			this.match.setGroundItems(((GroundItemList) message).getItems());
		} else if(message instanceof ExplosionMessage && this.match != null) {
			this.match.addExplosion(((ExplosionMessage) message).getExplosion());
		} else if(message instanceof DamageMessage && this.match != null) {
			this.match.addDamage(((DamageMessage) message).getNumber());
		} else if(message instanceof NoiseMessage && this.match != null) {
			this.match.addNoise(((NoiseMessage) message).getNoise());
		} else if(message instanceof MatchEnd && this.match != null) {
			this.endReason = ((MatchEnd) message).getReason();
			this.stop(State.ENDED);
		} else if(message instanceof MatchStart && this.match == null) {
			try {
				this.durationSecond = ((MatchStart) message).getDurationSecond();
				this.packets = new ClientPackets(this.connection.getAddress(), this.port, this.key);
				this.match = new MatchView(this.playerId, ((MatchStart) message).getConfig(), ((MatchStart) message).getMap());
			} catch(IOException e) {
				LOGGER.log(Level.WARNING, "Could not enter the match", e);
				this.stop(State.DISCONNECTED);
			}
		} else {
			LOGGER.warning("Unexpected " + message.getType() + " from the host");
			this.stop(State.DISCONNECTED);
		}
	}

	// Only during the match: those who are already here are told before it
	private void addEvent(PlayerEvent.Type type, PlayerInfo player) {
		if(this.match != null && player != null) {
			this.events.add(new PlayerEvent(type, player));
		}
	}

	private void addKill(PlayerKilled kill) {
		PlayerInfo player = this.players.get(kill.getId());
		boolean isOwnKill = kill.getKillerId() == kill.getId();
		if(this.match != null && player != null) {
			this.events.add(new PlayerEvent(player, isOwnKill ? null : this.players.get(kill.getKillerId()), kill.getWeapon(), isOwnKill));
		}
	}

	// Moves the own player at once, and tells the host. Called once per tick, does nothing without a match.
	@Override
	public void play(PlayerInput input) {
		if(this.state == State.JOINED && this.match != null) {
			this.match.tick(input);
			// Also before the first snapshot: it tells the host where to send them
			this.packets.send(new InputMessage(this.key, this.match.getFirstPendingInput(), this.match.getPendingInputs(), this.isActive || !input.isIdle()));
			this.isActive = false;
		}
	}

	@Override
	public void setActive() {
		this.isActive = true;
	}

	@Override
	public void resetStats(boolean isForAll) {
		if(this.state == State.JOINED && this.match != null) {
			this.connection.send(new ResetScores(isForAll ? ResetScores.ALL : this.playerId));
		}
	}

	// There is no equipment area on a server
	@Override
	public void take(EquipmentItem item, int slot) {
	}

	private void stop(State newState) {
		this.state = newState;
		this.connection.close();
		this.closePackets();
	}

	private void closePackets() {
		if(this.packets != null) {
			this.packets.close();
		}
	}

// ======================================================================================================================================================

	@Override
	public State getState() {
		return this.state;
	}

	@Override
	public boolean isTraining() {
		return false;
	}

	// Given by the host once joined
	@Override
	public int getPlayerId() {
		return this.playerId;
	}

	// The own one too. Null if this player is not here, or not known yet.
	@Override
	public PlayerInfo getPlayer(int id) {
		return this.players.get(id);
	}

	// The own one too, in the order they joined. After the match, those who were there at the end
	@Override
	public Collection<PlayerInfo> getPlayers() {
		return Collections.unmodifiableCollection(this.players.values());
	}

	// In milliseconds, there and back between this player and the host. -1 if it is not known yet
	@Override
	public int getPing(int id) {
		return this.pings.getOrDefault(id, -1);
	}

	// Zero if it is not known yet
	@Override
	public Score getScore(int id) {
		return this.scores.getOrDefault(id, Score.ZERO);
	}

	// Next event of the match that was not read yet, or null
	@Override
	public PlayerEvent pollEvent() {
		return this.events.poll();
	}

	// Null until the host starts
	@Override
	public MatchView getMatch() {
		return this.match;
	}

	// Of the server, or null until the host tells it. Its number of players is the one of when this player joined.
	public ServerInfo getServerInfo() {
		return this.serverInfo;
	}

	@Override
	public int getKillGoal() {
		return this.serverInfo == null ? ServerSettings.NO_GOAL : this.serverInfo.getSettings().getKillGoal();
	}

	@Override
	public double getAfkSecondsLeft() {
		return this.afkSecondsLeft;
	}

	@Override
	public double getTimeLeft() {
		if(this.durationSecond == 0 && this.match != null) {
			return Double.POSITIVE_INFINITY;
		}
		return this.match == null ? this.durationSecond : Math.max(0, this.durationSecond - this.match.getElapsedSecond());
	}

	// Null if the host did not end the match
	@Override
	public MatchEnd.Reason getEndReason() {
		return this.endReason;
	}

	// Null if not refused
	public JoinRefused getRefusal() {
		return this.refusal;
	}

	@Override
	public void close() {
		this.closePackets();
		if(this.state == State.CONNECTING) {
			// Do not join just to leave
			this.connection.close();
		} else {
			this.connection.end();
		}
	}
}
