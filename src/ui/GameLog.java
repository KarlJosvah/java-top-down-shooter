package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;

import java.util.List;
import java.util.ArrayList;

// Everything that was told during the match, with its time. The newest is at the bottom.
class GameLog {
	static final int MAX_LINES = 1000;
	private static final int LINES_PER_SCROLL = 3;
	private static final int WIDTH = 360;
	// The rest of a narrow window is needed to play
	private static final double MAX_WIDTH = 0.45;
	// Above the life of the player, which is beside it only in a wide window
	private static final int BOTTOM = 88;
	private static final int TITLE_HEIGHT = 28;
	private static final int ROW_HEIGHT = 18;
	private static final int TEXT_X = 62;

	private static final String TITLE = "Game log";
	private static final String HELP_TEXT = "Scroll, %s to close";
	private static final String EMPTY_TEXT = "Nothing yet";
	private static final Color BACKGROUND_COLOR = new Color(16, 19, 26, 200);

	private static class Line {
		private final String time;
		private final String text;

		private Line(String time, String text) {
			this.time = time;
			this.text = text;
		}
	}

	private final List<Line> lines = new ArrayList<Line>();
	// Lines hidden under the last one that is shown
	private int scrolled = 0;
	private final String helpText;

	// closeKey: its name
	GameLog(String closeKey) {
		this.helpText = String.format(GameLog.HELP_TEXT, closeKey);
	}

// ======================================================================================================================================================

	// seconds: since the start of the match
	void add(double seconds, String text) {
		this.lines.add(new Line(GameLog.getTimeText(seconds), text));
		if(this.lines.size() > GameLog.MAX_LINES) {
			this.lines.remove(0);
		}
		// Someone who reads the old ones stays there
		this.scrolled += this.scrolled > 0 ? 1 : 0;
	}

	static String getTimeText(double seconds) {
		int elapsed = (int) Math.max(0, seconds);
		return String.format("%d:%02d", elapsed / 60, elapsed % 60);
	}

	// rotation: negative to see the older ones
	void scroll(int rotation) {
		this.scrolled = Math.max(0, this.scrolled - rotation * GameLog.LINES_PER_SCROLL);
	}

	// Back to the newest ones
	void resetScroll() {
		this.scrolled = 0;
	}

	// Like "1:05 Bob joined", from the oldest to the newest. nbRows: how many can be shown
	List<String> getShown(int nbRows) {
		List<String> result = new ArrayList<String>();
		this.getShownLines(nbRows).forEach(line -> result.add(line.time + " " + line.text));
		return result;
	}

	private List<Line> getShownLines(int nbRows) {
		this.scrolled = Math.min(this.scrolled, Math.max(0, this.lines.size() - nbRows));
		int end = this.lines.size() - this.scrolled;
		return this.lines.subList(Math.max(0, end - nbRows), end);
	}

	// On the left side of the screen, like the bag
	void render(Graphics2D g, int renderWidth, int renderHeight) {
		int width = (int) Math.min(GameLog.WIDTH, renderWidth * GameLog.MAX_WIDTH);
		int height = renderHeight - BagPanel.TOP - GameLog.BOTTOM;
		Font oldFont = g.getFont();
		g.setColor(GameLog.BACKGROUND_COLOR);
		g.fillRect(0, BagPanel.TOP, width, height);
		g.setColor(Color.WHITE);
		g.setFont(BagPanel.TITLE_FONT);
		g.drawString(GameLog.TITLE, BagPanel.MARGIN, BagPanel.TOP + 20);
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.TEXT_COLOR);
		g.drawString(this.helpText, width - BagPanel.MARGIN - g.getFontMetrics().stringWidth(this.helpText), BagPanel.TOP + 20);
		int y = BagPanel.TOP + GameLog.TITLE_HEIGHT + 14;
		if(this.lines.isEmpty()) {
			g.drawString(GameLog.EMPTY_TEXT, BagPanel.MARGIN, y);
		}
		for(Line line: this.getShownLines(Math.max(1, (height - GameLog.TITLE_HEIGHT) / GameLog.ROW_HEIGHT))) {
			g.setColor(BagPanel.TEXT_COLOR);
			g.drawString(line.time, BagPanel.MARGIN, y);
			g.setColor(Color.WHITE);
			g.drawString(line.text, GameLog.TEXT_X, y);
			y += GameLog.ROW_HEIGHT;
		}
		g.setFont(oldFont);
	}
}
