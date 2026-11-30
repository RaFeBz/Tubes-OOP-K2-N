package nangorblast.enemy;

import java.util.List;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Normal Enemy yang patrol, lalu mengejar player (BFS) saat player masuk jarak deteksi.
 */
public class ChaseEnemy extends NormalEnemy {

    public static final int DETECTION_RANGE = 3;

    private EnemyState state;
    private final int detectionRange;

    public ChaseEnemy(Position pos, List<Position> path) {
        super(pos, path);
        this.state = EnemyState.PATROL;
        this.detectionRange = DETECTION_RANGE;
    }

    /**
     * Memperbarui Chase Enemy setiap siklus dan menentukan apakah enemy patrol atau mengejar. dt dalam detik.
     * Aturan (F05, kontrak no. 8 dan 14):
     * - moveCooldown berkurang sebesar dt. Enemy hanya melangkah kalau moveCooldown <= 0.
     * - State awal PATROL: enemy mengikuti jalur patrol.
     * - Target adalah player hidup terdekat (Game.getNearestAlivePlayer).
     * - Jarak deteksi diukur dengan jarak Manhattan (Position.distanceTo). Kalau jaraknya ≤ 3 (DETECTION_RANGE)
     *   dan ada jalur BFS ke target (GameMap.findPath), state menjadi CHASE.
     * - Kalau target dalam jarak deteksi tapi tidak ada jalur BFS (misalnya terhalang Gate CLOSED), enemy tetap patrol.
     * - Kalau target keluar dari jarak deteksi, enemy kembali ke jalur patrol dan state menjadi PATROL.
     * - Kontak dengan player dicek di Game.updateEnemies, dengan source objek enemy ini (kontrak no. 15).
     * Kondisi gagal:
     * - Enemy sudah tidak aktif: tidak melakukan apa-apa.
     * - Tidak ada player hidup: enemy tetap patrol.
     * - game null: tidak melakukan apa-apa.
     * Contoh:
     * - Enemy di (11,2), player di (12,1) (jarak 2): state CHASE, enemy melangkah mendekati player.
     * - Player menjauh sampai jarak 5: state kembali PATROL.
     * - Player berjarak 2 tapi hanya bisa dicapai lewat Gate CLOSED: enemy tetap patrol.
     * - Co-op, P1 berjarak 2 dan P2 berjarak 4: enemy mengejar P1.
     * Dipakai oleh: GameEngine (enemy-loop).
     */
    @Override
    public void update(double dt, Game game) {
        if (!isActive() || game == null || dt < 0.0) {
            return;
        }
        moveCooldown = Math.max(0.0, moveCooldown - dt);
        if (moveCooldown > 0.0) {
            return;
        }

        Player target = game.getNearestAlivePlayer(position);
        if (target == null) {
            if (state == EnemyState.CHASE) {
                returnToPatrol();
            }
            patrol(game);
            return;
        }

        int distance = position.distanceTo(target.getPosition());
        List<Position> path = game.getCurrentMap().findPath(position, target.getPosition());
        boolean hasPath = position.equals(target.getPosition()) || !path.isEmpty();
        if (distance <= detectionRange && hasPath) {
            state = EnemyState.CHASE;
            setReturningToPatrol(false);
            chase(game, target);
        } else {
            if (state == EnemyState.CHASE) {
                returnToPatrol();
            }
            patrol(game);
        }
    }

    /**
     * Menggerakkan enemy satu langkah mendekati target.
     * Aturan (F05, kontrak no. 14):
     * - Langkah berikutnya diambil dari jalur BFS dari posisi enemy ke posisi target (GameMap.findPath).
     * - Langkah dilakukan lewat move(Direction, Game), jadi moveCooldown = 1.0 / SPEED setelah melangkah.
     * - Enemy tidak bisa melewati block aktif, bomb aktif, enemy lain, atau Gate CLOSED (isWalkableForEnemy).
     * Kondisi gagal:
     * - Tidak ada jalur ke target: enemy tidak bergerak.
     * - target null: tidak melakukan apa-apa.
     * Contoh:
     * - Enemy di (10,2), target di (12,1), jalur BFS dimulai dari (10,1): enemy pindah ke (10,1).
     * Dipakai oleh: update.
     */
    private void chase(Game game, Player target) {
        if (game == null || target == null || !target.isAlive()) {
            return;
        }
        List<Position> path = game.getCurrentMap().findPath(position, target.getPosition());
        if (path.isEmpty()) {
            return;
        }
        Position next = path.get(0);
        int dx = next.getX() - position.getX();
        int dy = next.getY() - position.getY();
        if (dx == 1) {
            move(Direction.RIGHT, game);
        } else if (dx == -1) {
            move(Direction.LEFT, game);
        } else if (dy == 1) {
            move(Direction.DOWN, game);
        } else if (dy == -1) {
            move(Direction.UP, game);
        }
    }

    /**
     * Mengembalikan enemy ke mode patrol setelah target keluar dari jarak deteksi.
     * Aturan (F05):
     * - State menjadi PATROL dan enemy kembali ke jalur patrolnya.
     * - PIC memutuskan: enemy kembali ke titik patrol yang paling dekat dari posisinya sekarang (lewat BFS),
     *   lalu melanjutkan jalur bolak-balik dari titik itu.
     * Kondisi gagal:
     * - State sudah PATROL: tidak melakukan apa-apa.
     * Contoh:
     * - Enemy CHASE, player menjauh lebih dari 3 tile: state jadi PATROL, enemy berjalan kembali ke jalurnya.
     * Dipakai oleh: update.
     */
    private void returnToPatrol() {
        state = EnemyState.PATROL;
        setReturningToPatrol(true);
    }

    public EnemyState getState() {
        return state;
    }

    public int getDetectionRange() {
        return detectionRange;
    }
}
