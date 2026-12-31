package ui;

import static org.junit.Assert.assertEquals;

import java.awt.image.BufferedImage;

import java.util.List;

import org.junit.Test;

import game.DamageNumber;

import config.PlayerConfig;

public class DamageFeedbackTest {
	private final PlayerConfig config = new PlayerConfig();
	private final DamageFeedback feedback = new DamageFeedback(this.config);

	private void add(int inputNumber, int targetId, int damage) {
		this.feedback.add(new DamageNumber(1, inputNumber, targetId, 0, 100, 100, damage, false));
	}

	@Test
	public void pelletsOfOneShotAreAddedTogether() {
		this.add(7, 2, 14);
		this.feedback.tick(0.02);
		this.add(7, 3, 14);
		this.add(7, 2, 28);
		this.add(8, 2, 5);
		assertEquals(List.of(42, 14, 5), this.feedback.getDamages());
	}

	@Test
	public void poisonNumbersStayApart() {
		this.add(0, 2, 5);
		this.add(0, 2, 5);
		assertEquals(List.of(5, 5), this.feedback.getDamages());
	}

	@Test
	public void numbersDisappear() {
		this.add(7, 2, 14);
		this.feedback.tick(this.config.damageNumberDuration.get() / 2);
		this.add(8, 2, 0);
		// Each one keeps its own time
		this.feedback.render(new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics(), 20, 1.5);
		this.feedback.tick(this.config.damageNumberDuration.get() * 0.51);
		assertEquals(List.of(0), this.feedback.getDamages());
		this.feedback.clear();
		assertEquals(List.of(), this.feedback.getDamages());
	}
}
