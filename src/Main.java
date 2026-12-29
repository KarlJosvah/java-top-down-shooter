package root;

import java.awt.Canvas;
import java.awt.Graphics;
import java.awt.image.BufferStrategy;

import java.awt.event.KeyEvent;

import java.util.concurrent.ConcurrentLinkedQueue;

import javax.swing.JFrame;

import root.listener.KeyListenerMain;
import root.listener.FocusListenerMain;
import root.listener.MouseListenerMain;

import config.MatchConfig;
import config.PlayerConfig;

import tools.Function;

public class Main extends JFrame {
	public static final String TITLE = "Top Down Shooter";
	public static final int WIDTH = (int) Function.getScreenResolution().getWidth();
	public static final int HEIGHT = (int) Function.getScreenResolution().getHeight();
	// 16:9

	public static volatile boolean DEBUG_KEY_LISTENER = false;
	public static volatile boolean SYNC_TPS_FPS = false;
	public static volatile boolean YIELD_CPU = true;

	private final PlayerConfig playerConfig = PlayerConfig.load();
	private final MatchConfig matchConfig = MatchConfig.load();

	private GameLoop gameLoop = new GameLoop(this);

	private Canvas canvas = new Canvas();
	private BufferStrategy bufferStrategy = null;

	// Filled by the AWT thread, emptied by the game loop thread
	private final ConcurrentLinkedQueue<Runnable> inputQueue = new ConcurrentLinkedQueue<Runnable>();

// ======================================================================================================================================================

	public static void main(String[] args){
		new Main();
	}

// ======================================================================================================================================================

	public Main() {
		this.init();
		this.config();
		this.setVisible(true);
		// Function.showOnScreen(1, this);
		this.canvas.createBufferStrategy(2);
		this.bufferStrategy = this.canvas.getBufferStrategy();
		this.canvas.requestFocus();
		this.run();
	}

	private void init() {
		this.setTitle(Main.TITLE);
		this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		this.setSize(Main.WIDTH, Main.HEIGHT);
		this.setResizable(false);
		this.setLocationRelativeTo(null);
		this.setLayout(null);
		this.setUndecorated(true);

		this.canvas.setBounds(0, 0, Main.WIDTH, Main.HEIGHT);
		this.canvas.setBackground(GameLoop.DEFAULT_BG_COLOR);
		this.canvas.setIgnoreRepaint(true);
		this.add(this.canvas);
	}

	private void config() {
		// Without this, AWT keeps Tab for itself to move the focus
		this.canvas.setFocusTraversalKeysEnabled(false);
		this.canvas.addKeyListener(new KeyListenerMain(this));
		this.canvas.addFocusListener(new FocusListenerMain(this));
		MouseListenerMain mouseListener = new MouseListenerMain(this);
		this.canvas.addMouseListener(mouseListener);
		this.canvas.addMouseMotionListener(mouseListener);
		this.canvas.addMouseWheelListener(mouseListener);
	}

	public PlayerConfig getPlayerConfig() {
		return this.playerConfig;
	}

	public MatchConfig getMatchConfig() {
		return this.matchConfig;
	}

	public void exit() {
		this.dispose();
		System.exit(0);
	}

// ======================================================================================================================================================

	public void run() {
		long oneSecond = (long)1E9;
		long oneTick = oneSecond / GameLoop.TICK_SPEED;
		long oneFrame = oneSecond / GameLoop.TARGET_FPS;
		double elapsedSecond = oneTick / 1E9;

		long startTimeNano = java.lang.System.nanoTime();
		long lastTimeNano_FPS = startTimeNano;
		long lastTimeNano_LOOP = startTimeNano;
		long nextTimeNano_FRAME = startTimeNano;
		long accumulator = 0;

		long nbFrameRendered = 0;
		long nbTickExecuted = 0;
		long loopID = 0;

		while(true) {
			long actualTimeNano = java.lang.System.nanoTime();
			accumulator += actualTimeNano - lastTimeNano_LOOP;
			lastTimeNano_LOOP = actualTimeNano;
			// After a long freeze, drop the extra time instead of running a huge burst of ticks
			accumulator = Math.min(accumulator, GameLoop.MAX_CATCH_UP_TICKS * oneTick);

			boolean hasTicked = false;
			while(accumulator >= oneTick) {
				this.processInput();
				this.gameLoop.tick(elapsedSecond, loopID);
				accumulator -= oneTick;
				loopID++;
				nbTickExecuted++;
				hasTicked = true;
			}

			actualTimeNano = java.lang.System.nanoTime();
			boolean shouldRender = Main.SYNC_TPS_FPS ? hasTicked : actualTimeNano >= nextTimeNano_FRAME;
			if(shouldRender) {
				this.renderFrame();
				nbFrameRendered++;
				// Keep a steady rhythm, but do not try to catch up on missed frames
				nextTimeNano_FRAME = Math.max(nextTimeNano_FRAME + oneFrame, actualTimeNano);
			}

			actualTimeNano = java.lang.System.nanoTime();
			if(actualTimeNano - lastTimeNano_FPS >= oneSecond) {
				this.gameLoop.setFPS(nbFrameRendered);
				this.gameLoop.setTPS(nbTickExecuted);
				nbFrameRendered = 0;
				nbTickExecuted = 0;
				lastTimeNano_FPS = actualTimeNano;
			}

			if(Main.YIELD_CPU && !hasTicked && !shouldRender) {
				try {
					Thread.sleep(1);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					break;
				}
			}
		}
	}

	private void processInput() {
		Runnable input = null;
		while((input = this.inputQueue.poll()) != null) {
			input.run();
		}
	}

	private void renderFrame() {
		Graphics g = this.bufferStrategy.getDrawGraphics();
		try {
			g.drawImage(this.gameLoop.render(), 0, 0, null);
		} finally {
			g.dispose();
		}
		this.bufferStrategy.show();
	}

// ======================================================================================================================================================

	// Called by the AWT thread: only queue the input, the game loop thread handles it before its next tick

	public void keyPressed(int keyCode, char keyChar) {
		this.inputQueue.add(() -> this.handleKeyPressed(keyCode, keyChar));
	}

	public void keyReleased(int keyCode) {
		this.inputQueue.add(() -> this.gameLoop.keyReleased(keyCode));
	}

	public void mouseClicked(int x, int y, int button) {
		this.inputQueue.add(() -> this.gameLoop.mouseClicked(x, y, button));
	}

	public void mousePressed(int x, int y, int button) {
		this.inputQueue.add(() -> this.gameLoop.mousePressed(x, y, button));
	}

	public void mouseReleased(int x, int y, int button) {
		this.inputQueue.add(() -> this.gameLoop.mouseReleased(x, y, button));
	}

	public void mouseDragged(int x, int y) {
		this.inputQueue.add(() -> this.gameLoop.mouseDragged(x, y));
	}

	public void mouseMoved(int x, int y) {
		this.inputQueue.add(() -> this.gameLoop.mouseMoved(x, y));
	}

	public void mouseWheelMoved(int rotation) {
		this.inputQueue.add(() -> this.gameLoop.mouseWheelMoved(rotation));
	}

	public void focusLost() {
		this.inputQueue.add(() -> this.gameLoop.releaseAllKeys());
	}

// ======================================================================================================================================================

	private void handleKeyPressed(int keyCode, char keyChar) {
		switch(keyCode) {
			case KeyEvent.VK_ESCAPE:
				this.exit();
				break;
			case KeyEvent.VK_F7:
				break;
			case KeyEvent.VK_F1:
				Main.DEBUG_KEY_LISTENER = !Main.DEBUG_KEY_LISTENER;
				break;
			case KeyEvent.VK_F2:
				Main.SYNC_TPS_FPS = !Main.SYNC_TPS_FPS;
				break;
			case KeyEvent.VK_F3:
				Main.YIELD_CPU = !Main.YIELD_CPU;
				break;
			default:
				break;
		}
		if(Main.DEBUG_KEY_LISTENER) {
			System.out.println(keyCode + " " + keyChar);
		}
		this.gameLoop.keyPressed(keyCode);
	}

// ======================================================================================================================================================

	public static void throwException(Exception e) {
		e.printStackTrace();
	}
}