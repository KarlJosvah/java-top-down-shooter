package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.Graphics2D;

import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

import org.junit.Test;

import game.BagAction;
import game.GunState;
import game.PickupType;
import game.GunSlotsState;
import game.EquipmentItem;
import game.ThrowableSlotsState;

import config.GunType;
import config.EffectType;
import config.Controls;
import config.MatchConfig;
import config.PlayerConfig;
import config.AccessoryType;
import config.ThrowableType;

public class EquipmentPanelTest {
	private static final int[][] SCREENS = {{640, 360}, {1280, 720}, {1920, 1080}, {800, 1200}};

	private final MatchConfig config = new MatchConfig();
	private final BagPanel bag = new BagPanel(this.config, new Controls(new PlayerConfig()));
	private final EquipmentPanel panel = new EquipmentPanel(this.config);
	private final GunSlotsState guns = new GunSlotsState(new GunState[] {new GunState(GunType.PISTOL, 5, 6, 0, 0, 0, false), null}, 0, 0);
	private final ThrowableSlotsState throwables = new ThrowableSlotsState(new ThrowableType[] {ThrowableType.MINE, null}, new int[] {1, 0}, new EffectType[] {EffectType.SPEED, null, null, null, null, null}, -1, false);

	private void update(int[] screen) {
		this.bag.update(this.guns, this.throwables, screen[0], screen[1], true);
		this.panel.update(this.guns, this.throwables, screen[0], screen[1]);
	}

	private void moveCursor(Point2D point) {
		this.bag.moveCursor((int) point.getX(), (int) point.getY());
		this.panel.moveCursor((int) point.getX(), (int) point.getY());
	}

	// Slot of the bag where it is released, or -1
	private int drag(EquipmentItem item, Point2D target) {
		this.moveCursor(this.panel.getCenter(item));
		this.panel.press();
		assertEquals(item, this.panel.getDragged());
		assertTrue(this.panel.isClick());
		this.moveCursor(target);
		assertTrue(!this.panel.isClick());
		this.bag.setOffered(item);
		int slot = this.bag.getOfferedSlot();
		this.panel.cancelDrag();
		this.bag.setOffered(null);
		return slot;
	}

	@Test
	public void everyItemCanBeSeenAndTaken() {
		for(int[] screen: EquipmentPanelTest.SCREENS) {
			this.update(screen);
			Point2D bagItem = this.bag.getCenter(BagAction.drop(0, GunType.PISTOL));
			for(EquipmentItem item: EquipmentItem.getAll()) {
				Point2D center = this.panel.getCenter(item);
				assertTrue(center.getX() > screen[0] / 2.0 && center.getX() < screen[0] && center.getY() > 0 && center.getY() < screen[1]);
				this.drag(item, bagItem);
			}
		}
	}

	@Test
	public void itemsGoInTheirSlots() {
		this.config.save(this.config.fastReload.guns, "PISTOL");
		this.config.save(this.config.bigMagazine.guns, "SMG");
		for(int[] screen: EquipmentPanelTest.SCREENS) {
			this.update(screen);
			Point2D gun = this.bag.getCenter(BagAction.drop(0, GunType.PISTOL));
			Point2D throwable = this.bag.getCenter(BagAction.drop(0, ThrowableType.MINE));
			Point2D effect = this.bag.getCenter(BagAction.drop(0, EffectType.SPEED));
			assertEquals(0, this.drag(new EquipmentItem(GunType.SMG), gun));
			assertEquals(0, this.drag(new EquipmentItem(AccessoryType.FAST_RELOAD), gun));
			assertEquals(0, this.drag(new EquipmentItem(ThrowableType.GRENADE), throwable));
			assertEquals(0, this.drag(new EquipmentItem(EffectType.POISON), effect));
			assertEquals(0, this.drag(new EquipmentItem(PickupType.HEAL), effect));
			// Not possible, or not its place
			assertEquals(-1, this.drag(new EquipmentItem(GunType.PISTOL), gun));
			assertEquals(-1, this.drag(new EquipmentItem(AccessoryType.BIG_MAGAZINE), gun));
			assertEquals(-1, this.drag(new EquipmentItem(ThrowableType.GRENADE), gun));
			assertEquals(-1, this.drag(new EquipmentItem(GunType.SMG), effect));
			// Between the two panels
			assertEquals(-1, this.drag(new EquipmentItem(PickupType.HEAL), new Point2D.Double(screen[0] / 2.0, 20)));
		}
	}

	@Test
	public void everythingCanBeDrawn() {
		Graphics2D g = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB).createGraphics();
		for(int[] screen: EquipmentPanelTest.SCREENS) {
			this.update(screen);
			for(EquipmentItem item: EquipmentItem.getAll()) {
				this.moveCursor(this.panel.getCenter(item));
				this.panel.press();
				this.bag.setOffered(item);
				this.panel.render(g);
				this.bag.render(g);
				this.panel.renderDragged(g);
			}
		}
	}
}
