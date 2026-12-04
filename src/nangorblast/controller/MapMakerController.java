package nangorblast.controller;

import nangorblast.core.Position;
import nangorblast.exception.InvalidMapException;
import nangorblast.map.MapLoader;
import nangorblast.map.MapValidator;
import nangorblast.mapmaker.MapCatalog;
import nangorblast.mapmaker.MapEditor;
import nangorblast.powerup.PowerUpType;
import nangorblast.view.MapMakerView;

/**
 * Controller Map Maker (B03): membaca perintah teks pemain, meneruskannya ke MapEditor, dan menampilkan
 * hasilnya lewat MapMakerView. Input yang tidak valid memunculkan pesan lalu meminta input ulang (kontrak no. 15).
 *
 * Perintah:
 * - "x y simbol"   pasang simbol legenda di kolom x, baris y. Contoh: 3 3 S
 * - "h x y JENIS"  sembunyikan power-up di Destructible Block. Contoh: h 9 1 REMOTE_DETONATOR
 * - "s nama"       simpan ke config/custom/nama.txt (nama ditanyakan kalau tidak ditulis)
 * - "q"            kembali ke menu utama
 */
public class MapMakerController {

    public static final String COMMAND_QUIT = "q";
    public static final String COMMAND_HIDDEN = "h";
    public static final String COMMAND_SAVE = "s";
    public static final String ERROR_PREFIX = "[!] ";
    public static final String SUCCESS_PREFIX = "OK: ";
    public static final String UNKNOWN_COMMAND =
            "Perintah tidak dikenal. Pakai \"x y simbol\", \"h x y JENIS\", \"s nama\", atau \"q\".";

    private final MapMakerView view;
    private final MapEditor editor;
    // Pesan sukses dari perintah terakhir (kosong kalau tidak ada). Diisi handleHidden dan handleSave.
    private String lastSuccess;

    /**
     * Melempar IllegalArgumentException kalau view null (kontrak no. 15).
     */
    public MapMakerController(MapMakerView view) {
        if (view == null) {
            throw new IllegalArgumentException("View Map Maker tidak boleh null");
        }
        this.view = view;
        this.editor = new MapEditor();
        this.lastSuccess = "";
    }

    /**
     * Menjalankan editor sampai pemain mengetik q atau input ditutup.
     * Aturan:
     * - Setiap putaran: gambar editor, baca satu baris, jalankan perintahnya.
     * - IllegalArgumentException dari MapEditor dan InvalidMapException dari save ditangkap, pesannya
     *   ditampilkan di putaran berikutnya, lalu pemain diminta memasukkan perintah lagi.
     * - Baris kosong diabaikan.
     * Kondisi gagal:
     * - Thread di-interrupt: InterruptedException diteruskan ke pemanggil (GameController).
     */
    public void run() throws InterruptedException {
        String message = "";
        boolean quit = false;
        while (!quit) {
            view.showEditor(editor, buildStatus(), message);
            String line = view.readLine("> ");
            if (line == null) {
                return;
            }
            message = "";
            lastSuccess = "";
            try {
                quit = handleCommand(line.trim());
                message = lastSuccess;
            } catch (IllegalArgumentException e) {
                message = ERROR_PREFIX + e.getMessage();
            } catch (InvalidMapException e) {
                // Pesannya sudah memuat semua masalah, satu baris per masalah (lihat MapEditor.save).
                message = ERROR_PREFIX + e.getMessage();
            }
        }
    }

    /**
     * Menjalankan satu baris perintah. Mengembalikan true kalau pemain ingin keluar.
     */
    private boolean handleCommand(String line) throws InvalidMapException, InterruptedException {
        if (line.isEmpty()) {
            return false;
        }
        String[] tokens = line.split("\\s+");
        String command = tokens[0];
        if (command.equalsIgnoreCase(COMMAND_QUIT) && tokens.length == 1) {
            return true;
        }
        if (command.equalsIgnoreCase(COMMAND_HIDDEN)) {
            handleHidden(tokens);
        } else if (command.equalsIgnoreCase(COMMAND_SAVE)) {
            handleSave(tokens);
        } else {
            handlePlace(tokens);
        }
        return false;
    }

    // "x y simbol"
    private void handlePlace(String[] tokens) {
        if (tokens.length != 3) {
            throw new IllegalArgumentException(UNKNOWN_COMMAND);
        }
        Position pos = parsePosition(tokens[0], tokens[1]);
        if (tokens[2].length() != 1) {
            throw new IllegalArgumentException("Simbol harus satu karakter, misalnya D atau .");
        }
        editor.place(pos, tokens[2].charAt(0));
    }

    // "h x y JENIS"
    private void handleHidden(String[] tokens) {
        if (tokens.length != 4) {
            throw new IllegalArgumentException("Format: h x y JENIS, misalnya h 9 1 REMOTE_DETONATOR.");
        }
        Position pos = parsePosition(tokens[1], tokens[2]);
        PowerUpType type = parsePowerUpType(tokens[3]);
        editor.placeHiddenPowerUp(pos, type);
        lastSuccess = SUCCESS_PREFIX + type.name() + " disembunyikan di " + pos + ".";
    }

    // "s" atau "s nama"
    private void handleSave(String[] tokens) throws InvalidMapException, InterruptedException {
        String name;
        if (tokens.length > 2) {
            throw new IllegalArgumentException("Nama map tidak boleh mengandung spasi.");
        } else if (tokens.length == 2) {
            name = tokens[1];
        } else {
            name = view.readLine("Nama map: ");
        }
        editor.save(name);
        lastSuccess = SUCCESS_PREFIX + "Map tersimpan di " + MapCatalog.pathOf(name.trim());
    }

    private Position parsePosition(String xText, String yText) {
        try {
            return new Position(Integer.parseInt(xText), Integer.parseInt(yText));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Koordinat harus berupa angka, misalnya 3 3.");
        }
    }

    private PowerUpType parsePowerUpType(String text) {
        for (PowerUpType type : PowerUpType.values()) {
            if (type.name().equalsIgnoreCase(text)) {
                return type;
            }
        }
        StringBuilder options = new StringBuilder();
        for (PowerUpType type : PowerUpType.values()) {
            if (options.length() > 0) {
                options.append(", ");
            }
            options.append(type.name());
        }
        throw new IllegalArgumentException("Jenis power-up \"" + text + "\" tidak dikenal. Pilihan: " + options + ".");
    }

    /**
     * Ringkasan jumlah spawn dibanding yang diwajibkan MapValidator, ditambah status Remote Detonator.
     * Contoh: "Spawn: P 1/1  E 3/5  B 0/1  X 1/1 | Remote Detonator: belum"
     */
    String buildStatus() {
        char[][] layout = editor.getLayout();
        String remote = editor.getHiddenPowerUps().containsValue(PowerUpType.REMOTE_DETONATOR) ? "ada" : "belum";
        return "Spawn: "
                + countLabel(layout, MapLoader.PLAYER_SPAWN, MapValidator.REQUIRED_PLAYER_SPAWNS) + "  "
                + countLabel(layout, MapLoader.ENEMY_SPAWN, MapValidator.REQUIRED_ENEMY_SPAWNS) + "  "
                + countLabel(layout, MapLoader.BOSS_SPAWN, MapValidator.REQUIRED_BOSS_SPAWNS) + "  "
                + countLabel(layout, MapLoader.EXIT, MapValidator.REQUIRED_EXITS)
                + " | Remote Detonator: " + remote;
    }

    private String countLabel(char[][] layout, char symbol, int required) {
        int count = 0;
        for (char[] row : layout) {
            for (char cell : row) {
                if (cell == symbol) {
                    count++;
                }
            }
        }
        return symbol + " " + count + "/" + required;
    }
}