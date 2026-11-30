package nangorblast.mapmaker;

import java.util.HashMap;
import java.util.Map;

import nangorblast.core.Position;
import nangorblast.exception.InvalidMapException;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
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
        // TODO: isi layout awal, misalnya tepi INDESTRUCTIBLE dan sisanya FLOOR
    }

    /**
     * Menaruh satu simbol legenda map di posisi pos.
     * Aturan (B03):
     * - Simbol yang boleh dipasang: # D R . P E B X W S G g (konstanta di MapLoader).
     * - Editor boleh memasang block, spawn, enemy, exit, Water, Switch, dan Gate.
     * - Simbol baru menimpa simbol lama di posisi itu.
     * - Jumlah P, E, B, dan X tidak dicek di sini, melainkan saat save lewat MapValidator.
     * Kondisi gagal:
     * - Input tidak valid memunculkan pesan lalu meminta input ulang (kontrak no. 15).
     *   PIC memutuskan: method ini melempar IllegalArgumentException berisi pesan bahasa Indonesia,
     *   lalu tampilan Map Maker menangkapnya, menampilkan pesannya, dan meminta input ulang.
     * - pos di luar map 14×10 atau pos null: IllegalArgumentException, layout tidak berubah.
     * - symbol tidak ada di legenda: IllegalArgumentException, layout tidak berubah.
     * Contoh:
     * - place((3,3), 'S'): getSymbol((3,3)) jadi 'S'.
     * - place((3,3), 'Z'): IllegalArgumentException, misalnya "Simbol 'Z' tidak dikenal."
     * Dipakai oleh: tampilan Map Maker (CLI atau GUI).
     */
    public void place(Position pos, char symbol) {
        // TODO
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
        // TODO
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
     * - name null atau kosong: IllegalArgumentException (PIC memutuskan), supaya tampilan meminta nama ulang.
     * Contoh:
     * - Layout valid, save("pantai"): file config/custom/pantai.txt dibuat.
     * - Layout tanpa exit, save("pantai"): InvalidMapException, tidak ada file dibuat.
     * Dipakai oleh: tampilan Map Maker.
     */
    public void save(String name) throws InvalidMapException {
        // TODO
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
        // TODO
        return MapLoader.FLOOR;
    }

    public char[][] getLayout() {
        return layout;
    }

    public Map<Position, PowerUpType> getHiddenPowerUps() {
        return hiddenPowerUps;
    }
}
