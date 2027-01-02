package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.AlphaComposite;

import java.awt.geom.Arc2D;
import java.awt.geom.Point2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

import java.util.List;
import java.util.ArrayList;

import tools.Function;

import game.Score;
import game.Player;
import game.GunState;
import game.LifeState;
import game.MatchView;
import game.FieldOfView;
import game.EffectsState;
import game.GunSlotsState;
import game.ThrowableSlotsState;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.Control;
import config.Controls;
import config.PlayerConfig;
import config.AccessoryType;
import config.ThrowableType;

import net.MatchClient;
import net.ServerSettings;

import render.Minimap;
import render.BoxRenderer;
import render.GunRenderer;
import render.EffectRenderer;
import render.PickupRenderer;
import render.AccessoryRenderer;
import render.ThrowableRenderer;

// Everything that is always on the screen around the match: the equipment and the life of the player, its scores, the time and the minimap
class Hud {
	// All the sizes are for a window of 1280 x 720: see Layout
	private static final int GAP = 8;
	private static final int SMALL_GAP = 4;
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final Color OTHER_TEXT_COLOR = Color.LIGHT_GRAY;

	// The guns, and the life above them
	private static final int BAR_WIDTH = 248;
	private static final int HP_HEIGHT = 10;
	private static final int SHIELD_HEIGHT = 5;
	private static final int LIFE_GAP = 6;
	private static final int SLOT_HEIGHT = 60;
	private static final int BOTTOM_HEIGHT = Hud.SLOT_HEIGHT + Hud.LIFE_GAP + Hud.HP_HEIGHT + Hud.SMALL_GAP + Hud.SHIELD_HEIGHT;
	private static final Font SLOT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
	private static final double SLOT_GUN_SCALE = 0.7;
	private static final int SLOT_ACCESSORY_SPACE = 10;
	private static final double SLOT_ACCESSORY_SCALE = 0.45;
	private static final int RELOAD_HEIGHT = 3;
	private static final int RELOAD_MARGIN = 8;
	private static final Color EMPTY_BAR_COLOR = new Color(100, 102, 108, 200);
	private static final Color UNBREAKABLE_SHIELD_COLOR = Function.getColorFromHex("#A8E1FF");

	// On both sides of the guns
	private static final int THROWABLE_SLOT_WIDTH = 68;
	private static final int THROWABLE_SLOT_HEIGHT = 40;
	private static final double THROWABLE_SLOT_SCALE = 0.9;
	private static final Font KEY_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 10);
	private static final int DODGE_WIDTH = 28;
	private static final int DODGE_SIZE = 13;
	private static final Color DODGE_COLOR = Function.getColorFromHex("#5BE0C8");

	// Stored ones on the left side, active ones at the top
	private static final int EFFECT_SIZE = 40;
	private static final double STORED_SCALE = 0.75;
	private static final Color MALUS_COLOR = Function.getColorFromHex("#E04545");

	private static final Color KILLS_COLOR = Function.getColorFromHex("#2563EB");
	private static final Color DEATHS_COLOR = Function.getColorFromHex("#DC2A20");
	private static final Font COUNTER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
	private static final int COUNTER_HEIGHT = 34;
	private static final int COUNTER_GAP = 6;
	private static final int TIMER_HEIGHT = 32;
	private static final Font TIMER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 17);
	// Of the counters and the timer, with a narrow map
	private static final int MIN_COLUMN_WIDTH = 150;
	// Between the border of the minimap and the map
	private static final int MAP_PADDING = 4;
	// In pixels. The minimap is bigger on a bigger screen
	private static final int MIN_MAP_SIZE = 160;
	private static final double MAP_RATIO = 0.24;

	// Above the life, with a scope only
	// As high as the big dot
	static final int ZOOM_HEIGHT = 14;
	private static final int ZOOM_STEP_SIZE = 7;
	private static final int ZOOM_LINE_HEIGHT = 3;
	// On the right of the big dot. Opaque: the small dots are over the line
	private static final Color ZOOM_REST_COLOR = new Color(115, 118, 126);

	// Above the life and the zoom
	private static final int NAME_HEIGHT = 26;
	private static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
	private static final int AFK_HEIGHT = 34;
	private static final String AFK_TEXT = "Are you still here? You will be removed in %d s. Move or press a key.";
	private static final int PING_X = 5;
	private static final Font PING_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

	private final MatchView match;
	private final MatchConfig config;
	private final double timerOpacity;
	private final Minimap minimap;
	private final Controls controls;

	Hud(MatchView match, PlayerConfig playerConfig) {
		this.controls = new Controls(playerConfig);
		this.match = match;
		this.config = match.getConfig();
		this.timerOpacity = playerConfig.effectTimerOpacity.get();
		this.minimap = new Minimap(match.getMap(), playerConfig.smoothMinimap.get());
	}

// ======================================================================================================================================================

	// Everything below is drawn with the units of Layout. width and height: of the screen, in these units

	// areStoredShown: false when a panel is over the left side of the screen
	void renderPlayer(Graphics2D screenG, Player player, boolean areStoredShown, int renderWidth, int renderHeight) {
		double scale = Layout.getScale(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		double width = renderWidth / scale;
		double bottom = renderHeight / scale - Layout.getMargin();
		double left = (width - Hud.BAR_WIDTH) / 2;
		this.renderGunSlots(g, player, left, bottom - Hud.SLOT_HEIGHT);
		this.renderLife(g, player.getLife(), player.getMaximumHp(), left, bottom - Hud.BOTTOM_HEIGHT);
		this.renderThrowableSlots(g, player.getThrowables(), left - Hud.GAP - Hud.THROWABLE_SLOT_WIDTH, bottom);
		Hud.renderDodges(g, player.getDodgeProgress(), left + Hud.BAR_WIDTH + Hud.GAP, bottom - Hud.SLOT_HEIGHT);
		if(areStoredShown) {
			this.renderStoredEffects(g, player.getThrowables(), Layout.getMargin(), bottom);
		}
		this.renderEffects(g, player.getEffects(), width / 2, Layout.getMargin());
		g.dispose();
	}

	// Under the active effects. player: null or dead without any
	static void renderNotifications(Graphics2D screenG, Notifications notifications, Player player, int renderWidth, int renderHeight) {
		boolean hasEffect = false;
		for(EffectType type: EffectType.values()) {
			hasEffect |= player != null && !player.getLife().isDead() && player.getEffects().isActive(type);
		}
		double scale = Layout.getScale(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		notifications.render(g, (int) (renderWidth / scale / 2), (int) Layout.getMargin() + (hasEffect ? Hud.EFFECT_SIZE + Hud.GAP : 0));
		g.dispose();
	}

	// Space that the zoom, the life and the guns use at the bottom of the screen, in pixels
	static int getBottomHeight(int screenWidth, int screenHeight) {
		return (int) Math.ceil((Layout.getMargin() + Hud.BOTTOM_HEIGHT + Hud.GAP + Hud.ZOOM_HEIGHT + Hud.GAP) * Layout.getScale(screenWidth, screenHeight));
	}

	// Under the kills and the deaths, in pixels. For the training ground, where there is no timer
	static int getCountersBottom(int screenWidth, int screenHeight) {
		return (int) Math.ceil((Layout.getMargin() + Hud.COUNTER_HEIGHT + Hud.GAP) * Layout.getScale(screenWidth, screenHeight));
	}

	// Whole pixels for each tile
	private int getMapScale(int renderHeight) {
		return this.minimap.getScale((int) Math.max(Hud.MIN_MAP_SIZE, renderHeight * Hud.MAP_RATIO));
	}

	// Of the counters, the timer and the minimap
	private double getColumnWidth(double scale, int renderHeight) {
		return Math.max(Hud.MIN_COLUMN_WIDTH, this.match.getMap().getWidth() * this.getMapScale(renderHeight) / scale + Hud.MAP_PADDING * 2);
	}

	// Under the counters and the timer. color: of the player, death: its last one, or null
	void renderMinimap(Graphics2D screenG, MatchClient client, FieldOfView view, double x, double y, Color color, Point2D death, int renderWidth, int renderHeight) {
		double scale = Layout.getScale(renderWidth, renderHeight);
		int mapScale = this.getMapScale(renderHeight);
		double columnWidth = this.getColumnWidth(scale, renderHeight);
		double boxX = renderWidth / scale - Layout.getMargin() - columnWidth;
		double boxY = Layout.getMargin() + Hud.COUNTER_HEIGHT + Hud.GAP + (client.isTraining() ? 0 : Hud.TIMER_HEIGHT + Hud.COUNTER_GAP);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		BoxRenderer.render(g, boxX, boxY, columnWidth, this.match.getMap().getHeight() * mapScale / scale + Hud.MAP_PADDING * 2);
		g.dispose();
		// In whole pixels, in the middle of its box
		int left = (int) Math.round((boxX + columnWidth / 2) * scale - this.match.getMap().getWidth() * mapScale / 2.0);
		int top = (int) Math.round((boxY + Hud.MAP_PADDING) * scale);
		this.minimap.render(screenG, left, top, mapScale, view, x, y, color);
		if(death != null) {
			this.minimap.renderDeath(screenG, left, top, mapScale, death);
		}
	}

	// A line as long as the life, with a big dot: on the left without any zoom, on the right at the maximum of the scope.
	// zoom: from 1 to maximum, nbSteps: small dots, only to see better where the big one is
	static void renderZoom(Graphics2D screenG, double zoom, double maximum, int nbSteps, int renderWidth, int renderHeight) {
		double scale = Layout.getScale(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		// The big dot never goes past the sides of the life
		double length = Hud.BAR_WIDTH - Hud.ZOOM_HEIGHT;
		double left = (renderWidth / scale - length) / 2;
		double centerY = renderHeight / scale - Layout.getMargin() - Hud.BOTTOM_HEIGHT - Hud.GAP - Hud.ZOOM_HEIGHT / 2.0;
		double zoomX = left + length * (zoom - 1) / (maximum - 1);
		g.setColor(Hud.ZOOM_REST_COLOR);
		g.fill(new Rectangle2D.Double(left, centerY - Hud.ZOOM_LINE_HEIGHT / 2.0, length, Hud.ZOOM_LINE_HEIGHT));
		g.setColor(Color.WHITE);
		g.fill(new Rectangle2D.Double(left, centerY - Hud.ZOOM_LINE_HEIGHT / 2.0, zoomX - left, Hud.ZOOM_LINE_HEIGHT));
		for(int i = 0; i < nbSteps; i++) {
			double stepX = left + length * i / (nbSteps - 1);
			g.setColor(stepX <= zoomX ? Color.WHITE : Hud.ZOOM_REST_COLOR);
			Hud.fillCircle(g, stepX, centerY, Hud.ZOOM_STEP_SIZE);
		}
		g.setColor(Color.WHITE);
		Hud.fillCircle(g, zoomX, centerY, Hud.ZOOM_HEIGHT);
		g.dispose();
	}

	private static void fillCircle(Graphics2D g, double centerX, double centerY, double size) {
		g.fill(new Ellipse2D.Double(centerX - size / 2, centerY - size / 2, size, size));
	}

	// Name of what the player has just selected, above its life. opacity: from 0 to 1, isZoomShown: it is then above the zoom
	static void renderSelectedName(Graphics2D screenG, String name, double opacity, boolean isZoomShown, int renderWidth, int renderHeight) {
		double scale = Layout.getScale(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		g.setFont(Hud.NAME_FONT);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacity));
		double bottom = renderHeight / scale - Layout.getMargin() - Hud.BOTTOM_HEIGHT - Hud.GAP - (isZoomShown ? Hud.ZOOM_HEIGHT + Hud.GAP : 0);
		double width = g.getFontMetrics().stringWidth(name) + 24;
		BoxRenderer.render(g, renderWidth / scale / 2 - width / 2, bottom - Hud.NAME_HEIGHT, width, Hud.NAME_HEIGHT);
		Hud.drawCentered(g, name, Hud.TEXT_COLOR, renderWidth / scale / 2, bottom - 8);
		g.dispose();
	}

	// seconds: before the host removes the player
	static void renderAfkWarning(Graphics2D screenG, double seconds, int renderWidth, int renderHeight) {
		String text = String.format(Hud.AFK_TEXT, (int) Math.ceil(seconds));
		double scale = Layout.getScale(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		g.setFont(Hud.NAME_FONT);
		double width = g.getFontMetrics().stringWidth(text) + 30;
		double top = renderHeight / scale / 4;
		BoxRenderer.fill(g, (renderWidth / scale - width) / 2, top, width, Hud.AFK_HEIGHT, Hud.DEATHS_COLOR);
		Hud.drawCentered(g, text, Hud.TEXT_COLOR, renderWidth / scale / 2, top + 23);
		g.dispose();
	}

	// Kills in blue, deaths in red, then the time that is left. As wide as the minimap
	void renderCounters(Graphics2D screenG, MatchClient client, int renderWidth, int renderHeight) {
		Score score = client.getScore(client.getPlayerId());
		double scale = Layout.getScale(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		double width = this.getColumnWidth(scale, renderHeight);
		double right = renderWidth / scale - Layout.getMargin();
		double top = Layout.getMargin();
		double counterWidth = (width - Hud.GAP) / 2;
		Hud.renderCounter(g, right - width, top, counterWidth, "K " + score.kills, Hud.KILLS_COLOR);
		Hud.renderCounter(g, right - counterWidth, top, counterWidth, "D " + score.deaths, Hud.DEATHS_COLOR);
		if(!client.isTraining()) {
			Hud.renderTimer(g, right, top + Hud.COUNTER_HEIGHT + Hud.COUNTER_GAP, width, Hud.getTimerText(client.getTimeLeft(), this.match.getElapsedSecond(), client.getKillGoal()));
		}
		g.dispose();
	}

	private static void drawCentered(Graphics2D g, String text, Color color, double centerX, double y) {
		g.setColor(color);
		g.drawString(text, (float) (centerX - g.getFontMetrics().stringWidth(text) / 2.0), (float) y);
	}

	private static void renderCounter(Graphics2D g, double x, double y, double width, String text, Color color) {
		g.setFont(Hud.COUNTER_FONT);
		BoxRenderer.fill(g, x, y, width, Hud.COUNTER_HEIGHT, color);
		Hud.drawCentered(g, text, Hud.TEXT_COLOR, x + width / 2, y + 23);
	}

	// The time that is left, else since the start, then the goal if there is one
	static String getTimerText(double timeLeft, double elapsedSecond, int killGoal) {
		String time = Double.isInfinite(timeLeft) ? GameLog.getTimeText(elapsedSecond) : Hud.getTimeText(timeLeft);
		return killGoal == ServerSettings.NO_GOAL ? time : time + "   Goal: " + killGoal;
	}

	private static void renderTimer(Graphics2D g, double right, double y, double minWidth, String text) {
		g.setFont(Hud.TIMER_FONT);
		// Farther to the left if it needs more room than the counters
		double width = Math.max(minWidth, g.getFontMetrics().stringWidth(text) + 20);
		BoxRenderer.render(g, right - width, y, width, Hud.TIMER_HEIGHT);
		Hud.drawCentered(g, text, Hud.TEXT_COLOR, right - width / 2, y + 22);
	}

	// Rounded up: 0:00 is the end
	static String getTimeText(double seconds) {
		int left = (int) Math.ceil(Math.max(0, seconds));
		return String.format("%d:%02d", left / 60, left % 60);
	}

	static void renderPing(Graphics2D screenG, MatchClient client, int renderWidth, int renderHeight) {
		if(client.isTraining()) {
			return;
		}
		int ping = client.getPing(client.getPlayerId());
		String text = ping < 0 ? "Ping: ..." : "Ping: " + ping + " ms";
		double scale = Layout.getScale(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		g.setFont(Hud.PING_FONT);
		double width = g.getFontMetrics().stringWidth(text) + 14;
		BoxRenderer.render(g, Hud.PING_X / scale, Layout.PING_TOP / scale, width, Layout.PING_HEIGHT);
		Hud.drawCentered(g, text, Hud.TEXT_COLOR, Hud.PING_X / scale + width / 2, Layout.PING_TOP / scale + 14);
		g.dispose();
	}

	// One above the other: a full circle is ready, the others fill up
	private static void renderDodges(Graphics2D g, double[] progresses, double x, double top) {
		if(progresses.length == 0) {
			return;
		}
		BoxRenderer.render(g, x, top, Hud.DODGE_WIDTH, Hud.SLOT_HEIGHT);
		double space = (double) (Hud.SLOT_HEIGHT - Hud.SMALL_GAP) / progresses.length;
		double size = Math.min(Hud.DODGE_SIZE, space * 0.8);
		for(int i = 0; i < progresses.length; i++) {
			double circleX = x + (Hud.DODGE_WIDTH - size) / 2;
			double circleY = top + Hud.SMALL_GAP / 2.0 + space * i + (space - size) / 2;
			g.setColor(Hud.EMPTY_BAR_COLOR);
			g.fill(new Ellipse2D.Double(circleX, circleY, size, size));
			g.setColor(progresses[i] == 1 ? Hud.DODGE_COLOR : Color.LIGHT_GRAY);
			g.fill(new Arc2D.Double(circleX, circleY, size, size, 90, -360 * progresses[i], Arc2D.PIE));
		}
	}

	private Color getColor(GunType type) {
		return Function.getColorFromHex(this.config.getGun(type).color.get());
	}

	// As wide as the gun slots: the shield, then the HP. maximumHp: with the bonuses
	private void renderLife(Graphics2D g, LifeState life, int maximumHp, double x, double top) {
		if(life.isUnbreakable()) {
			// The time that is left. The normal shield comes back after it.
			Hud.renderBar(g, x, top, Hud.BAR_WIDTH, Hud.SHIELD_HEIGHT, life.unbreakableLeft / this.config.unbreakableShieldDuration.get(), Hud.UNBREAKABLE_SHIELD_COLOR);
		} else {
			Hud.renderBar(g, x, top, Hud.BAR_WIDTH, Hud.SHIELD_HEIGHT, (double) life.shield / Math.max(1, this.config.maximumShield.get()), PickupRenderer.SHIELD_COLOR);
		}
		Hud.renderBar(g, x, top + Hud.SHIELD_HEIGHT + Hud.SMALL_GAP, Hud.BAR_WIDTH, Hud.HP_HEIGHT, (double) life.hp / maximumHp, Color.WHITE);
	}

	// progress: from 0 to 1
	private static void renderBar(Graphics2D g, double x, double y, double width, double height, double progress, Color color) {
		g.setColor(Hud.EMPTY_BAR_COLOR);
		g.fill(new Rectangle2D.Double(x, y, width, height));
		g.setColor(color);
		// At least one pixel while something is left
		g.fill(new Rectangle2D.Double(x, y, Math.ceil(width * Math.min(1, progress)), height));
	}

	// The bar at the bottom of the selected gun fills up during its reload
	private void renderGunSlots(Graphics2D g, Player player, double left, double top) {
		GunSlotsState guns = player.getGunSlots();
		double width = (double) (Hud.BAR_WIDTH - Hud.GAP * (guns.getNbSlots() - 1)) / guns.getNbSlots();
		for(int i = 0; i < guns.getNbSlots(); i++) {
			double x = left + i * (width + Hud.GAP);
			GunState gun = guns.getGun(i);
			boolean isSelected = player.isGunUsed() && gun != null && i == guns.selected;
			BoxRenderer.render(g, x, top, width, Hud.SLOT_HEIGHT, isSelected);
			if(gun == null) {
				continue;
			}
			GunRenderer.render(g, gun.type, this.getColor(gun.type), x + (width - GunRenderer.WIDTH * Hud.SLOT_GUN_SCALE) / 2, top + 8, Hud.SLOT_GUN_SCALE);
			// On the left side, from top to bottom
			double accessoryY = top + 10;
			for(AccessoryType accessory: gun.accessories) {
				AccessoryRenderer.render(g, accessory, x + 11, accessoryY, Hud.SLOT_ACCESSORY_SCALE);
				accessoryY += Hud.SLOT_ACCESSORY_SPACE;
			}
			g.setFont(Hud.SLOT_FONT);
			Hud.drawCentered(g, Hud.getAmmoText(gun), isSelected ? Hud.TEXT_COLOR : Hud.OTHER_TEXT_COLOR, x + width / 2, top + 50);
			if(i == guns.selected && player.getReloadProgress() >= 0) {
				Hud.renderBar(g, x + Hud.RELOAD_MARGIN, top + Hud.SLOT_HEIGHT - Hud.RELOAD_HEIGHT - 3, width - Hud.RELOAD_MARGIN * 2, Hud.RELOAD_HEIGHT, player.getReloadProgress(), Color.WHITE);
			}
		}
	}

	private static String getAmmoText(GunState gun) {
		return gun.magazine == 0 && gun.ammo == 0 ? "No ammo" : gun.magazine + " / " + gun.ammo;
	}

	// One above the other. Each one: its icon, how many, and its key under it
	private void renderThrowableSlots(Graphics2D g, ThrowableSlotsState throwables, double x, double bottom) {
		double y = bottom - throwables.getNbSlots() * (Hud.THROWABLE_SLOT_HEIGHT + Hud.SMALL_GAP) + Hud.SMALL_GAP;
		for(int i = 0; i < throwables.getNbSlots(); i++) {
			ThrowableType type = throwables.getType(i);
			boolean isSelected = i == throwables.selected;
			BoxRenderer.render(g, x, y, Hud.THROWABLE_SLOT_WIDTH, Hud.THROWABLE_SLOT_HEIGHT, isSelected);
			double textX = x + Hud.THROWABLE_SLOT_WIDTH - 19;
			g.setFont(Hud.KEY_FONT);
			Hud.drawCentered(g, this.controls.getShortTitle(Control.getThrowable(i)), Hud.OTHER_TEXT_COLOR, textX, y + 33);
			if(type != null) {
				ThrowableRenderer.renderDiamond(g, type, x + 21, y + Hud.THROWABLE_SLOT_HEIGHT / 2.0, Hud.THROWABLE_SLOT_SCALE);
				g.setFont(Hud.SLOT_FONT);
				Hud.drawCentered(g, "x" + throwables.getCount(i), isSelected ? Hud.TEXT_COLOR : Hud.OTHER_TEXT_COLOR, textX, y + 19);
			}
			y += Hud.THROWABLE_SLOT_HEIGHT + Hud.SMALL_GAP;
		}
	}

	// One above the other, with their keys in the corner
	private void renderStoredEffects(Graphics2D g, ThrowableSlotsState throwables, double x, double bottom) {
		int space = Hud.EFFECT_SIZE + Hud.SMALL_GAP;
		double y = bottom - throwables.getNbEffectSlots() * space + Hud.SMALL_GAP;
		for(int i = 0; i < throwables.getNbEffectSlots(); i++) {
			EffectType type = throwables.getEffect(i);
			boolean isSelected = i + ThrowableSlotsState.FIRST_EFFECT == throwables.selected;
			BoxRenderer.render(g, x, y, Hud.EFFECT_SIZE, Hud.EFFECT_SIZE, isSelected);
			if(type != null) {
				EffectRenderer.renderStored(g, type, x + Hud.EFFECT_SIZE / 2.0 + 3, y + Hud.EFFECT_SIZE / 2.0 + 3, Hud.STORED_SCALE);
			}
			g.setFont(Hud.KEY_FONT);
			g.setColor(isSelected ? Hud.TEXT_COLOR : Hud.OTHER_TEXT_COLOR);
			g.drawString(this.controls.getShortTitle(Control.getStored(i)), (float) x + 5, (float) y + 12);
			y += space;
		}
	}

	// Icons side by side, with the time that is left. The maluses have a red border
	private void renderEffects(Graphics2D g, EffectsState effects, double centerX, double top) {
		List<EffectType> types = new ArrayList<EffectType>();
		for(EffectType type: EffectType.values()) {
			if(effects.isActive(type)) {
				types.add(type);
			}
		}
		int space = Hud.EFFECT_SIZE + Hud.GAP;
		double x = centerX - (types.size() * space - Hud.GAP) / 2.0;
		for(EffectType type: types) {
			double center = Hud.EFFECT_SIZE / 2.0;
			BoxRenderer.render(g, x, top, Hud.EFFECT_SIZE, Hud.EFFECT_SIZE);
			EffectRenderer.render(g, type, x + center, top + center);
			EffectRenderer.renderTime(g, x + center, top + center, center - 2, effects.getSecondsLeft(type) / this.config.getEffect(type).duration.get(), this.timerOpacity);
			if(type.isMalus()) {
				BoxRenderer.renderBorder(g, x, top, Hud.EFFECT_SIZE, Hud.EFFECT_SIZE, Hud.MALUS_COLOR, true);
			}
			x += space;
		}
	}
}
