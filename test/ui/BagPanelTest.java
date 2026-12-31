package ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

import java.util.List;

import org.junit.Test;

import game.BagAction;
import game.GunState;
import game.GunSlotsState;
import game.ThrowableSlotsState;

import config.GunType;
import config.EffectType;
import config.Controls;
import config.MatchConfig;
import config.PlayerConfig;
import config.AccessoryType;
import config.ThrowableType;

public class BagPanelTest {
	private static final int[][] SCREENS = {{640, 360}, {1280, 720}, {1920, 1080}, {800, 1200}};

	private final MatchConfig config = new MatchConfig();
	private final BagPanel panel = new BagPanel(this.config, new Controls(new PlayerConfig()));
	private final ThrowableSlotsState throwables = new ThrowableSlotsState(new ThrowableType[] {ThrowableType.MINE, null}, new int[] {2, 0}, new EffectType[] {EffectType.SPEED, null, EffectType.POISON, null, null, null}, -1, false);

	private static GunSlotsState guns(GunType second, AccessoryType... accessories) {
		return new GunSlotsState(new GunState[] {new GunState(GunType.PISTOL, 5, 6, 0, 0, 0, false, List.of(accessories)), second == null ? null : new GunState(second, 5, 6, 0, 0, 0, false)}, 0, 0);
	}

	// Returns what is asked. to: null to release it outside of the panel
	private BagAction drag(BagAction item, BagAction to, int[] screen) {
		Point2D from = this.panel.getCenter(item);
		this.panel.moveCursor((int) from.getX(), (int) from.getY());
		this.panel.press();
		assertTrue(this.panel.isDragging());
		Point2D target = to == null ? new Point2D.Double(screen[0] - 5, screen[1] / 2.0) : this.panel.getCenter(to);
		this.panel.moveCursor((int) target.getX(), (int) target.getY());
		return this.panel.release();
	}

	@Test
	public void everythingCanBeDraggedOut() {
		BagAction[] items = {BagAction.drop(0, GunType.PISTOL), BagAction.drop(1, GunType.SMG), BagAction.drop(0, AccessoryType.FAST_RELOAD), BagAction.drop(0, ThrowableType.MINE), BagAction.drop(0, EffectType.SPEED), BagAction.drop(2, EffectType.POISON)};
		for(int[] screen: BagPanelTest.SCREENS) {
			this.panel.update(BagPanelTest.guns(GunType.SMG, AccessoryType.FAST_RELOAD), this.throwables, screen[0], screen[1], false);
			for(BagAction item: items) {
				assertTrue(this.panel.getCenter(item).getY() < screen[1]);
				assertEquals(item, this.drag(item, null, screen));
				// Back to its place
				assertEquals(null, this.drag(item, item, screen));
			}
			assertEquals(null, this.drag(BagAction.drop(0, GunType.PISTOL), BagAction.drop(1, GunType.SMG), screen));
			assertEquals(null, this.drag(BagAction.drop(0, AccessoryType.FAST_RELOAD), BagAction.drop(0, EffectType.SPEED), screen));
		}
	}

	@Test
	public void accessoryGoesOnTheOtherGun() {
		this.config.save(this.config.fastReload.guns, "PISTOL, SMG");
		BagAction item = BagAction.drop(0, AccessoryType.FAST_RELOAD);
		this.panel.update(BagPanelTest.guns(GunType.SMG, AccessoryType.FAST_RELOAD), this.throwables, 1280, 720, false);
		assertEquals(BagAction.move(0, AccessoryType.FAST_RELOAD), this.drag(item, BagAction.drop(1, GunType.SMG), BagPanelTest.SCREENS[1]));
		this.config.save(this.config.fastReload.guns, "PISTOL");
		assertEquals(null, this.drag(item, BagAction.drop(1, GunType.SMG), BagPanelTest.SCREENS[1]));
	}

	@Test
	public void draggingStopsWhenTheItemIsGone() {
		this.panel.update(BagPanelTest.guns(GunType.SMG), this.throwables, 1280, 720, false);
		Point2D point = this.panel.getCenter(BagAction.drop(1, GunType.SMG));
		this.panel.moveCursor((int) point.getX(), (int) point.getY());
		this.panel.press();
		this.panel.update(BagPanelTest.guns(null), this.throwables, 1280, 720, false);
		assertEquals(false, this.panel.isDragging());
		assertEquals(null, this.panel.release());
	}

	// Every item has its texts and its icon
	@Test
	public void everyItemIsDrawn() {
		Graphics2D g = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB).createGraphics();
		for(GunType type: GunType.values()) {
			this.panel.update(new GunSlotsState(new GunState[] {new GunState(type, 5, 6, 0, 0, 0, false, List.of(AccessoryType.values())), null}, 0, 0), this.throwables, 1280, 720, false);
			this.panel.render(g);
		}
		for(ThrowableType type: ThrowableType.values()) {
			this.panel.update(BagPanelTest.guns(null), new ThrowableSlotsState(new ThrowableType[] {type}, new int[] {1}, new EffectType[0], -1, false), 1280, 720, false);
			this.panel.render(g);
		}
		for(EffectType type: EffectType.values()) {
			this.panel.update(BagPanelTest.guns(null), new ThrowableSlotsState(new ThrowableType[0], new int[0], new EffectType[] {type}, -1, false), 1280, 720, false);
			this.panel.render(g);
		}
	}
}
