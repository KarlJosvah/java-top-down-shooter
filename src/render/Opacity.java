package render;

import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.AlphaComposite;

// To draw translucent things, also one inside another
public class Opacity {
	// For what is drawn next, in addition to the current one. opacity: from 0 to 1
	public static void reduce(Graphics2D g, double opacity) {
		Composite composite = g.getComposite();
		double current = composite instanceof AlphaComposite ? ((AlphaComposite) composite).getAlpha() : 1;
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, current * opacity))));
	}
}
