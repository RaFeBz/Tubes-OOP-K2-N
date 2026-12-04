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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import nangorblast.core.GameLogger;
import nangorblast.exception.HighScoreException;

/**
 * Mengelola daftar Top 5 skor tertinggi per map dan menyimpannya ke file CSV (B07).
 * Format CSV baru terdiri dari 4 kolom (mapKey,NAMA,score,sisaTimer) dan tetap kompatibel
 * dengan baris lama 3 kolom (NAMA,score,sisaTimer) yang otomatis dibaca sebagai milik map default.
 */
public class Leaderboard {

    public static final String DEFAULT_PATH = "config/highscore.txt";
    public static final String DEFAULT_MAP_KEY = "blue_resort";
    public static final int MAX_ENTRIES = 5;

    private static final int LEGACY_CSV_COLUMN_COUNT = 3;
    private static final int CSV_COLUMN_COUNT = 4;
    private static final String MAP_EXTENSION = ".txt";
    private static final Comparator<HighScoreEntry> ENTRY_COMPARATOR = new EntryComparator();

    private final String filePath;
    private final Map<String, List<HighScoreEntry>> entriesByMap;

    public Leaderboard() {
        this(DEFAULT_PATH);
    }

    public Leaderboard(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Path file leaderboard tidak boleh kosong");
        }
        this.filePath = filePath;
        this.entriesByMap = new LinkedHashMap<>();
    }

    /**
     * Mengubah path file map (misalnya "config/blue_resort.txt" atau "config/custom/pantai.txt")
     * menjadi kunci map leaderboard ("blue_resort" atau "pantai").
     */
    public static String mapKeyFromPath(String mapPath) {
        if (mapPath == null || mapPath.trim().isEmpty()) {
            return DEFAULT_MAP_KEY;
        }
        String fileName = new File(mapPath.trim()).getName();
        if (fileName.toLowerCase().endsWith(MAP_EXTENSION) && fileName.length() > MAP_EXTENSION.length()) {
            fileName = fileName.substring(0, fileName.length() - MAP_EXTENSION.length());
        }
        return normalizeMapKey(fileName);
    }

    /**
     * Menormalkan kunci map agar tidak null/kosong dan map default selalu memakai DEFAULT_MAP_KEY.
     */
    public static String normalizeMapKey(String mapKey) {
        if (mapKey == null) {
            return DEFAULT_MAP_KEY;
        }
        String trimmed = mapKey.trim();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase(DEFAULT_MAP_KEY)) {
            return DEFAULT_MAP_KEY;
        }
        return trimmed;
    }

    /**
     * Memuat entri leaderboard dari file. File yang belum ada menghasilkan daftar kosong.
     * Baris lama 3 kolom otomatis dibaca sebagai milik DEFAULT_MAP_KEY, dan baris rusak dilewati.
     */
    public void load() throws HighScoreException {
        entriesByMap.clear();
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
                ParsedRecord record = parseLine(line, lineNumber);
                if (record != null) {
                    getOrCreateList(record.mapKey).add(record.entry);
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
        for (List<HighScoreEntry> list : entriesByMap.values()) {
            sortAndTrim(list);
        }
    }

    /**
     * Menyimpan seluruh entri per map ke file CSV berformat 4 kolom: mapKey,NAMA,score,sisaTimer.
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
            for (Map.Entry<String, List<HighScoreEntry>> mapEntry : entriesByMap.entrySet()) {
                String mapKey = mapEntry.getKey();
                for (HighScoreEntry entry : mapEntry.getValue()) {
                    writer.write(mapKey + "," + entry.toCsvLine());
                    writer.newLine();
                }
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
     * Mengembalikan true jika skor dan sisa timer berhak masuk ke daftar Top 5 map default.
     */
    public boolean qualifies(int score, int remainingSeconds) {
        return qualifies(DEFAULT_MAP_KEY, score, remainingSeconds);
    }

    /**
     * Mengembalikan true jika skor dan sisa timer berhak masuk ke daftar Top 5 untuk mapKey tertentu.
     */
    public boolean qualifies(String mapKey, int score, int remainingSeconds) {
        if (score < 0 || remainingSeconds < 0) {
            return false;
        }
        List<HighScoreEntry> entries = entriesByMap.get(normalizeMapKey(mapKey));
        if (entries == null || entries.size() < MAX_ENTRIES) {
            return true;
        }
        HighScoreEntry last = entries.get(entries.size() - 1);
        if (score != last.getScore()) {
            return score > last.getScore();
        }
        return remainingSeconds > last.getRemainingSeconds();
    }

    /**
     * Menambahkan entri baru ke map default, mengurutkan ulang, memotong hingga Top 5, lalu menyimpan ke file.
     */
    public void addEntry(HighScoreEntry entry) throws HighScoreException {
        addEntry(DEFAULT_MAP_KEY, entry);
    }

    /**
     * Menambahkan entri baru untuk mapKey tertentu, mengurutkan ulang, memotong hingga Top 5, lalu menyimpan ke file.
     */
    public void addEntry(String mapKey, HighScoreEntry entry) throws HighScoreException {
        if (entry == null) {
            throw new IllegalArgumentException("Entri leaderboard tidak boleh null");
        }
        List<HighScoreEntry> entries = getOrCreateList(normalizeMapKey(mapKey));
        entries.add(entry);
        sortAndTrim(entries);
        save();
    }

    /**
     * Mengembalikan daftar Top 5 untuk map default (Blue Resort).
     */
    public List<HighScoreEntry> getEntries() {
        return getEntries(DEFAULT_MAP_KEY);
    }

    /**
     * Mengembalikan salinan tak-dapat-diubah dari daftar Top 5 untuk mapKey tertentu.
     */
    public List<HighScoreEntry> getEntries(String mapKey) {
        List<HighScoreEntry> entries = entriesByMap.get(normalizeMapKey(mapKey));
        if (entries == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    private List<HighScoreEntry> getOrCreateList(String mapKey) {
        String key = normalizeMapKey(mapKey);
        List<HighScoreEntry> list = entriesByMap.get(key);
        if (list == null) {
            list = new ArrayList<>();
            entriesByMap.put(key, list);
        }
        return list;
    }

    private ParsedRecord parseLine(String line, int lineNumber) {
        String[] parts = line.split(",", -1);
        if (parts.length != LEGACY_CSV_COLUMN_COUNT && parts.length != CSV_COLUMN_COUNT) {
            GameLogger.getInstance().warning("Baris leaderboard rusak (#" + lineNumber + "): " + line);
            return null;
        }
        try {
            String mapKey;
            int offset;
            if (parts.length == LEGACY_CSV_COLUMN_COUNT) {
                mapKey = DEFAULT_MAP_KEY;
                offset = 0;
            } else {
                String rawKey = parts[0].trim();
                if (rawKey.isEmpty()) {
                    GameLogger.getInstance().warning("Kunci map leaderboard kosong (#" + lineNumber + "): " + line);
                    return null;
                }
                mapKey = normalizeMapKey(rawKey);
                offset = 1;
            }
            String name = parts[offset].trim();
            int score = Integer.parseInt(parts[offset + 1].trim());
            int remainingSeconds = Integer.parseInt(parts[offset + 2].trim());
            return new ParsedRecord(mapKey, new HighScoreEntry(name, score, remainingSeconds));
        } catch (NumberFormatException e) {
            GameLogger.getInstance().warning("Angka leaderboard tidak valid (#" + lineNumber + "): " + line);
            return null;
        } catch (IllegalArgumentException e) {
            GameLogger.getInstance().warning("Data leaderboard tidak valid (#" + lineNumber + "): " + line);
            return null;
        }
    }

    private static void sortAndTrim(List<HighScoreEntry> entries) {
        Collections.sort(entries, ENTRY_COMPARATOR);
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
    }

    private static class ParsedRecord {
        private final String mapKey;
        private final HighScoreEntry entry;

        private ParsedRecord(String mapKey, HighScoreEntry entry) {
            this.mapKey = mapKey;
            this.entry = entry;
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
