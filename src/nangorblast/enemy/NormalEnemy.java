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
    private int patrolIndex;
    private int patrolDirection;
    private boolean returningToPatrol;

    public NormalEnemy(Position pos, List<Position> path) {
        super(pos, HEALTH, SPEED, SCORE_VALUE);
        if (path == null) {
            throw new IllegalArgumentException("Jalur patrol tidak boleh null");
        }
        for (Position point : path) {
            if (point == null) {
                throw new IllegalArgumentException("Titik jalur patrol tidak boleh null");
            }
        }
        this.patrolPath = new java.util.ArrayList<>(path);
        this.patrolIndex = 0;
        this.patrolDirection = 1;
        this.returningToPatrol = !path.isEmpty() && !pos.equals(path.get(0));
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
        if (game == null || !active || patrolPath.size() < 2) {
            return;
        }

        if (returningToPatrol) {
            int nearestIndex = -1;
            List<Position> nearestPath = null;
            for (int i = 0; i < patrolPath.size(); i++) {
                List<Position> path = game.getCurrentMap().findPath(position, patrolPath.get(i));
                if (position.equals(patrolPath.get(i))) {
                    nearestIndex = i;
                    nearestPath = path;
                    break;
                }
                if (!path.isEmpty() && (nearestPath == null || path.size() < nearestPath.size())) {
                    nearestIndex = i;
                    nearestPath = path;
                }
            }
            if (nearestIndex < 0) {
                return;
            }
            if (position.equals(patrolPath.get(nearestIndex))) {
                patrolIndex = nearestIndex;
                returningToPatrol = false;
                return;
            }
            moveToward(nearestPath, game);
            return;
        }

        if (position.equals(patrolPath.get(patrolIndex))) {
            patrolIndex += patrolDirection;
            if (patrolIndex >= patrolPath.size()) {
                patrolDirection = -1;
                patrolIndex = patrolPath.size() - 2;
            } else if (patrolIndex < 0) {
                patrolDirection = 1;
                patrolIndex = 1;
            }
        }

        List<Position> path = game.getCurrentMap().findPath(position, patrolPath.get(patrolIndex));
        moveToward(path, game);
    }

    public List<Position> getPatrolPath() {
        return new java.util.ArrayList<>(patrolPath);
    }

    protected void setReturningToPatrol(boolean returningToPatrol) {
        this.returningToPatrol = returningToPatrol;
    }

    private void moveToward(List<Position> path, Game game) {
        if (path == null || path.isEmpty()) {
            return;
        }
        Position next = path.get(0);
        int dx = next.getX() - position.getX();
        int dy = next.getY() - position.getY();
        if (dx == 1) {
            move(nangorblast.core.Direction.RIGHT, game);
        } else if (dx == -1) {
            move(nangorblast.core.Direction.LEFT, game);
        } else if (dy == 1) {
            move(nangorblast.core.Direction.DOWN, game);
        } else if (dy == -1) {
            move(nangorblast.core.Direction.UP, game);
        }
    }
}
