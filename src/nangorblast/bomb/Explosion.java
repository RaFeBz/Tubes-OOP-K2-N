package nangorblast.bomb;

import java.util.ArrayList;
import java.util.List;

import nangorblast.block.Block;
import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.map.GameMap;
import nangorblast.map.GateState;
import nangorblast.map.GateTile;
import nangorblast.map.Tile;

/**
 * Area ledakan dari satu bomb, bertahan 0,5 detik dan menyebar ke 4 arah sejauh blastRange bomb itu.
 */
public class Explosion extends GameEntity {

    public static final double DURATION = 0.5;

    private final Bomb source;
    private double duration;
    private final List<Position> affectedTiles;
    private final List<Block> hitBlocks;
    private boolean bossDamaged;

    public Explosion(Bomb source) {
        super(checkSource(source).getPosition());
        this.source = source;
        this.bossDamaged = false;
        this.duration = DURATION;
        this.affectedTiles = new ArrayList<>();
        this.hitBlocks = new ArrayList<>();
    }

    // Dipakai di super(...) supaya null dilempar sebagai IllegalArgumentException
    private static Bomb checkSource(Bomb source) {
        if (source == null) {
            throw new IllegalArgumentException("Bomb sumber Explosion tidak boleh null");
        }
        return source;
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
        if (!isActive() || game == null) {
            return;
        }

        // Damage diberikan dulu, baru durasi dikurangi.
        // Dengan begitu pemain yang ada di area saat ledakan muncul langsung kena.
        damagePlayersInArea(game);
        damageEnemiesInArea(game);
        damageBossInArea(game);

        if (dt > 0) {
            duration -= dt;
            if (duration <= 0) {
                duration = 0;
                deactivate();
            }
        }
    }

    // Player di area ledakan kena damage. Player.takeDamage mencegah damage ganda dari explosion yang sama.
    private void damagePlayersInArea(Game game) {
        List<Player> players = new ArrayList<>(game.getPlayers());
        for (Player p : players) {
            if (p.isActive() && covers(p.getPosition())) {
                game.damagePlayer(p, this);
            }
        }
    }

    // Normal Enemy di area ledakan kena 1 damage. Salinan list dipakai karena
    // damageEnemy bisa menghapus enemy yang mati dari list asli.
    private void damageEnemiesInArea(Game game) {
        BossEnemy boss = findBoss(game);
        List<Enemy> enemies = new ArrayList<>(game.getEnemies());
        for (Enemy e : enemies) {
            if (e == boss) {
                continue; // boss ditangani terpisah
            }
            if (e.isActive() && covers(e.getPosition())) {
                game.damageEnemy(e, 1);
            }
        }
    }

    // Boss hanya dikenai damage sekali per explosion (boss tidak punya damagedBy).
    // Boss yang sedang tidak vulnerable tidak terpengaruh, itu urusan BossEnemy.takeDamage.
    private void damageBossInArea(Game game) {
        BossEnemy boss = findBoss(game);
        if (boss == null || bossDamaged || !boss.isActive()) {
            return;
        }
        if (covers(boss.getPosition())) {
            game.damageEnemy(boss, source.getBossDamage());
            bossDamaged = true;
        }
    }

    // Mencari boss di daftar enemy game. Mengembalikan null kalau tidak ada boss
    // atau daftar enemy-nya null. Game belum punya getBoss(), jadi dicari di sini.
    private BossEnemy findBoss(Game game) {
        List<Enemy> enemies = game.getEnemies();
        if (enemies == null) {
            return null;
        }
        for (Enemy e : enemies) {
            if (e instanceof BossEnemy) {
                return (BossEnemy) e;
            }
        }
        return null;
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
        affectedTiles.clear();
        hitBlocks.clear();

        // Tile pusat selalu terkena
        affectedTiles.add(getPosition());
        if (map == null || blocks == null) {
            return;
        }

        for (Direction direction : Direction.values()) {
            // Hanya 4 arah lurus (atas, bawah, kiri, kanan)
            boolean straight = (direction.getDx() == 0) != (direction.getDy() == 0);
            if (straight) {
                spreadInDirection(map, blocks, direction);
            }
        }
    }

    // Menyebar ke satu arah sampai blastRange atau sampai terhalang
    private void spreadInDirection(GameMap map, List<Block> blocks, Direction direction) {
        Position center = getPosition();
        int range = source.getBlastRange();
        for (int step = 1; step <= range; step++) {
            int x = center.getX() + direction.getDx() * step;
            int y = center.getY() + direction.getDy() * step;
            Position current = new Position(x, y);

            if (!map.isInside(current)) {
                return;
            }

            // Semua jenis block menghentikan penyebaran dan tile-nya tidak ikut area.
            // Block hanya masuk hitBlocks kalau bisa hancur oleh jenis bomb ini.
            Block block = findActiveBlockAt(blocks, current);
            if (block != null) {
                if (block.isDestructible(source.getType())) {
                    hitBlocks.add(block);
                }
                return;
            }

            if (blocksSpread(map.getTile(current))) {
                return;
            }

            affectedTiles.add(current);
        }
    }

    // Mencari block aktif di posisi tertentu, null kalau tidak ada
    private Block findActiveBlockAt(List<Block> blocks, Position position) {
        for (Block block : blocks) {
            if (block.isActive() && block.getPosition().equals(position)) {
                return block;
            }
        }
        return null;
    }

    // Tile yang menghentikan ledakan: hanya Gate CLOSED.
    // Kalau nanti ada tile lain yang menghalangi, cukup ubah method ini.
    private boolean blocksSpread(Tile tile) {
        if (tile == null) {
            return true;
        }
        if (tile instanceof GateTile) {
            GateTile gate = (GateTile) tile;
            return gate.getState() == GateState.CLOSED;
        }
        return false;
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
        if (pos == null) {
            return false;
        }
        for (Position tile : affectedTiles) {
            if (tile.equals(pos)) {
                return true;
            }
        }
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