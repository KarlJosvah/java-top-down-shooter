package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.AlphaComposite;

import java.awt.geom.Arc2D;
import java.awt.geom.Point2D;
import java.awt.geom.Ellipse2D;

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
import render.GunRenderer;
import render.EffectRenderer;
import render.PickupRenderer;
import render.AccessoryRenderer;
import render.ThrowableRenderer;

// Everything that is always on the screen around the match: the equipment and the life of the player, its scores, the time and the minimap
class Hud {
	private static final Color SLOT_COLOR = new Color(0, 0, 0, 170);
	private static final Color OTHER_SLOT_COLOR = new Color(0, 0, 0, 90);
	private static final Color BACKGROUND_COLOR = new Color(0, 0, 0, 150);
	private static final int TOP = 10;
	private static final int BAR_WIDTH = 200;
	private static final int SLOT_HEIGHT = 48;
	private static final int SLOT_GAP = 4;
	private static final int SLOT_BOTTOM = 8;
	private static final Font SLOT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
	private static final double SLOT_GUN_SCALE = 0.6;
	private static final int SLOT_ACCESSORY_SPACE = 9;
	private static final double SLOT_ACCESSORY_SCALE = 0.4;
	private static final int RELOAD_HEIGHT = 4;
	private static final int THROWABLE_SLOT_WIDTH = 54;
	private static final double THROWABLE_SLOT_SCALE = 0.7;
	private static final Font THROWABLE_KEY_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
	private static final int STORED_SLOT_WIDTH = 52;
	private static final int STORED_SLOT_HEIGHT = 32;
	private static final double STORED_SLOT_SCALE = 0.75;
	private static final int DODGE_WIDTH = 22;
	private static final int DODGE_SIZE = 12;
	private static final Color DODGE_COLOR = Function.getColorFromHex("#5BE0C8");
	private static final int EFFECT_SIZE = 38;
	private static final int EFFECT_GAP = 6;
	private static final Color MALUS_COLOR = Function.getColorFromHex("#E04545");
	private static final Color UNBREAKABLE_SHIELD_COLOR = Function.getColorFromHex("#A8E1FF");
	private static final Color EMPTY_BAR_COLOR = new Color(60, 60, 60, 170);
	private static final Color KILLS_COLOR = Function.getColorFromHex("#2F6FC4");
	private static final Color DEATHS_COLOR = Function.getColorFromHex("#B83232");
	private static final Font COUNTER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 18);
	private static final int COUNTER_HEIGHT = 30;
	private static final int TIMER_HEIGHT = 24;
	private static final Font TIMER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 15);
	// Above the life
	private static final int NAME_BOTTOM = 86;
	private static final int NAME_HEIGHT = 24;
	private static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
	private static final String AFK_TEXT = "Are you still here? You will be removed in %d s. Move or press a key.";
	// Under the FPS
	private static final int PING_TOP = 24;
	private static final int PING_HEIGHT = 20;
	private static final Font PING_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
	// The minimap is bigger on a bigger screen
	private static final int MIN_MAP_SIZE = 160;
	private static final double MAP_RATIO = 0.23;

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
		this.minimap = new Minimap(match.getMap());
	}

// ======================================================================================================================================================

	// areStoredShown: false when a panel is over the left side of the screen
	void renderPlayer(Graphics2D g, Player player, boolean areStoredShown, int renderWidth, int renderHeight) {
		int left = renderWidth / 2 - Hud.BAR_WIDTH / 2;
		int top = renderHeight - Hud.SLOT_BOTTOM - Hud.SLOT_HEIGHT;
		this.renderGunSlots(g, player, left, top);
		this.renderLife(g, player.getLife(), player.getMaximumHp(), renderWidth / 2, top - Hud.SLOT_GAP);
		this.renderThrowableSlots(g, player.getThrowables(), left - Hud.SLOT_GAP - Hud.THROWABLE_SLOT_WIDTH, top);
		Hud.renderDodges(g, player.getDodgeProgress(), left + Hud.BAR_WIDTH + Hud.SLOT_GAP, top);
		if(areStoredShown) {
			this.renderStoredEffects(g, player.getThrowables(), renderHeight - Hud.SLOT_BOTTOM);
		}
		this.renderEffects(g, player.getEffects(), renderWidth / 2, Hud.TOP);
	}

	// Under the active effects. player: null or dead without any
	static int getNotificationsTop(Player player) {
		boolean hasEffect = false;
		for(EffectType type: EffectType.values()) {
			hasEffect |= player != null && !player.getLife().isDead() && player.getEffects().isActive(type);
		}
		return Hud.TOP + (hasEffect ? Hud.EFFECT_SIZE + Hud.EFFECT_GAP : 0);
	}

	private int getMapScale(int renderHeight) {
		return this.minimap.getScale((int) Math.max(Hud.MIN_MAP_SIZE, renderHeight * Hud.MAP_RATIO));
	}

	// Under the counters and the timer. color: of the player, death: its last one, or null
	void renderMinimap(Graphics2D g, MatchClient client, FieldOfView view, double x, double y, Color color, Point2D death, int renderWidth, int renderHeight) {
		int scale = this.getMapScale(renderHeight);
		int top = Hud.COUNTER_HEIGHT + (client.isTraining() ? 0 : Hud.TIMER_HEIGHT);
		int left = renderWidth - this.match.getMap().getWidth() * scale;
		this.minimap.render(g, left, top, scale, view, x, y, color);
		if(death != null) {
			this.minimap.renderDeath(g, left, top, scale, death);
		}
	}

	// Name of what the player has just selected, above its life. opacity: from 0 to 1
	static void renderSelectedName(Graphics2D g, String name, double opacity, int renderWidth, int renderHeight) {
		Font oldFont = g.getFont();
		Composite oldComposite = g.getComposite();
		g.setFont(Hud.NAME_FONT);
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacity));
		int width = g.getFontMetrics().stringWidth(name) + 20;
		int bottom = renderHeight - Hud.NAME_BOTTOM;
		g.setColor(Hud.BACKGROUND_COLOR);
		g.fillRect((renderWidth - width) / 2, bottom - Hud.NAME_HEIGHT, width, Hud.NAME_HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(name, (renderWidth - width) / 2 + 10, bottom - 7);
		g.setComposite(oldComposite);
		g.setFont(oldFont);
	}

	// seconds: before the host removes the player
	static void renderAfkWarning(Graphics2D g, double seconds, int renderWidth, int renderHeight) {
		String text = String.format(Hud.AFK_TEXT, (int) Math.ceil(seconds));
		Font oldFont = g.getFont();
		g.setFont(Hud.NAME_FONT);
		int width = g.getFontMetrics().stringWidth(text) + 30;
		g.setColor(Hud.DEATHS_COLOR);
		g.fillRect((renderWidth - width) / 2, renderHeight / 4, width, 32);
		g.setColor(Color.WHITE);
		g.drawString(text, (renderWidth - width) / 2 + 15, renderHeight / 4 + 21);
		g.setFont(oldFont);
	}

	// Kills in blue, deaths in red, then the time that is left. As wide as the minimap
	void renderCounters(Graphics2D g, MatchClient client, int renderWidth, int renderHeight) {
		Score score = client.getScore(client.getPlayerId());
		int width = this.match.getMap().getWidth() * this.getMapScale(renderHeight);
		int x = renderWidth - width;
		Hud.renderCounter(g, x, width / 2, score.kills, Hud.KILLS_COLOR);
		Hud.renderCounter(g, x + width / 2, width - width / 2, score.deaths, Hud.DEATHS_COLOR);
		if(!client.isTraining()) {
			Hud.renderTimer(g, x, width, Hud.getTimerText(client.getTimeLeft(), this.match.getElapsedSecond(), client.getKillGoal()));
		}
	}

	private static void renderCounter(Graphics2D g, int x, int width, int count, Color color) {
		Font oldFont = g.getFont();
		g.setFont(Hud.COUNTER_FONT);
		g.setColor(color);
		g.fillRect(x, 0, width, Hud.COUNTER_HEIGHT);
		g.setColor(Color.WHITE);
		String text = String.valueOf(count);
		g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, 21);
		g.setFont(oldFont);
	}

	// The time that is left, else since the start, then the goal if there is one
	static String getTimerText(double timeLeft, double elapsedSecond, int killGoal) {
		String time = Double.isInfinite(timeLeft) ? GameLog.getTimeText(elapsedSecond) : Hud.getTimeText(timeLeft);
		return killGoal == ServerSettings.NO_GOAL ? time : time + "   Goal: " + killGoal;
	}

	private static void renderTimer(Graphics2D g, int x, int width, String text) {
		Font oldFont = g.getFont();
		g.setFont(Hud.TIMER_FONT);
		// Farther to the left if it needs more room than the counters
		int textWidth = g.getFontMetrics().stringWidth(text);
		int boxWidth = Math.max(width, textWidth + 12);
		int boxX = x + width - boxWidth;
		g.setColor(Hud.BACKGROUND_COLOR);
		g.fillRect(boxX, Hud.COUNTER_HEIGHT, boxWidth, Hud.TIMER_HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(text, boxX + (boxWidth - textWidth) / 2, Hud.COUNTER_HEIGHT + 17);
		g.setFont(oldFont);
	}

	// Rounded up: 0:00 is the end
	static String getTimeText(double seconds) {
		int left = (int) Math.ceil(Math.max(0, seconds));
		return String.format("%d:%02d", left / 60, left % 60);
	}

	static void renderPing(Graphics2D g, MatchClient client) {
		if(client.isTraining()) {
			return;
		}
		int ping = client.getPing(client.getPlayerId());
		String text = ping < 0 ? "Ping: ..." : "Ping: " + ping + " ms";
		Font oldFont = g.getFont();
		g.setFont(Hud.PING_FONT);
		g.setColor(Hud.BACKGROUND_COLOR);
		g.fillRect(0, Hud.PING_TOP, g.getFontMetrics().stringWidth(text) + 10, Hud.PING_HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(text, 5, Hud.PING_TOP + 14);
		g.setFont(oldFont);
	}

	// One above the other: a full circle is ready, the others fill up
	private static void renderDodges(Graphics2D g, double[] progresses, int x, int top) {
		if(progresses.length == 0) {
			return;
		}
		g.setColor(Hud.OTHER_SLOT_COLOR);
		g.fillRect(x, top, Hud.DODGE_WIDTH, Hud.SLOT_HEIGHT);
		double space = (double) Hud.SLOT_HEIGHT / progresses.length;
		double size = Math.min(Hud.DODGE_SIZE, space * 0.8);
		for(int i = 0; i < progresses.length; i++) {
			double circleX = x + (Hud.DODGE_WIDTH - size) / 2;
			double circleY = top + space * i + (space - size) / 2;
			g.setColor(Hud.EMPTY_BAR_COLOR);
			g.fill(new Ellipse2D.Double(circleX, circleY, size, size));
			g.setColor(progresses[i] == 1 ? Hud.DODGE_COLOR : Color.GRAY);
			g.fill(new Arc2D.Double(circleX, circleY, size, size, 90, -360 * progresses[i], Arc2D.PIE));
		}
	}

	private Color getColor(GunType type) {
		return Function.getColorFromHex(this.config.getGun(type).color.get());
	}

	// Same width as the gun slots. maximumHp: with the bonuses
	private void renderLife(Graphics2D g, LifeState life, int maximumHp, int centerX, int bottom) {
		int x = centerX - Hud.BAR_WIDTH / 2;
		Hud.renderBar(g, x, bottom - 12, 12, (double) life.hp / maximumHp, Color.WHITE);
		if(life.isUnbreakable()) {
			// The time that is left. The normal shield comes back after it.
			Hud.renderBar(g, x, bottom - 20, 5, life.unbreakableLeft / this.config.unbreakableShieldDuration.get(), Hud.UNBREAKABLE_SHIELD_COLOR);
		} else {
			Hud.renderBar(g, x, bottom - 20, 5, (double) life.shield / Math.max(1, this.config.maximumShield.get()), PickupRenderer.SHIELD_COLOR);
		}
	}

	// progress: from 0 to 1
	private static void renderBar(Graphics2D g, int x, int y, int height, double progress, Color color) {
		g.setColor(Hud.EMPTY_BAR_COLOR);
		g.fillRect(x, y, Hud.BAR_WIDTH, height);
		g.setColor(color);
		// At least one pixel while something is left
		g.fillRect(x, y, (int) Math.ceil(Hud.BAR_WIDTH * Math.min(1, progress)), height);
	}

	// The bar under the selected gun fills up during its reload
	private void renderGunSlots(Graphics2D g, Player player, int left, int top) {
		GunSlotsState guns = player.getGunSlots();
		Font oldFont = g.getFont();
		g.setFont(Hud.SLOT_FONT);
		int width = (Hud.BAR_WIDTH - Hud.SLOT_GAP * (guns.getNbSlots() - 1)) / guns.getNbSlots();
		for(int i = 0; i < guns.getNbSlots(); i++) {
			int x = left + i * (width + Hud.SLOT_GAP);
			GunState gun = guns.getGun(i);
			boolean isSelected = player.isGunUsed() && gun != null && i == guns.selected;
			g.setColor(isSelected ? Hud.SLOT_COLOR : Hud.OTHER_SLOT_COLOR);
			g.fillRect(x, top, width, Hud.SLOT_HEIGHT);
			if(gun == null) {
				continue;
			}
			Color color = this.getColor(gun.type);
			GunRenderer.render(g, gun.type, color, x + (width - GunRenderer.WIDTH * Hud.SLOT_GUN_SCALE) / 2, top + 4, Hud.SLOT_GUN_SCALE);
			if(isSelected) {
				g.setColor(color);
				g.drawRect(x, top, width - 1, Hud.SLOT_HEIGHT - 1);
			}
			// On the left side, from top to bottom
			int accessoryY = top + 6;
			for(AccessoryType accessory: gun.accessories) {
				AccessoryRenderer.render(g, accessory, x + 9, accessoryY, Hud.SLOT_ACCESSORY_SCALE);
				accessoryY += Hud.SLOT_ACCESSORY_SPACE;
			}
			String text = Hud.getAmmoText(gun);
			g.setColor(isSelected ? Color.WHITE : Color.LIGHT_GRAY);
			g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, top + Hud.SLOT_HEIGHT - 7);
			if(i == guns.selected && player.getReloadProgress() >= 0) {
				g.setColor(Hud.EMPTY_BAR_COLOR);
				g.fillRect(x, top + Hud.SLOT_HEIGHT - Hud.RELOAD_HEIGHT, width, Hud.RELOAD_HEIGHT);
				g.setColor(Color.WHITE);
				g.fillRect(x, top + Hud.SLOT_HEIGHT - Hud.RELOAD_HEIGHT, (int) Math.round(width * player.getReloadProgress()), Hud.RELOAD_HEIGHT);
			}
		}
		g.setFont(oldFont);
	}

	private static String getAmmoText(GunState gun) {
		return gun.magazine == 0 && gun.ammo == 0 ? "No ammo" : gun.magazine + " / " + gun.ammo;
	}

	// One above the other, as high as the gun slots. Each one: its key, its icon and how many.
	private void renderThrowableSlots(Graphics2D g, ThrowableSlotsState throwables, int x, int top) {
		if(throwables.getNbSlots() == 0) {
			return;
		}
		Font oldFont = g.getFont();
		int height = (Hud.SLOT_HEIGHT - Hud.SLOT_GAP * (throwables.getNbSlots() - 1)) / throwables.getNbSlots();
		for(int i = 0; i < throwables.getNbSlots(); i++) {
			int y = top + i * (height + Hud.SLOT_GAP);
			ThrowableType type = throwables.getType(i);
			boolean isSelected = i == throwables.selected;
			g.setColor(isSelected ? Hud.SLOT_COLOR : Hud.OTHER_SLOT_COLOR);
			g.fillRect(x, y, Hud.THROWABLE_SLOT_WIDTH, height);
			int textY = y + height / 2 + 5;
			g.setFont(Hud.THROWABLE_KEY_FONT);
			g.setColor(Color.LIGHT_GRAY);
			g.drawString(this.controls.getShortTitle(Control.getThrowable(i)), x + 4, textY - 1);
			if(type == null) {
				continue;
			}
			ThrowableRenderer.renderDiamond(g, type, x + Hud.THROWABLE_SLOT_WIDTH / 2.0, y + height / 2.0, Hud.THROWABLE_SLOT_SCALE);
			g.setFont(Hud.SLOT_FONT);
			g.setColor(isSelected ? Color.WHITE : Color.LIGHT_GRAY);
			g.drawString(String.valueOf(throwables.getCount(i)), x + Hud.THROWABLE_SLOT_WIDTH - 13, textY);
			if(isSelected) {
				g.setColor(ThrowableRenderer.getColor(type));
				g.drawRect(x, y, Hud.THROWABLE_SLOT_WIDTH - 1, height - 1);
			}
		}
		g.setFont(oldFont);
	}

	// Bottom left, one above the other, with their keys
	private void renderStoredEffects(Graphics2D g, ThrowableSlotsState throwables, int bottom) {
		Font oldFont = g.getFont();
		g.setFont(Hud.SLOT_FONT);
		int space = Hud.STORED_SLOT_HEIGHT + Hud.SLOT_GAP;
		int y = bottom - throwables.getNbEffectSlots() * space + Hud.SLOT_GAP;
		for(int i = 0; i < throwables.getNbEffectSlots(); i++) {
			EffectType type = throwables.getEffect(i);
			boolean isSelected = i + ThrowableSlotsState.FIRST_EFFECT == throwables.selected;
			g.setColor(isSelected ? Hud.SLOT_COLOR : Hud.OTHER_SLOT_COLOR);
			g.fillRect(Hud.SLOT_BOTTOM, y, Hud.STORED_SLOT_WIDTH, Hud.STORED_SLOT_HEIGHT);
			g.setColor(isSelected ? Color.WHITE : Color.LIGHT_GRAY);
			g.drawString(this.controls.getShortTitle(Control.getStored(i)), Hud.SLOT_BOTTOM + 5, y + Hud.STORED_SLOT_HEIGHT / 2 + 5);
			if(isSelected) {
				g.drawRect(Hud.SLOT_BOTTOM, y, Hud.STORED_SLOT_WIDTH - 1, Hud.STORED_SLOT_HEIGHT - 1);
			}
			if(type != null) {
				EffectRenderer.renderStored(g, type, Hud.SLOT_BOTTOM + Hud.STORED_SLOT_WIDTH - 19, y + Hud.STORED_SLOT_HEIGHT / 2.0, Hud.STORED_SLOT_SCALE);
			}
			y += space;
		}
		g.setFont(oldFont);
	}

	// Icons side by side, with the time that is left.
	private void renderEffects(Graphics2D g, EffectsState effects, int centerX, int top) {
		List<EffectType> types = new ArrayList<EffectType>();
		for(EffectType type: EffectType.values()) {
			if(effects.isActive(type)) {
				types.add(type);
			}
		}
		int space = Hud.EFFECT_SIZE + Hud.EFFECT_GAP;
		int x = centerX - (types.size() * space - Hud.EFFECT_GAP) / 2;
		for(EffectType type: types) {
			double center = Hud.EFFECT_SIZE / 2.0;
			g.setColor(Hud.SLOT_COLOR);
			g.fillRect(x, top, Hud.EFFECT_SIZE, Hud.EFFECT_SIZE);
			if(type.isMalus()) {
				g.setColor(Hud.MALUS_COLOR);
				g.drawRect(x, top, Hud.EFFECT_SIZE - 1, Hud.EFFECT_SIZE - 1);
			}
			EffectRenderer.render(g, type, x + center, top + center);
			EffectRenderer.renderTime(g, x + center, top + center, center - 1, effects.getSecondsLeft(type) / this.config.getEffect(type).duration.get(), this.timerOpacity);
			x += space;
		}
	}
}
