package nangorblast.mapmaker;

import java.io.IOException;
import java.util.Map;

import nangorblast.core.Position;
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
        // TODO
    }
}
