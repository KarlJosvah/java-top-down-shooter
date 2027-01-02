package ui;

import java.awt.Rectangle;

// Places of the lines of a list that can be longer than the screen, with one more line under it that never moves
class MenuList {
	static final int NB_ROWS = 4;
	private static final int ROW_WIDTH = 610;
	private static final int ROW_HEIGHT = 42;
	private static final int ROW_SPACE = 4;
	private static final int LAST_SPACE = 8;

	// Line in the first row
	private int firstLine = 0;
	private int x = 0;
	// Outside of the screen until it is drawn
	private int y = -1000;

// ======================================================================================================================================================

	// The selected line is always visible, and the list moves only if it has to. selected: nbLines for the line under the list
	void update(int centerX, int y, int selected, int nbLines) {
		this.x = centerX - MenuList.ROW_WIDTH / 2;
		this.y = y;
		if(selected < nbLines) {
			this.firstLine = Math.max(selected - MenuList.NB_ROWS + 1, Math.min(selected, this.firstLine));
		}
		this.firstLine = Math.max(0, Math.min(this.firstLine, nbLines - MenuList.NB_ROWS));
	}

	int getFirstLine() {
		return this.firstLine;
	}

	// row: from 0 to NB_ROWS - 1
	Rectangle getBounds(int row) {
		return new Rectangle(this.x, this.y + row * (MenuList.ROW_HEIGHT + MenuList.ROW_SPACE), MenuList.ROW_WIDTH, MenuList.ROW_HEIGHT);
	}

	// Under the list
	Rectangle getLastBounds() {
		Rectangle result = this.getBounds(MenuList.NB_ROWS);
		result.y += MenuList.LAST_SPACE;
		return result;
	}

	// -1 for none. The row can be empty.
	int getRowAt(int pointX, int pointY) {
		for(int i = 0; i < MenuList.NB_ROWS; i++) {
			if(this.getBounds(i).contains(pointX, pointY)) {
				return i;
			}
		}
		return -1;
	}
}
