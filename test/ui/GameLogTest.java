package ui;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

public class GameLogTest {
	private final GameLog log = new GameLog("L");

	private void add(int nbLines) {
		for(int i = 1; i <= nbLines; i++) {
			this.log.add(i, new TextLine("line " + i));
		}
	}

	@Test
	public void linesHaveTheirTime() {
		assertEquals(List.of(), this.log.getShown(5));
		this.log.add(0.4, new TextLine("Bob joined"));
		this.log.add(65.9, new TextLine("Ana killed Bob"));
		assertEquals(List.of("0:00 Bob joined", "1:05 Ana killed Bob"), this.log.getShown(5));
		assertEquals(List.of("1:05 Ana killed Bob"), this.log.getShown(1));
	}

	@Test
	public void scrollStopsAtBothEnds() {
		this.add(10);
		this.log.scroll(1);
		assertEquals(List.of("0:09 line 9", "0:10 line 10"), this.log.getShown(2));
		this.log.scroll(-1);
		assertEquals(List.of("0:06 line 6", "0:07 line 7"), this.log.getShown(2));
		this.log.scroll(-50);
		assertEquals(List.of("0:01 line 1", "0:02 line 2"), this.log.getShown(2));
		this.log.scroll(1);
		assertEquals(List.of("0:04 line 4", "0:05 line 5"), this.log.getShown(2));
	}

	@Test
	public void newLinesDoNotMoveTheOldOnes() {
		this.add(10);
		this.log.scroll(-1);
		this.log.add(11, new TextLine("line 11"));
		assertEquals(List.of("0:07 line 7"), this.log.getShown(1));
		this.log.resetScroll();
		assertEquals(List.of("0:11 line 11"), this.log.getShown(1));
	}

	@Test
	public void oldestLinesAreForgotten() {
		this.add(GameLog.MAX_LINES + 5);
		assertEquals(GameLog.MAX_LINES, this.log.getShown(GameLog.MAX_LINES * 2).size());
		assertEquals("0:06 line 6", this.log.getShown(GameLog.MAX_LINES).get(0));
	}
}
