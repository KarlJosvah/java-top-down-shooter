package ui;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.Test;

import game.Score;

public class ScoreboardTest {
	private static Scoreboard.Row createRow(String name, int kills, int deaths, int damage) {
		return new Scoreboard.Row(name, 0, new Score(kills, deaths, damage), 5, false);
	}

// ======================================================================================================================================================

	@Test
	public void bestPlayerIsFirst() {
		Scoreboard scoreboard = new Scoreboard(List.of(
			ScoreboardTest.createRow("last", 0, 9, 900),
			ScoreboardTest.createRow("fourth", 2, 1, 100),
			ScoreboardTest.createRow("third", 2, 1, 300),
			ScoreboardTest.createRow("second", 2, 0, 0),
			ScoreboardTest.createRow("first", 3, 5, 0)));
		assertEquals("first second third fourth last", scoreboard.getRows().stream().map(row -> row.name).collect(Collectors.joining(" ")));
	}

	@Test
	public void ratioWithoutADeathIsTheKills() {
		assertEquals("3.00", Scoreboard.getRatioText(new Score(3, 0, 0)));
		assertEquals("0.00", Scoreboard.getRatioText(new Score(0, 0, 0)));
		assertEquals("0.67", Scoreboard.getRatioText(new Score(2, 3, 0)));
	}

	@Test
	public void timeIsReadable() {
		assertEquals("10:00", MatchState.getTimeText(600));
		assertEquals("0:09", MatchState.getTimeText(8.2));
		assertEquals("0:01", MatchState.getTimeText(0.01));
		assertEquals("0:00", MatchState.getTimeText(0));
		assertEquals("0:00", MatchState.getTimeText(-1));
		assertEquals("600:00", MatchState.getTimeText(36000));
	}
}
