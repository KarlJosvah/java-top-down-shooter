package render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;

import java.awt.geom.Point2D;
import java.awt.geom.AffineTransform;

import java.awt.image.BufferedImage;

// Draws where something was heard. The soft circle is slow to calculate, so it is kept as an image, as big as on the screen.
public class NoiseRenderer {
	// The middle is the same everywhere: the noise can come from any place of the area. Only the border is soft.
	private static final float[] STEPS = {0, 0.75f, 1};
	// In pixels. A bigger one is enlarged
	private static final int MAX_IMAGE_SIZE = 1024;

	// Null before the first one
	private BufferedImage image = null;
	private Color imageColor = null;

	private static BufferedImage createImage(int size, Color color) {
		BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = result.createGraphics();
		Color border = new Color(color.getRed(), color.getGreen(), color.getBlue(), 0);
		g.setPaint(new RadialGradientPaint(size / 2f, size / 2f, size / 2f, NoiseRenderer.STEPS, new Color[] {color, color, border}));
		g.fillRect(0, 0, size, size);
		g.dispose();
		return result;
	}

// ======================================================================================================================================================

	// x, y and radius: in world pixels, opacity: from 0 to 1
	public void render(Graphics2D worldG, double x, double y, double radius, Color color, double opacity) {
		AffineTransform transform = worldG.getTransform();
		Point2D center = transform.transform(new Point2D.Double(x, y), null);
		int shownSize = Math.max(1, (int) Math.round(radius * 2 * transform.getScaleX()));
		int size = Math.min(shownSize, NoiseRenderer.MAX_IMAGE_SIZE);
		if(this.image == null || this.image.getWidth() != size || !color.equals(this.imageColor)) {
			this.image = NoiseRenderer.createImage(size, color);
			this.imageColor = color;
		}
		Graphics2D g = (Graphics2D) worldG.create();
		g.setTransform(new AffineTransform());
		Opacity.reduce(g, opacity);
		g.drawImage(this.image, (int) Math.round(center.getX() - shownSize / 2.0), (int) Math.round(center.getY() - shownSize / 2.0), shownSize, shownSize, null);
		g.dispose();
	}
}
