package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.util.List;
import java.util.ArrayList;
import java.util.Collection;

import net.PlayerInfo;

import root.gamestate.MenuState;

import render.PlayerRenderer;

// The players who wait for the start: the same for the host and for the others
class PlayerList {
	private static final int PLAYERS_PER_COLUMN = 5;
	private static final int COLUMN_WIDTH = 250;
	private static final int ROW_HEIGHT = 25;
	private static final int PLAYER_RADIUS = 8;

	// With the font of the graphics. y: bottom of the first name
	static void render(Graphics2D g, Collection<PlayerInfo> infos, int centerX, int y) {
		List<PlayerInfo> players = new ArrayList<PlayerInfo>(infos);
		for(int i = 0; i < players.size(); i++) {
			int playerX = centerX - PlayerList.COLUMN_WIDTH + i / PlayerList.PLAYERS_PER_COLUMN * PlayerList.COLUMN_WIDTH + 30;
			int playerY = y + i % PlayerList.PLAYERS_PER_COLUMN * PlayerList.ROW_HEIGHT;
			PlayerRenderer.render(g, playerX, playerY - 7, PlayerList.PLAYER_RADIUS, 0, new Color(players.get(i).getColor()));
			g.setColor(MenuState.OPTION_COLOR);
			g.drawString(players.get(i).getName(), playerX + 20, playerY);
		}
	}
}
