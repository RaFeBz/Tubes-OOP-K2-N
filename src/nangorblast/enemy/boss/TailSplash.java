package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Menyerang 8 tile di sekeliling boss, termasuk diagonal.
 */
public class TailSplash implements AttackPattern {

    public static final int RADIUS = 1;
    public static final double DURATION = 1.0;
    public static final double PHASE_2_DURATION = 0.5;

    private final int radius;

    public TailSplash() {
        this.radius = RADIUS;
    }

    /**
     * Menentukan tile yang akan diserang Tail Splash.
     * Aturan (F05, kontrak no. 14):
     * - Area: 8 tile di sekeliling boss, termasuk diagonal (radius 1). Tile boss sendiri tidak termasuk.
     * - Area tidak bergantung posisi target.
     * - Dipanggil sekali saat WARNING dimulai. Hasilnya dikunci di boss.lockedTiles dan tampil '!'.
     * - Tile yang berada di luar map dibuang (kontrak no. 15).
     * - PIC memutuskan: tile berisi block tetap ikut ditandai '!', karena area serangan tidak terhalang block
     *   dan block tidak rusak. Player memang tidak bisa berdiri di tile itu.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Boss di (11,6): (10,5), (11,5), (12,5), (10,6), (12,6), (10,7), (11,7), (12,7).
     * Dipakai oleh: BossEnemy.lockTarget.
     */
    @Override
    public List<Position> getWarningTiles(BossEnemy boss, Player target, Game game) {
        List<Position> tiles = new ArrayList<>();
        if (boss == null || game == null) {
            return tiles;
        }
        Position center = boss.getPosition();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                Position tile = new Position(center.getX() + dx, center.getY() + dy);
                if (game.getCurrentMap().isInside(tile)) {
                    tiles.add(tile);
                }
            }
        }
        return tiles;
    }

    /**
     * Menjalankan serangan Tail Splash. Dipanggil berulang selama ACTIVE. dt dalam detik.
     * Aturan (F05, kontrak no. 14):
     * - Player yang berada di boss.getLockedTiles() dikenai game.damagePlayer(p, boss.getCurrentActivation()).
     * - Karena source-nya aktivasi yang sama, satu serangan hanya memberi damage sekali per player.
     * - Serangan tidak merusak block.
     * Kondisi gagal:
     * - Tidak ada player di area: tidak ada efek.
     * Contoh:
     * - P1 di (12,7) saat ACTIVE: nyawa P1 berkurang 1, dan tidak berkurang lagi selama ACTIVE yang sama.
     * - P1 di (9,6): tidak terkena.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    public void execute(BossEnemy boss, Game game, double dt) {
        if (boss == null || game == null) {
            return;
        }
        List<Position> attackTiles = boss.getLockedTiles();
        for (Player player : game.getPlayers()) {
            if (player.isAlive() && attackTiles.contains(player.getPosition())) {
                game.damagePlayer(player, boss.getCurrentActivation());
            }
        }
    }

    /**
     * Lama fase ACTIVE Tail Splash dalam detik.
     * Aturan (F05):
     * - Fase 1: DURATION (1 detik). Fase 2: PHASE_2_DURATION (0,5 detik).
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - getDuration(1): 1.0.
     * - getDuration(2): 0.5.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    public double getDuration(int phase) {
        return phase >= 2 ? PHASE_2_DURATION : DURATION;
    }

    /**
     * Apakah boss menjadi vulnerable setelah pola ini.
     * Aturan (F05, kontrak no. 14):
     * - Leviathan vulnerable setelah Tail Splash, jadi return true.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - grantsVulnerability(): true.
     * Dipakai oleh: BossEnemy.update saat masuk COOLDOWN.
     */
    @Override
    public boolean grantsVulnerability() {
        return true;
    }
}
