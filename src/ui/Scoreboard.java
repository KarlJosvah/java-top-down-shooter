package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;

import java.util.List;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Comparator;

import game.Score;

import net.PlayerInfo;
import net.MatchClient;

import render.BoxRenderer;
import render.PlayerRenderer;

// Table of all the players, the best one first
class Scoreboard {
	static final int ROW_HEIGHT = 21;
	private static final int WIDTH = 610;
	private static final int PLAYER_RADIUS = 6;
	private static final int NAME_X = 58;
	// Right side of each column of numbers
	private static final String[] COLUMNS = {"Kills", "Deaths", "K/D", "Damage", "Ping"};
	private static final int[] COLUMNS_X = {305, 370, 435, 515, 595};

	private static final int PANEL_MARGIN = 10;
	private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
	private static final Font ROW_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
	private static final Color TITLE_COLOR = Color.LIGHT_GRAY;
	private static final Color BACKGROUND_COLOR = new Color(40, 45, 57);
	private static final Color OWN_BACKGROUND_COLOR = new Color(74, 80, 96);

	static class Row {
		final String name;
		private final int color;
		private final Score score;
		private final int ping;
		private final boolean isOwn;

		// color: 0xRRGGBB, ping: -1 if it is not known, isOwn: true for the player of this computer
		Row(String name, int color, Score score, int ping, boolean isOwn) {
			this.name = name;
			this.color = color;
			this.score = score;
			this.ping = ping;
			this.isOwn = isOwn;
		}
	}

	private final List<Row> rows;

	// The scores of now: they do not change afterwards
	Scoreboard(MatchClient client) {
		this(Scoreboard.createRows(client));
	}

	Scoreboard(List<Row> rows) {
		this.rows = new ArrayList<Row>(rows);
		Comparator<Row> order = Comparator.comparingInt(row -> -row.score.kills);
		this.rows.sort(order.thenComparingInt(row -> row.score.deaths).thenComparingInt(row -> -row.score.damage).thenComparing(row -> row.name));
	}

	private static List<Row> createRows(MatchClient client) {
		List<Row> result = new ArrayList<Row>();
		for(PlayerInfo player: client.getPlayers()) {
			int id = player.getId();
			result.add(new Row(player.getName(), player.getColor(), client.getScore(id), client.getPing(id), id == client.getPlayerId()));
		}
		return result;
	}

// ======================================================================================================================================================

	// Without a death, the kills
	static String getRatioText(Score score) {
		return String.format(Locale.ROOT, "%.2f", (double) score.kills / Math.max(1, score.deaths));
	}

	// Over the match, in the middle of the screen
	void renderPanel(Graphics2D screenG, int renderWidth, int renderHeight) {
		double scale = Layout.getPanelScale(renderWidth, renderHeight);
		Graphics2D g = (Graphics2D) screenG.create();
		g.translate(renderWidth / 2, renderHeight / 2);
		g.scale(scale, scale);
		int width = Scoreboard.WIDTH + Scoreboard.PANEL_MARGIN * 2;
		int height = (this.rows.size() + 1) * Scoreboard.ROW_HEIGHT + Scoreboard.PANEL_MARGIN * 2;
		BoxRenderer.render(g, -width / 2, -height / 2, width, height);
		this.render(g, 0, -height / 2 + Scoreboard.PANEL_MARGIN);
		g.dispose();
	}

	// y: top of the table
	void render(Graphics2D g, int centerX, int y) {
		int x = centerX - Scoreboard.WIDTH / 2;
		g.setFont(Scoreboard.TITLE_FONT);
		g.setColor(Scoreboard.TITLE_COLOR);
		g.drawString("Player", x + Scoreboard.NAME_X, y + 15);
		Scoreboard.renderColumns(g, Scoreboard.COLUMNS, x, y);

		g.setFont(Scoreboard.ROW_FONT);
		for(int i = 0; i < this.rows.size(); i++) {
			y += Scoreboard.ROW_HEIGHT;
			this.renderRow(g, i, x, y);
		}
	}

	private void renderRow(Graphics2D g, int index, int x, int y) {
		Row row = this.rows.get(index);
		BoxRenderer.fill(g, x, y, Scoreboard.WIDTH, Scoreboard.ROW_HEIGHT - 1, row.isOwn ? Scoreboard.OWN_BACKGROUND_COLOR : Scoreboard.BACKGROUND_COLOR);
		PlayerRenderer.render(g, x + 42, y + 10, Scoreboard.PLAYER_RADIUS, 0, new Color(row.color));
		g.setColor(Color.WHITE);
		g.drawString(String.valueOf(index + 1), x + 10, y + 15);
		g.drawString(row.name, x + Scoreboard.NAME_X, y + 15);
		String ping = row.ping < 0 ? "-" : row.ping + " ms";
		Scoreboard.renderColumns(g, new String[] {String.valueOf(row.score.kills), String.valueOf(row.score.deaths), Scoreboard.getRatioText(row.score), String.valueOf(row.score.damage), ping}, x, y);
	}

	private static void renderColumns(Graphics2D g, String[] texts, int x, int y) {
		for(int i = 0; i < texts.length; i++) {
			g.drawString(texts[i], x + Scoreboard.COLUMNS_X[i] - g.getFontMetrics().stringWidth(texts[i]), y + 15);
		}
	}

	List<Row> getRows() {
		return this.rows;
	}
}
