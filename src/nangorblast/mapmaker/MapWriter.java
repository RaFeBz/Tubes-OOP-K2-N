package nangorblast.mapmaker;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Map;
import nangorblast.core.Position;
import nangorblast.map.GameMap;
import nangorblast.powerup.PowerUpType;

/**
 * Menulis layout map ke file dengan format yang sama seperti config/blue_resort.txt (B03).
 */
public class MapWriter {

    private MapWriter() {
        // Class utilitas, tidak perlu dibuat objeknya.
    }

    /**
     * Menulis layout dan hidden power-up ke file map di path.
     * Aturan (format file map di AGENTS.md):
     * - Bagian [layout] berisi tepat 10 baris, masing-masing 14 karakter simbol legenda.
     * - Bagian [hidden_powerup] berisi satu baris per power-up dengan format "x,y JENIS",
     *   misalnya "9,1 REMOTE_DETONATOR". x = kolom, y = baris, 0-indexed.
     * - File hasilnya harus bisa dibaca kembali oleh MapLoader.load.
     * - Bagian [patrol] boleh kosong (kontrak no. 15). Tulis header [patrol] tanpa baris data, sehingga semua
     *   enemy di map ini diam di spawn-nya.
     * - PIC memutuskan: kalau folder tujuan (misalnya config/custom) belum ada, folder dibuat otomatis.
     * Kondisi gagal:
     * - Gagal menulis file (misalnya folder tidak bisa dibuat): melempar IOException.
     * Contoh:
     * - Layout blue_resort dengan hidden (9,1) REMOTE_DETONATOR: isi file sama dengan config/blue_resort.txt
     *   (bagian komentar boleh berbeda).
     * Dipakai oleh: MapEditor.save.
     */
    public static void write(char[][] layout, Map<Position, PowerUpType> hiddenPowerUps, String path)
            throws IOException {
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Path file map tidak boleh kosong.");
        }
        checkLayout(layout);
        checkHiddenPowerUps(hiddenPowerUps);

        File file = new File(path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Folder tujuan tidak bisa dibuat: " + parent.getPath());
        }

        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(file));
            writeLine(writer, "# Map dibuat oleh Map Maker");
            writeLine(writer, "# Legenda: # Indestructible, D Destructible, R Reinforced, . lantai, P spawn player,");
            writeLine(writer, "# E spawn Normal Enemy, B spawn boss, X exit, W Water, S Switch, G Gate CLOSED, g Gate OPEN");
            writeLine(writer, "");

            writeLine(writer, "[layout]");
            for (int y = 0; y < GameMap.HEIGHT; y++) {
                writeLine(writer, new String(layout[y]));
            }
            writeLine(writer, "");

            // Bagian [patrol] sengaja tanpa baris data: semua enemy diam di spawn-nya
            writeLine(writer, "[patrol]");
            writeLine(writer, "# kosong: semua enemy diam di spawn-nya");
            writeLine(writer, "");

            writeLine(writer, "[hidden_powerup]");
            writeLine(writer, "# x,y posisi Destructible Block lalu jenis power-up");
            writeHiddenPowerUps(writer, hiddenPowerUps);
        } finally {
            if (writer != null) {
                writer.close();
            }
        }
    }

    // Layout harus tepat 10 baris x 14 kolom
    private static void checkLayout(char[][] layout) {
        if (layout == null || layout.length != GameMap.HEIGHT) {
            throw new IllegalArgumentException("Layout harus berukuran "
                    + GameMap.WIDTH + "x" + GameMap.HEIGHT + ".");
        }
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            if (layout[y] == null || layout[y].length != GameMap.WIDTH) {
                throw new IllegalArgumentException("Baris layout ke-" + y + " harus berisi "
                        + GameMap.WIDTH + " karakter.");
            }
        }
    }

    // Semua posisi hidden power-up harus di dalam map dan tidak null
    private static void checkHiddenPowerUps(Map<Position, PowerUpType> hiddenPowerUps) {
        if (hiddenPowerUps == null) {
            return;
        }
        for (Map.Entry<Position, PowerUpType> entry : hiddenPowerUps.entrySet()) {
            Position pos = entry.getKey();
            if (pos == null || entry.getValue() == null) {
                throw new IllegalArgumentException("Hidden power-up tidak boleh berisi nilai null.");
            }
            if (pos.getX() < 0 || pos.getX() >= GameMap.WIDTH
                    || pos.getY() < 0 || pos.getY() >= GameMap.HEIGHT) {
                throw new IllegalArgumentException("Posisi hidden power-up (" + pos.getX() + ","
                        + pos.getY() + ") di luar map.");
            }
        }
    }

    // Satu baris per power-up, diurutkan per baris (y) lalu kolom (x) supaya hasilnya selalu sama
    private static void writeHiddenPowerUps(BufferedWriter writer,
            Map<Position, PowerUpType> hiddenPowerUps) throws IOException {
        if (hiddenPowerUps == null) {
            return;
        }
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                PowerUpType type = hiddenPowerUps.get(new Position(x, y));
                if (type != null) {
                    writeLine(writer, x + "," + y + " " + type.name());
                }
            }
        }
    }

    // Selalu pakai \n supaya file sama di semua OS
    private static void writeLine(BufferedWriter writer, String line) throws IOException {
        writer.write(line);
        writer.write("\n");
    }
}