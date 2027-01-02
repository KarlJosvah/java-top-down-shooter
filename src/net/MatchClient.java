package net;

import java.util.Collection;

import game.Score;
import game.MatchView;
import game.PlayerInput;
import game.EquipmentItem;

// What the screens need to play, on a server or alone
public interface MatchClient {
	// Called once per tick, before play
	void tick(double elapsedSecond);

	// Moves the own player. Called once per tick
	void play(PlayerInput input);

	// The player did something that is not in its inputs, like turning or using a menu. Else the host removes it after a while.
	void setActive();

	// Asks for the own kills, deaths and damage to go back to 0. isForAll: those of everyone, only for the host
	void resetStats(boolean isForAll);

	// In the equipment area of the training ground only. slot: see EquipmentItem
	void take(EquipmentItem item, int slot);

	// JOINED while the match can go on
	Client.State getState();

	// True for the training ground: no other players, no time limit and no results
	boolean isTraining();

	// Null before the start
	MatchView getMatch();

	int getPlayerId();

	// The own one too. Null if this player is not here, or not known yet.
	PlayerInfo getPlayer(int id);

	// The own one too, in the order they joined
	Collection<PlayerInfo> getPlayers();

	// Next event of the match that was not read yet, or null
	PlayerEvent pollEvent();

	// Zero if it is not known yet
	Score getScore(int id);

	// In milliseconds, there and back between this player and the host. -1 if it is not known
	int getPing(int id);

	// Seconds before the end of the match, infinite without a limit
	double getTimeLeft();

	// Number of kills that ends the match, or ServerSettings.NO_GOAL
	int getKillGoal();

	// Seconds before the host removes the player because it does nothing. Negative most of the time
	double getAfkSecondsLeft();

	// Null if the host did not end the match
	MatchEnd.Reason getEndReason();

	void close();
}
