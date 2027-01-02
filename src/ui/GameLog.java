package ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.FontMetrics;

import java.util.List;
import java.util.ArrayList;
import java.util.ArrayDeque;

import render.BoxRenderer;

// Everything that was told during the match, with its time. The newest is at the bottom.
class GameLog {
	static final int MAX_LINES = 1000;
	private static final int LINES_PER_SCROLL = 3;
	private static final int WIDTH = 400;
	// The rest of a narrow window is needed to play
	private static final double MAX_WIDTH = 0.45;
	private static final int TITLE_HEIGHT = 28;
	private static final int ROW_HEIGHT = 18;
	private static final int TEXT_X = 62;

	private static final String TITLE = "Game log";
	private static final String HELP_TEXT = "Scroll, %s to close";
	private static final String EMPTY_TEXT = "Nothing yet";

	// A message, or a part of it: a long one needs several rows
	private static class Row {
		// Empty after the first row
		private final String time;
		private final TextLine text;

		private Row(String time, TextLine text) {
			this.time = time;
			this.text = text;
		}
	}

	private final ArrayDeque<Row> messages = new ArrayDeque<Row>();
	// For the last width of the panel: null before it is shown
	private FontMetrics metrics = null;
	private int textWidth = 0;
	private final List<Row> rows = new ArrayList<Row>();
	// Rows hidden under the last one that is shown
	private int scrolled = 0;
	private String helpText = "";

	// closeKey: its name
	GameLog(String closeKey) {
		this.setCloseKey(closeKey);
	}

// ======================================================================================================================================================

	final void setCloseKey(String closeKey) {
		this.helpText = String.format(GameLog.HELP_TEXT, closeKey);
	}

	// seconds: since the start of the match
	void add(double seconds, TextLine text) {
		Row message = new Row(GameLog.getTimeText(seconds), text);
		this.messages.add(message);
		List<Row> newRows = this.createRows(message);
		this.rows.addAll(newRows);
		if(this.messages.size() > GameLog.MAX_LINES) {
			this.rows.subList(0, this.createRows(this.messages.poll()).size()).clear();
		}
		// Someone who reads the old ones stays there
		this.scrolled += this.scrolled > 0 ? newRows.size() : 0;
	}

	private List<Row> createRows(Row message) {
		List<Row> result = new ArrayList<Row>();
		for(TextLine text: this.metrics == null ? List.of(message.text) : message.text.wrap(this.metrics, this.textWidth)) {
			result.add(new Row(result.isEmpty() ? message.time : "", text));
		}
		return result;
	}

	// All the rows again, only if the panel has another width
	private void setTextWidth(FontMetrics metrics, int textWidth) {
		if(this.metrics == null || this.textWidth != textWidth) {
			this.metrics = metrics;
			this.textWidth = textWidth;
			this.rows.clear();
			this.messages.forEach(message -> this.rows.addAll(this.createRows(message)));
		}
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
		this.getShownRows(nbRows).forEach(row -> result.add(row.time + " " + row.text.getText()));
		return result;
	}

	private List<Row> getShownRows(int nbRows) {
		this.scrolled = Math.min(this.scrolled, Math.max(0, this.rows.size() - nbRows));
		int end = this.rows.size() - this.scrolled;
		return this.rows.subList(Math.max(0, end - nbRows), end);
	}

	// On the left side of the screen, like the bag
	void render(Graphics2D screenG, int renderWidth, int renderHeight) {
		double scale = Layout.getPanelScale(renderWidth, renderHeight);
		int width = (int) Math.min(GameLog.WIDTH, renderWidth * GameLog.MAX_WIDTH / scale);
		int top = Layout.getPanelTop(renderWidth, renderHeight);
		// Above the life of the player, which is beside it only in a wide window
		int height = (int) ((renderHeight - top - Hud.getBottomHeight(renderWidth, renderHeight)) / scale);
		Graphics2D g = (Graphics2D) screenG.create();
		g.translate(Layout.getPixelMargin(renderWidth, renderHeight), top);
		g.scale(scale, scale);
		BoxRenderer.render(g, 0, 0, width, height);
		g.setColor(Color.WHITE);
		g.setFont(BagPanel.TITLE_FONT);
		g.drawString(GameLog.TITLE, BagPanel.MARGIN, 20);
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.TEXT_COLOR);
		g.drawString(this.helpText, width - BagPanel.MARGIN - g.getFontMetrics().stringWidth(this.helpText), 20);
		int y = GameLog.TITLE_HEIGHT + 14;
		this.setTextWidth(g.getFontMetrics(), width - GameLog.TEXT_X - BagPanel.MARGIN);
		if(this.rows.isEmpty()) {
			g.drawString(GameLog.EMPTY_TEXT, BagPanel.MARGIN, y);
		}
		for(Row row: this.getShownRows(Math.max(1, (height - GameLog.TITLE_HEIGHT) / GameLog.ROW_HEIGHT))) {
			g.setColor(BagPanel.TEXT_COLOR);
			g.drawString(row.time, BagPanel.MARGIN, y);
			g.setColor(Color.WHITE);
			row.text.render(g, GameLog.TEXT_X, y);
			y += GameLog.ROW_HEIGHT;
		}
		g.dispose();
	}
}
