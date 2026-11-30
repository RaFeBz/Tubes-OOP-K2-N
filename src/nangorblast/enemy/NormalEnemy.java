package nangorblast.enemy;

import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;

/**
 * Musuh biasa dengan 1 health yang bergerak mengikuti jalur patrol.
 */
public abstract class NormalEnemy extends Enemy {

    public static final int HEALTH = 1;
    public static final int SCORE_VALUE = 100;
    // Tile per detik.
    public static final double SPEED = 2.0;

    private final List<Position> patrolPath;

    public NormalEnemy(Position pos, List<Position> path) {
        super(pos, HEALTH, SPEED, SCORE_VALUE);
        this.patrolPath = path;
    }

    /**
     * Menggerakkan enemy satu langkah mengikuti jalur patrol.
     * Aturan (F05, format [patrol], kontrak no. 14 dan 15):
     * - Jalur patrol berisi urutan titik (x,y). Enemy berjalan dari titik ke titik secara bolak-balik:
     *   sampai di titik terakhir, enemy berbalik menuju titik pertama, dan seterusnya.
     * - Antar titik, enemy bergerak 1 tile per langkah mengikuti jalur BFS (GameMap.findPath).
     * - Enemy hanya boleh melangkah kalau moveCooldown <= 0. Setelah melangkah, moveCooldown = 1.0 / SPEED
     *   (2.0 tile per detik, jadi 0,5 detik per langkah). Langkah dilakukan lewat move(Direction, Game).
     * - Kalau langkah berikutnya terhalang (game.isWalkableForEnemy false, misalnya Gate menutup atau ada bomb),
     *   enemy menunggu di tempat dan mencoba lagi di langkah berikutnya. Enemy tidak berbalik.
     * - Kontak dengan player tidak dicek di sini, melainkan di Game.updateEnemies, dengan source objek enemy ini.
     * Kondisi gagal:
     * - patrolPath kosong atau hanya berisi satu titik: enemy diam di spawn-nya (enemy tanpa baris [patrol]).
     * - moveCooldown masih di atas 0: posisi tidak berubah.
     * Contoh:
     * - Jalur (2,5) → (3,5) → (3,6): enemy bergerak (2,5), (3,5), (3,6), (3,5), (2,5), dan seterusnya.
     * - Bomb ada di (3,5) saat enemy di (2,5): enemy menunggu di (2,5) sampai bomb meledak.
     * Dipakai oleh: PatrolEnemy.update, ChaseEnemy.update (saat state PATROL).
     */
    protected void patrol(Game game) {
        // TODO
    }

    public List<Position> getPatrolPath() {
        return patrolPath;
    }
}
