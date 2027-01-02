package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.FontMetrics;

import java.awt.image.BufferedImage;

import java.util.List;

import org.junit.Test;

import game.Weapon;

import config.GunType;

public class TextLineTest {
	private final Graphics2D g = new BufferedImage(600, 40, BufferedImage.TYPE_INT_RGB).createGraphics();
	private final FontMetrics metrics = this.g.getFontMetrics(new Font(Font.SANS_SERIF, Font.BOLD, 14));
	private final TextLine line = new TextLine().addSquare(Color.RED).add("Bob 2").add(" killed ").addSquare(Color.BLUE).add("Eve").add(" with ").add("a ").addWeapon(Weapon.get(GunType.PISTOL), Color.WHITE).add("Pistol");

	@Test
	public void drawingsAreNotInTheText() {
		assertEquals("Bob 2 killed Eve with a Pistol", this.line.getText());
		assertTrue(this.line.getWidth(this.metrics) > this.metrics.stringWidth(this.line.getText()) + 50);
	}

	@Test
	public void longLinesAreCutBetweenWords() {
		assertEquals(1, this.line.wrap(this.metrics, 600).size());
		List<TextLine> lines = this.line.wrap(this.metrics, 150);
		assertTrue(lines.size() > 1);
		String text = "";
		for(TextLine part: lines) {
			assertTrue(part.getWidth(this.metrics) <= 150);
			text += part.getText();
		}
		assertEquals(this.line.getText(), text);
		// Each group alone: never without an end
		assertTrue(this.line.wrap(this.metrics, 1).size() >= 5);
	}
}
