package game;

// Counts of a player since it entered the match
public class Score {
	public static final Score ZERO = new Score(0, 0, 0);

	public final int kills;
	public final int deaths;
	// HP and shield really taken from the other players
	public final int damage;

	public Score(int kills, int deaths, int damage) {
		this.kills = kills;
		this.deaths = deaths;
		this.damage = damage;
	}

	Score add(int newKills, int newDeaths, int newDamage) {
		return new Score(this.kills + newKills, this.deaths + newDeaths, this.damage + newDamage);
	}
}
