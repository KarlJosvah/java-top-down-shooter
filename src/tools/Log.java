package tools;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

import java.nio.file.Path;
import java.nio.file.Files;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.Handler;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;
import java.util.logging.FileHandler;
import java.util.logging.ConsoleHandler;

// Logs of the game, in the console and in the logs folder. The last launches are kept: game-0.0.log is the newest.
public class Log {
	public enum LogLevel {
		ERROR(Level.SEVERE),
		WARNING(Level.WARNING),
		INFO(Level.INFO),
		DEBUG(Level.FINE);

		private final Level level;

		private LogLevel(Level level) {
			this.level = level;
		}
	}

	private static final int MAX_FILE_BYTES = 5 * 1000 * 1000;
	private static final int MAX_FILES = 5;

	// Parent of all the loggers of the game: the ones of Java are not affected
	private static final Logger GAME = Logger.getLogger("game");

// ======================================================================================================================================================

	public static Logger get(Class<?> source) {
		return Logger.getLogger(Log.GAME.getName() + "." + source.getSimpleName());
	}

	public static void setLevel(LogLevel logLevel) {
		Log.GAME.setLevel(logLevel.level);
	}

	// Called once, before anything else
	public static void start() {
		Log.GAME.setUseParentHandlers(false);
		Log.setLevel(LogLevel.INFO);
		Log.addHandler(new ConsoleHandler());
		try {
			Path folder = GameFolder.getLogs();
			Files.createDirectories(folder);
			// %u: another number if a second game is already using the file, %g: 0 for the newest. A % in the folder is written twice.
			Log.addHandler(new FileHandler(folder.toString().replace("%", "%%") + "/game-%u.%g.log", Log.MAX_FILE_BYTES, Log.MAX_FILES, false));
		} catch(IOException | RuntimeException e) {
			Log.get(Log.class).log(Level.WARNING, "No log file, only the console is used", e);
		}
		Thread.setDefaultUncaughtExceptionHandler((thread, e) -> Log.get(Log.class).log(Level.SEVERE, "Unexpected error", e));
	}

	private static void addHandler(Handler handler) {
		handler.setLevel(Level.ALL);
		handler.setFormatter(new LogFormatter());
		Log.GAME.addHandler(handler);
	}

// ======================================================================================================================================================

	static class LogFormatter extends Formatter {
		private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

		@Override
		public String format(LogRecord record) {
			String source = record.getLoggerName().substring(record.getLoggerName().lastIndexOf('.') + 1);
			StringBuilder result = new StringBuilder();
			result.append(LogFormatter.TIME.format(record.getInstant()));
			result.append(" ").append(LogFormatter.levelName(record.getLevel()));
			// Handlers run on the thread that logs
			result.append(" [").append(Thread.currentThread().getName()).append("] ");
			result.append(source).append(": ").append(this.formatMessage(record)).append(System.lineSeparator());
			if(record.getThrown() != null) {
				StringWriter stackTrace = new StringWriter();
				record.getThrown().printStackTrace(new PrintWriter(stackTrace, true));
				result.append(stackTrace);
			}
			return result.toString();
		}

		private static String levelName(Level level) {
			for(LogLevel logLevel: LogLevel.values()) {
				if(logLevel.level.equals(level)) {
					return logLevel.name();
				}
			}
			return level.getName();
		}
	}
}
