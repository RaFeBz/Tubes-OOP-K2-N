package nangorblast.bonus;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import nangorblast.core.GameLogger;
import nangorblast.exception.HighScoreException;

/**
 * Mengelola daftar Top 5 skor tertinggi dan menyimpannya ke file CSV (B07).
 */
public class Leaderboard {

    public static final String DEFAULT_PATH = "config/highscore.txt";
    public static final int MAX_ENTRIES = 5;

    private static final int CSV_COLUMN_COUNT = 3;
    private static final Comparator<HighScoreEntry> ENTRY_COMPARATOR = new EntryComparator();

    private final String filePath;
    private final List<HighScoreEntry> entries;

    public Leaderboard() {
        this(DEFAULT_PATH);
    }

    public Leaderboard(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Path file leaderboard tidak boleh kosong");
        }
        this.filePath = filePath;
        this.entries = new ArrayList<>();
    }

    /**
     * Memuat entri leaderboard dari file. File yang belum ada menghasilkan daftar kosong.
     * Baris rusak dilewati dan dicatat ke log.
     */
    public void load() throws HighScoreException {
        entries.clear();
        File file = new File(filePath);
        if (!file.exists()) {
            return;
        }

        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8));
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                HighScoreEntry entry = parseLine(line, lineNumber);
                if (entry != null) {
                    entries.add(entry);
                }
            }
        } catch (IOException e) {
            throw new HighScoreException("Gagal membaca file leaderboard: " + filePath, e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    GameLogger.getInstance().warning("Gagal menutup file leaderboard: " + e.getMessage());
                }
            }
        }
        sortAndTrim();
    }

    /**
     * Menyimpan daftar entri saat ini ke file CSV.
     */
    public void save() throws HighScoreException {
        File file = new File(filePath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8));
            for (HighScoreEntry entry : entries) {
                writer.write(entry.toCsvLine());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new HighScoreException("Gagal menyimpan file leaderboard: " + filePath, e);
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException e) {
                    GameLogger.getInstance().warning("Gagal menutup file leaderboard: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Mengembalikan true jika skor dan sisa timer berhak masuk ke daftar Top 5.
     */
    public boolean qualifies(int score, int remainingSeconds) {
        if (score < 0 || remainingSeconds < 0) {
            return false;
        }
        if (entries.size() < MAX_ENTRIES) {
            return true;
        }
        HighScoreEntry last = entries.get(entries.size() - 1);
        if (score != last.getScore()) {
            return score > last.getScore();
        }
        return remainingSeconds > last.getRemainingSeconds();
    }

    /**
     * Menambahkan entri baru, mengurutkan ulang, memotong hingga Top 5, lalu menyimpannya ke file.
     */
    public void addEntry(HighScoreEntry entry) throws HighScoreException {
        if (entry == null) {
            throw new IllegalArgumentException("Entri leaderboard tidak boleh null");
        }
        entries.add(entry);
        sortAndTrim();
        save();
    }

    public List<HighScoreEntry> getEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    private HighScoreEntry parseLine(String line, int lineNumber) {
        String[] parts = line.split(",", -1);
        if (parts.length != CSV_COLUMN_COUNT) {
            GameLogger.getInstance().warning("Baris leaderboard rusak (#" + lineNumber + "): " + line);
            return null;
        }
        try {
            String name = parts[0].trim();
            int score = Integer.parseInt(parts[1].trim());
            int remainingSeconds = Integer.parseInt(parts[2].trim());
            return new HighScoreEntry(name, score, remainingSeconds);
        } catch (NumberFormatException e) {
            GameLogger.getInstance().warning("Angka leaderboard tidak valid (#" + lineNumber + "): " + line);
            return null;
        } catch (IllegalArgumentException e) {
            GameLogger.getInstance().warning("Data leaderboard tidak valid (#" + lineNumber + "): " + line);
            return null;
        }
    }

    private void sortAndTrim() {
        Collections.sort(entries, ENTRY_COMPARATOR);
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
    }

    private static class EntryComparator implements Comparator<HighScoreEntry> {

        @Override
        public int compare(HighScoreEntry first, HighScoreEntry second) {
            int scoreOrder = Integer.compare(second.getScore(), first.getScore());
            if (scoreOrder != 0) {
                return scoreOrder;
            }
            return Integer.compare(second.getRemainingSeconds(), first.getRemainingSeconds());
        }
    }
}
