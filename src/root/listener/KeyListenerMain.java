package root.listener;

import java.awt.event.KeyEvent;
import java.awt.event.KeyAdapter;

import root.Main;

public class KeyListenerMain extends KeyAdapter {
	private Main mainFrame = null;

	public KeyListenerMain(Main mainFrame) {
		this.mainFrame = mainFrame;
	}

	@Override
	public void keyPressed(KeyEvent event) {
		this.mainFrame.keyPressed(event.getKeyCode(), event.getKeyChar());
	}

	// The character written by the keyboard, also with accents
	@Override
	public void keyTyped(KeyEvent event) {
		this.mainFrame.keyTyped(event.getKeyChar());
	}

	@Override
	public void keyReleased(KeyEvent event) {
		this.mainFrame.keyReleased(event.getKeyCode());
	}
}