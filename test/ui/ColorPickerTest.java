package ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ColorPickerTest {
	@Test
	public void mouseChoosesTheColor() {
		ColorPicker picker = new ColorPicker("#37C2FF");
		picker.setPosition(100, 50);
		assertEquals("#37C2FF", picker.getText());
		// Corners of the square: white, then the pure color
		picker.press(112, 62);
		assertEquals("#FFFFFF", picker.getText());
		picker.drag(2000, 0);
		assertEquals("#00B1FF", picker.getText());
		// Nothing is held
		picker.release();
		picker.drag(112, 62);
		assertEquals("#00B1FF", picker.getText());
		// Top of the bar: red. It stays there for a black color
		picker.press(300, 62);
		assertEquals("#FF0000", picker.getText());
		picker.release();
		picker.press(150, 207);
		assertEquals("#000000", picker.getText());
		picker.drag(2000, 0);
		assertEquals("#FF0000", picker.getText());
	}
}
