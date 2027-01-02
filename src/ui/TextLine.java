package ui;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.Graphics2D;
import java.awt.FontMetrics;

import java.util.List;
import java.util.ArrayList;

import java.awt.geom.AffineTransform;

import game.Weapon;

import render.GunRenderer;
import render.EffectRenderer;
import render.ThrowableRenderer;

// A text with small drawings between its words: colors of players, and what they used. It does not change once it is shown.
class TextLine {
	private static final int SQUARE_SIZE = 10;
	private static final Color SQUARE_BORDER_COLOR = new Color(20, 20, 20);
	// After a drawing
	private static final int GAP = 5;
	private static final double GUN_SCALE = 0.4;
	private static final double THROWABLE_SCALE = 0.55;
	private static final double EFFECT_SCALE = 0.55;
	// From the bottom of the letters to the middle of the drawings
	private static final int MIDDLE = 5;

	// A word with the space after it, or a drawing
	private static class Part {
		private final String text;
		private final Weapon weapon;
		// Of the square, or of the gun
		private final Color color;

		private Part(String text, Weapon weapon, Color color) {
			this.text = text;
			this.weapon = weapon;
			this.color = color;
		}

		private int getWidth(FontMetrics metrics) {
			if(this.text != null) {
				return metrics.stringWidth(this.text);
			}
			if(this.weapon == null) {
				return TextLine.SQUARE_SIZE + TextLine.GAP;
			}
			return (int) Math.ceil(this.weapon.gun != null ? GunRenderer.getBounds(this.weapon.gun).width * TextLine.GUN_SCALE : EffectRenderer.SIZE * TextLine.EFFECT_SCALE) + TextLine.GAP;
		}

		// y: bottom of the letters
		private void render(Graphics2D g, int x, int y) {
			int middle = y - TextLine.MIDDLE;
			if(this.text != null) {
				g.drawString(this.text, x, y);
			} else if(this.weapon == null) {
				g.setColor(TextLine.SQUARE_BORDER_COLOR);
				g.fillRect(x - 1, middle - TextLine.SQUARE_SIZE / 2 - 1, TextLine.SQUARE_SIZE + 2, TextLine.SQUARE_SIZE + 2);
				g.setColor(this.color);
				g.fillRect(x, middle - TextLine.SQUARE_SIZE / 2, TextLine.SQUARE_SIZE, TextLine.SQUARE_SIZE);
			} else if(this.weapon.gun != null) {
				Rectangle bounds = GunRenderer.getBounds(this.weapon.gun);
				GunRenderer.render(g, this.weapon.gun, this.color, x - bounds.x * TextLine.GUN_SCALE, middle - bounds.getCenterY() * TextLine.GUN_SCALE, TextLine.GUN_SCALE);
			} else if(this.weapon.throwable != null) {
				ThrowableRenderer.renderDiamond(g, this.weapon.throwable, x + EffectRenderer.SIZE * TextLine.EFFECT_SCALE / 2, middle, TextLine.THROWABLE_SCALE);
			} else {
				AffineTransform oldTransform = g.getTransform();
				g.translate(x + EffectRenderer.SIZE * TextLine.EFFECT_SCALE / 2, middle);
				g.scale(TextLine.EFFECT_SCALE, TextLine.EFFECT_SCALE);
				EffectRenderer.render(g, this.weapon.effect, 0, 0);
				g.setTransform(oldTransform);
			}
		}
	}

	private final List<Part> parts = new ArrayList<Part>();

	TextLine() {
	}

	TextLine(String text) {
		this.add(text);
	}

// ======================================================================================================================================================

	TextLine add(String text) {
		// The spaces stay with the word before them
		for(String word: text.split("(?<= )(?! )")) {
			this.parts.add(new Part(word, null, null));
		}
		return this;
	}

	TextLine addSquare(Color color) {
		this.parts.add(new Part(null, null, color));
		return this;
	}

	// gunColor: not used for the others, which have their own
	TextLine addWeapon(Weapon weapon, Color gunColor) {
		this.parts.add(new Part(null, weapon, gunColor));
		return this;
	}

	// Without the drawings
	String getText() {
		StringBuilder result = new StringBuilder();
		this.parts.forEach(part -> result.append(part.text == null ? "" : part.text));
		return result.toString();
	}

	int getWidth(FontMetrics metrics) {
		return this.parts.stream().mapToInt(part -> part.getWidth(metrics)).sum();
	}

	// As many lines as needed for this width. A drawing stays with the word after it.
	List<TextLine> wrap(FontMetrics metrics, int width) {
		List<TextLine> result = new ArrayList<TextLine>();
		TextLine line = new TextLine();
		List<Part> group = new ArrayList<Part>();
		for(Part part: this.parts) {
			group.add(part);
			if(part.text == null) {
				continue;
			}
			int groupWidth = group.stream().mapToInt(one -> one.getWidth(metrics)).sum();
			if(!line.parts.isEmpty() && line.getWidth(metrics) + groupWidth > width) {
				result.add(line);
				line = new TextLine();
			}
			line.parts.addAll(group);
			group.clear();
		}
		line.parts.addAll(group);
		result.add(line);
		return result;
	}

	// With the font and the color of the graphics. y: bottom of the letters
	void render(Graphics2D g, int x, int y) {
		Color color = g.getColor();
		for(Part part: this.parts) {
			part.render(g, x, y);
			g.setColor(color);
			x += part.getWidth(g.getFontMetrics());
		}
	}
}
