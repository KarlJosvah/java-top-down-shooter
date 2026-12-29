package root.listener;

import java.awt.event.MouseEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseWheelEvent;

import root.Main;

public class MouseListenerMain extends MouseAdapter {
	private Main mainFrame = null;

	public MouseListenerMain(Main mainFrame) {
		this.mainFrame = mainFrame;
	}

	@Override
	public void mouseClicked(MouseEvent event) {
		this.mainFrame.mouseClicked(event.getX(), event.getY(), event.getButton());
	}

	@Override
	public void mousePressed(MouseEvent event) {
		this.mainFrame.mousePressed(event.getX(), event.getY(), event.getButton());
	}

	@Override
	public void mouseReleased(MouseEvent event) {
		this.mainFrame.mouseReleased(event.getX(), event.getY(), event.getButton());
	}

	@Override
	public void mouseDragged(MouseEvent event) {
		this.mainFrame.mouseDragged(event.getX(), event.getY());
	}

	@Override
	public void mouseMoved(MouseEvent event) {
		this.mainFrame.mouseMoved(event.getX(), event.getY());
	}

	@Override
	public void mouseWheelMoved(MouseWheelEvent event) {
		// Smooth wheels and touchpads also send events for less than one full notch
		if(event.getWheelRotation() != 0) {
			this.mainFrame.mouseWheelMoved(event.getWheelRotation());
		}
	}

	@Override
	public void mouseEntered(MouseEvent event) {
		// Also sent when the window opens under the cursor
		this.mainFrame.mouseMoved(event.getX(), event.getY());
	}

	@Override
	public void mouseExited(MouseEvent event) {
		// this.mainFrame.mouseExited(event.getX(), event.getY());
	}
}