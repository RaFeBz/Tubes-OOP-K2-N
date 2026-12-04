package nangorblast.mapmaker;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Daftar map buatan pemain di folder config/custom (B03). Satu-satunya tempat yang tahu bagaimana
 * nama map diubah menjadi path file, dipakai MapEditor (menyimpan) dan MapSelector (memilih).
 */
public class MapCatalog {

    public static final String EXTENSION = ".txt";

    private MapCatalog() {
        // Class utilitas, tidak perlu dibuat objeknya.
    }

    /**
     * Nama semua map custom, tanpa folder dan tanpa ekstensi, diurutkan menurut abjad (huruf besar dan kecil
     * dianggap sama).
     * Aturan:
     * - Hanya file berakhiran .txt di CUSTOM_MAP_DIR yang dihitung. Folder dan file lain diabaikan.
     * - Isi file tidak dibaca. Map yang rusak tetap tampil dan ditolak saat dimuat (GameController.startGame).
     * Kondisi gagal:
     * - Folder belum ada atau tidak bisa dibaca: list kosong.
     * Contoh:
     * - config/custom berisi pantai.txt, Alpha.txt, catatan.md: ["Alpha", "pantai"].
     * Dipakai oleh: MapSelector.
     */
    public static List<String> listCustomMaps() {
        List<String> names = new ArrayList<>();
        File[] files = new File(MapEditor.CUSTOM_MAP_DIR).listFiles();
        if (files == null) {
            return names;
        }
        for (File file : files) {
            String fileName = file.getName();
            if (file.isFile() && fileName.endsWith(EXTENSION) && fileName.length() > EXTENSION.length()) {
                names.add(fileName.substring(0, fileName.length() - EXTENSION.length()));
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /**
     * Path file map custom dengan nama tertentu.
     * Contoh: pathOf("pantai") menghasilkan "config/custom/pantai.txt".
     */
    public static String pathOf(String name) {
        return MapEditor.CUSTOM_MAP_DIR + "/" + name + EXTENSION;
    }
}