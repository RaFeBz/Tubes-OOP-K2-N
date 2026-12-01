package nangorblast.core;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Satu-satunya pintu untuk menulis log game ke logs/game.log (Singleton, materi 17-1, kontrak no. 5).
 * Log tidak ditulis ke console supaya tampilan map tidak rusak.
 */
public class GameLogger {

    public static final String LOG_DIRECTORY = "logs";
    public static final String LOG_FILE = "logs/game.log";
    public static final String LOGGER_NAME = "nangorblast";

    // Dibuat sekali saat class dimuat, sama seperti contoh SingleObject di materi 17-1.
    private static GameLogger instance = new GameLogger();

    private final Logger logger;

    /**
     * Constructor private supaya objek GameLogger hanya bisa didapat lewat getInstance().
     * Logger menulis ke LOG_FILE (ditambahkan di akhir file), tidak ke console.
     * Kalau file log tidak bisa dibuat, melempar IllegalStateException dengan IOException sebagai cause.
     */
    private GameLogger() {
        this.logger = Logger.getLogger(LOGGER_NAME);
        // Matikan handler bawaan yang mencetak ke console.
        logger.setUseParentHandlers(false);
        new File(LOG_DIRECTORY).mkdirs();
        try {
            FileHandler handler = new FileHandler(LOG_FILE, true);
            handler.setFormatter(new LineFormatter());
            logger.addHandler(handler);
        } catch (IOException e) {
            throw new IllegalStateException("File log tidak bisa dibuat: " + LOG_FILE, e);
        }
    }

    /**
     * Mengembalikan satu-satunya objek GameLogger.
     */
    public static GameLogger getInstance() {
        return instance;
    }

    /**
     * Menulis pesan informasi ke log dengan format "[nama-thread] pesan". message null diabaikan.
     */
    public void info(String message) {
        if (message == null) {
            return;
        }
        logger.log(Level.INFO, withThreadName(message));
    }

    /**
     * Menulis peringatan ke log dengan format "[nama-thread] pesan". message null diabaikan.
     */
    public void warning(String message) {
        if (message == null) {
            return;
        }
        logger.log(Level.WARNING, withThreadName(message));
    }

    /**
     * Menulis error beserta exception penyebabnya, supaya exception yang sudah ditangani tetap tercatat.
     * message null diabaikan.
     */
    public void error(String message, Throwable cause) {
        if (message == null) {
            return;
        }
        logger.log(Level.SEVERE, withThreadName(message), cause);
    }

    private String withThreadName(String message) {
        return "[" + Thread.currentThread().getName() + "] " + message;
    }

    /**
     * Format satu baris per log: "LEVEL: pesan", ditambah nama exception kalau ada.
     */
    private static class LineFormatter extends Formatter {

        @Override
        public String format(LogRecord record) {
            StringBuilder sb = new StringBuilder();
            sb.append(record.getLevel().getName()).append(": ").append(record.getMessage());
            if (record.getThrown() != null) {
                sb.append(" | ").append(record.getThrown());
            }
            sb.append(System.lineSeparator());
            return sb.toString();
        }
    }
}
