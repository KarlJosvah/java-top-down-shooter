package root;

import java.awt.Point;
import java.awt.Cursor;
import java.awt.EventQueue;
import java.awt.image.BufferedImage;
import java.awt.Canvas;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.Graphics;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.GraphicsDevice;
import java.awt.GraphicsConfiguration;
import java.awt.image.BufferStrategy;

import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowAdapter;

import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.swing.JFrame;

import root.listener.KeyListenerMain;
import root.listener.FocusListenerMain;
import root.listener.MouseListenerMain;

import config.MatchConfig;
import config.PlayerConfig;
import config.PlayerConfig.WindowMode;

import ui.Layout;

import tools.Log;
import tools.GameFolder;

public class Main extends JFrame {
	public static final String TITLE = "Top Down Shooter";
	private static final int MAX_CLOSE_SECONDS = 3;
	private static final Logger LOGGER = Log.get(Main.class);
	private static final Cursor HIDDEN_CURSOR = Toolkit.getDefaultToolkit().createCustomCursor(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), new Point(0, 0), "hidden");

	public static volatile boolean DEBUG_KEY_LISTENER = false;
	public static volatile boolean SYNC_TPS_FPS = false;
	public static volatile boolean YIELD_CPU = true;

	private final PlayerConfig playerConfig = PlayerConfig.load();
	private final MatchConfig matchConfig = MatchConfig.load();

	private GameLoop gameLoop = null;

	private Canvas canvas = new Canvas();
	private BufferStrategy bufferStrategy = null;

	// Filled by the AWT thread, emptied by the game loop thread
	private final ConcurrentLinkedQueue<Runnable> inputQueue = new ConcurrentLinkedQueue<Runnable>();

	private volatile boolean exitRequested = false;
	private final CountDownLatch gameClosed = new CountDownLatch(1);

// ======================================================================================================================================================

	public static void main(String[] args){
		GameFolder.readArguments(args);
		Log.start();
		GameFolder.copyOldConfig();
		new Main();
	}

// ======================================================================================================================================================

	public Main() {
		int exitCode = 0;
		try {
			Log.setLevel(this.playerConfig.logLevel.get());
			Layout.setStyle(this.playerConfig);
			LOGGER.info("Starting on Java " + System.getProperty("java.version") + ", " + System.getProperty("os.name") + ", " + this.playerConfig.windowMode.get());
			this.gameLoop = new GameLoop(this);
			Runtime.getRuntime().addShutdownHook(new Thread(this::closeOnShutdown, "Shutdown"));
			this.init();
			this.config();
			this.showWindow();
			this.canvas.createBufferStrategy(2);
			this.bufferStrategy = this.canvas.getBufferStrategy();
			this.canvas.requestFocus();
			this.run();
		} catch(Throwable e) {
			// Even after a crash, the game must close properly
			LOGGER.log(Level.SEVERE, "The game crashed", e);
			exitCode = 1;
		}
		this.close(exitCode);
	}

	private void init() {
		this.setTitle(Main.TITLE);
		// The close button and Alt + F4 ask the game to exit, see config()
		this.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
		this.setResizable(false);
		this.setUndecorated(this.playerConfig.windowMode.get() != WindowMode.WINDOWED);

		this.canvas.setBackground(GameLoop.DEFAULT_BG_COLOR);
		this.canvas.setIgnoreRepaint(true);
		this.add(this.canvas);
	}

	private void config() {
		// Without this, AWT keeps Tab for itself to move the focus
		this.canvas.setFocusTraversalKeysEnabled(false);
		this.canvas.addKeyListener(new KeyListenerMain(this));
		this.canvas.addFocusListener(new FocusListenerMain(this));
		// The canvas gets the keys each time the window becomes active, whatever the window mode
		this.addWindowFocusListener(new WindowAdapter() {
			@Override
			public void windowGainedFocus(WindowEvent event) {
				Main.this.canvas.requestFocusInWindow();
			}
		});
		this.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent event) {
				Main.this.exit();
			}
		});
		MouseListenerMain mouseListener = new MouseListenerMain(this);
		this.canvas.addMouseListener(mouseListener);
		this.canvas.addMouseMotionListener(mouseListener);
		this.canvas.addMouseWheelListener(mouseListener);
	}

	// The canvas always fills the inside of the window
	private void showWindow() {
		GraphicsDevice screen = this.getGraphicsConfiguration().getDevice();
		switch(this.playerConfig.windowMode.get()) {
			case WINDOWED:
				this.sizeToWindowed();
				this.setVisible(true);
				break;
			case FULLSCREEN:
				if(screen.isFullScreenSupported()) {
					screen.setFullScreenWindow(this);
					break;
				}
				// Not supported by this screen: use borderless instead
			case BORDERLESS:
			default:
				this.setBounds(this.getGraphicsConfiguration().getBounds());
				this.setVisible(true);
				break;
		}
	}

	// The configured size is the size of the game itself, without the title bar and borders
	private void sizeToWindowed() {
		int width = this.playerConfig.windowWidth.get();
		int height = this.playerConfig.windowHeight.get();
		this.canvas.setPreferredSize(new Dimension(width, height));
		this.pack();

		// Shrink it if it does not fit on the screen, without covering the taskbar
		GraphicsConfiguration configuration = this.getGraphicsConfiguration();
		Rectangle bounds = configuration.getBounds();
		Insets taskbar = Toolkit.getDefaultToolkit().getScreenInsets(configuration);
		Insets borders = this.getInsets();
		int maxWidth = bounds.width - taskbar.left - taskbar.right - borders.left - borders.right;
		int maxHeight = bounds.height - taskbar.top - taskbar.bottom - borders.top - borders.bottom;
		this.canvas.setPreferredSize(new Dimension(Math.min(width, maxWidth), Math.min(height, maxHeight)));
		this.pack();
		this.setLocationRelativeTo(null);
	}

	public PlayerConfig getPlayerConfig() {
		return this.playerConfig;
	}

	// The cursor is hidden when something else is drawn at its place
	public void setCursorVisible(boolean isVisible) {
		EventQueue.invokeLater(() -> this.canvas.setCursor(isVisible ? null : Main.HIDDEN_CURSOR));
	}

	public MatchConfig getMatchConfig() {
		return this.matchConfig;
	}

	// Can be called from any thread: the game loop stops after its current pass, then closes the game
	public void exit() {
		this.exitRequested = true;
	}

	private void close(int exitCode) {
		try {
			if(this.gameLoop != null) {
				this.gameLoop.close();
			}
		} catch(Throwable e) {
			LOGGER.log(Level.SEVERE, "Could not close properly", e);
			exitCode = 1;
		}
		LOGGER.info("Closed with the code " + exitCode);
		this.gameClosed.countDown();
		this.dispose();
		System.exit(exitCode);
	}

	// Ctrl + C in the terminal, end of the Windows session...: Java exits when this method returns
	private void closeOnShutdown() {
		this.exit();
		try {
			this.gameClosed.await(Main.MAX_CLOSE_SECONDS, TimeUnit.SECONDS);
		} catch(InterruptedException e) {
			Thread.currentThread().interrupt();
		}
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

		while(!this.exitRequested) {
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
				this.gameLoop.setTickProgress((double) accumulator / oneTick);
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
			g.drawImage(this.gameLoop.render(this.canvas.getWidth(), this.canvas.getHeight()), 0, 0, null);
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

	public void keyTyped(char keyChar) {
		this.inputQueue.add(() -> this.gameLoop.keyTyped(keyChar));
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
			LOGGER.info("Key " + keyCode + " " + keyChar);
		}
		this.gameLoop.keyPressed(keyCode);
	}

// ======================================================================================================================================================

	public static void throwException(Exception e) {
		LOGGER.log(Level.SEVERE, "Error", e);
	}
}