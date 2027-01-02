package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Shape;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import java.util.function.Predicate;

import config.PlayerConfig;

import render.BoxRenderer;

// A box to write a short text in
class TextField {
	private static final Color TEXT_COLOR = Color.WHITE;
	private static final double BLINK_SECONDS = 0.5;
	private static final int MARGIN = 8;

	private final int maxLength;
	private final Predicate<Character> isAllowed;
	private String text = "";
	private double blinkTime = 0;

	// For a name
	TextField(int maxLength) {
		this(maxLength, PlayerConfig::isNameCharacter);
	}

	TextField(int maxLength, Predicate<Character> isAllowed) {
		this.maxLength = maxLength;
		this.isAllowed = isAllowed;
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond) {
		this.blinkTime = (this.blinkTime + elapsedSecond) % (TextField.BLINK_SECONDS * 2);
	}

	void render(Graphics2D g, int x, int y, int width, int height, Font font, boolean isSelected) {
		BoxRenderer.renderSolid(g, new Rectangle(x, y, width, height), BoxRenderer.SOLID_COLOR);
		g.setFont(font);
		g.setColor(TextField.TEXT_COLOR);
		int textWidth = g.getFontMetrics().stringWidth(this.text);
		int textX = x + (width - textWidth) / 2;
		if(textWidth > width - TextField.MARGIN * 2) {
			// Too wide: the end is shown, where the user writes
			textX = x + width - TextField.MARGIN - textWidth;
		}
		int ascent = g.getFontMetrics().getAscent();
		int textY = y + (height - g.getFontMetrics().getHeight()) / 2 + ascent;
		Shape oldClip = g.getClip();
		g.clipRect(x, y, width, height);
		g.drawString(this.text, textX, textY);
		if(isSelected && this.blinkTime < TextField.BLINK_SECONDS) {
			g.fillRect(textX + textWidth + 1, textY - ascent, 2, g.getFontMetrics().getHeight());
		}
		g.setClip(oldClip);
	}

// ======================================================================================================================================================

	void type(char character) {
		if(this.isAllowed.test(character) && this.text.length() < this.maxLength) {
			this.text += character;
			this.blinkTime = 0;
		}
	}

	void erase() {
		if(!this.text.isEmpty()) {
			this.text = this.text.substring(0, this.text.length() - 1);
		}
		this.blinkTime = 0;
	}

	void setText(String newText) {
		this.text = newText.substring(0, Math.min(newText.length(), this.maxLength));
	}

	// Without spaces around it: empty if nothing useful is written
	String getText() {
		return this.text.trim();
	}
}
