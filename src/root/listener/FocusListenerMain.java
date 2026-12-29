package root.listener;

import java.awt.event.FocusEvent;
import java.awt.event.FocusAdapter;

import root.Main;

public class FocusListenerMain extends FocusAdapter {
	private Main mainFrame = null;

	public FocusListenerMain(Main mainFrame) {
		this.mainFrame = mainFrame;
	}

	@Override
	public void focusLost(FocusEvent event) {
		this.mainFrame.focusLost();
	}
}