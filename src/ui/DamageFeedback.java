package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;

import java.util.List;
import java.util.ArrayList;

import tools.Function;

import config.PlayerConfig;

import game.DamageNumber;

// The damage that the player makes: numbers that rise above the targets and fade out
class DamageFeedback {
	private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 18);
	private static final Color COLOR = Color.WHITE;
	private static final Color PROTECTED_COLOR = Function.getColorFromHex("#9AA3B5");
	private static final Color BORDER_COLOR = Color.BLACK;
	// In pixels
	private static final double SPACE = 8;
	private static final double RISE = 45;
	// The next numbers of the same target are beside the last ones, to stay readable
	private static final int[] PLACES = {0, -1, 1, -2, 2};
	private static final double PLACE_WIDTH = 24;
	// It fades out after this part of its time
	private static final double FADE_START = 0.5;

	private static class Shown {
		private DamageNumber number;
		private final int place;
		private double seconds = 0;

		private Shown(DamageNumber number, int place) {
			this.number = number;
			this.place = place;
		}
	}

	private final double duration;
	private final List<Shown> numbers = new ArrayList<Shown>();

	DamageFeedback(PlayerConfig config) {
		this.duration = config.damageNumberDuration.get();
	}

// ======================================================================================================================================================

	void add(DamageNumber number) {
		int place = 0;
		for(Shown shown: this.numbers) {
			if(shown.number.isSameHit(number)) {
				// Another pellet of the same shot
				shown.number = shown.number.add(number);
				return;
			}
			if(shown.number.targetId == number.targetId) {
				place = (shown.place + 1) % DamageFeedback.PLACES.length;
			}
		}
		this.numbers.add(new Shown(number, place));
	}

	void tick(double elapsedSecond) {
		this.numbers.forEach(shown -> shown.seconds += elapsedSecond);
		this.numbers.removeIf(shown -> shown.seconds >= this.duration);
	}

	void clear() {
		this.numbers.clear();
	}

	// In world pixels. radius: of the players, zoom: to always have the same size on the screen
	void render(Graphics2D worldG, double radius, double zoom) {
		for(Shown shown: this.numbers) {
			double progress = shown.seconds / this.duration;
			int opacity = (int) Math.round(255 * Math.min(1, (1 - progress) / (1 - DamageFeedback.FADE_START)));
			Graphics2D g = (Graphics2D) worldG.create();
			g.translate(shown.number.x, shown.number.y - radius);
			g.scale(zoom, zoom);
			g.setFont(DamageFeedback.FONT);
			String text = String.valueOf(shown.number.damage);
			float x = (float) (DamageFeedback.PLACES[shown.place] * DamageFeedback.PLACE_WIDTH - g.getFontMetrics().stringWidth(text) / 2.0);
			float y = (float) (-DamageFeedback.SPACE - DamageFeedback.RISE * progress);
			g.setColor(DamageFeedback.getColor(DamageFeedback.BORDER_COLOR, opacity));
			g.drawString(text, x - 1, y);
			g.drawString(text, x + 1, y);
			g.drawString(text, x, y - 1);
			g.drawString(text, x, y + 1);
			g.setColor(DamageFeedback.getColor(shown.number.damage == 0 ? DamageFeedback.PROTECTED_COLOR : DamageFeedback.COLOR, opacity));
			g.drawString(text, x, y);
			g.dispose();
		}
	}

	private static Color getColor(Color color, int opacity) {
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), opacity);
	}

	// From the oldest to the newest
	List<Integer> getDamages() {
		List<Integer> result = new ArrayList<Integer>();
		this.numbers.forEach(shown -> result.add(shown.number.damage));
		return result;
	}
}
