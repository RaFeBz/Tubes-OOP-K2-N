package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.core.Direction;
import nangorblast.entity.Player;

/**
 * Menyerang garis lurus ke arah hadap boss. Berhenti saat kena block.
 */
public class AnglerSmash implements AttackPattern {

    public static final int LENGTH = 3;
    public static final int PHASE_2_LENGTH = 4;
    public static final double DURATION = 1.0;

    private int length;

    public AnglerSmash() {
        this.length = LENGTH;
    }

    /**
     * Menentukan tile yang akan diserang Angler Smash.
     * Aturan (F05, kontrak no. 14):
     * - Area: garis lurus ke arah hadap boss sepanjang 3 tile (LENGTH). Fase 2 (boss.getCurrentPhase() == 2):
     *   4 tile (PHASE_2_LENGTH).
     * - Serangan garis berhenti saat kena block. Tile block itu dan tile sesudahnya tidak ikut.
     * - Dipanggil sekali saat WARNING dimulai, jadi arah ikut terkunci. Hasilnya disimpan di boss.lockedTiles.
     * - Arah hadap dibaca dari boss.getDirection(). Arah itu ditentukan saat WARNING: menghadap target pada sumbu
     *   yang selisihnya paling besar, dan sumbu horizontal kalau selisihnya sama (kontrak no. 15).
     * - Tile di luar map dibuang.
     * Kondisi gagal:
     * - Tile pertama di depan boss sudah block atau di luar map: list kosong.
     * Contoh:
     * - Boss di (11,6) menghadap LEFT, fase 1: (10,6), (9,6), (8,6). (8,6) adalah Water, jadi tetap ikut.
     * - Boss di (11,6) menghadap DOWN, fase 1: (11,7), (11,8), lalu (11,9) Indestructible, jadi berhenti.
     * Dipakai oleh: BossEnemy.lockTarget.
     */
    @Override
    public List<Position> getWarningTiles(BossEnemy boss, Player target, Game game) {
        List<Position> tiles = new ArrayList<>();
        if (boss == null || game == null) {
            return tiles;
        }
        int range = boss.getCurrentPhase() >= 2 ? PHASE_2_LENGTH : LENGTH;
        Position current = boss.getPosition();
        Direction direction = boss.getDirection();
        for (int i = 0; i < range; i++) {
            Position next = current.move(direction);
            if (!game.getCurrentMap().isInside(next)
                    || !game.getCurrentMap().isWalkable(next)
                    || game.getBlockAt(next) != null) {
                break;
            }
            tiles.add(next);
            current = next;
        }
        return tiles;
    }

    /**
     * Menjalankan serangan Angler Smash. Dipanggil berulang selama ACTIVE. dt dalam detik.
     * Aturan (F05, kontrak no. 14):
     * - Player yang berada di boss.getLockedTiles() dikenai game.damagePlayer(p, boss.getCurrentActivation()).
     * - Satu serangan hanya memberi damage sekali per player.
     * - Serangan tidak merusak block.
     * Kondisi gagal:
     * - Tidak ada player di area: tidak ada efek.
     * Contoh:
     * - P1 di (9,6), serangan ke kiri dari (11,6): nyawa P1 berkurang 1.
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
     * Lama fase ACTIVE Angler Smash dalam detik.
     * Aturan (F05):
     * - 1 detik (DURATION) di kedua fase. Yang berubah di fase 2 hanya jangkauan.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - getDuration(1): 1.0.
     * - getDuration(2): 1.0.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    public double getDuration(int phase) {
        return DURATION;
    }

    /**
     * Apakah boss menjadi vulnerable setelah pola ini.
     * Aturan (F05, kontrak no. 14):
     * - Leviathan hanya vulnerable setelah Tail Splash dan Tsunami, jadi Angler Smash return false.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - grantsVulnerability(): false.
     * Dipakai oleh: BossEnemy.update saat masuk COOLDOWN.
     */
    @Override
    public boolean grantsVulnerability() {
        return false;
    }
}
