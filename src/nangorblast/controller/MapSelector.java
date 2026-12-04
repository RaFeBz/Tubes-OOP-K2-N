package nangorblast.controller;

import java.util.ArrayList;
import java.util.List;

import nangorblast.mapmaker.MapCatalog;
import nangorblast.view.MapSelectionView;

/**
 * Memilih map untuk Start Game dan Co-op (B03): Blue Resort bawaan atau map buatan pemain di config/custom.
 */
public class MapSelector {

    public static final String DEFAULT_MAP_LABEL = "Blue Resort (default)";
    public static final String BACK_CHOICE = "0";
    public static final String PROMPT = "Pilih nomor atau nama map: ";
    public static final String ERROR_PREFIX = "[!] ";

    private final MapSelectionView view;
    private final String defaultMapPath;

    /**
     * Melempar IllegalArgumentException kalau view atau defaultMapPath null (kontrak no. 15).
     */
    public MapSelector(MapSelectionView view, String defaultMapPath) {
        if (view == null || defaultMapPath == null) {
            throw new IllegalArgumentException("View dan path map bawaan tidak boleh null");
        }
        this.view = view;
        this.defaultMapPath = defaultMapPath;
    }

    /**
     * Meminta pemain memilih map, lalu mengembalikan path file map yang dipilih.
     * Aturan:
     * - Kalau belum ada map custom, tidak ada yang perlu dipilih: langsung mengembalikan path bawaan
     *   tanpa menampilkan apa pun.
     * - Daftar: nomor 1 map bawaan, lalu map custom menurut abjad. Pemain boleh mengetik nomor atau nama map
     *   (huruf besar dan kecil dianggap sama). Angka selalu dibaca sebagai nomor.
     * - 0 kembali ke menu. Pilihan yang tidak ada memunculkan pesan lalu meminta input ulang (kontrak no. 15).
     * Kondisi gagal:
     * - Pemain memilih 0 atau input ditutup: mengembalikan null, pemanggil kembali ke menu utama.
     * - Thread di-interrupt: InterruptedException diteruskan ke pemanggil.
     * Contoh:
     * - Ada pantai.txt, pemain mengetik 2: "config/custom/pantai.txt".
     * - Pemain mengetik 1: path bawaan. Pemain mengetik 9 (tidak ada): pesan error, tanya lagi.
     */
    public String select() throws InterruptedException {
        List<String> customMaps = MapCatalog.listCustomMaps();
        if (customMaps.isEmpty()) {
            return defaultMapPath;
        }
        List<String> labels = new ArrayList<>();
        labels.add(DEFAULT_MAP_LABEL);
        labels.addAll(customMaps);

        String message = "";
        while (true) {
            view.showMapSelection(labels, message);
            String line = view.readLine(PROMPT);
            if (line == null) {
                return null;
            }
            String choice = line.trim();
            if (choice.equals(BACK_CHOICE)) {
                return null;
            }
            String path = resolve(choice, customMaps);
            if (path != null) {
                return path;
            }
            message = ERROR_PREFIX + "Pilihan \"" + choice + "\" tidak ada. Ketik nomor 0-" + labels.size()
                    + " atau nama map.";
        }
    }

    // Path untuk pilihan pemain (nomor atau nama), atau null kalau tidak cocok dengan map mana pun.
    private String resolve(String choice, List<String> customMaps) {
        if (choice.isEmpty()) {
            return null;
        }
        Integer number = parseNumber(choice);
        if (number != null) {
            return pathOfNumber(number, customMaps);
        }
        for (String name : customMaps) {
            if (name.equalsIgnoreCase(choice)) {
                return MapCatalog.pathOf(name);
            }
        }
        return null;
    }

    // Nomor 1 = map bawaan, nomor 2 dan seterusnya = map custom urutan ke-(nomor - 1).
    private String pathOfNumber(int number, List<String> customMaps) {
        if (number == 1) {
            return defaultMapPath;
        }
        if (number >= 2 && number <= customMaps.size() + 1) {
            return MapCatalog.pathOf(customMaps.get(number - 2));
        }
        return null;
    }

    private Integer parseNumber(String text) {
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}