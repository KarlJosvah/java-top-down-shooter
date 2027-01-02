package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.AffineTransform;

import java.util.List;
import java.util.ArrayList;

import tools.Function;

import game.GunSlotsState;
import game.EquipmentItem;
import game.ThrowableSlotsState;

import config.GunType;
import config.MatchConfig;

import render.BoxRenderer;
import render.AmmoRenderer;
import render.GunRenderer;
import render.EffectRenderer;
import render.PickupRenderer;
import render.AccessoryRenderer;
import render.ThrowableRenderer;

// Everything that can be taken in the equipment area, on the right side of the screen. The items are dragged from here to the bag.
class EquipmentPanel {
	// Same units as the bag
	private static final int WIDTH = 400;
	private static final int COLUMNS = 2;
	private static final int ROW_HEIGHT = 25;
	private static final int GAP = 3;
	private static final int TITLE_HEIGHT = 34;
	private static final int HEADER_HEIGHT = 18;
	// For the details of one item
	private static final int DETAILS_HEIGHT = 44;
	// Middle of the icons, from the left of their cell
	private static final int ICON_X = 24;
	private static final int NAME_X = 48;

	private static final String TITLE = "Equipment";
	private static final String HELP_TEXT = "Click or drag to the bag";
	private static final Color UNAVAILABLE_COLOR = new Color(255, 255, 255, 90);

	private static class Cell {
		private final Rectangle2D bounds;
		private final EquipmentItem item;

		private Cell(Rectangle2D bounds, EquipmentItem item) {
			this.bounds = bounds;
			this.item = item;
		}
	}

	private static class Header {
		private final String text;
		private final double y;

		private Header(String text, double y) {
			this.text = text;
			this.y = y;
		}
	}

	private final MatchConfig config;
	private final ItemTexts texts;
	// They never change
	private final List<Cell> cells = new ArrayList<Cell>();
	private final List<Header> headers = new ArrayList<Header>();
	private final double height;

	private GunSlotsState guns = null;
	private ThrowableSlotsState throwables = null;
	private double scale = 1;
	// On the screen
	private double left = 0;
	private int top = 0;
	private Point2D cursor = new Point2D.Double();
	// The one that follows the cursor, or null
	private Cell dragged = null;

	EquipmentPanel(MatchConfig config) {
		this.config = config;
		this.texts = new ItemTexts(config);
		double cellWidth = (EquipmentPanel.WIDTH - BagPanel.MARGIN * 2 - EquipmentPanel.GAP * (EquipmentPanel.COLUMNS - 1)) / (double) EquipmentPanel.COLUMNS;
		double y = EquipmentPanel.TITLE_HEIGHT;
		int column = 0;
		String lastHeader = "";
		for(EquipmentItem item: EquipmentItem.getAll()) {
			String header = EquipmentPanel.getHeader(item);
			if(!header.equals(lastHeader)) {
				y += column == 0 ? 0 : EquipmentPanel.ROW_HEIGHT + EquipmentPanel.GAP;
				column = 0;
				this.headers.add(new Header(header, y));
				y += EquipmentPanel.HEADER_HEIGHT;
				lastHeader = header;
			}
			double x = BagPanel.MARGIN + column * (cellWidth + EquipmentPanel.GAP);
			this.cells.add(new Cell(new Rectangle2D.Double(x, y, cellWidth, EquipmentPanel.ROW_HEIGHT), item));
			column = (column + 1) % EquipmentPanel.COLUMNS;
			y += column == 0 ? EquipmentPanel.ROW_HEIGHT + EquipmentPanel.GAP : 0;
		}
		y += column == 0 ? 0 : EquipmentPanel.ROW_HEIGHT + EquipmentPanel.GAP;
		this.height = y + EquipmentPanel.DETAILS_HEIGHT;
	}

	private static String getHeader(EquipmentItem item) {
		switch(item.kind) {
			case GUN:
				return "Guns";
			case ACCESSORY:
				return "Accessories";
			case THROWABLE:
				return "Throwables";
			case EFFECT:
				return "Bonuses and maluses";
			default:
				return "Used at once";
		}
	}

// ======================================================================================================================================================

	// To call before everything else, each time that something changes
	void update(GunSlotsState newGuns, ThrowableSlotsState newThrowables, int screenWidth, int screenHeight) {
		this.guns = newGuns;
		this.throwables = newThrowables;
		int margin = Layout.getPixelMargin(screenWidth, screenHeight);
		this.top = Hud.getCountersBottom(screenWidth, screenHeight);
		this.scale = Math.min(Layout.getPanelScale(screenWidth, screenHeight), Math.min((screenHeight - this.top - margin) / this.height, screenWidth * BagPanel.SHARED_WIDTH / EquipmentPanel.WIDTH));
		this.left = screenWidth - margin - EquipmentPanel.WIDTH * this.scale;
	}

	void moveCursor(int x, int y) {
		this.cursor = new Point2D.Double((x - this.left) / this.scale, (y - this.top) / this.scale);
	}

	private Cell getCellUnderCursor() {
		return this.cells.stream().filter(cell -> cell.bounds.contains(this.cursor)).findFirst().orElse(null);
	}

	void press() {
		this.dragged = this.getCellUnderCursor();
	}

	void cancelDrag() {
		this.dragged = null;
	}

	// The item that follows the cursor, or null
	EquipmentItem getDragged() {
		return this.dragged == null ? null : this.dragged.item;
	}

	// True if the dragged item did not leave its place: it is only a click
	boolean isClick() {
		return this.dragged != null && this.dragged == this.getCellUnderCursor();
	}

	private AffineTransform getTransform() {
		return new AffineTransform(this.scale, 0, 0, this.scale, this.left, this.top);
	}

	// Middle of an item on the screen. For the tests
	Point2D getCenter(EquipmentItem item) {
		Cell found = this.cells.stream().filter(cell -> cell.item.equals(item)).findFirst().get();
		return this.getTransform().transform(new Point2D.Double(found.bounds.getCenterX(), found.bounds.getCenterY()), null);
	}

// ======================================================================================================================================================

	void render(Graphics2D screenG) {
		Graphics2D g = (Graphics2D) screenG.create();
		g.transform(this.getTransform());
		BoxRenderer.render(g, 0, 0, EquipmentPanel.WIDTH, this.height);
		g.setColor(Color.WHITE);
		g.setFont(BagPanel.TITLE_FONT);
		g.drawString(EquipmentPanel.TITLE, BagPanel.MARGIN, 24);
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.TEXT_COLOR);
		g.drawString(EquipmentPanel.HELP_TEXT, EquipmentPanel.WIDTH - BagPanel.MARGIN - g.getFontMetrics().stringWidth(EquipmentPanel.HELP_TEXT), 24);
		for(Header header: this.headers) {
			g.drawString(header.text, BagPanel.MARGIN, (float) header.y + 13);
		}
		Cell hovered = this.dragged == null ? this.getCellUnderCursor() : this.dragged;
		for(Cell cell: this.cells) {
			BagPanel.renderCellBox(g, cell.bounds, cell == hovered);
			this.renderIcon(g, cell.item, cell.bounds.getX() + EquipmentPanel.ICON_X, cell.bounds.getCenterY(), 1);
			g.setFont(BagPanel.TEXT_FONT);
			g.setColor(this.isAvailable(cell.item) ? Color.WHITE : EquipmentPanel.UNAVAILABLE_COLOR);
			g.drawString(this.texts.getTitle(cell.item), (float) cell.bounds.getX() + EquipmentPanel.NAME_X, (float) cell.bounds.getCenterY() + 5);
		}
		if(hovered != null) {
			this.renderDetails(g, hovered.item);
		}
		g.dispose();
	}

	// Over both panels
	void renderDragged(Graphics2D screenG) {
		if(this.dragged != null) {
			Graphics2D g = (Graphics2D) screenG.create();
			g.transform(this.getTransform());
			this.renderIcon(g, this.dragged.item, this.cursor.getX(), this.cursor.getY(), 1.4);
			g.dispose();
		}
	}

	// False if no slot can have it, like a second gun of the same category
	boolean isAvailable(EquipmentItem item) {
		for(int i = 0; i < Math.max(this.guns.getNbSlots(), Math.max(this.throwables.getNbSlots(), this.throwables.getNbEffectSlots())); i++) {
			if(item.canGoTo(this.config, this.guns, this.throwables, i)) {
				return true;
			}
		}
		return false;
	}

	private void renderDetails(Graphics2D g, EquipmentItem item) {
		g.setFont(BagPanel.TEXT_FONT);
		g.setColor(BagPanel.TEXT_COLOR);
		String[] lines = this.texts.getDetails(item);
		for(int i = 0; i < lines.length; i++) {
			g.drawString(lines[i], BagPanel.MARGIN, (float) (this.height - EquipmentPanel.DETAILS_HEIGHT + 16 + i * 16));
		}
	}

	// Small enough for a row. x and y: its center
	private void renderIcon(Graphics2D cellG, EquipmentItem item, double x, double y, double size) {
		Graphics2D g = (Graphics2D) cellG.create();
		g.translate(x, y);
		g.scale(size, size);
		switch(item.kind) {
			case GUN:
				GunRenderer.render(g, item.getGun(), this.getColor(item.getGun()), -GunRenderer.WIDTH * 0.2, -GunRenderer.HEIGHT * 0.2, 0.4);
				break;
			case ACCESSORY:
				AccessoryRenderer.render(g, item.getAccessory(), 0, 0, 0.8);
				break;
			case THROWABLE:
				ThrowableRenderer.renderDiamond(g, item.getThrowable(), 0, 0, 0.75);
				break;
			case EFFECT:
				EffectRenderer.renderStored(g, item.getEffect(), 0, 0, 0.65);
				break;
			case PICKUP:
				g.scale(0.7, 0.7);
				PickupRenderer.render(g, item.getPickup(), 0, 0);
				break;
			default:
				g.scale(0.8, 0.8);
				AmmoRenderer.render(g, List.of(this.getColor(GunType.PISTOL), this.getColor(GunType.SMG), this.getColor(GunType.SNIPER)), 0, 0);
		}
		g.dispose();
	}

	private Color getColor(GunType type) {
		return Function.getColorFromHex(this.config.getGun(type).color.get());
	}
}
