package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.AffineTransform;

import java.util.List;
import java.util.ArrayList;

import tools.Function;

import game.BagAction;
import game.GunState;
import game.GunSlotsState;
import game.EquipmentItem;
import game.ThrowableSlotsState;

import config.GunType;
import config.Control;
import config.Controls;
import config.EffectType;
import config.MatchConfig;
import config.AccessoryType;
import config.ThrowableType;

import render.BoxRenderer;
import render.GunRenderer;
import render.EffectRenderer;
import render.AccessoryRenderer;
import render.ThrowableRenderer;

// The bag, on the left side of the screen: everything that a player has, with its details.
// What is dragged out of it falls on the ground, and an accessory can go to the other gun.
class BagPanel {
	// Sizes before the panel is made smaller to fit in the window
	private static final int COLUMN_WIDTH = 400;
	static final int MARGIN = 10;
	private static final int GAP = 4;
	private static final int TITLE_HEIGHT = 28;
	private static final int GUN_HEADER_HEIGHT = 70;
	private static final int ACCESSORY_HEIGHT = 23;
	private static final int ACCESSORY_COLUMNS = 2;
	private static final int ITEM_HEIGHT = 36;
	// In a lower window, the throwables are beside the guns instead of under them
	private static final int LOW_WINDOW = 560;
	// The rest of a narrow window is needed to drop things
	private static final double MAX_WIDTH = 0.8;
	// For each panel, with the equipment on the other side
	static final double SHARED_WIDTH = 0.45;

	private static final String TITLE = "Bag";
	private static final String HELP_TEXT = "Drag out to drop, %s to close";
	private static final String DROP_TEXT = "Drop";
	private static final String EMPTY_TEXT = "Empty";
	static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
	private static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
	static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
	static final Color CELL_COLOR = new Color(255, 255, 255, 22);
	static final Color HOVER_COLOR = new Color(255, 255, 255, 48);
	private static final Color EMPTY_COLOR = new Color(255, 255, 255, 90);
	static final Color TEXT_COLOR = Color.LIGHT_GRAY;
	private static final Color TARGET_COLOR = Function.getColorFromHex("#5BE08A");
	private static final Color DROP_COLOR = Function.getColorFromHex("#FF8A5B");

	// A place in the panel
	private static class Cell {
		private final Rectangle2D bounds;
		// What it contains, as the action that drops it. Null if it is empty
		private final BagAction item;
		// Of the gun that it belongs to, else -1
		private final int gunSlot;
		// What can be put here, and in which slot. An accessory goes on the same places as a gun
		private final EquipmentItem.Kind kind;
		private final int slot;
		// For an empty one
		private final String name;

		private Cell(double x, double y, double width, double height, BagAction item, EquipmentItem.Kind kind, int slot, String name) {
			this.bounds = new Rectangle2D.Double(x, y, width, height);
			this.item = item;
			this.gunSlot = kind == EquipmentItem.Kind.GUN ? slot : -1;
			this.kind = kind;
			this.slot = slot;
			this.name = name;
		}
	}

	private final MatchConfig config;
	private final ItemTexts texts;
	private final Controls controls;
	private final String helpText;

	private GunSlotsState guns = null;
	private ThrowableSlotsState throwables = null;
	// The accessories are after their gun, and drawn over it
	private final List<Cell> cells = new ArrayList<Cell>();
	private double width = 0;
	private double height = 0;
	private double scale = 1;
	// On the screen
	private int left = 0;
	private int top = 0;
	private Point2D cursor = new Point2D.Double();
	// The item that follows the cursor, or null
	private BagAction dragged = null;
	// The one that is dragged from the equipment panel, or null
	private EquipmentItem offered = null;

	BagPanel(MatchConfig config, Controls controls) {
		this.controls = controls;
		this.helpText = String.format(BagPanel.HELP_TEXT, controls.getFirstTitle(Control.BAG));
		this.config = config;
		this.texts = new ItemTexts(config);
	}

// ======================================================================================================================================================

	// To call before everything else, each time that something changes. isShared: true with the equipment panel on the other side
	void update(GunSlotsState newGuns, ThrowableSlotsState newThrowables, int screenWidth, int screenHeight, boolean isShared) {
		this.guns = newGuns;
		this.throwables = newThrowables;
		this.cells.clear();
		double y = BagPanel.TITLE_HEIGHT + BagPanel.MARGIN;
		for(int i = 0; i < newGuns.getNbSlots(); i++) {
			y = this.addGun(i, y);
		}
		double gunsBottom = y;
		boolean isLow = screenHeight < BagPanel.LOW_WINDOW && !isShared;
		double x = BagPanel.MARGIN + (isLow ? BagPanel.COLUMN_WIDTH : 0);
		y = isLow ? BagPanel.TITLE_HEIGHT + BagPanel.MARGIN : y + BagPanel.GAP;
		for(int i = 0; i < newThrowables.getNbSlots(); i++) {
			BagAction item = newThrowables.getType(i) == null ? null : BagAction.drop(i, newThrowables.getType(i));
			y = this.addItem(x, y, item, EquipmentItem.Kind.THROWABLE, i, this.controls.getShortTitle(Control.getThrowable(i)));
		}
		y += BagPanel.GAP;
		for(int i = 0; i < newThrowables.getNbEffectSlots(); i++) {
			BagAction item = newThrowables.getEffect(i) == null ? null : BagAction.drop(i, newThrowables.getEffect(i));
			y = this.addItem(x, y, item, EquipmentItem.Kind.EFFECT, i, this.controls.getShortTitle(Control.getStored(i)));
		}
		this.width = BagPanel.COLUMN_WIDTH * (isLow ? 2 : 1);
		this.height = Math.max(gunsBottom, y) + BagPanel.MARGIN - BagPanel.GAP;
		this.left = Layout.getPixelMargin(screenWidth, screenHeight);
		this.top = Layout.getPanelTop(screenWidth, screenHeight);
		double maxWidth = screenWidth * (isShared ? BagPanel.SHARED_WIDTH : BagPanel.MAX_WIDTH);
		this.scale = Math.min(Layout.getPanelScale(screenWidth, screenHeight), Math.min((screenHeight - this.top - this.left) / this.height, maxWidth / this.width));
		// Gone meanwhile, like after a death
		if(this.dragged != null && this.find(this.dragged) == null) {
			this.dragged = null;
		}
	}

	private double addItem(double x, double y, BagAction item, EquipmentItem.Kind kind, int slot, String key) {
		this.cells.add(new Cell(x, y, BagPanel.COLUMN_WIDTH - BagPanel.MARGIN * 2, BagPanel.ITEM_HEIGHT, item, kind, slot, key));
		return y + BagPanel.ITEM_HEIGHT + BagPanel.GAP;
	}

	// Returns where the next one starts
	private double addGun(int slot, double y) {
		GunState gun = this.guns.getGun(slot);
		double cellWidth = BagPanel.COLUMN_WIDTH - BagPanel.MARGIN * 2;
		List<Cell> places = new ArrayList<Cell>();
		double placeWidth = (cellWidth - BagPanel.GAP * (BagPanel.ACCESSORY_COLUMNS + 1)) / BagPanel.ACCESSORY_COLUMNS;
		AccessoryType scope = null;
		boolean canHaveScope = false;
		for(AccessoryType type: AccessoryType.values()) {
			boolean isOnIt = gun != null && gun.accessories.contains(type);
			boolean isPossible = gun != null && (isOnIt || this.config.getAccessory(type).isFor(gun.type));
			if(type.isScope()) {
				canHaveScope |= isPossible;
				scope = isOnIt ? type : scope;
			} else if(isPossible) {
				this.addPlace(places, slot, isOnIt ? type : null, type.getTitle(), y, placeWidth);
			}
		}
		if(canHaveScope) {
			this.addPlace(places, slot, scope, "Scope", y, placeWidth);
		}
		int nbRows = (places.size() + BagPanel.ACCESSORY_COLUMNS - 1) / BagPanel.ACCESSORY_COLUMNS;
		double cellHeight = gun == null ? BagPanel.ITEM_HEIGHT : BagPanel.GUN_HEADER_HEIGHT + nbRows * (BagPanel.ACCESSORY_HEIGHT + BagPanel.GAP);
		this.cells.add(new Cell(BagPanel.MARGIN, y, cellWidth, cellHeight, gun == null ? null : BagAction.drop(slot, gun.type), EquipmentItem.Kind.GUN, slot, ""));
		this.cells.addAll(places);
		return y + cellHeight + BagPanel.GAP;
	}

	private void addPlace(List<Cell> places, int gunSlot, AccessoryType type, String name, double gunY, double placeWidth) {
		double x = BagPanel.MARGIN + BagPanel.GAP + places.size() % BagPanel.ACCESSORY_COLUMNS * (placeWidth + BagPanel.GAP);
		double y = gunY + BagPanel.GUN_HEADER_HEIGHT + places.size() / BagPanel.ACCESSORY_COLUMNS * (BagPanel.ACCESSORY_HEIGHT + BagPanel.GAP);
		places.add(new Cell(x, y, placeWidth, BagPanel.ACCESSORY_HEIGHT, type == null ? null : BagAction.drop(gunSlot, type), EquipmentItem.Kind.GUN, gunSlot, name));
	}

	private Cell find(BagAction item) {
		return this.cells.stream().filter(cell -> item.equals(cell.item)).findFirst().orElse(null);
	}

	// The accessories first, then their gun. Null outside of all of them
	private Cell getCellUnderCursor() {
		Cell result = null;
		for(Cell cell: this.cells) {
			result = cell.bounds.contains(this.cursor) ? cell : result;
		}
		return result;
	}

	private boolean isCursorInside() {
		return new Rectangle2D.Double(0, 0, this.width, this.height).contains(this.cursor);
	}

	// Middle of an item on the screen, or null. For the tests
	Point2D getCenter(BagAction item) {
		Cell cell = this.find(item);
		return cell == null ? null : this.getTransform().transform(new Point2D.Double(cell.bounds.getCenterX(), cell.bounds.getY() + Math.min(cell.bounds.getHeight(), BagPanel.GUN_HEADER_HEIGHT) / 2), null);
	}

	private AffineTransform getTransform() {
		return new AffineTransform(this.scale, 0, 0, this.scale, this.left, this.top);
	}

// ======================================================================================================================================================

	void moveCursor(int x, int y) {
		this.cursor = new Point2D.Double((x - this.left) / this.scale, (y - this.top) / this.scale);
	}

	void press() {
		Cell cell = this.getCellUnderCursor();
		this.dragged = cell == null ? null : cell.item;
	}

	void cancelDrag() {
		this.dragged = null;
	}

	boolean isDragging() {
		return this.dragged != null;
	}

	// Returns what to ask to the host, or null if the item goes back to its place
	BagAction release() {
		BagAction item = this.dragged;
		this.dragged = null;
		if(item == null || !this.isCursorInside()) {
			return item;
		}
		Cell cell = this.getCellUnderCursor();
		return cell != null && this.isTarget(cell, item) ? BagAction.move(item.slot, item.getAccessory()) : null;
	}

	// item: the one that is dragged from the equipment panel, or null
	void setOffered(EquipmentItem item) {
		this.offered = item;
	}

	// Slot under the cursor where the offered item can go, or -1. Anywhere in the panel if it works at once
	int getOfferedSlot() {
		if(this.offered == null || !this.isCursorInside()) {
			return -1;
		}
		Cell cell = this.getCellUnderCursor();
		if(this.offered.isUsedAtOnce()) {
			return 0;
		}
		return cell != null && this.canHaveOffered(cell) ? cell.slot : -1;
	}

	private boolean canHaveOffered(Cell cell) {
		EquipmentItem.Kind wantedKind = this.offered.kind == EquipmentItem.Kind.ACCESSORY ? EquipmentItem.Kind.GUN : this.offered.kind;
		return cell.kind == wantedKind && this.offered.canGoTo(this.config, this.guns, this.throwables, cell.slot);
	}

	// True if this accessory can be released there: anywhere on the other gun
	private boolean isTarget(Cell cell, BagAction item) {
		boolean isAccessory = item != null && item.kind == BagAction.Kind.DROP_ACCESSORY;
		return isAccessory && cell.gunSlot != -1 && cell.gunSlot != item.slot && this.guns.canMove(this.config, item.slot, item.getAccessory());
	}

// ======================================================================================================================================================

	void render(Graphics2D screenG) {
		Graphics2D g = (Graphics2D) screenG.create();
		g.transform(this.getTransform());
		BoxRenderer.render(g, 0, 0, this.width, this.height);
		g.setColor(Color.WHITE);
		g.setFont(BagPanel.TITLE_FONT);
		g.drawString(BagPanel.TITLE, BagPanel.MARGIN, 24);
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.TEXT_COLOR);
		g.drawString(this.helpText, BagPanel.COLUMN_WIDTH - BagPanel.MARGIN - g.getFontMetrics().stringWidth(this.helpText), 24);
		Cell hovered = this.getCellUnderCursor();
		for(Cell cell: this.cells) {
			this.renderCell(g, cell, cell == hovered);
		}
		if(this.dragged != null) {
			this.renderDragged(g);
		}
		g.dispose();
	}

	private void renderCell(Graphics2D g, Cell cell, boolean isHovered) {
		BagPanel.renderCellBox(g, cell.bounds, isHovered && cell.item != null && this.dragged == null);
		if(cell.item == null || cell.item.equals(this.dragged) && this.getRemaining(cell) == 0) {
			this.renderEmpty(g, cell);
		} else {
			this.renderItem(g, cell);
		}
		if(this.dragged != null && this.isTarget(cell, this.dragged) && this.isPlaceFor(cell, this.dragged.getAccessory())) {
			BagPanel.renderTarget(g, cell);
		}
		if(this.offered != null && this.canHaveOffered(cell) && this.isPlaceForOffered(cell)) {
			BagPanel.renderTarget(g, cell);
		}
	}

	static void renderCellBox(Graphics2D g, Rectangle2D bounds, boolean isHovered) {
		BoxRenderer.fill(g, bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight(), isHovered ? BagPanel.HOVER_COLOR : BagPanel.CELL_COLOR);
	}

	private static void renderTarget(Graphics2D g, Cell cell) {
		BoxRenderer.renderBorder(g, cell.bounds.getX(), cell.bounds.getY(), cell.bounds.getWidth(), cell.bounds.getHeight(), BagPanel.TARGET_COLOR, true);
	}

	// Throwables that stay in this place: one of them can be dragged. 0 for the other items
	private int getRemaining(Cell cell) {
		return cell.item.kind != BagAction.Kind.DROP_THROWABLE ? 0 : this.throwables.getCount(cell.item.slot) - (cell.item.equals(this.dragged) ? 1 : 0);
	}

	// The exact place where it goes, not the whole gun
	private boolean isPlaceFor(Cell cell, AccessoryType type) {
		boolean isScopePlace = cell.item != null && cell.item.kind == BagAction.Kind.DROP_ACCESSORY ? cell.item.getAccessory().isScope() : cell.name.equals("Scope");
		return type.isScope() ? isScopePlace : cell.name.equals(type.getTitle());
	}

	private boolean isPlaceForOffered(Cell cell) {
		if(this.offered.kind == EquipmentItem.Kind.ACCESSORY) {
			return this.isPlaceFor(cell, this.offered.getAccessory());
		}
		// The whole gun, not the places of its accessories
		return this.offered.kind != EquipmentItem.Kind.GUN || cell.name.isEmpty();
	}

	private void renderEmpty(Graphics2D g, Cell cell) {
		boolean isPlace = cell.gunSlot != -1 && !cell.name.isEmpty();
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.EMPTY_COLOR);
		String text = isPlace ? cell.name : (cell.gunSlot == -1 ? cell.name + "     " : "") + BagPanel.EMPTY_TEXT;
		g.drawString(text, (float) cell.bounds.getX() + (isPlace ? 24 : 8), (float) (cell.bounds.getY() + Math.min(cell.bounds.getHeight(), BagPanel.ITEM_HEIGHT) / 2) + 5);
	}

	private void renderItem(Graphics2D g, Cell cell) {
		int x = (int) cell.bounds.getX();
		int y = (int) cell.bounds.getY();
		int slot = cell.item.slot;
		switch(cell.item.kind) {
			case DROP_GUN:
				this.renderGun(g, this.guns.getGun(slot), x, y, (int) cell.bounds.getMaxX());
				break;
			case DROP_ACCESSORY:
				AccessoryType accessory = cell.item.getAccessory();
				AccessoryRenderer.render(g, accessory, x + 12, y + cell.bounds.getHeight() / 2, 0.7);
				BagPanel.renderTexts(g, accessory.getTitle(), Color.WHITE, this.texts.getAccessory(accessory), x + 24, y + 16);
				break;
			case DROP_THROWABLE:
				ThrowableType throwable = this.throwables.getType(slot);
				ThrowableRenderer.renderDiamond(g, throwable, x + 36, y + BagPanel.ITEM_HEIGHT / 2.0, 1);
				this.renderLines(g, cell, throwable.getTitle() + "  x" + this.getRemaining(cell), this.texts.getThrowable(throwable));
				break;
			default:
				EffectType effect = this.throwables.getEffect(slot);
				EffectRenderer.renderStored(g, effect, x + 36, y + BagPanel.ITEM_HEIGHT / 2.0, 0.8);
				this.renderLines(g, cell, effect.getTitle(), this.texts.getStoredEffect(effect));
		}
	}

	private void renderGun(Graphics2D g, GunState gun, int x, int y, int right) {
		Color color = this.getColor(gun.type);
		GunRenderer.render(g, gun.type, color, x + 6, y + 5, 0.6);
		g.setFont(BagPanel.NAME_FONT);
		g.setColor(color);
		g.drawString(gun.type.getTitle(), x + 76, y + 22);
		g.setColor(Color.WHITE);
		String ammo = gun.magazine + " / " + gun.ammo;
		g.drawString(ammo, right - 8 - g.getFontMetrics().stringWidth(ammo), y + 22);
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.TEXT_COLOR);
		String[] lines = this.texts.getGun(gun);
		g.drawString(lines[0], x + 8, y + 44);
		g.drawString(lines[1], x + 8, y + 60);
	}

	// Name and details side by side
	private static void renderTexts(Graphics2D g, String name, Color color, String details, int x, int y) {
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(color);
		g.drawString(name, x, y);
		int nameWidth = g.getFontMetrics().stringWidth(name);
		g.setColor(BagPanel.TEXT_COLOR);
		g.drawString(details, x + nameWidth + 6, y);
	}

	// Its key, then its name above its details
	private void renderLines(Graphics2D g, Cell cell, String name, String details) {
		int x = (int) cell.bounds.getX();
		int y = (int) cell.bounds.getY();
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.TEXT_COLOR);
		g.drawString(cell.name, x + 8, y + BagPanel.ITEM_HEIGHT / 2 + 5);
		g.drawString(details, x + 60, y + 31);
		g.setFont(BagPanel.NAME_FONT);
		g.setColor(Color.WHITE);
		g.drawString(name, x + 60, y + 15);
	}

	private void renderDragged(Graphics2D g) {
		double x = this.cursor.getX();
		double y = this.cursor.getY();
		String name;
		switch(this.dragged.kind) {
			case DROP_GUN:
				GunType gun = this.guns.getGun(this.dragged.slot).type;
				GunRenderer.render(g, gun, this.getColor(gun), x - GunRenderer.WIDTH * 0.3, y - GunRenderer.HEIGHT * 0.3, 0.6);
				name = gun.getTitle();
				break;
			case DROP_ACCESSORY:
				AccessoryRenderer.render(g, this.dragged.getAccessory(), x, y, 1);
				name = this.dragged.getAccessory().getTitle();
				break;
			case DROP_THROWABLE:
				ThrowableRenderer.renderDiamond(g, this.throwables.getType(this.dragged.slot), x, y, 1);
				name = this.throwables.getType(this.dragged.slot).getTitle();
				break;
			default:
				EffectRenderer.renderStored(g, this.throwables.getEffect(this.dragged.slot), x, y, 1);
				name = this.throwables.getEffect(this.dragged.slot).getTitle();
		}
		if(!this.isCursorInside()) {
			String text = BagPanel.DROP_TEXT + " " + name;
			g.setFont(BagPanel.NAME_FONT);
			int textWidth = g.getFontMetrics().stringWidth(text);
			BoxRenderer.render(g, x + 20, y + 14, textWidth + 12, 20);
			g.setColor(BagPanel.DROP_COLOR);
			g.drawString(text, (float) x + 26, (float) y + 28);
		}
	}

	private Color getColor(GunType type) {
		return Function.getColorFromHex(this.config.getGun(type).color.get());
	}
}
