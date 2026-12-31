package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import java.awt.geom.Point2D;
import java.awt.geom.AffineTransform;

import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;

import tools.Tone;
import tools.Function;

import game.Score;
import game.Player;
import game.Bullet;
import game.GunState;
import game.BagAction;
import game.GroundGun;
import game.GroundAmmo;
import game.GroundItem;
import game.GroundPickup;
import game.GroundEffect;
import game.EffectsState;
import game.EquipmentItem;
import game.TargetState;
import game.GroundAccessory;
import game.GunSlotsState;
import game.LifeState;
import game.MatchView;
import game.FieldOfView;
import game.DamageNumber;
import game.PlayerInput;
import game.Projectile;
import game.Explosion;
import game.ExplosionView;
import game.ProjectileView;
import game.GroundThrowable;
import game.ThrowableSlotsState;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.AccessoryType;
import config.ThrowableType;

import net.Client;
import net.MatchEnd;
import net.PlayerInfo;
import net.PlayerEvent;

import render.Camera;
import render.AimRenderer;
import render.AmmoRenderer;
import render.GunRenderer;
import render.FovRenderer;
import render.MapRenderer;
import render.BulletRenderer;
import render.PickupRenderer;
import render.EffectRenderer;
import render.AccessoryRenderer;
import render.PlayerRenderer;
import render.TargetRenderer;
import render.ThrowableRenderer;

import root.gamestate.GameState;
import root.gamestate.GameStateHandler;

public class MatchState extends GameState {
	private static final String HELP_TEXT = "Scroll: switch gun, G / Middle click / 1-6: throw, B: bag, F: pick up, Ctrl+Q: drop, R: reload, Esc: leave, Space: dodge ";
	private static final String LOADING_TEXT = "Entering the match...";
	private static final int HELP_HEIGHT = 24;
	private static final double MIN_AIM_DISTANCE = 2;
	// In degrees
	private static final double MAX_SHOWN_SPREAD = 45;
	private static final Font SLOT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
	private static final double SLOT_GUN_SCALE = 0.6;
	private static final double GROUND_GUN_SCALE = 0.5;
	private static final int SLOT_HEIGHT = 48;
	private static final int SLOT_GAP = 4;
	private static final int SLOT_BOTTOM = 8;
	private static final Color SLOT_COLOR = new Color(0, 0, 0, 170);
	private static final Color OTHER_SLOT_COLOR = new Color(0, 0, 0, 90);
	private static final Font PROMPT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 15);
	private static final Font PROMPT_HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
	private static final String PROMPT_KEY = "F  ";
	private static final String EQUIPMENT_KEY = "B  ";
	private static final String EQUIPMENT_TEXT = "Equipment";
	private static final String FULL_TEXT = "No free slot: drag it on the one to replace";
	private static final String UNAVAILABLE_TEXT = "Your equipment cannot have this item now";
	private static final String PROMPT_HELP_TEXT = "Right click: next";
	private static final int PROMPT_ROW_HEIGHT = 23;
	private static final int PROMPT_HELP_HEIGHT = 18;
	private static final int PROMPT_MARGIN = 7;
	private static final int PROMPT_ACCESSORY_WIDTH = 17;
	private static final double PROMPT_ACCESSORY_SCALE = 0.6;
	private static final int SLOT_ACCESSORY_SPACE = 9;
	private static final double SLOT_ACCESSORY_SCALE = 0.4;
	private static final String SCOPE_HELP_TEXT = " (Ctrl + scroll)";
	private static final double ZOOM_STEP = 0.1;
	private static final int THROWABLE_SLOT_WIDTH = 54;
	private static final double THROWABLE_SLOT_SCALE = 0.7;
	private static final String[] THROWABLE_KEYS = {"G", "M"};
	private static final Font THROWABLE_KEY_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
	private static final int NB_EFFECT_KEYS = 6;
	private static final int STORED_SLOT_WIDTH = 52;
	private static final int STORED_SLOT_HEIGHT = 32;
	private static final double STORED_SLOT_SCALE = 0.75;
	private static final int EFFECT_SIZE = 38;
	private static final int EFFECT_GAP = 6;
	private static final Color MALUS_COLOR = Function.getColorFromHex("#E04545");
	// Between the border of the screen and the arrow of a highlighted player
	private static final int POINTER_MARGIN = 12;
	// The time that is left is not exactly the one of the host
	private static final double EFFECT_MARGIN = 0.5;

	private static final Color HELP_BACKGROUND_COLOR = new Color(0, 0, 0, 150);

	private static final Font AMMO_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 18);
	private static final Font DEATH_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 72);
	private static final String DEATH_TEXT = "You died. Respawning in";
	private static final Color DEATH_COLOR = Function.getColorFromHex("#8C1C1C");
	private static final Color UNBREAKABLE_SHIELD_COLOR = Function.getColorFromHex("#A8E1FF");
	private static final Color EMPTY_BAR_COLOR = new Color(60, 60, 60, 170);
	private static final int BAR_WIDTH = 200;
	private static final Color KILLS_COLOR = Function.getColorFromHex("#2F6FC4");
	private static final Color DEATHS_COLOR = Function.getColorFromHex("#B83232");
	private static final int COUNTER_WIDTH = 36;
	private static final int COUNTER_HEIGHT = 30;
	private static final int TIMER_HEIGHT = 24;
	private static final Font TIMER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 15);
	private static final Color MESSAGE_COLOR = Color.LIGHT_GRAY;

	private final Session session;
	private final MatchView match;
	private Camera camera = null;
	private Notifications notifications = null;
	private HitFeedback hitFeedback = null;
	private DamageFeedback damageFeedback = null;
	private BagPanel bag = null;
	private boolean isBagOpen = false;
	private EquipmentPanel equipment = null;
	private BagAction askedBagAction = null;
	// The button that was held in the bag must be released before the player shoots
	private boolean isButtonIgnored = false;
	// To tell what the player found
	private GunSlotsState lastGuns = null;
	private GroundGun lastAskedGun = null;
	private EffectsState lastEffects = null;
	private ThrowableSlotsState lastThrowables = null;
	private int lastFlashTicks = 0;

	// Size of the last frame
	private int screenWidth = 0;
	private int screenHeight = 0;
	private boolean hasCursor = false;
	private int cursorX = 0;
	private int cursorY = 0;
	// The last one outside of the bag: the camera and the player do not follow the cursor in the bag
	private int aimCursorX = 0;
	private int aimCursorY = 0;
	private double aimAngle = 0;
	// Windows repeats a held key: only the first time counts
	private final Set<Integer> heldKeys = new HashSet<Integer>();
	private boolean isDodgeAsked = false;
	private boolean isReloadAsked = false;
	private boolean isSwitchAsked = false;
	private boolean isDropAsked = false;
	// Id of the gun to pick up, or 0
	private int askedGun = 0;
	// From 1, or 0
	private int askedThrowableSlot = 0;
	// Kept for the next gun with a scope
	private double wantedZoom = 1;
	// A click shorter than a tick must shoot too
	private boolean isFireAsked = false;

	// session: its match is already started
	MatchState(Session session) {
		this.session = session;
		this.match = session.getClient().getMatch();
	}

// ======================================================================================================================================================
	@Override
	public void init(GameStateHandler stateHandler) {
		__setGameStateHandler(stateHandler);
		// The rules of the host, not the ones of this computer
		this.camera = new Camera(this.match.getConfig());
		this.notifications = new Notifications(stateHandler.getPlayerConfig().notificationDuration.get());
		this.damageFeedback = new DamageFeedback(stateHandler.getPlayerConfig());
		this.bag = new BagPanel(this.match.getConfig());
		this.equipment = new EquipmentPanel(this.match.getConfig());
		this.hitFeedback = new HitFeedback(stateHandler.getPlayerConfig());
		stateHandler.setCursorVisible(false);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.session.tick(elapsedSecond);
		if(this.session.getClient().getState() != Client.State.JOINED) {
			this.showResults(this.getEndText());
			return;
		}
		this.tickNotifications(elapsedSecond);
		// Opposite keys cancel each other
		int directionX = this.keyDirection(KeyEvent.VK_D, KeyEvent.VK_RIGHT) - this.keyDirection(KeyEvent.VK_A, KeyEvent.VK_LEFT);
		int directionY = this.keyDirection(KeyEvent.VK_S, KeyEvent.VK_DOWN) - this.keyDirection(KeyEvent.VK_W, KeyEvent.VK_UP);
		boolean canAim = this.match.getPlayer() != null && this.hasCursor && this.screenWidth > 0 && this.screenHeight > 0;
		boolean isButtonDown = this.stateHandler.isButtonDown(MouseEvent.BUTTON1);
		this.tickBag(isButtonDown);
		if(canAim && !this.isBagOpen) {
			this.updateAimAngle();
		}
		boolean isThrowing = canAim && !this.match.getPlayer().isGunUsed();
		boolean isFiring = !this.isBagOpen && (this.isFireAsked || isButtonDown && !this.isButtonIgnored);
		this.session.getClient().play(new PlayerInput(directionX, directionY, this.aimAngle, this.isDodgeAsked, isFiring, this.isReloadAsked, this.isSwitchAsked, this.isDropAsked, this.askedGun, this.askedThrowableSlot, isFiring && isThrowing ? this.getCursorDistance(1) : 0, this.askedBagAction));
		if(this.match.getPlayer() != null) {
			this.hitFeedback.tick(elapsedSecond, this.match.getPlayer().getLife());
			this.tickDamages(elapsedSecond);
			this.tellNewAccessories(this.match.getPlayer().getGunSlots());
			this.tellNewEffects(this.match.getPlayer().getEffects());
			this.tellNewThrowables(this.match.getPlayer().getThrowables());
			this.playFlash(this.match.getPlayer().getFlashTicks());
		}
		this.isDodgeAsked = false;
		this.isReloadAsked = false;
		this.isFireAsked = false;
		this.isSwitchAsked = false;
		this.isDropAsked = false;
		this.askedGun = 0;
		this.askedThrowableSlot = 0;
		this.askedBagAction = null;
		this.heldKeys.removeIf(keyCode -> !this.isKeyDown(keyCode));
		if(canAim) {
			this.camera.tick(elapsedSecond, this.aimCursorX, this.aimCursorY, this.screenWidth, this.screenHeight, this.getSelectedRange(), this.getZoom());
		}
	}

	private void tickBag(boolean isButtonDown) {
		this.isButtonIgnored &= isButtonDown;
		Player player = this.match.getPlayer();
		if(this.isBagOpen && (player == null || player.getLife().isDead())) {
			this.setBagOpen(false);
		}
		if(this.isBagOpen && !isButtonDown) {
			// Released outside of the window
			this.bag.cancelDrag();
			this.equipment.cancelDrag();
		}
		if(!this.isEquipmentOpen()) {
			// The player has left the area
			this.equipment.cancelDrag();
		}
	}

	private void setBagOpen(boolean isOpen) {
		this.isBagOpen = isOpen;
		this.bag.cancelDrag();
		this.equipment.cancelDrag();
		this.isFireAsked = false;
		this.isButtonIgnored = true;
		this.stateHandler.setCursorVisible(isOpen);
		if(!isOpen) {
			this.aimCursorX = this.cursorX;
			this.aimCursorY = this.cursorY;
		}
	}

	// Only on the training ground
	private boolean isInEquipment() {
		Player player = this.match.getPlayer();
		return player != null && !player.getLife().isDead() && this.match.getMap().isInEquipment(player.getX(), player.getY());
	}

	private boolean isEquipmentOpen() {
		return this.isBagOpen && this.isInEquipment();
	}

	// With what the player has now
	private void updateBag() {
		Player player = this.match.getPlayer();
		this.bag.update(player.getGunSlots(), player.getThrowables(), this.screenWidth, this.screenHeight, this.isEquipmentOpen());
		this.bag.moveCursor(this.cursorX, this.cursorY);
		this.equipment.update(player.getGunSlots(), player.getThrowables(), this.screenWidth, this.screenHeight);
		this.equipment.moveCursor(this.cursorX, this.cursorY);
		this.bag.setOffered(this.equipment.getDragged());
	}

	// Of the throwable, else of the gun. The ricochet has no range of its own.
	private double getSelectedRange() {
		Player player = this.match.getPlayer();
		ThrowableType throwable = player.getSelectedThrowable();
		if(player.getSelectedEffect() != null) {
			return this.match.getConfig().effectThrowRange.get();
		}
		if(throwable != null && !Projectile.isBouncing(throwable)) {
			return this.match.getConfig().getThrowable(throwable).range.get();
		}
		return player.getGunSettings() == null ? 0 : player.getGunSettings().range.get();
	}

	// As much as the scope of the selected gun allows
	private double getZoom() {
		return Math.min(this.wantedZoom, this.match.getPlayer().getMaximumZoom());
	}

	private String getEndText() {
		if(this.session.getClient().getState() != Client.State.ENDED) {
			return "The connection to the host was lost.";
		}
		return this.session.getClient().getEndReason() == MatchEnd.Reason.TIME_UP ? "Time is up." : "The host quit.";
	}

	private void showResults(String message) {
		if(this.session.getClient().isTraining()) {
			this.changeState(new LobbyState());
			return;
		}
		this.changeState(new ResultsState(message, new Scoreboard(this.session.getClient())));
	}

	private void tickNotifications(double elapsedSecond) {
		this.notifications.tick(elapsedSecond);
		PlayerEvent event = null;
		while((event = this.session.getClient().pollEvent()) != null) {
			this.notifications.add(MatchState.getText(event));
		}
	}

	// Also when the time of one starts again
	private void tellNewEffects(EffectsState effects) {
		for(EffectType type: EffectType.values()) {
			if(this.lastEffects != null && effects.getSecondsLeft(type) > this.lastEffects.getSecondsLeft(type) + MatchState.EFFECT_MARGIN) {
				this.notifications.add(type.getTitle());
			}
		}
		this.lastEffects = effects;
	}

	private void tickDamages(double elapsedSecond) {
		Player player = this.match.getPlayer();
		this.damageFeedback.tick(elapsedSecond);
		DamageNumber number = null;
		while((number = this.match.pollDamage()) != null) {
			if(this.isDamageShown(number, player)) {
				this.damageFeedback.add(number);
			}
		}
		if(player.getLife().isDead()) {
			// Nothing must be left at the respawn
			this.damageFeedback.clear();
		}
	}

	// The host tells a bit more than what is in the field of view: see Sight
	private boolean isDamageShown(DamageNumber number, Player player) {
		MatchConfig config = this.match.getConfig();
		if(number.isHighlighted || !config.damageNumbersOnlyInView.get() || !config.hideOutsideFov.get()) {
			return true;
		}
		double radius = player.getRadius();
		return this.createView(player, 1).getShape().intersects(number.x - radius, number.y - radius, radius * 2, radius * 2);
	}

	private FieldOfView createView(Player player, double tickProgress) {
		return new FieldOfView(this.match.getMap(), this.match.getConfig().destructiblesBlockVision.get(), player.getX(tickProgress), player.getY(tickProgress), player.getAngle(), player.getFovAngle(), player.getFovDistance());
	}

	private void tellNewThrowables(ThrowableSlotsState throwables) {
		for(int i = 0; this.lastThrowables != null && i < throwables.getNbEffectSlots(); i++) {
			if(throwables.getEffect(i) != null && this.lastThrowables.getEffect(i) == null) {
				this.notifications.add(throwables.getEffect(i).getTitle() + " (press " + (i + 1) + ")");
			}
		}
		for(ThrowableType type: ThrowableType.values()) {
			if(this.lastThrowables != null && throwables.count(type) > this.lastThrowables.count(type)) {
				this.notifications.add(type.getTitle());
			}
		}
		this.lastThrowables = throwables;
	}

	// The high-pitched sound of a flashbang, only for those who are blinded
	private void playFlash(int flashTicks) {
		if(flashTicks > this.lastFlashTicks) {
			MatchConfig config = this.match.getConfig();
			Tone.play(config.tonePitch.get(), config.toneDuration.get(), this.stateHandler.getPlayerConfig().flashbangVolume.get());
		}
		this.lastFlashTicks = flashTicks;
	}

	private void tellNewAccessories(GunSlotsState guns) {
		if(this.lastGuns != null) {
			MatchState.getNewAccessories(this.lastGuns, guns, this.lastAskedGun).forEach(this.notifications::add);
		}
		this.lastGuns = guns;
	}

	// Texts for the accessories that a gun of the player received: found, or moved from the gun that it replaces.
	// askedGun: the last one that the player wanted to pick up, or null. Its own accessories are not new.
	static List<String> getNewAccessories(GunSlotsState oldGuns, GunSlotsState guns, GroundGun askedGun) {
		List<String> result = new ArrayList<String>();
		for(int i = 0; i < guns.getNbSlots(); i++) {
			GunState gun = guns.getGun(i);
			GunState oldGun = oldGuns.getGun(i);
			if(gun == null || oldGun == null) {
				continue;
			}
			boolean isReplaced = gun.type != oldGun.type;
			for(AccessoryType accessory: gun.accessories) {
				boolean isItsOwn = askedGun != null && askedGun.type == gun.type && askedGun.accessories.contains(accessory);
				boolean isNew = isReplaced ? oldGun.accessories.contains(accessory) && !isItsOwn : !oldGun.accessories.contains(accessory);
				if(isNew) {
					result.add(gun.type.getTitle() + ": " + accessory.getTitle() + (accessory.isScope() ? MatchState.SCOPE_HELP_TEXT : ""));
				}
			}
		}
		return result;
	}

	private static String getText(PlayerEvent event) {
		String name = event.getPlayer().getName();
		switch(event.getType()) {
			case JOINED:
				return name + " joined";
			case LEFT:
				return name + " left";
			case RESPAWNED:
				return name + " respawned";
			default:
				return event.getKiller() == null ? name + " died" : event.getKiller().getName() + " killed " + name;
		}
	}

	private void updateAimAngle() {
		Player player = this.match.getPlayer();
		Point2D cursor = this.getWorldCursor(1);
		// Too close to the center of the player, the direction would jump around
		if(cursor.distance(player.getX(), player.getY()) >= MatchState.MIN_AIM_DISTANCE) {
			this.aimAngle = Math.atan2(cursor.getY() - player.getY(), cursor.getX() - player.getX());
		}
	}

	// Point of the map under the cursor
	private Point2D getWorldCursor(double tickProgress) {
		Player player = this.match.getPlayer();
		return this.camera.toWorld(this.aimCursorX, this.aimCursorY, player.getX(tickProgress), player.getY(tickProgress), this.screenWidth, this.screenHeight, tickProgress);
	}

	// From the player, in world pixels
	private double getCursorDistance(double tickProgress) {
		Player player = this.match.getPlayer();
		return this.getWorldCursor(tickProgress).distance(player.getX(tickProgress), player.getY(tickProgress));
	}

	// 1 if one of the keys is held, else 0
	private int keyDirection(int keyCode, int otherKeyCode) {
		return this.isKeyDown(keyCode) || this.isKeyDown(otherKeyCode) ? 1 : 0;
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		this.screenWidth = renderWidth;
		this.screenHeight = renderHeight;

		double tickProgress = this.stateHandler.getTickProgress();
		Player player = this.match.getPlayer();
		if(player == null) {
			// Only for a moment, until the host tells where the player is
			g.setColor(MatchState.MESSAGE_COLOR);
			g.drawString(MatchState.LOADING_TEXT, (renderWidth - g.getFontMetrics().stringWidth(MatchState.LOADING_TEXT)) / 2, renderHeight / 2);
			return;
		}
		if(player.getLife().isDead()) {
			this.renderDeath(g, player.getLife(), renderWidth, renderHeight);
			this.renderPing(g);
			this.renderCounters(g, renderWidth);
			this.notifications.render(g, renderWidth / 2, MatchState.HELP_HEIGHT + 10);
			return;
		}
		Graphics2D worldG = (Graphics2D) g.create(0, 0, renderWidth, renderHeight);
		worldG.transform(this.camera.getTransform(player.getX(tickProgress), player.getY(tickProgress), renderWidth, renderHeight, tickProgress));
		MatchConfig config = this.match.getConfig();
		MapRenderer.render(worldG, this.match.getMap());
		MapRenderer.renderDestructibles(worldG, this.match.getMap(), config.destructiblesHp.get(), null);
		FieldOfView view = this.createView(player, tickProgress);
		FovRenderer.render(worldG, view, config.darkness.get());
		MapRenderer.renderDestructibles(worldG, this.match.getMap(), config.destructiblesHp.get(), view);
		this.renderSeen(worldG, view, tickProgress);
		boolean isAimShown = this.hasCursor && !this.isBagOpen;
		if(isAimShown && !player.isGunUsed()) {
			this.renderThrowAim(worldG, player, tickProgress);
		} else if(isAimShown && player.getGunSettings() != null) {
			this.renderAim(worldG, player, tickProgress);
		}
		this.renderPlayer(worldG, this.session.getClient().getPlayerId(), player, tickProgress);
		this.hitFeedback.renderArrows(worldG, player, tickProgress);
		// Always as big as without the zoom
		double zoom = this.camera.getZoom(tickProgress);
		this.damageFeedback.render(worldG, player.getRadius(), zoom);
		worldG.translate(player.getX(tickProgress), player.getY(tickProgress));
		worldG.scale(zoom, zoom);
		worldG.translate(-player.getX(tickProgress), -player.getY(tickProgress));
		this.renderPrompt(worldG, player, tickProgress);
		if(this.isInEquipment() && !this.isBagOpen && config.bag.get()) {
			this.renderEquipmentPrompt(worldG, player, tickProgress);
		}
		worldG.dispose();
		this.hitFeedback.renderFlash(g, renderWidth, renderHeight);
		this.renderPointers(g, this.camera.getTransform(player.getX(tickProgress), player.getY(tickProgress), renderWidth, renderHeight, tickProgress), renderWidth, renderHeight, tickProgress);

		// TODO Phase 8: show the dodges in the HUD
		String helpText = MatchState.HELP_TEXT + player.getDodgeCharges();
		int textWidth = g.getFontMetrics().stringWidth(helpText);
		g.setColor(MatchState.HELP_BACKGROUND_COLOR);
		g.fillRect((renderWidth - textWidth) / 2 - 10, 0, textWidth + 20, MatchState.HELP_HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(helpText, (renderWidth - textWidth) / 2, 16);

		this.renderPing(g);
		this.renderCounters(g, renderWidth);
		int slotsTop = renderHeight - MatchState.SLOT_BOTTOM - MatchState.SLOT_HEIGHT;
		this.renderGunSlots(g, player.getGunSlots(), player.isGunUsed(), renderWidth / 2 - MatchState.BAR_WIDTH / 2, slotsTop);
		this.renderLife(g, player.getLife(), player.getMaximumHp(), renderWidth / 2, slotsTop - MatchState.SLOT_GAP);
		this.renderThrowableSlots(g, player.getThrowables(), renderWidth / 2 - MatchState.BAR_WIDTH / 2 - MatchState.SLOT_GAP - MatchState.THROWABLE_SLOT_WIDTH, slotsTop);
		if(!this.isBagOpen) {
			this.renderStoredEffects(g, player.getThrowables(), renderHeight - MatchState.SLOT_BOTTOM);
		}
		int effectsHeight = this.renderEffects(g, player.getEffects(), renderWidth / 2, MatchState.HELP_HEIGHT + 10);
		this.notifications.render(g, renderWidth / 2, MatchState.HELP_HEIGHT + 10 + effectsHeight);

		if(this.isBagOpen) {
			this.updateBag();
			if(this.isEquipmentOpen()) {
				this.equipment.render(g);
			}
			this.bag.render(g);
			this.equipment.renderDragged(g);
		} else if(this.hasCursor) {
			// As wide as where the bullets can go, at this distance
			double spread = this.getCursorDistance(tickProgress) * Math.tan(Math.toRadians(Math.min(MatchState.MAX_SHOWN_SPREAD, player.getSpread())));
			AimRenderer.renderReticle(g, this.cursorX, this.cursorY, this.camera.getScale(renderWidth, renderHeight), spread / zoom);
		}
		if(player.getFlashOpacity() > 0) {
			g.setColor(new Color(255, 255, 255, (int) Math.round(255 * player.getFlashOpacity())));
			g.fillRect(0, 0, renderWidth, renderHeight);
		}
	}

	// Arrows at the border of the screen, for the highlighted players who are farther
	private void renderPointers(Graphics2D g, AffineTransform transform, int renderWidth, int renderHeight, double tickProgress) {
		for(Map.Entry<Integer, Player> other: this.match.getOthers().entrySet()) {
			PlayerInfo info = this.session.getClient().getPlayer(other.getKey());
			Player player = other.getValue();
			if(info == null || !player.isHighlighted()) {
				continue;
			}
			Point2D point = transform.transform(new Point2D.Double(player.getX(tickProgress), player.getY(tickProgress)), null);
			double toX = point.getX() - renderWidth / 2.0;
			double toY = point.getY() - renderHeight / 2.0;
			// How many times farther than the border
			double ratio = Math.max(Math.abs(toX) / (renderWidth / 2.0 - MatchState.POINTER_MARGIN), Math.abs(toY) / (renderHeight / 2.0 - MatchState.POINTER_MARGIN));
			if(ratio > 1) {
				AimRenderer.renderPointer(g, renderWidth / 2.0 + toX / ratio, renderHeight / 2.0 + toY / ratio, Math.atan2(toY, toX), new Color(info.getColor()));
			}
		}
	}

	// Like updateAimAngle
	private static double getAimAngle(Player player, Point2D cursor, double x, double y) {
		return cursor.distance(x, y) < MatchState.MIN_AIM_DISTANCE ? player.getAngle() : Math.atan2(cursor.getY() - y, cursor.getX() - x);
	}

	private void renderThrowAim(Graphics2D worldG, Player player, double tickProgress) {
		Point2D cursor = this.getWorldCursor(tickProgress);
		double x = player.getX(tickProgress);
		double y = player.getY(tickProgress);
		double angle = MatchState.getAimAngle(player, cursor, x, y);
		ThrowableType type = player.getSelectedThrowable();
		if(player.getSelectedEffect() != null) {
			AimRenderer.renderThrow(worldG, player, angle, Projectile.getLandingDistance(this.match.getConfig(), this.match.getMap(), this.match.getConfig().effectThrowRange.get(), x, y, angle, cursor.distance(x, y)), tickProgress);
		} else if(Projectile.isBouncing(type)) {
			AimRenderer.renderRicochet(worldG, player, Projectile.getAimPoints(this.match.getConfig(), this.match.getMap(), x, y, angle), tickProgress);
		} else {
			AimRenderer.renderThrow(worldG, player, angle, Projectile.getLandingDistance(this.match.getConfig(), this.match.getMap(), type, x, y, angle, cursor.distance(x, y)), tickProgress);
		}
	}

	private void renderAim(Graphics2D worldG, Player player, double tickProgress) {
		Point2D cursor = this.getWorldCursor(tickProgress);
		if(!player.getGunState().accessories.contains(AccessoryType.AIMING_LINE)) {
			AimRenderer.renderLine(worldG, player, cursor, tickProgress);
			return;
		}
		double x = player.getX(tickProgress);
		double y = player.getY(tickProgress);
		double angle = MatchState.getAimAngle(player, cursor, x, y);
		double length = player.getGunSettings().range.get() * this.match.getConfig().aimingLine.strength.get() / 100;
		boolean isStoppedByAll = this.match.getConfig().destructiblesBlockBullets.get();
		double freeLength = isStoppedByAll ? this.match.getMap().getFreeDistance(x, y, Math.cos(angle), Math.sin(angle), length) : this.match.getMap().getWallDistance(x, y, Math.cos(angle), Math.sin(angle), length);
		AimRenderer.renderRedLine(worldG, player, angle, freeLength, tickProgress);
	}

	// Everything that is hidden outside of the field of view
	private void renderSeen(Graphics2D worldG, FieldOfView view, double tickProgress) {
		boolean isHiding = this.match.getConfig().hideOutsideFov.get();
		Graphics2D g = (Graphics2D) worldG.create();
		if(isHiding) {
			// Someone half behind a wall is half drawn
			g.clip(view.getShape());
		}
		// Under everything else
		for(ProjectileView projectile: this.match.getProjectiles()) {
			if(projectile.getEffect() != null && projectile.isLanded()) {
				EffectRenderer.renderArea(g, projectile.getEffect(), projectile.getX(tickProgress), projectile.getY(tickProgress), this.match.getConfig().getEffect(projectile.getEffect()).areaRadius.get());
			}
		}
		for(GroundItem item: this.match.getGroundItems()) {
			this.renderItem(g, item);
		}
		// A mine that waits looks like the one to pick up, but with a red dot
		for(ProjectileView projectile: this.match.getProjectiles()) {
			this.renderProjectile(g, projectile, tickProgress);
		}
		MatchConfig config = this.match.getConfig();
		for(TargetState target: this.match.getTargets()) {
			TargetRenderer.render(g, target, Function.getColorFromHex(config.getTargetColor(target.type)), config.targetHp.get(), tickProgress);
		}
		// Under the players: a bullet starts at the center of its shooter
		for(MatchView.BulletView bullet: this.match.getBullets()) {
			if(bullet.isFlying()) {
				BulletRenderer.render(g, bullet.getBullet(), tickProgress);
			}
		}
		for(Map.Entry<Integer, Player> other: this.match.getOthers().entrySet()) {
			if(!other.getValue().isHighlighted()) {
				this.renderPlayer(g, other.getKey(), other.getValue(), tickProgress);
			}
		}
		for(ExplosionView explosion: this.match.getExplosions()) {
			Explosion state = explosion.getExplosion();
			ThrowableRenderer.renderExplosion(g, state.type, state.x, state.y, this.match.getConfig().getThrowable(state.type).blastRadius.get(), explosion.getProgress());
		}
		g.dispose();
		// Never hidden
		for(Map.Entry<Integer, Player> other: this.match.getOthers().entrySet()) {
			if(other.getValue().isHighlighted()) {
				this.renderPlayer(worldG, other.getKey(), other.getValue(), tickProgress);
			}
		}
		// Not cut: half of the circle is on the wall
		for(MatchView.BulletView bullet: this.match.getBullets()) {
			if(bullet.getImpactProgress() >= 0 && (!isHiding || MatchState.isImpactSeen(bullet.getBullet(), view))) {
				BulletRenderer.renderImpact(worldG, bullet.getBullet(), bullet.getImpactProgress());
			}
		}
	}

	private void renderProjectile(Graphics2D g, ProjectileView projectile, double tickProgress) {
		double x = projectile.getX(tickProgress);
		double y = projectile.getY(tickProgress);
		if(projectile.getEffect() != null) {
			if(!projectile.isLanded()) {
				ThrowableRenderer.renderBall(g, EffectRenderer.getColor(projectile.getEffect()), x, y, this.match.getConfig().getThrowableRadius());
			}
		} else if(projectile.getType() == ThrowableType.MINE && projectile.isLanded()) {
			ThrowableRenderer.renderMine(g, x, y);
		} else {
			ThrowableRenderer.renderBall(g, ThrowableRenderer.getColor(projectile.getType()), x, y, this.match.getConfig().getThrowableRadius());
		}
	}

	private void renderItem(Graphics2D g, GroundItem item) {
		if(item instanceof GroundGun) {
			GunType type = ((GroundGun) item).type;
			double scale = MatchState.GROUND_GUN_SCALE;
			GunRenderer.render(g, type, this.getColor(type), item.x - GunRenderer.WIDTH * scale / 2, item.y - GunRenderer.HEIGHT * scale / 2, scale);
		} else if(item instanceof GroundAmmo) {
			List<Color> colors = new ArrayList<Color>();
			((GroundAmmo) item).types.forEach(type -> colors.add(this.getColor(type)));
			AmmoRenderer.render(g, colors, item.x, item.y);
		} else if(item instanceof GroundPickup) {
			PickupRenderer.render(g, ((GroundPickup) item).type, item.x, item.y);
		} else if(item instanceof GroundAccessory) {
			AccessoryRenderer.render(g, ((GroundAccessory) item).type, item.x, item.y, 1);
		} else if(item instanceof GroundEffect && ((GroundEffect) item).isStored) {
			EffectRenderer.renderStored(g, ((GroundEffect) item).type, item.x, item.y, 1);
		} else if(item instanceof GroundEffect) {
			EffectRenderer.render(g, ((GroundEffect) item).type, item.x, item.y);
		} else if(item instanceof GroundThrowable) {
			ThrowableRenderer.renderDiamond(g, ((GroundThrowable) item).type, item.x, item.y, 1);
		}
	}

	private Color getColor(GunType type) {
		return Function.getColorFromHex(this.match.getConfig().getGun(type).color.get());
	}

	// All the near guns, next to the player, in world pixels. It also works for a gun behind the player.
	// The one that F picks up has a border. The list grows upwards, to never hide what the player aims at on the side.
	private void renderPrompt(Graphics2D g, Player player, double tickProgress) {
		List<GroundGun> guns = this.match.getGunsToPickUp();
		if(guns.isEmpty()) {
			return;
		}
		GroundGun chosenGun = this.match.getGunToPickUp();
		Font oldFont = g.getFont();
		g.setFont(MatchState.PROMPT_FONT);
		int keyWidth = g.getFontMetrics().stringWidth(MatchState.PROMPT_KEY);
		int width = 0;
		for(GroundGun gun: guns) {
			width = Math.max(width, keyWidth + g.getFontMetrics().stringWidth(gun.type.getTitle()) + MatchState.PROMPT_ACCESSORY_WIDTH * gun.accessories.size() + MatchState.PROMPT_MARGIN * 2);
		}
		int x = (int) (player.getX(tickProgress) + player.getRadius()) + 7;
		int height = guns.size() * MatchState.PROMPT_ROW_HEIGHT + (guns.size() > 1 ? MatchState.PROMPT_HELP_HEIGHT : 0);
		int y = (int) (player.getY(tickProgress) - player.getRadius()) - 7 - height;
		for(GroundGun gun: guns) {
			boolean isChosen = gun == chosenGun;
			g.setColor(isChosen ? MatchState.SLOT_COLOR : MatchState.OTHER_SLOT_COLOR);
			g.fillRect(x, y, width, MatchState.PROMPT_ROW_HEIGHT);
			g.setColor(this.getColor(gun.type));
			g.drawString(gun.type.getTitle(), x + MatchState.PROMPT_MARGIN + keyWidth, y + 16);
			int accessoryX = x + MatchState.PROMPT_MARGIN + keyWidth + g.getFontMetrics().stringWidth(gun.type.getTitle()) + MatchState.PROMPT_ACCESSORY_WIDTH * 2 / 3;
			for(AccessoryType accessory: gun.accessories) {
				AccessoryRenderer.render(g, accessory, accessoryX, y + MatchState.PROMPT_ROW_HEIGHT / 2.0, MatchState.PROMPT_ACCESSORY_SCALE);
				accessoryX += MatchState.PROMPT_ACCESSORY_WIDTH;
			}
			if(isChosen) {
				if(guns.size() > 1) {
					g.setColor(this.getColor(gun.type));
					g.drawRect(x, y, width - 1, MatchState.PROMPT_ROW_HEIGHT - 1);
				}
				g.setColor(Color.WHITE);
				g.drawString(MatchState.PROMPT_KEY, x + MatchState.PROMPT_MARGIN, y + 16);
			}
			y += MatchState.PROMPT_ROW_HEIGHT;
		}
		if(guns.size() > 1) {
			g.setFont(MatchState.PROMPT_HELP_FONT);
			g.setColor(MatchState.SLOT_COLOR);
			g.fillRect(x, y, g.getFontMetrics().stringWidth(MatchState.PROMPT_HELP_TEXT) + MatchState.PROMPT_MARGIN * 2, MatchState.PROMPT_HELP_HEIGHT);
			g.setColor(Color.WHITE);
			g.drawString(MatchState.PROMPT_HELP_TEXT, x + MatchState.PROMPT_MARGIN, y + 13);
		}
		g.setFont(oldFont);
	}

	// Under the player: the guns to pick up are above
	private void renderEquipmentPrompt(Graphics2D g, Player player, double tickProgress) {
		Font oldFont = g.getFont();
		g.setFont(MatchState.PROMPT_FONT);
		int keyWidth = g.getFontMetrics().stringWidth(MatchState.EQUIPMENT_KEY);
		int x = (int) (player.getX(tickProgress) + player.getRadius()) + 7;
		int y = (int) (player.getY(tickProgress) + player.getRadius()) + 7;
		g.setColor(MatchState.SLOT_COLOR);
		g.fillRect(x, y, keyWidth + g.getFontMetrics().stringWidth(MatchState.EQUIPMENT_TEXT) + MatchState.PROMPT_MARGIN * 2, MatchState.PROMPT_ROW_HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(MatchState.EQUIPMENT_KEY + MatchState.EQUIPMENT_TEXT, x + MatchState.PROMPT_MARGIN, y + 16);
		g.setFont(oldFont);
	}

	// Just before the wall, which is not in the field of view
	private static boolean isImpactSeen(Bullet bullet, FieldOfView view) {
		double x = bullet.getX(1) - Math.cos(bullet.getAngle()) * bullet.getRadius();
		double y = bullet.getY(1) - Math.sin(bullet.getAngle()) * bullet.getRadius();
		return view.getShape().contains(x, y);
	}

	// Hides the match: a dead player cannot watch the others
	private void renderDeath(Graphics2D g, LifeState life, int renderWidth, int renderHeight) {
		g.setColor(MatchState.DEATH_COLOR);
		g.fillRect(0, 0, renderWidth, renderHeight);
		g.setColor(Color.WHITE);
		Font oldFont = g.getFont();
		g.setFont(MatchState.DEATH_FONT);
		String countdown = String.valueOf((int) Math.ceil(life.respawnLeft));
		g.drawString(countdown, (renderWidth - g.getFontMetrics().stringWidth(countdown)) / 2, renderHeight / 2 + 40);
		g.setFont(MatchState.AMMO_FONT);
		g.drawString(MatchState.DEATH_TEXT, (renderWidth - g.getFontMetrics().stringWidth(MatchState.DEATH_TEXT)) / 2, renderHeight / 2 - 40);
		g.setFont(oldFont);
	}

	// Icons side by side, with the time that is left. Returns the height that they take, 0 without any.
	private int renderEffects(Graphics2D g, EffectsState effects, int centerX, int top) {
		List<EffectType> types = new ArrayList<EffectType>();
		for(EffectType type: EffectType.values()) {
			if(effects.isActive(type)) {
				types.add(type);
			}
		}
		int space = MatchState.EFFECT_SIZE + MatchState.EFFECT_GAP;
		int x = centerX - (types.size() * space - MatchState.EFFECT_GAP) / 2;
		for(EffectType type: types) {
			double center = MatchState.EFFECT_SIZE / 2.0;
			g.setColor(MatchState.SLOT_COLOR);
			g.fillRect(x, top, MatchState.EFFECT_SIZE, MatchState.EFFECT_SIZE);
			if(type.isMalus()) {
				g.setColor(MatchState.MALUS_COLOR);
				g.drawRect(x, top, MatchState.EFFECT_SIZE - 1, MatchState.EFFECT_SIZE - 1);
			}
			EffectRenderer.render(g, type, x + center, top + center);
			EffectRenderer.renderTime(g, x + center, top + center, center - 1, effects.getSecondsLeft(type) / this.match.getConfig().getEffect(type).duration.get());
			x += space;
		}
		return types.isEmpty() ? 0 : space;
	}

	// Same width as the gun slots. maximumHp: with the bonuses
	private void renderLife(Graphics2D g, LifeState life, int maximumHp, int centerX, int bottom) {
		int x = centerX - MatchState.BAR_WIDTH / 2;
		MatchState.renderBar(g, x, bottom - 12, 12, (double) life.hp / maximumHp, Color.WHITE);
		if(life.isUnbreakable()) {
			// The time that is left. The normal shield comes back after it.
			MatchState.renderBar(g, x, bottom - 20, 5, life.unbreakableLeft / this.match.getConfig().unbreakableShieldDuration.get(), MatchState.UNBREAKABLE_SHIELD_COLOR);
		} else {
			MatchState.renderBar(g, x, bottom - 20, 5, (double) life.shield / Math.max(1, this.match.getConfig().maximumShield.get()), PickupRenderer.SHIELD_COLOR);
		}
	}

	// progress: from 0 to 1
	private static void renderBar(Graphics2D g, int x, int y, int height, double progress, Color color) {
		g.setColor(MatchState.EMPTY_BAR_COLOR);
		g.fillRect(x, y, MatchState.BAR_WIDTH, height);
		g.setColor(color);
		// At least one pixel while something is left
		g.fillRect(x, y, (int) Math.ceil(MatchState.BAR_WIDTH * Math.min(1, progress)), height);
	}

	@Override
	protected boolean isVersionShown() {
		return false;
	}

	// One above the other, as high as the gun slots. Each one: its key, its icon and how many.
	private void renderThrowableSlots(Graphics2D g, ThrowableSlotsState throwables, int x, int top) {
		if(throwables.getNbSlots() == 0) {
			return;
		}
		Font oldFont = g.getFont();
		int height = (MatchState.SLOT_HEIGHT - MatchState.SLOT_GAP * (throwables.getNbSlots() - 1)) / throwables.getNbSlots();
		for(int i = 0; i < throwables.getNbSlots(); i++) {
			int y = top + i * (height + MatchState.SLOT_GAP);
			ThrowableType type = throwables.getType(i);
			boolean isSelected = i == throwables.selected;
			g.setColor(isSelected ? MatchState.SLOT_COLOR : MatchState.OTHER_SLOT_COLOR);
			g.fillRect(x, y, MatchState.THROWABLE_SLOT_WIDTH, height);
			int textY = y + height / 2 + 5;
			g.setFont(MatchState.THROWABLE_KEY_FONT);
			g.setColor(Color.LIGHT_GRAY);
			g.drawString(MatchState.THROWABLE_KEYS[i], x + 4, textY - 1);
			if(type == null) {
				continue;
			}
			ThrowableRenderer.renderDiamond(g, type, x + MatchState.THROWABLE_SLOT_WIDTH / 2.0, y + height / 2.0, MatchState.THROWABLE_SLOT_SCALE);
			g.setFont(MatchState.SLOT_FONT);
			g.setColor(isSelected ? Color.WHITE : Color.LIGHT_GRAY);
			g.drawString(String.valueOf(throwables.getCount(i)), x + MatchState.THROWABLE_SLOT_WIDTH - 13, textY);
			if(isSelected) {
				g.setColor(ThrowableRenderer.getColor(type));
				g.drawRect(x, y, MatchState.THROWABLE_SLOT_WIDTH - 1, height - 1);
			}
		}
		g.setFont(oldFont);
	}

	// Bottom left, one above the other, with their keys
	private void renderStoredEffects(Graphics2D g, ThrowableSlotsState throwables, int bottom) {
		Font oldFont = g.getFont();
		g.setFont(MatchState.SLOT_FONT);
		int space = MatchState.STORED_SLOT_HEIGHT + MatchState.SLOT_GAP;
		int y = bottom - throwables.getNbEffectSlots() * space + MatchState.SLOT_GAP;
		for(int i = 0; i < throwables.getNbEffectSlots(); i++) {
			EffectType type = throwables.getEffect(i);
			boolean isSelected = i + ThrowableSlotsState.FIRST_EFFECT == throwables.selected;
			g.setColor(isSelected ? MatchState.SLOT_COLOR : MatchState.OTHER_SLOT_COLOR);
			g.fillRect(MatchState.SLOT_BOTTOM, y, MatchState.STORED_SLOT_WIDTH, MatchState.STORED_SLOT_HEIGHT);
			g.setColor(isSelected ? Color.WHITE : Color.LIGHT_GRAY);
			g.drawString(String.valueOf(i + 1), MatchState.SLOT_BOTTOM + 5, y + MatchState.STORED_SLOT_HEIGHT / 2 + 5);
			if(isSelected) {
				g.drawRect(MatchState.SLOT_BOTTOM, y, MatchState.STORED_SLOT_WIDTH - 1, MatchState.STORED_SLOT_HEIGHT - 1);
			}
			if(type != null) {
				EffectRenderer.renderStored(g, type, MatchState.SLOT_BOTTOM + MatchState.STORED_SLOT_WIDTH - 19, y + MatchState.STORED_SLOT_HEIGHT / 2.0, MatchState.STORED_SLOT_SCALE);
			}
			y += space;
		}
		g.setFont(oldFont);
	}

	// isUsed: false when a throwable is selected instead
	private void renderGunSlots(Graphics2D g, GunSlotsState guns, boolean isUsed, int left, int top) {
		Font oldFont = g.getFont();
		g.setFont(MatchState.SLOT_FONT);
		int width = (MatchState.BAR_WIDTH - MatchState.SLOT_GAP * (guns.getNbSlots() - 1)) / guns.getNbSlots();
		for(int i = 0; i < guns.getNbSlots(); i++) {
			int x = left + i * (width + MatchState.SLOT_GAP);
			GunState gun = guns.getGun(i);
			boolean isSelected = isUsed && gun != null && i == guns.selected;
			g.setColor(isSelected ? MatchState.SLOT_COLOR : MatchState.OTHER_SLOT_COLOR);
			g.fillRect(x, top, width, MatchState.SLOT_HEIGHT);
			if(gun == null) {
				continue;
			}
			Color color = this.getColor(gun.type);
			GunRenderer.render(g, gun.type, color, x + (width - GunRenderer.WIDTH * MatchState.SLOT_GUN_SCALE) / 2, top + 4, MatchState.SLOT_GUN_SCALE);
			if(isSelected) {
				g.setColor(color);
				g.drawRect(x, top, width - 1, MatchState.SLOT_HEIGHT - 1);
			}
			// On the left side, from top to bottom
			int accessoryY = top + 6;
			for(AccessoryType accessory: gun.accessories) {
				AccessoryRenderer.render(g, accessory, x + 9, accessoryY, MatchState.SLOT_ACCESSORY_SCALE);
				accessoryY += MatchState.SLOT_ACCESSORY_SPACE;
			}
			String text = MatchState.getAmmoText(gun);
			g.setColor(isSelected ? Color.WHITE : Color.LIGHT_GRAY);
			g.drawString(text, x + (width - g.getFontMetrics().stringWidth(text)) / 2, top + MatchState.SLOT_HEIGHT - 6);
		}
		g.setFont(oldFont);
	}

	private static String getAmmoText(GunState gun) {
		if(gun.reloadLeft > 0) {
			return "Reloading...";
		}
		return gun.magazine == 0 && gun.ammo == 0 ? "No ammo" : gun.magazine + " / " + gun.ammo;
	}

	// Under the FPS
	// TODO Phase 8: also show the pings of the others, in the scoreboard
	private void renderPing(Graphics2D g) {
		if(this.session.getClient().isTraining()) {
			return;
		}
		int ping = this.session.getClient().getPing(this.session.getClient().getPlayerId());
		String text = ping < 0 ? "Ping: ..." : "Ping: " + ping + " ms";
		g.setColor(MatchState.HELP_BACKGROUND_COLOR);
		g.fillRect(0, MatchState.HELP_HEIGHT, g.getFontMetrics().stringWidth(text) + 10, 20);
		g.setColor(Color.WHITE);
		g.drawString(text, 5, MatchState.HELP_HEIGHT + 14);
	}

	// Kills in blue, deaths in red
	// TODO Phase 8: put the minimap under them
	private void renderCounters(Graphics2D g, int renderWidth) {
		Score score = this.session.getClient().getScore(this.session.getClient().getPlayerId());
		int x = renderWidth - MatchState.COUNTER_WIDTH * 2;
		MatchState.renderCounter(g, x, score.kills, MatchState.KILLS_COLOR);
		MatchState.renderCounter(g, x + MatchState.COUNTER_WIDTH, score.deaths, MatchState.DEATHS_COLOR);
		if(!this.session.getClient().isTraining()) {
			this.renderTimer(g, x);
		}
	}

	// Under the counters, with the same width
	private void renderTimer(Graphics2D g, int x) {
		Font oldFont = g.getFont();
		g.setFont(MatchState.TIMER_FONT);
		g.setColor(MatchState.HELP_BACKGROUND_COLOR);
		g.fillRect(x, MatchState.COUNTER_HEIGHT, MatchState.COUNTER_WIDTH * 2, MatchState.TIMER_HEIGHT);
		g.setColor(Color.WHITE);
		String text = MatchState.getTimeText(this.session.getClient().getTimeLeft());
		g.drawString(text, x + (MatchState.COUNTER_WIDTH * 2 - g.getFontMetrics().stringWidth(text)) / 2, MatchState.COUNTER_HEIGHT + 17);
		g.setFont(oldFont);
	}

	// Rounded up: 0:00 is the end
	static String getTimeText(double seconds) {
		int left = (int) Math.ceil(Math.max(0, seconds));
		return String.format("%d:%02d", left / 60, left % 60);
	}

	private static void renderCounter(Graphics2D g, int x, int count, Color color) {
		Font oldFont = g.getFont();
		g.setFont(MatchState.AMMO_FONT);
		g.setColor(color);
		g.fillRect(x, 0, MatchState.COUNTER_WIDTH, MatchState.COUNTER_HEIGHT);
		g.setColor(Color.WHITE);
		String text = String.valueOf(count);
		g.drawString(text, x + (MatchState.COUNTER_WIDTH - g.getFontMetrics().stringWidth(text)) / 2, 21);
		g.setFont(oldFont);
	}

	// The name and color can come just after the first position
	private void renderPlayer(Graphics2D g, int id, Player player, double tickProgress) {
		PlayerInfo info = this.session.getClient().getPlayer(id);
		if(info != null) {
			PlayerRenderer.render(g, player, new Color(info.getColor()), tickProgress);
		}
	}

	@Override
	public void closeState() {
		this.session.close();
		this.stateHandler.setCursorVisible(true);
	}

// ======================================================================================================================================================
	@Override
	public void keyPressed(int keyCode) {
		if(keyCode == KeyEvent.VK_ESCAPE && this.isBagOpen) {
			this.setBagOpen(false);
		} else if(keyCode == KeyEvent.VK_ESCAPE) {
			// TODO Phase 8: open the pause menu instead
			this.showResults(this.session.isHost() ? "You ended the match." : "You left the match.");
		} else if(!this.heldKeys.add(keyCode)) {
			return;
		} else if(keyCode == KeyEvent.VK_B) {
			Player player = this.match.getPlayer();
			if(this.isBagOpen || this.match.getConfig().bag.get() && player != null && !player.getLife().isDead()) {
				this.setBagOpen(!this.isBagOpen);
			}
		} else if(keyCode == KeyEvent.VK_SPACE) {
			this.isDodgeAsked = true;
		} else if(keyCode == KeyEvent.VK_F) {
			GroundGun gun = this.match.getGunToPickUp();
			this.askedGun = gun == null ? 0 : gun.id;
			this.lastAskedGun = gun == null ? this.lastAskedGun : gun;
		} else if(keyCode == KeyEvent.VK_Q && this.isKeyDown(KeyEvent.VK_CONTROL)) {
			this.isDropAsked = true;
		} else if(keyCode == KeyEvent.VK_G) {
			this.askedThrowableSlot = 1;
		} else if(MatchState.getEffectKey(keyCode) != 0) {
			this.askedThrowableSlot = ThrowableSlotsState.FIRST_EFFECT + MatchState.getEffectKey(keyCode);
		} else if(keyCode == KeyEvent.VK_R) {
			this.isReloadAsked = true;
		}
	}

	// From 1 to 6, on both parts of the keyboard. 0 for another key
	private static int getEffectKey(int keyCode) {
		int number = keyCode >= KeyEvent.VK_NUMPAD0 ? keyCode - KeyEvent.VK_NUMPAD0 : keyCode - KeyEvent.VK_0;
		return number >= 1 && number <= MatchState.NB_EFFECT_KEYS ? number : 0;
	}

	@Override
	public void mouseClicked(int x, int y, int button) {
	}

	@Override
	public void mousePressed(int x, int y, int button) {
		if(this.isBagOpen) {
			if(button == MouseEvent.BUTTON1 && this.match.getPlayer() != null) {
				this.mouseMoved(x, y);
				this.updateBag();
				this.bag.press();
				if(!this.bag.isDragging() && this.isEquipmentOpen()) {
					this.equipment.press();
				}
			}
		} else if(button == MouseEvent.BUTTON1) {
			this.isFireAsked = true;
		} else if(button == MouseEvent.BUTTON2) {
			this.askedThrowableSlot = 2;
		} else if(button == MouseEvent.BUTTON3) {
			this.match.chooseNextGun();
		}
	}

	@Override
	public void mouseReleased(int x, int y, int button) {
		if(this.isBagOpen && button == MouseEvent.BUTTON1 && this.match.getPlayer() != null) {
			this.mouseMoved(x, y);
			this.updateBag();
			this.releaseEquipment();
			BagAction action = this.bag.release();
			this.askedBagAction = action == null ? this.askedBagAction : action;
		}
	}

	// Released outside of the bag, it goes back
	private void releaseEquipment() {
		EquipmentItem item = this.equipment.getDragged();
		if(item == null) {
			return;
		}
		Player player = this.match.getPlayer();
		boolean isClick = this.equipment.isClick();
		int slot = isClick ? item.findSlot(this.match.getConfig(), player.getGunSlots(), player.getThrowables()) : this.bag.getOfferedSlot();
		this.equipment.cancelDrag();
		if(slot != -1) {
			this.session.getClient().take(item, slot);
		} else if(isClick) {
			this.notifications.add(this.equipment.isAvailable(item) ? MatchState.FULL_TEXT : MatchState.UNAVAILABLE_TEXT);
		}
	}

	@Override
	public void mouseDragged(int x, int y) {
		this.mouseMoved(x, y);
	}

	@Override
	public void mouseMoved(int x, int y) {
		this.hasCursor = true;
		this.cursorX = x;
		this.cursorY = y;
		if(!this.isBagOpen) {
			this.aimCursorX = x;
			this.aimCursorY = y;
		}
	}

	@Override
	public void mouseWheelMoved(int rotation) {
		if(this.isBagOpen) {
			return;
		}
		if(!this.isKeyDown(KeyEvent.VK_CONTROL)) {
			this.isSwitchAsked = true;
		} else if(this.match.getPlayer() != null && this.match.getPlayer().getMaximumZoom() > 1) {
			// Down to see farther
			this.wantedZoom = Math.max(1, Math.min(this.match.getPlayer().getMaximumZoom(), this.getZoom() + rotation * MatchState.ZOOM_STEP));
		}
	}
}
