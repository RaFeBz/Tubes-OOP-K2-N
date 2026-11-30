package nangorblast.bomb;

import java.util.ArrayList;
import java.util.List;

import nangorblast.block.Block;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;
import nangorblast.map.GameMap;

/**
 * Area ledakan dari satu bomb, bertahan 0,5 detik dan menyebar ke 4 arah sejauh blastRange bomb itu.
 */
public class Explosion extends GameEntity {

    public static final double DURATION = 0.5;

    private final Bomb source;
    private double duration;
    private final List<Position> affectedTiles;
    private final List<Block> hitBlocks;

    public Explosion(Bomb source) {
        super(source.getPosition());
        this.source = source;
        this.duration = DURATION;
        this.affectedTiles = new ArrayList<>();
        this.hitBlocks = new ArrayList<>();
    }

    /**
     * Menghitung mundur durasi ledakan dan memberi damage ke siapa pun yang masuk ke area ledakan. dt dalam detik.
     * Aturan (F03, kontrak no. 14 dan 15):
     * - Explosion berlangsung 0,5 detik (DURATION). Sisa durasi berkurang sebesar dt.
     * - Selama masih aktif, player yang berada di affectedTiles dikenai game.damagePlayer(p, this).
     *   Karena source-nya explosion ini, setiap player hanya kena damage sekali dari explosion yang sama.
     * - Normal Enemy yang masuk ke affectedTiles dikenai game.damageEnemy(e, 1).
     * - Boss yang berada di affectedTiles dikenai game.damageEnemy(boss, source.getBossDamage()).
     * - PIC memutuskan: boss hanya dikenai damage sekali per explosion. Explosion mencatat boss yang sudah
     *   terkena, karena boss tidak punya damagedBy seperti player.
     * - Saat durasi habis, explosion di-deactivate dan tidak tampil lagi sebagai '*'.
     * Kondisi gagal:
     * - Explosion sudah tidak aktif: tidak melakukan apa-apa.
     * - game null: tidak melakukan apa-apa.
     * Contoh:
     * - Explosion baru, update(0.3) lalu update(0.3): setelah update kedua explosion tidak aktif.
     * - P1 berjalan masuk ke affectedTiles 0,2 detik setelah ledakan: P1 kehilangan 1 nyawa.
     * - P1 tetap berdiri di affectedTiles selama 0,5 detik: nyawa P1 hanya berkurang 1.
     * Dipakai oleh: Game.updateBombsAndMap.
     */
    @Override
    public void update(double dt, Game game) {
        // TODO
    }

    /**
     * Menghitung tile dan block yang terkena ledakan, tanpa mengubah apa pun di game.
     * Aturan (F03, kontrak no. 14):
     * - Method ini hanya menghitung. Hasilnya disimpan di affectedTiles dan hitBlocks.
     *   Penghancuran block dilakukan Game.destroyBlock.
     * - Tile pusat (posisi bomb) selalu terkena.
     * - Dari pusat, ledakan menyebar ke 4 arah (atas, bawah, kiri, kanan) sejauh source.getBlastRange() tile.
     * - Indestructible Block: penyebaran berhenti, tile-nya tidak ikut affectedTiles, tidak masuk hitBlocks.
     * - Destructible Block: penyebaran berhenti di situ, tile-nya tidak ikut affectedTiles, block masuk hitBlocks.
     * - Reinforced Block: penyebaran berhenti dan tile-nya tidak ikut affectedTiles. Block masuk hitBlocks
     *   hanya kalau block.isDestructible(source.getType()) true, yaitu untuk Pumped Bomb.
     * - Gate CLOSED menghentikan penyebaran. Gate OPEN dilewati.
     * - Water tidak menghalangi.
     * - Batas map menghentikan penyebaran.
     * Kondisi gagal:
     * - Tidak ada. Paling sedikit affectedTiles berisi tile pusat.
     * Contoh:
     * - Bomb di (2,1) range 1: (3,1) dan (1,1) lantai ikut, (2,0) dan (2,2) Indestructible tidak ikut.
     *   Hasil affectedTiles: (2,1), (1,1), (3,1). hitBlocks kosong.
     * - Bomb di (8,1) range 2: ke kanan, (9,1) Destructible masuk hitBlocks dan tidak ikut affectedTiles,
     *   (10,1) tidak dicapai.
     * - Bomb di (6,3) range 1 saat Gate (5,3) CLOSED: (5,3) tidak ikut. Saat Gate OPEN: (5,3) ikut.
     * Dipakai oleh: Game.explodeBomb.
     */
    public void spread(GameMap map, List<Block> blocks) {
        // TODO
    }

    /**
     * Mengecek apakah posisi pos termasuk area ledakan.
     * Aturan:
     * - true kalau pos ada di affectedTiles.
     * Kondisi gagal:
     * - spread belum dipanggil (affectedTiles kosong): return false.
     * Contoh:
     * - affectedTiles berisi (2,1), (1,1), (3,1): covers((3,1)) true, covers((4,1)) false.
     * Dipakai oleh: Game.explodeBomb, CliView atau SwingView untuk menggambar simbol '*'.
     */
    public boolean covers(Position pos) {
        // TODO
        return false;
    }

    public Bomb getSource() {
        return source;
    }

    public List<Position> getAffectedTiles() {
        return affectedTiles;
    }

    /**
     * Block yang terkena ledakan ini dan memang bisa hancur oleh jenis bomb asalnya.
     */
    public List<Block> getHitBlocks() {
        return hitBlocks;
    }

    public int getBlastRange() {
        return source.getBlastRange();
    }

    public BombType getBombType() {
        return source.getType();
    }

    public Player getOwner() {
        return source.getOwner();
    }

    public double getDuration() {
        return duration;
    }
}
