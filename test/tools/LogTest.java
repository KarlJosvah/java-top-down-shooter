package tools;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

import java.util.logging.Level;
import java.util.logging.LogRecord;

import org.junit.Test;

public class LogTest {
	@Test
	public void lineHasTheLevelThreadSourceAndError() {
		LogRecord record = new LogRecord(Level.SEVERE, "it broke");
		record.setLoggerName(Log.get(LogTest.class).getName());
		record.setThrown(new IllegalStateException("boom"));
		String text = new Log.LogFormatter().format(record);

		assertTrue(text, text.contains("ERROR [" + Thread.currentThread().getName() + "] LogTest: it broke"));
		assertTrue(text, text.contains("IllegalStateException: boom"));
	}

	@Test
	public void levelHidesLessImportantMessages() {
		Log.setLevel(Log.LogLevel.WARNING);
		assertFalse(Log.get(LogTest.class).isLoggable(Level.INFO));
		Log.setLevel(Log.LogLevel.DEBUG);
		assertTrue(Log.get(LogTest.class).isLoggable(Level.FINE));
	}
}
