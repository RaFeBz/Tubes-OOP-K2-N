package nangorblast.enemy;

import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;

/**
 * Normal Enemy yang selalu mengikuti jalur patrol.
 */
public class PatrolEnemy extends NormalEnemy {

    public PatrolEnemy(Position pos, List<Position> path) {
        super(pos, path);
    }

    /**
     * Memperbarui Patrol Enemy setiap siklus. dt dalam detik.
     * Aturan (F05):
     * - Patrol Enemy terus mengikuti jalur patrol, tidak pernah mengejar player.
     * - moveCooldown berkurang sebesar dt. Enemy hanya melangkah kalau moveCooldown <= 0 (kontrak no. 14).
     * - Berhenti saat game PAUSED (kontrak no. 3), karena update tidak dipanggil.
     * Kondisi gagal:
     * - Enemy sudah tidak aktif: tidak melakukan apa-apa.
     * Contoh:
     * - Player lewat di samping Patrol Enemy: enemy tetap di jalurnya.
     * - update(0.5) dua kali dengan SPEED 2.0: enemy melangkah dua tile di jalurnya.
     * Dipakai oleh: GameEngine (enemy-loop).
     */
    @Override
    public void update(double dt, Game game) {
        if (!isActive() || game == null || dt < 0.0) {
            return;
        }
        moveCooldown = Math.max(0.0, moveCooldown - dt);
        if (moveCooldown <= 0.0) {
            patrol(game);
        }
    }
}
