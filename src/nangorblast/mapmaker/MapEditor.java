package nangorblast.mapmaker;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import nangorblast.core.Position;
import nangorblast.exception.InvalidMapException;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
import nangorblast.map.MapValidator;
import nangorblast.powerup.PowerUpType;

/**
 * Editor map (B03): menyusun layout, lalu menyimpannya kalau lolos MapValidator.
 */
public class MapEditor {

    public static final String CUSTOM_MAP_DIR = "config/custom";


    private final char[][] layout;
    private final Map<Position, PowerUpType> hiddenPowerUps;

    /**
     * Membuat editor dengan layout kosong berukuran 14×10.
     * Aturan:
     * - Ukuran layout mengikuti GameMap.WIDTH (14) dan GameMap.HEIGHT (10).
     * - Layout awal berisi '#' (MapLoader.INDESTRUCTIBLE) di seluruh pinggir map dan '.' (MapLoader.FLOOR)
     *   di bagian dalam (kontrak no. 15).
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Editor baru: getLayout() berukuran 10 baris × 14 kolom, getSymbol((0,0)) '#', getSymbol((1,1)) '.'.
     * Dipakai oleh: GameController saat menu Map Maker (3) dipilih.
     */
    public MapEditor() {
        this.layout = new char[GameMap.HEIGHT][GameMap.WIDTH];
        this.hiddenPowerUps = new HashMap<>();
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                this.layout[y][x] = isBorder(x, y) ? MapLoader.INDESTRUCTIBLE : MapLoader.FLOOR;
            }
        }
    }

    /**
     * Menaruh satu simbol legenda map di posisi pos.
     * Aturan (B03):
     * - Simbol yang boleh dipasang: # D R . P E B X W S G g (konstanta di MapLoader).
     * - Editor boleh memasang block, spawn, enemy, exit, Water, Switch, dan Gate.
     * - Simbol baru menimpa simbol lama di posisi itu, kecuali di pinggir map.
     * - Tile pinggir map (kolom 0 dan 13, baris 0 dan 9) adalah Indestructible Block dan tidak bisa diubah.
     * - Jumlah P, E, B, dan X tidak dicek di sini, melainkan saat save lewat MapValidator.
     * Kondisi gagal:
     * - Input tidak valid memunculkan pesan lalu meminta input ulang (kontrak no. 15).
     *   PIC memutuskan: method ini melempar IllegalArgumentException berisi pesan bahasa Indonesia,
     *   lalu tampilan Map Maker menangkapnya, menampilkan pesannya, dan meminta input ulang.
     * - pos di luar map 14×10 atau pos null: IllegalArgumentException, layout tidak berubah.
     * - pos di pinggir map: IllegalArgumentException, misalnya "Tile pinggir map (0,3) tidak bisa diubah.",
     *   layout tidak berubah.
     * - symbol tidak ada di legenda: IllegalArgumentException, layout tidak berubah.
     * Contoh:
     * - place((3,3), 'S'): getSymbol((3,3)) jadi 'S'.
     * - place((3,3), 'Z'): IllegalArgumentException, misalnya "Simbol 'Z' tidak dikenal."
     * Dipakai oleh: tampilan Map Maker (CLI atau GUI).
     */
    public void place(Position pos, char symbol) {
        checkPosition(pos);
        if (isBorder(pos.getX(), pos.getY())) {
            throw new IllegalArgumentException("Tile pinggir map " + pos + " tidak bisa diubah.");
        }
        if (!isLegendSymbol(symbol)) {
            throw new IllegalArgumentException("Simbol '" + symbol + "' tidak dikenal.");
        }
        layout[pos.getY()][pos.getX()] = symbol;
        // Hidden power-up hanya berlaku di Destructible Block, jadi dibuang kalau block-nya ditimpa
        if (symbol != MapLoader.DESTRUCTIBLE) {
            hiddenPowerUps.remove(pos);
        }
    }

    /**
     * Menyembunyikan power-up tertentu di Destructible Block pada posisi pos.
     * Aturan (B03, format [hidden_powerup]):
     * - Posisi harus berisi Destructible Block (D).
     * - Spek mewajibkan minimal satu Remote Detonator yang pasti bisa didapat.
     * - PIC memutuskan: syarat "minimal satu Remote Detonator" dicek di save sebelum memanggil MapValidator,
     *   karena MapValidator tidak memeriksanya.
     * Kondisi gagal:
     * - pos bukan Destructible Block, atau pos atau type null: IllegalArgumentException (kontrak no. 15).
     * Contoh:
     * - layout (9,1) = 'D', placeHiddenPowerUp((9,1), REMOTE_DETONATOR): tersimpan.
     * - layout (2,1) = '.', placeHiddenPowerUp((2,1), HEART): ditolak.
     * Dipakai oleh: tampilan Map Maker.
     */
    public void placeHiddenPowerUp(Position pos, PowerUpType type) {
        checkPosition(pos);
        if (type == null) {
            throw new IllegalArgumentException("Jenis power-up tidak boleh kosong.");
        }
        if (layout[pos.getY()][pos.getX()] != MapLoader.DESTRUCTIBLE) {
            throw new IllegalArgumentException("Power-up hanya bisa disembunyikan di Destructible Block (D).");
        }
        hiddenPowerUps.put(pos, type);
    }

    /**
     * Memvalidasi map lalu menyimpannya ke file.
     * Aturan (B03):
     * - Map wajib lolos MapValidator sebelum disimpan.
     * - File disimpan ke CUSTOM_MAP_DIR/name.txt (config/custom/<nama>.txt) lewat MapWriter,
     *   dengan format yang sama seperti blue_resort.txt.
     * - Map yang tersimpan bisa dipilih di menu Start Game.
     * - Bagian [patrol] boleh kosong (kontrak no. 15).
     * - PIC memutuskan: layout dikonversi ke GameMap dengan menulisnya dulu ke file sementara lewat MapWriter,
     *   lalu membacanya dengan MapLoader.load, supaya aturan baca map tidak ditulis dua kali.
     * - PIC memutuskan: IOException saat menulis dibungkus menjadi InvalidMapException dengan pesan
     *   "Gagal menyimpan map" dan cause IOException aslinya.
     * Kondisi gagal:
     * - Map tidak lolos validasi: melempar InvalidMapException dan file tidak ditulis.
     * - Tidak ada Remote Detonator di hidden power-up: melempar InvalidMapException.
     * - PIC memutuskan: semua masalah dikumpulkan lalu dilaporkan sekaligus dalam satu InvalidMapException
     *   (MapValidator.collectErrors ditambah syarat Remote Detonator), bukan satu per satu. Pesannya berisi
     *   jumlah masalah dan satu baris "- ..." per masalah.
     * - name null atau kosong: IllegalArgumentException (PIC memutuskan), supaya tampilan meminta nama ulang.
     * Contoh:
     * - Layout valid, save("pantai"): file config/custom/pantai.txt dibuat.
     * - Layout tanpa exit, save("pantai"): InvalidMapException, tidak ada file dibuat.
     * - Layout kosong, save("pantai"): satu InvalidMapException yang memuat semua kekurangan, yaitu jumlah
     *   spawn player, enemy, boss, exit, dan Remote Detonator.
     * Dipakai oleh: tampilan Map Maker.
     */
    public void save(String name) throws InvalidMapException {
        String mapName = checkName(name);

        List<String> errors = collectErrors();
        if (!errors.isEmpty()) {
            throw new InvalidMapException(formatErrors(errors));
        }

        String path = MapCatalog.pathOf(mapName);
        try {
            MapWriter.write(layout, hiddenPowerUps, path);
        } catch (IOException e) {
            throw new InvalidMapException("Gagal menyimpan map", e);
        }
    }

    // Semua masalah map: hasil MapValidator.collectErrors ditambah syarat Remote Detonator
    // (syarat spek yang tidak diperiksa MapValidator). Kosong berarti map boleh disimpan.
    private List<String> collectErrors() throws InvalidMapException {
        List<String> errors = new ArrayList<>(validateLayout());
        if (!hiddenPowerUps.containsValue(PowerUpType.REMOTE_DETONATOR)) {
            errors.add("Map harus punya minimal satu Remote Detonator di hidden power-up.");
        }
        return errors;
    }

    // Menulis layout ke file sementara, membacanya dengan MapLoader, lalu mengumpulkan semua kesalahan
    // dengan MapValidator. Dengan begitu aturan baca map tidak ditulis dua kali.
    // MapLoader berhenti di kesalahan format pertama, jadi kalau gagal baca hanya satu pesan yang dikembalikan.
    private List<String> validateLayout() throws InvalidMapException {
        File temp = null;
        try {
            temp = File.createTempFile("nangorblast_map_", ".txt");
            MapWriter.write(layout, hiddenPowerUps, temp.getPath());
            GameMap map = MapLoader.load(temp.getPath());
            return new MapValidator().collectErrors(map);
        } catch (InvalidMapException e) {
            List<String> errors = new ArrayList<>();
            errors.add(e.getMessage());
            return errors;
        } catch (IOException e) {
            throw new InvalidMapException("Gagal menyimpan map", e);
        } finally {
            if (temp != null) {
                temp.delete();
            }
        }
    }

    // Satu pesan berisi jumlah masalah dan satu baris per masalah.
    private static String formatErrors(List<String> errors) {
        StringBuilder sb = new StringBuilder();
        sb.append("Map belum bisa disimpan (").append(errors.size()).append(" masalah):");
        for (String error : errors) {
            sb.append("\n- ").append(error);
        }
        return sb.toString();
    }

    // Nama file hanya boleh huruf, angka, '_' dan '-' supaya tidak keluar dari folder custom
    private static String checkName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama map tidak boleh kosong.");
        }
        String trimmed = name.trim();
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '_' || c == '-';
            if (!allowed) {
                throw new IllegalArgumentException(
                        "Nama map hanya boleh berisi huruf, angka, '_' dan '-'.");
            }
        }
        return trimmed;
    }

    // Simbol legenda yang boleh dipasang editor: # D R . P E B X W S G g (konstanta MapLoader)
    private static boolean isLegendSymbol(char symbol) {
        switch (symbol) {
            case MapLoader.INDESTRUCTIBLE:
            case MapLoader.DESTRUCTIBLE:
            case MapLoader.REINFORCED:
            case MapLoader.FLOOR:
            case MapLoader.PLAYER_SPAWN:
            case MapLoader.ENEMY_SPAWN:
            case MapLoader.BOSS_SPAWN:
            case MapLoader.EXIT:
            case MapLoader.WATER:
            case MapLoader.SWITCH:
            case MapLoader.GATE_CLOSED:
            case MapLoader.GATE_OPEN:
                return true;
            default:
                return false;
        }
    }

    // Tile pinggir map: kolom pertama dan terakhir, baris pertama dan terakhir.
    private static boolean isBorder(int x, int y) {
        return x == 0 || y == 0 || x == GameMap.WIDTH - 1 || y == GameMap.HEIGHT - 1;
    }

    // Posisi harus tidak null dan berada di dalam map 14x10
    private static void checkPosition(Position pos) {
        if (pos == null) {
            throw new IllegalArgumentException("Posisi tidak boleh kosong.");
        }
        if (pos.getX() < 0 || pos.getX() >= GameMap.WIDTH
                || pos.getY() < 0 || pos.getY() >= GameMap.HEIGHT) {
            throw new IllegalArgumentException("Posisi (" + pos.getX() + "," + pos.getY()
                    + ") di luar map " + GameMap.WIDTH + "x" + GameMap.HEIGHT + ".");
        }
    }

    /**
     * Mengembalikan simbol legenda di posisi pos.
     * Aturan:
     * - Simbol sesuai legenda map (konstanta di MapLoader).
     * Kondisi gagal:
     * - pos di luar map atau null: IllegalArgumentException (PIC memutuskan, sama seperti place).
     * Contoh:
     * - Setelah place((3,3), 'S'): getSymbol((3,3)) mengembalikan 'S'.
     * Dipakai oleh: tampilan Map Maker untuk menggambar layout.
     */
    public char getSymbol(Position pos) {
        checkPosition(pos);
        return layout[pos.getY()][pos.getX()];
    }

    public char[][] getLayout() {
        return layout;
    }

    public Map<Position, PowerUpType> getHiddenPowerUps() {
        return hiddenPowerUps;
    }
}