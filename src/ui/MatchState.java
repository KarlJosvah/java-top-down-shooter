package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.AffineTransform;

import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;

import tools.Function;
import tools.AssetsLoader;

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
import game.Noise;
import game.FieldOfView;
import game.DamageNumber;
import game.PlayerInput;
import game.Projectile;
import game.Explosion;
import game.ExplosionView;
import game.ProjectileView;
import game.GroundThrowable;
import game.ThrowableSlotsState;

import config.Binding;
import config.Control;
import config.Controls;
import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.PlayerConfig;
import config.AccessoryType;
import config.ThrowableType;

import net.Client;
import net.MatchEnd;
import net.PlayerInfo;
import net.PlayerEvent;

import render.Camera;
import render.Minimap;
import render.AimRenderer;
import render.BoxRenderer;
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

import sound.Sound;
import sound.Sounds;

import root.Main;
import root.gamestate.GameState;
import root.gamestate.GameStateHandler;

public class MatchState extends GameState {
	private static final String START_TEXT = "Esc: menu and controls";
	private static final String LOADING_TEXT = "Entering the match...";
	private static final double MIN_AIM_DISTANCE = 2;
	// In degrees
	private static final double MAX_SHOWN_SPREAD = 45;
	private static final double GROUND_GUN_SCALE = 0.5;
	// The gun that the key picks up
	private static final Color PROMPT_CHOSEN_COLOR = new Color(255, 255, 255, 48);
	private static final int PROMPT_PADDING = 4;
	private static final Font PROMPT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 15);
	private static final Font PROMPT_HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
	// After a key
	private static final String KEY_SPACE = "  ";
	private static final String EQUIPMENT_TEXT = "Equipment";
	private static final String FULL_TEXT = "No free slot: drag it on the one to replace";
	private static final String UNAVAILABLE_TEXT = "Your equipment cannot have this item now";
	private static final String PROMPT_HELP_TEXT = "%s: next";
	private static final int PROMPT_ROW_HEIGHT = 23;
	private static final int PROMPT_HELP_HEIGHT = 18;
	private static final int PROMPT_MARGIN = 7;
	private static final int PROMPT_ACCESSORY_WIDTH = 17;
	private static final double PROMPT_ACCESSORY_SCALE = 0.6;
	// Square around the middle of an item, in world pixels
	private static final double ITEM_SIZE = 14;
	private static final double ZOOM_STEP = 0.1;
	// Between the border of the screen and the arrow of a highlighted player
	private static final int POINTER_MARGIN = 12;
	// The time that is left is not exactly the one of the host
	private static final double EFFECT_MARGIN = 0.5;
	// Seconds
	private static final double NAME_FADE = 0.4;

	// The keys of what is remembered: drawn in this order
	private static final String MEMORY_AREA = "1 area ";
	private static final String MEMORY_ITEM = "2 item ";
	private static final String MEMORY_THROWABLE = "3 throwable ";
	private static final String MEMORY_TARGET = "4 target ";
	private static final String MEMORY_PLAYER = "5 player ";
	// Seconds that a player is not remembered after its death: the others are shown a bit in the past
	private static final double DEATH_MEMORY_DELAY = 0.5;

	private static final Font AMMO_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 18);
	private static final String MENU_FONT_FILE_PATH = "Android 101.ttf";
	private static final Font DEATH_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 72);
	private static final String DEATH_TEXT = "You died. Respawning in";
	// After a respawn from the menu
	private static final String GIVEN_UP_TEXT = "Respawning in";
	private static final Color DEATH_COLOR = Function.getColorFromHex("#8C1C1C");
	private static final Color MESSAGE_COLOR = Color.LIGHT_GRAY;

	private final Session session;
	private final MatchView match;
	private Camera camera = null;
	private Notifications notifications = null;
	private Controls controls = null;
	private GameLog log = null;
	private boolean isLogOpen = false;
	private PauseMenu pauseMenu = null;
	// Over the pause menu, or null
	private OptionsPanel options = null;
	private boolean isRespawnAsked = false;
	// The life that the player gave up, or -1
	private int givenUpSpawn = -1;
	private Hud hud = null;
	private HitFeedback hitFeedback = null;
	private DamageFeedback damageFeedback = null;
	private BagPanel bag = null;
	private boolean isBagOpen = false;
	// At its last key
	private boolean wasCommandLineOpen = false;
	// The last key that was pressed did something
	private boolean isKeyUsed = false;
	private EquipmentPanel equipment = null;
	private BagAction askedBagAction = null;
	// What was held in the bag or in the menu must be released before the player shoots
	// Until the button is released: the click that started the match is not a shot
	private boolean isShootIgnored = true;
	// To tell what the player found
	private GunSlotsState lastGuns = null;
	private GroundGun lastAskedGun = null;
	private EffectsState lastEffects = null;
	private ThrowableSlotsState lastThrowables = null;
	private int lastFlashTicks = 0;
	// The gun of the last zoom: its slot, or -1, its category and its maximum zoom
	private int lastZoomSlot = -1;
	private GunType lastZoomGun = null;
	private double lastMaximumZoom = 1;
	// What was selected: its slot and its name. Null before the first time of each life
	private String lastSelected = null;
	private String selectedName = "";
	private double selectedNameLeft = 0;
	private int lastSpawnNumber = -1;
	// Where the player died, or null
	private Point2D lastDeath = null;
	private double lastDeathLeft = 0;
	private boolean isDead = false;
	private MatchSounds sounds = null;
	private final Memory memory = new Memory();
	private final NoiseAreas noiseAreas;
	// Null on a map without equipment
	private Point2D equipmentCenter = null;

	// Size of the last frame
	private int screenWidth = 0;
	private int screenHeight = 0;
	private boolean hasCursor = false;
	private int cursorX = 0;
	private int cursorY = 0;
	// The last one outside of the bag and the menu: the camera and the player do not follow the cursor there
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
		MatchConfig config = this.match.getConfig();
		this.noiseAreas = new NoiseAreas(config.noiseAreaDuration.get(), config.noiseAreaRadius.get(), config.ownNoiseAreas.get());
	}

// ======================================================================================================================================================
	@Override
	public void init(GameStateHandler stateHandler) {
		__setGameStateHandler(stateHandler);
		// The rules of the host, not the ones of this computer
		this.camera = new Camera(this.match.getConfig());
		this.sounds = new MatchSounds(new Sounds(stateHandler.getPlayerConfig(), this.match.getConfig()), this.match.getConfig(), this.match.getMap());
		this.controls = new Controls(stateHandler.getPlayerConfig());
		this.notifications = new Notifications(stateHandler.getPlayerConfig().notificationDuration.get());
		this.log = new GameLog(this.controls.getFirstTitle(Control.LOG));
		this.equipment = new EquipmentPanel(this.match.getConfig());
		this.applyOptions();
		this.pauseMenu = this.createPauseMenu();
		this.equipmentCenter = this.match.getMap().getEquipmentCenter();
		this.notifications.add(MatchState.START_TEXT);
		// It can be open since the waiting room
		this.wasCommandLineOpen = stateHandler.isCommandLineOpen();
		stateHandler.setCursorVisible(this.isMouseFree());
	}

	// At the start, and each time that the player changes one
	private void applyOptions() {
		PlayerConfig config = this.stateHandler.getPlayerConfig();
		OptionsState.apply(config);
		this.notifications.setDuration(config.notificationDuration.get());
		this.log.setCloseKey(this.controls.getFirstTitle(Control.LOG));
		this.damageFeedback = new DamageFeedback(config);
		this.hitFeedback = new HitFeedback(config);
		this.hud = new Hud(this.match, config);
		// It is closed during the pause
		this.bag = new BagPanel(this.match.getConfig(), this.controls);
	}

	private void openOptions() {
		// The rules of the match cannot change
		this.options = new OptionsPanel(this.stateHandler.getPlayerConfig(), null, this.stateHandler::isKeyDown, this::applyOptions, this::closeOptions);
		this.options.update(this.screenWidth, this.screenHeight);
	}

	private void closeOptions() {
		this.options = null;
		// Its list of the keys can be another one
		this.pauseMenu = this.createPauseMenu();
		this.pauseMenu.setOpen(true);
	}

	private PauseMenu createPauseMenu() {
		Font font = null;
		try {
			font = AssetsLoader.loadFont(MatchState.MENU_FONT_FILE_PATH, Font.BOLD, 32);
		} catch(Exception e) {
			Main.throwException(e);
		}
		double window = this.match.getConfig().deathRecentHitWindow.get();
		String respawnText = "You drop your loot.";
		if(window > 0 && !this.session.getClient().isTraining()) {
			respawnText += " It is a death if another player hit you in the last " + ItemTexts.format(window) + " s.";
		}
		String quitText = this.session.getClient().isTraining() ? "Back to the lobby" : this.session.isHost() ? "Ends the match for everyone" : "The match goes on without you";
		boolean canReset = this.session.isHost() || this.match.getConfig().playersCanResetStats.get();
		return new PauseMenu(font, this.controls, respawnText, quitText, this.session.isHost() && !this.session.getClient().isTraining(), canReset);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.session.tick(elapsedSecond);
		if(this.session.getClient().getState() != Client.State.JOINED) {
			this.showResults(this.getEndText());
			return;
		}
		this.tickNotifications(elapsedSecond);
		if(this.options != null) {
			this.options.tick(elapsedSecond);
		}
		// Opposite keys cancel each other
		int directionX = (this.isHeld(Control.MOVE_RIGHT) ? 1 : 0) - (this.isHeld(Control.MOVE_LEFT) ? 1 : 0);
		int directionY = (this.isHeld(Control.MOVE_DOWN) ? 1 : 0) - (this.isHeld(Control.MOVE_UP) ? 1 : 0);
		boolean canAim = this.match.getPlayer() != null && this.hasCursor && this.screenWidth > 0 && this.screenHeight > 0;
		boolean isShootHeld = this.isHeld(Control.SHOOT);
		this.isShootIgnored &= isShootHeld;
		this.tickBag(this.stateHandler.isButtonDown(MouseEvent.BUTTON1));
		boolean isMouseFree = this.isMouseFree();
		if(canAim && !isMouseFree) {
			this.updateAimAngle();
		}
		boolean isThrowing = canAim && !this.match.getPlayer().isGunUsed();
		boolean isFiring = !isMouseFree && (this.isFireAsked || isShootHeld && !this.isShootIgnored);
		PlayerInput input = new PlayerInput(directionX, directionY, this.aimAngle, this.isDodgeAsked, isFiring, this.isReloadAsked, this.isSwitchAsked, this.isDropAsked, this.askedGun, this.askedThrowableSlot, isFiring && isThrowing ? this.getCursorDistance(1) : 0, this.askedBagAction);
		if(this.isRespawnAsked) {
			input = PlayerInput.respawn(this.aimAngle);
		} else if(this.pauseMenu.isOpen() || this.stateHandler.isCommandLineOpen()) {
			// The keys are for them
			input = new PlayerInput(0, 0, this.aimAngle, false);
		}
		this.session.getClient().play(input);
		if(this.match.getPlayer() != null) {
			this.hitFeedback.tick(elapsedSecond, this.match.getPlayer().getLife());
			this.tickDamages(elapsedSecond);
			this.tellNewAccessories(this.match.getPlayer().getGunSlots());
			this.tellNewEffects(this.match.getPlayer().getEffects());
			this.tellNewThrowables(this.match.getPlayer().getThrowables());
			this.playFlash(this.match.getPlayer().getFlashTicks());
			this.updateZoom(this.match.getPlayer());
			this.updateMemory(elapsedSecond, this.match.getPlayer());
			this.tickNoises(elapsedSecond, this.match.getPlayer());
			this.sounds.tick(this.match.getPlayer());
			this.updateSelectedName(elapsedSecond, this.match.getPlayer());
			this.updateLastDeath(elapsedSecond, this.match.getPlayer());
		}
		this.isRespawnAsked = false;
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

	// At its maximum for a gun with a scope that was just selected, or for a new scope
	private void updateZoom(Player player) {
		if(!player.isGunUsed() || player.getGunState() == null) {
			return;
		}
		int slot = player.getGunSlots().selected;
		GunType gun = player.getGunState().type;
		double maximum = player.getMaximumZoom();
		boolean isNew = slot != this.lastZoomSlot || gun != this.lastZoomGun || maximum > this.lastMaximumZoom;
		if(isNew && maximum > 1 && this.stateHandler.getPlayerConfig().autoZoom.get()) {
			this.wantedZoom = maximum;
		}
		this.lastZoomSlot = slot;
		this.lastZoomGun = gun;
		this.lastMaximumZoom = maximum;
	}

	// Before updateSelectedName too
	private void tickNoises(double elapsedSecond, Player player) {
		this.noiseAreas.tick(elapsedSecond);
		// Slow to calculate, and most of the time there is no noise
		Path2D view = null;
		Noise noise = null;
		while((noise = this.match.pollNoise()) != null) {
			view = view == null ? this.createView(player, 1).getShape() : view;
			this.noiseAreas.add(noise, view);
			this.sounds.play(noise, player);
		}
		if(player.getLife().isDead() || player.getLife().spawnNumber != this.lastSpawnNumber || !this.match.getConfig().hideOutsideFov.get()) {
			this.noiseAreas.clear();
		}
	}

	// Before updateSelectedName, which knows the last life
	private void updateMemory(double elapsedSecond, Player player) {
		MatchConfig config = this.match.getConfig();
		double duration = Math.min(config.memoryDuration.get(), this.stateHandler.getPlayerConfig().memoryDuration.get());
		if(duration <= 0 || !config.hideOutsideFov.get() || player.getLife().isDead() || player.getLife().spawnNumber != this.lastSpawnNumber) {
			this.memory.clear();
			return;
		}
		List<Memory.Thing> things = new ArrayList<Memory.Thing>();
		for(ProjectileView projectile: this.match.getProjectiles()) {
			double x = projectile.getX(1);
			double y = projectile.getY(1);
			if(projectile.isLanded() && projectile.getEffect() != null) {
				double radius = config.getEffect(projectile.getEffect()).areaRadius.get();
				things.add(new Memory.Thing(MatchState.MEMORY_AREA + projectile.getKey(), x, y, radius * 2, false, false, g -> EffectRenderer.renderArea(g, projectile.getEffect(), x, y, radius)));
			} else if(projectile.isLanded()) {
				things.add(new Memory.Thing(MatchState.MEMORY_THROWABLE + projectile.getKey(), x, y, config.getThrowableRadius() * 2, false, false, g -> this.renderProjectile(g, projectile, 1)));
			}
		}
		for(GroundItem item: this.match.getGroundItems()) {
			things.add(new Memory.Thing(MatchState.MEMORY_ITEM + item.id, item.x, item.y, MatchState.ITEM_SIZE, false, false, g -> this.renderItem(g, item)));
		}
		for(TargetState target: this.match.getTargets()) {
			things.add(new Memory.Thing(MatchState.MEMORY_TARGET + target.id, target.x, target.y, target.radius * 2, true, false, g -> this.renderTarget(g, target, 1)));
		}
		for(Map.Entry<Integer, Player> entry: this.match.getOthers().entrySet()) {
			PlayerInfo info = this.session.getClient().getPlayer(entry.getKey());
			Player other = entry.getValue();
			if(info != null) {
				things.add(new Memory.Thing(MatchState.MEMORY_PLAYER + entry.getKey(), other.getX(), other.getY(), other.getRadius() * 2, true, other.isHighlighted(), PlayerRenderer.createPicture(other, new Color(info.getColor()), 1)));
			}
		}
		this.memory.tick(elapsedSecond, this.createView(player, 1).getShape(), things, duration, config.memoryFade.get());
	}

	private void updateSelectedName(double elapsedSecond, Player player) {
		this.selectedNameLeft -= elapsedSecond;
		if(player.getLife().isDead() || player.getLife().spawnNumber != this.lastSpawnNumber) {
			// The first gun of a life is not a choice
			this.lastSpawnNumber = player.getLife().spawnNumber;
			this.lastSelected = null;
			this.selectedNameLeft = 0;
		}
		String name = "";
		if(player.getSelectedEffect() != null) {
			name = player.getSelectedEffect().getTitle();
		} else if(player.getSelectedThrowable() != null) {
			name = player.getSelectedThrowable().getTitle();
		} else if(player.getGunState() != null) {
			name = player.getGunState().type.getTitle();
		}
		String selected = player.getGunSlots().selected + " " + player.getThrowables().selected + " " + name;
		if(this.lastSelected != null && !selected.equals(this.lastSelected) && !name.isEmpty()) {
			this.selectedName = name;
			this.selectedNameLeft = this.stateHandler.getPlayerConfig().selectedNameDuration.get();
		}
		this.lastSelected = selected;
	}

	// Until the player comes back there
	private void updateLastDeath(double elapsedSecond, Player player) {
		this.lastDeathLeft -= elapsedSecond;
		if(player.getLife().isDead()) {
			if(!this.isDead) {
				this.lastDeath = new Point2D.Double(player.getX(), player.getY());
				this.lastDeathLeft = this.stateHandler.getPlayerConfig().lastDeathDuration.get();
			}
		} else if(this.lastDeathLeft <= 0 || this.lastDeath != null && this.lastDeath.distance(player.getX(), player.getY()) <= this.stateHandler.getPlayerConfig().lastDeathDistance.get()) {
			this.lastDeath = null;
		}
		this.isDead = player.getLife().isDead();
	}

	private void tickBag(boolean isButtonDown) {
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
		// Both are on the left side
		this.isLogOpen &= !isOpen;
		this.updateMouse();
	}

	private void setPaused(boolean isPaused) {
		if(this.isBagOpen) {
			this.setBagOpen(false);
		}
		this.pauseMenu.setOpen(isPaused);
		this.options = null;
		this.updateMouse();
	}

	// True when it controls something else than the player
	private boolean isMouseFree() {
		return this.isBagOpen || this.pauseMenu.isOpen() || this.stateHandler.isCommandLineOpen();
	}

	// After it changed
	private void updateMouse() {
		this.isFireAsked = false;
		this.isShootIgnored = true;
		this.stateHandler.setCursorVisible(this.isMouseFree());
		if(!this.isMouseFree()) {
			this.aimCursorX = this.cursorX;
			this.aimCursorY = this.cursorY;
		}
	}

	// choice: null for nothing
	private void choose(PauseMenu.Choice choice) {
		if(choice == PauseMenu.Choice.RESUME) {
			this.setPaused(false);
		} else if(choice == PauseMenu.Choice.RESPAWN) {
			this.isRespawnAsked = true;
			this.givenUpSpawn = this.match.getPlayer().getLife().spawnNumber;
			this.setPaused(false);
		} else if(choice == PauseMenu.Choice.OPTIONS) {
			this.openOptions();
		} else if(choice == PauseMenu.Choice.RESET || choice == PauseMenu.Choice.RESET_ALL) {
			this.session.getClient().resetStats(choice == PauseMenu.Choice.RESET_ALL);
			this.setPaused(false);
		} else if(choice == PauseMenu.Choice.QUIT) {
			this.showResults(this.session.isHost() ? "You ended the match." : "You left the match.");
		}
	}

	private void updatePauseMenu() {
		Player player = this.match.getPlayer();
		this.pauseMenu.update(this.screenWidth, this.screenHeight, player != null && !player.getLife().isDead());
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
		switch(this.session.getClient().getEndReason()) {
			case TIME_UP:
				return "Time is up.";
			case GOAL_REACHED:
				return "The goal of " + this.session.getClient().getKillGoal() + " kills is reached.";
			case AFK:
				return "You were removed: you did nothing for " + ItemTexts.format(this.match.getConfig().afkDelay.get()) + " min.";
			default:
				return "The host quit.";
		}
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
			TextLine text = EventTexts.create(event, this.match.getConfig(), this.stateHandler.getPlayerConfig().killVisuals.get());
			if(event.getType() == PlayerEvent.Type.KILLED) {
				this.memory.forget(MatchState.MEMORY_PLAYER + event.getPlayer().getId(), MatchState.DEATH_MEMORY_DELAY);
				if(event.getKiller() != null && event.getKiller().getId() == this.session.getClient().getPlayerId()) {
					this.sounds.play(Sound.KILL);
				}
			}
			this.notifications.add(text);
			this.log.add(this.match.getElapsedSecond(), text);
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
		// Only one for all the pellets
		boolean isHit = false;
		while((number = this.match.pollDamage()) != null) {
			if(this.isDamageShown(number, player)) {
				this.damageFeedback.add(number);
				int ownId = this.session.getClient().getPlayerId();
				isHit |= number.attackerId == ownId && number.targetId != ownId;
			}
		}
		if(isHit) {
			this.sounds.play(Sound.HIT);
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
		return new FieldOfView(this.match.getMap(), this.match.getConfig().destructiblesBlockVision.get(), player.getX(tickProgress), player.getY(tickProgress), player.getAngle(), player.getFovAngle(), player.getFovDistance(), player.getCircleRadius());
	}

	private void tellNewThrowables(ThrowableSlotsState throwables) {
		for(int i = 0; this.lastThrowables != null && i < throwables.getNbEffectSlots(); i++) {
			if(throwables.getEffect(i) != null && this.lastThrowables.getEffect(i) == null) {
				this.notifications.add(throwables.getEffect(i).getTitle() + " (press " + this.controls.getFirstTitle(Control.getStored(i)) + ")");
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
			this.sounds.play(Sound.FLASHBANG);
		}
		this.lastFlashTicks = flashTicks;
	}

	private void tellNewAccessories(GunSlotsState guns) {
		if(this.lastGuns != null) {
			MatchState.getNewAccessories(this.lastGuns, guns, this.lastAskedGun, this.controls.getTitle(Control.ZOOM_IN, Control.ZOOM_OUT)).forEach(this.notifications::add);
		}
		this.lastGuns = guns;
	}

	// Texts for the accessories that a gun of the player received: found, or moved from the gun that it replaces.
	// askedGun: the last one that the player wanted to pick up, or null. Its own accessories are not new. zoomKeys: told with a scope
	static List<String> getNewAccessories(GunSlotsState oldGuns, GunSlotsState guns, GroundGun askedGun, String zoomKeys) {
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
					result.add(gun.type.getTitle() + ": " + accessory.getTitle() + (accessory.isScope() ? " (" + zoomKeys + ")" : ""));
				}
			}
		}
		return result;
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

	private boolean isHeld(Control control) {
		return !this.stateHandler.isCommandLineOpen() && this.controls.isHeld(control, this.isKeyDown(KeyEvent.VK_CONTROL), binding -> binding.getType() == Binding.Type.KEY ? this.isKeyDown(binding.getCode()) : this.stateHandler.isButtonDown(binding.getCode()));
	}

	// What this key or button does now, or null
	private Control findControl(Binding.Type type, int code) {
		return this.controls.find(type, code, this.isKeyDown(KeyEvent.VK_CONTROL));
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
			this.renderOverlays(g, renderWidth, renderHeight);
			return;
		}
		if(player.getLife().isDead()) {
			this.renderDeath(g, player.getLife(), renderWidth, renderHeight);
			this.renderCommonHud(g, renderWidth, renderHeight);
			this.renderOverlays(g, renderWidth, renderHeight);
			return;
		}
		Graphics2D worldG = (Graphics2D) g.create(0, 0, renderWidth, renderHeight);
		worldG.transform(this.camera.getTransform(player.getX(tickProgress), player.getY(tickProgress), renderWidth, renderHeight, tickProgress));
		MatchConfig config = this.match.getConfig();
		MapRenderer.render(worldG, this.match.getMap());
		MapRenderer.renderDestructibles(worldG, this.match.getMap(), config.destructiblesHp.get(), null);
		FieldOfView view = this.createView(player, tickProgress);
		FovRenderer.render(worldG, view, config.darkness.get());
		this.renderNoiseAreas(worldG, view);
		this.renderMemory(worldG, view);
		MapRenderer.renderDestructibles(worldG, this.match.getMap(), config.destructiblesHp.get(), view);
		this.renderSeen(worldG, view, tickProgress);
		boolean isAimShown = this.hasCursor && !this.isMouseFree();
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

		this.hud.renderPlayer(g, player, !this.isBagOpen && !this.isLogOpen, renderWidth, renderHeight);
		boolean isZoomShown = player.getMaximumZoom() > 1 && this.stateHandler.getPlayerConfig().zoomIndicator.get();
		if(isZoomShown) {
			Hud.renderZoom(g, this.getZoom(), player.getMaximumZoom(), this.stateHandler.getPlayerConfig().zoomIndicatorSteps.get(), renderWidth, renderHeight);
		}
		this.renderCommonHud(g, renderWidth, renderHeight);
		PlayerInfo info = this.session.getClient().getPlayer(this.session.getClient().getPlayerId());
		// The equipment is at the same place
		if(info != null && !this.isEquipmentOpen()) {
			this.hud.renderMinimap(g, this.session.getClient(), view, player.getX(tickProgress), player.getY(tickProgress), new Color(info.getColor()), this.lastDeath, renderWidth, renderHeight);
		}
		if(this.selectedNameLeft > 0) {
			Hud.renderSelectedName(g, this.selectedName, Math.min(1, this.selectedNameLeft / MatchState.NAME_FADE), isZoomShown, renderWidth, renderHeight);
		}

		if(this.isBagOpen) {
			this.updateBag();
			if(this.isEquipmentOpen()) {
				this.equipment.render(g);
			}
			this.bag.render(g);
			this.equipment.renderDragged(g);
		} else if(isAimShown) {
			// As wide as where the bullets can go, at this distance
			double spread = this.getCursorDistance(tickProgress) * Math.tan(Math.toRadians(Math.min(MatchState.MAX_SHOWN_SPREAD, player.getSpread())));
			AimRenderer.renderReticle(g, this.cursorX, this.cursorY, this.camera.getScale(renderWidth, renderHeight), spread / zoom, player.isGunUsed() ? player.getReloadProgress() : -1);
		}
		if(player.getFlashOpacity() > 0) {
			g.setColor(new Color(255, 255, 255, (int) Math.round(255 * player.getFlashOpacity())));
			g.fillRect(0, 0, renderWidth, renderHeight);
			if(config.flashShowsPlayer.get()) {
				Graphics2D playerG = (Graphics2D) g.create();
				playerG.transform(this.camera.getTransform(player.getX(tickProgress), player.getY(tickProgress), renderWidth, renderHeight, tickProgress));
				this.renderPlayer(playerG, this.session.getClient().getPlayerId(), player, tickProgress);
				playerG.dispose();
			}
		}
		this.renderOverlays(g, renderWidth, renderHeight);
	}

	// Also for a dead player
	private void renderCommonHud(Graphics2D g, int renderWidth, int renderHeight) {
		Hud.renderPing(g, this.session.getClient(), renderWidth, renderHeight);
		this.hud.renderCounters(g, this.session.getClient(), renderWidth, renderHeight);
		Hud.renderNotifications(g, this.notifications, this.match.getPlayer(), renderWidth, renderHeight);
	}

	// Over everything else
	private void renderOverlays(Graphics2D g, int renderWidth, int renderHeight) {
		if(this.isLogOpen) {
			this.log.render(g, renderWidth, renderHeight);
		}
		if(this.options != null) {
			this.options.update(renderWidth, renderHeight);
			this.options.render(g);
		} else if(this.pauseMenu.isOpen()) {
			this.updatePauseMenu();
			this.pauseMenu.render(g);
		} else if(this.isHeld(Control.SCOREBOARD)) {
			new Scoreboard(this.session.getClient()).renderPanel(g, renderWidth, renderHeight);
		}
		if(this.session.getClient().getAfkSecondsLeft() >= 0) {
			Hud.renderAfkWarning(g, this.session.getClient().getAfkSecondsLeft(), renderWidth, renderHeight);
		}
	}

	// Arrows at the border of the screen, for the highlighted players who are farther, and for the equipment area
	private void renderPointers(Graphics2D g, AffineTransform transform, int renderWidth, int renderHeight, double tickProgress) {
		for(Map.Entry<Integer, Player> other: this.match.getOthers().entrySet()) {
			PlayerInfo info = this.session.getClient().getPlayer(other.getKey());
			Player player = other.getValue();
			if(info != null && player.isHighlighted()) {
				Point2D point = new Point2D.Double(player.getX(tickProgress), player.getY(tickProgress));
				MatchState.renderPointer(g, transform.transform(point, null), new Color(info.getColor()), renderWidth, renderHeight);
			}
		}
		if(this.equipmentCenter != null && this.match.getConfig().equipmentArrow.get()) {
			MatchState.renderPointer(g, transform.transform(this.equipmentCenter, null), Minimap.EQUIPMENT_COLOR, renderWidth, renderHeight);
		}
	}

	// point: on the screen. Nothing if it can be seen
	private static void renderPointer(Graphics2D g, Point2D point, Color color, int renderWidth, int renderHeight) {
		double toX = point.getX() - renderWidth / 2.0;
		double toY = point.getY() - renderHeight / 2.0;
		// How many times farther than the border
		double ratio = Math.max(Math.abs(toX) / (renderWidth / 2.0 - MatchState.POINTER_MARGIN), Math.abs(toY) / (renderHeight / 2.0 - MatchState.POINTER_MARGIN));
		if(ratio > 1) {
			AimRenderer.renderPointer(g, renderWidth / 2.0 + toX / ratio, renderHeight / 2.0 + toY / ratio, Math.atan2(toY, toX), color);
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
			AimRenderer.renderLine(worldG, player, cursor, this.stateHandler.getPlayerConfig().aimLineOpacity.get(), tickProgress);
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

	private void renderNoiseAreas(Graphics2D worldG, FieldOfView view) {
		if(!this.noiseAreas.isEmpty()) {
			PlayerConfig config = this.stateHandler.getPlayerConfig();
			Graphics2D g = (Graphics2D) worldG.create();
			g.setClip(FovRenderer.getOutside(worldG, view));
			this.noiseAreas.render(g, Function.getColorFromHex(config.noiseAreaColor.get()), config.noiseAreaOpacity.get() / 100);
			g.dispose();
		}
	}

	private void renderMemory(Graphics2D worldG, FieldOfView view) {
		if(!this.memory.isEmpty()) {
			Graphics2D g = (Graphics2D) worldG.create();
			// What is seen now is drawn by renderSeen
			g.setClip(FovRenderer.getOutside(worldG, view));
			this.memory.render(g, this.stateHandler.getPlayerConfig().memoryOpacity.get() / 100);
			g.dispose();
		}
	}

	private void renderTarget(Graphics2D g, TargetState target, double tickProgress) {
		MatchConfig config = this.match.getConfig();
		TargetRenderer.render(g, target, Function.getColorFromHex(config.getTargetColor(target.type)), config.targetHp.get(), tickProgress);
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
		for(TargetState target: this.match.getTargets()) {
			this.renderTarget(g, target, tickProgress);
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
	// The one that F picks up is lighter. The list grows upwards, to never hide what the player aims at on the side.
	private void renderPrompt(Graphics2D g, Player player, double tickProgress) {
		List<GroundGun> guns = this.match.getGunsToPickUp();
		if(guns.isEmpty()) {
			return;
		}
		GroundGun chosenGun = this.match.getGunToPickUp();
		Font oldFont = g.getFont();
		g.setFont(MatchState.PROMPT_FONT);
		String promptKey = this.controls.getFirstTitle(Control.PICK_UP) + MatchState.KEY_SPACE;
		String helpText = String.format(MatchState.PROMPT_HELP_TEXT, this.controls.getFirstTitle(Control.NEXT_GUN));
		int keyWidth = g.getFontMetrics().stringWidth(promptKey);
		int width = guns.size() > 1 ? g.getFontMetrics(MatchState.PROMPT_HELP_FONT).stringWidth(helpText) + MatchState.PROMPT_MARGIN * 2 : 0;
		for(GroundGun gun: guns) {
			width = Math.max(width, keyWidth + g.getFontMetrics().stringWidth(gun.type.getTitle()) + MatchState.PROMPT_ACCESSORY_WIDTH * gun.accessories.size() + MatchState.PROMPT_MARGIN * 2);
		}
		int x = (int) (player.getX(tickProgress) + player.getRadius()) + 7;
		int height = guns.size() * MatchState.PROMPT_ROW_HEIGHT + (guns.size() > 1 ? MatchState.PROMPT_HELP_HEIGHT : 0);
		int y = (int) (player.getY(tickProgress) - player.getRadius()) - 7 - height;
		BoxRenderer.render(g, x - MatchState.PROMPT_PADDING, y - MatchState.PROMPT_PADDING, width + MatchState.PROMPT_PADDING * 2, height + MatchState.PROMPT_PADDING * 2);
		for(GroundGun gun: guns) {
			boolean isChosen = gun == chosenGun;
			if(isChosen && guns.size() > 1) {
				BoxRenderer.fill(g, x, y, width, MatchState.PROMPT_ROW_HEIGHT, MatchState.PROMPT_CHOSEN_COLOR);
			}
			g.setColor(this.getColor(gun.type));
			g.drawString(gun.type.getTitle(), x + MatchState.PROMPT_MARGIN + keyWidth, y + 16);
			int accessoryX = x + MatchState.PROMPT_MARGIN + keyWidth + g.getFontMetrics().stringWidth(gun.type.getTitle()) + MatchState.PROMPT_ACCESSORY_WIDTH * 2 / 3;
			for(AccessoryType accessory: gun.accessories) {
				AccessoryRenderer.render(g, accessory, accessoryX, y + MatchState.PROMPT_ROW_HEIGHT / 2.0, MatchState.PROMPT_ACCESSORY_SCALE);
				accessoryX += MatchState.PROMPT_ACCESSORY_WIDTH;
			}
			if(isChosen) {
				g.setColor(Color.WHITE);
				g.drawString(promptKey, x + MatchState.PROMPT_MARGIN, y + 16);
			}
			y += MatchState.PROMPT_ROW_HEIGHT;
		}
		if(guns.size() > 1) {
			g.setFont(MatchState.PROMPT_HELP_FONT);
			g.setColor(Color.LIGHT_GRAY);
			g.drawString(helpText, x + MatchState.PROMPT_MARGIN, y + 13);
		}
		g.setFont(oldFont);
	}

	// Under the player: the guns to pick up are above
	private void renderEquipmentPrompt(Graphics2D g, Player player, double tickProgress) {
		Font oldFont = g.getFont();
		g.setFont(MatchState.PROMPT_FONT);
		String equipmentKey = this.controls.getFirstTitle(Control.BAG) + MatchState.KEY_SPACE;
		int keyWidth = g.getFontMetrics().stringWidth(equipmentKey);
		int x = (int) (player.getX(tickProgress) + player.getRadius()) + 7;
		int y = (int) (player.getY(tickProgress) + player.getRadius()) + 7;
		BoxRenderer.render(g, x, y, keyWidth + g.getFontMetrics().stringWidth(MatchState.EQUIPMENT_TEXT) + MatchState.PROMPT_MARGIN * 2, MatchState.PROMPT_ROW_HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(equipmentKey + MatchState.EQUIPMENT_TEXT, x + MatchState.PROMPT_MARGIN, y + 16);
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
		String text = life.spawnNumber == this.givenUpSpawn ? MatchState.GIVEN_UP_TEXT : MatchState.DEATH_TEXT;
		g.drawString(text, (renderWidth - g.getFontMetrics().stringWidth(text)) / 2, renderHeight / 2 - 40);
		g.setFont(oldFont);
	}

	@Override
	protected boolean isVersionShown() {
		return false;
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
		this.session.getClient().setActive();
		boolean isRepeated = !this.heldKeys.add(keyCode);
		this.isKeyUsed = !this.pauseMenu.isOpen() && this.findControl(Binding.Type.KEY, keyCode) != null;
		if(this.options != null) {
			this.options.press(keyCode);
		} else if(this.pauseMenu.isOpen()) {
			// Up and down can be held
			if(!isRepeated || keyCode == KeyEvent.VK_UP || keyCode == KeyEvent.VK_DOWN) {
				this.updatePauseMenu();
				this.choose(this.pauseMenu.press(keyCode));
			}
		} else if(isRepeated) {
			// Only the zoom goes on while its key is held
			Control control = this.findControl(Binding.Type.KEY, keyCode);
			if(control == Control.ZOOM_IN || control == Control.ZOOM_OUT) {
				this.use(control, 1);
			}
		} else if(keyCode == KeyEvent.VK_ESCAPE && this.isBagOpen) {
			this.setBagOpen(false);
		} else if(keyCode == KeyEvent.VK_ESCAPE && this.isLogOpen) {
			this.isLogOpen = false;
		} else if(keyCode == KeyEvent.VK_ESCAPE) {
			this.setPaused(true);
		} else {
			this.use(this.findControl(Binding.Type.KEY, keyCode), 1);
		}
	}

	@Override
	protected boolean canOpenCommandLine() {
		return !this.isKeyUsed && (this.options == null || this.options.canOpenCommandLine());
	}

	@Override
	protected void commandLineUsed() {
		this.session.getClient().setActive();
		if(this.wasCommandLineOpen != this.stateHandler.isCommandLineOpen()) {
			this.wasCommandLineOpen = !this.wasCommandLineOpen;
			this.bag.cancelDrag();
			this.equipment.cancelDrag();
			this.updateMouse();
		}
	}

	// Above the life and the guns
	@Override
	protected int getCommandLineBottom(int renderWidth, int renderHeight) {
		return Hud.getBottomHeight(renderWidth, renderHeight);
	}

	@Override
	public void keyTyped(char keyChar) {
		if(this.options != null) {
			this.options.type(keyChar);
		}
	}

	// control: null for nothing, amount: notches of the wheel, or 1
	private void use(Control control, int amount) {
		if(control == null) {
			return;
		}
		switch(control) {
			case SHOOT:
				this.isFireAsked = !this.isMouseFree();
				break;
			case DODGE:
				this.isDodgeAsked = true;
				break;
			case RELOAD:
				this.isReloadAsked = true;
				break;
			case SWITCH_GUN:
				this.isSwitchAsked = true;
				break;
			case ZOOM_IN:
				this.changeZoom(-amount);
				break;
			case ZOOM_OUT:
				this.changeZoom(amount);
				break;
			case PICK_UP:
				GroundGun gun = this.match.getGunToPickUp();
				this.askedGun = gun == null ? 0 : gun.id;
				this.lastAskedGun = gun == null ? this.lastAskedGun : gun;
				break;
			case NEXT_GUN:
				this.match.chooseNextGun();
				break;
			case DROP:
				this.isDropAsked = true;
				break;
			case THROWABLE_1:
			case THROWABLE_2:
				this.askedThrowableSlot = 1 + control.ordinal() - Control.THROWABLE_1.ordinal();
				break;
			case BAG:
				this.switchBag();
				break;
			case LOG:
				this.switchLog();
				break;
			case STORED_1:
			case STORED_2:
			case STORED_3:
			case STORED_4:
			case STORED_5:
			case STORED_6:
				this.askedThrowableSlot = ThrowableSlotsState.FIRST_EFFECT + 1 + control.ordinal() - Control.STORED_1.ordinal();
				break;
			default:
				// Those that are only held: see tick and render
				break;
		}
	}

	private void switchBag() {
		Player player = this.match.getPlayer();
		if(this.isBagOpen || this.match.getConfig().bag.get() && player != null && !player.getLife().isDead()) {
			this.setBagOpen(!this.isBagOpen);
		}
	}

	private void switchLog() {
		if(this.isBagOpen) {
			this.setBagOpen(false);
		}
		this.isLogOpen = !this.isLogOpen;
		this.log.resetScroll();
	}

	// nbSteps: positive to see farther
	private void changeZoom(int nbSteps) {
		if(this.match.getPlayer() != null && this.match.getPlayer().getMaximumZoom() > 1) {
			this.wantedZoom = Math.max(1, Math.min(this.match.getPlayer().getMaximumZoom(), this.getZoom() + nbSteps * MatchState.ZOOM_STEP));
		}
	}

	@Override
	public void mouseClicked(int x, int y, int button) {
	}

	@Override
	public void mousePressed(int x, int y, int button) {
		this.session.getClient().setActive();
		if(this.options != null) {
			this.options.press(x, y, button);
		} else if(this.pauseMenu.isOpen()) {
			if(button == MouseEvent.BUTTON1) {
				this.updatePauseMenu();
				this.choose(this.pauseMenu.click(x, y));
			}
		} else if(this.isBagOpen && button == MouseEvent.BUTTON1) {
			if(this.match.getPlayer() != null) {
				this.mouseMoved(x, y);
				this.updateBag();
				this.bag.press();
				if(!this.bag.isDragging() && this.isEquipmentOpen()) {
					this.equipment.press();
				}
			}
		} else {
			this.useMouse(this.findControl(Binding.Type.BUTTON, button), 1);
		}
	}

	@Override
	public void mouseReleased(int x, int y, int button) {
		if(this.options != null) {
			this.options.release();
		}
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
		if(x != this.cursorX || y != this.cursorY) {
			this.session.getClient().setActive();
		}
		this.hasCursor = true;
		this.cursorX = x;
		this.cursorY = y;
		if(this.options != null) {
			this.options.moveCursor(x, y);
		} else if(this.pauseMenu.isOpen()) {
			this.updatePauseMenu();
			this.pauseMenu.moveCursor(x, y);
		}
		if(!this.isMouseFree()) {
			this.aimCursorX = x;
			this.aimCursorY = y;
		}
	}

	@Override
	public void mouseWheelMoved(int rotation) {
		this.session.getClient().setActive();
		if(this.options != null) {
			this.options.scroll(rotation);
		} else if(this.isLogOpen && !this.pauseMenu.isOpen()) {
			this.log.scroll(rotation);
		} else if(!this.pauseMenu.isOpen() && rotation != 0) {
			this.useMouse(this.findControl(Binding.Type.WHEEL, rotation < 0 ? Binding.WHEEL_UP : Binding.WHEEL_DOWN), Math.abs(rotation));
		}
	}

	// While the bag is open, the mouse can only close it
	private void useMouse(Control control, int amount) {
		if(!this.isBagOpen || control == Control.BAG) {
			this.use(control, amount);
		}
	}
}
