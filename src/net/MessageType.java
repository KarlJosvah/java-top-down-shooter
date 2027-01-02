package net;

import java.io.IOException;
import java.io.DataInputStream;

// Any change here, or in what a message contains, needs a new Protocol.VERSION
enum MessageType {
	// These five must stay the first ones: they are also read by the other versions of the game
	JOIN_REQUEST(JoinRequest::read),
	JOIN_REFUSED(JoinRefused::read),
	JOIN_ACCEPTED(JoinAccepted::read),
	SERVER_QUERY(ServerQuery::read),
	SERVER_INFO(ServerInfo::read),

	PLAYER_INFO(PlayerInfo::read),
	PLAYER_LEFT(PlayerLeft::read),
	MATCH_START(MatchStart::read),
	INPUT(InputMessage::read),
	SNAPSHOT(SnapshotMessage::read),
	PING(Ping::read),
	PONG(Pong::read),
	PING_LIST(PingList::read),
	SCORE_LIST(ScoreList::read),
	PLAYER_KILLED(PlayerKilled::read),
	PLAYER_RESPAWNED(PlayerRespawned::read),
	MATCH_END(MatchEnd::read),
	DESTRUCTIBLE_CHANGE(DestructibleChange::read),
	GROUND_ITEM_LIST(GroundItemList::read),
	PROJECTILE_LIST(ProjectileList::read),
	FLIGHT_LIST(FlightList::read),
	EXPLOSION(ExplosionMessage::read),
	DAMAGE(DamageMessage::read),
	NOISE(NoiseMessage::read),
	RESET_SCORES(ResetScores::read),
	AFK_WARNING(AfkWarning::read);

	interface Reader {
		Message read(DataInputStream input) throws IOException;
	}

	final Reader reader;

	private MessageType(Reader reader) {
		this.reader = reader;
	}
}
