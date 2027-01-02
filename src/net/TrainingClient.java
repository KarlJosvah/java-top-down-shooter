package net;

import java.util.List;
import java.util.ArrayDeque;
import java.util.Collection;

import config.MatchConfig;

import game.Score;
import game.Match;
import game.MapFile;
import game.Snapshot;
import game.Explosion;
import game.MatchView;
import game.MatchEvent;
import game.PlayerInput;
import game.DamageNumber;
import game.EquipmentItem;
import game.DestructibleState;

// The training ground: the match is here, and nothing goes through the network
public class TrainingClient implements MatchClient {
	private static final int PLAYER_ID = 1;

	private final Match match;
	private final MatchView view;
	private final PlayerInfo player;
	private int lastInput = 0;
	private final ArrayDeque<PlayerEvent> events = new ArrayDeque<PlayerEvent>();

	// color: 0xRRGGBB
	public TrainingClient(MatchConfig config, MapFile map, long seed, String name, int color) {
		this.player = new PlayerInfo(TrainingClient.PLAYER_ID, name, color);
		this.match = Match.createTraining(config, map, seed);
		this.match.addPlayer(TrainingClient.PLAYER_ID);
		this.view = new MatchView(TrainingClient.PLAYER_ID, config, this.match.getMap());
		this.showMatch(null);
	}

// ======================================================================================================================================================

	// Everything happens in play
	@Override
	public void tick(double elapsedSecond) {
	}

	@Override
	public void play(PlayerInput input) {
		this.view.tick(input);
		this.match.tickPlayer(TrainingClient.PLAYER_ID, ++this.lastInput, input);
		this.match.tick();
		this.tellEvents();
		this.showMatch(input);
	}

	// Nobody is removed here
	@Override
	public void setActive() {
	}

	@Override
	public void resetStats(boolean isForAll) {
		if(this.match.resetScores()) {
			this.events.add(new PlayerEvent(PlayerEvent.Type.RESET, this.player));
		}
	}

	// The player has it after the next tick
	@Override
	public void take(EquipmentItem item, int slot) {
		this.match.take(TrainingClient.PLAYER_ID, item, slot);
	}

	// Like the packets of a host, but without any delay
	private void showMatch(PlayerInput input) {
		Snapshot snapshot = this.match.createSnapshot(TrainingClient.PLAYER_ID, this.lastInput, input);
		this.view.addSnapshot(snapshot);
		this.view.addProjectiles(snapshot.getTick(), snapshot.getProjectiles());
		this.view.addFlights(snapshot.getTick(), snapshot.getFlights());
		this.view.setGroundItems(snapshot.getGroundItems());
		this.view.setTargets(this.match.createTargetStates(TrainingClient.PLAYER_ID));
	}

	private void tellEvents() {
		MatchEvent event = null;
		while((event = this.match.pollEvent()) != null) {
			boolean isKill = event.type == MatchEvent.Type.KILLED;
			this.events.add(isKill ? new PlayerEvent(this.player, null, event.weapon, true) : new PlayerEvent(PlayerEvent.Type.RESPAWNED, this.player));
		}
		Explosion explosion = null;
		while((explosion = this.match.pollExplosion()) != null) {
			if(this.match.isTold(TrainingClient.PLAYER_ID, explosion)) {
				this.view.addExplosion(explosion);
			}
		}
		DamageNumber damage = null;
		while((damage = this.match.pollDamage()) != null) {
			this.view.addDamage(damage);
		}
		this.match.takeNoises(TrainingClient.PLAYER_ID).forEach(this.view::addNoise);
		DestructibleState destructible = null;
		while((destructible = this.match.pollDestructibleChange()) != null) {
			this.view.setDestructible(destructible);
		}
	}

// ======================================================================================================================================================

	@Override
	public Client.State getState() {
		return Client.State.JOINED;
	}

	@Override
	public boolean isTraining() {
		return true;
	}

	@Override
	public MatchView getMatch() {
		return this.view;
	}

	@Override
	public int getPlayerId() {
		return TrainingClient.PLAYER_ID;
	}

	@Override
	public PlayerInfo getPlayer(int id) {
		return id == TrainingClient.PLAYER_ID ? this.player : null;
	}

	@Override
	public Collection<PlayerInfo> getPlayers() {
		return List.of(this.player);
	}

	@Override
	public PlayerEvent pollEvent() {
		return this.events.poll();
	}

	@Override
	public Score getScore(int id) {
		return this.match.getScores().getOrDefault(id, Score.ZERO);
	}

	@Override
	public int getPing(int id) {
		return -1;
	}

	@Override
	public double getTimeLeft() {
		return Double.POSITIVE_INFINITY;
	}

	@Override
	public int getKillGoal() {
		return ServerSettings.NO_GOAL;
	}

	@Override
	public double getAfkSecondsLeft() {
		return -1;
	}

	@Override
	public MatchEnd.Reason getEndReason() {
		return null;
	}

	@Override
	public void close() {
	}
}
