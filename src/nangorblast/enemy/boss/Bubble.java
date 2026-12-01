package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;

/**
 * Projectile Bubble Attack. Bergerak horizontal atau vertikal, berhenti di block atau target.
 */
public class Bubble {

    private Position position;
    private final Position target;
    private final List<Position> path;
    private final List<Position> traversedTiles;
    private Direction direction;
    private double moveCooldown;
    private final double stepDuration;
    private boolean active;

    public Bubble(Position start, Position target) {
        this(start, target, createDirectPath(start, target));
    }

    public Bubble(Position start, Position target, List<Position> path) {
        if (start == null || target == null || path == null) {
            throw new IllegalArgumentException("Posisi dan lintasan gelembung tidak boleh null");
        }
        this.position = start;
        this.target = target;
        this.path = new ArrayList<>();
        for (Position step : path) {
            if (step == null) {
                throw new IllegalArgumentException("Titik lintasan gelembung tidak boleh null");
            }
            this.path.add(step);
        }
        this.traversedTiles = new ArrayList<>();
        this.stepDuration = this.path.isEmpty()
                ? BubbleAttack.DURATION
                : BubbleAttack.DURATION / this.path.size();
        this.moveCooldown = stepDuration;
        this.active = !this.path.isEmpty();
    }

    /**
     * Menggerakkan gelembung mendekati target. dt dalam detik.
     * Aturan (F05, kontrak no. 14 dan 15):
     * - Gelembung bergerak horizontal dulu, lalu vertikal, dari start menuju target.
     * - Gelembung berhenti (tidak aktif) sebelum block atau Gate CLOSED, atau saat sampai di target.
     * - moveCooldown berkurang sebesar dt. Gelembung hanya melangkah 1 tile kalau moveCooldown <= 0.
     * - Kecepatan diatur supaya gelembung tiba tepat di akhir lintasan saat BubbleAttack.DURATION (0,75 detik)
     *   habis: kecepatan = jumlah tile lintasan / 0,75, jadi moveCooldown = 0,75 / jumlah tile lintasan.
     *   Tidak ada konstanta kecepatan tetap untuk gelembung (kontrak no. 12 dan 15).
     * - PIC memutuskan: panjang lintasan dihitung di constructor dengan cara yang sama seperti
     *   BubbleAttack.getWarningTiles. Kalau butuh Game untuk mengecek block, tambahkan parameter
     *   List<Position> path ke constructor dan hitung lintasannya di BubbleAttack.
     * - Player yang berada di tile gelembung dikenai game.damagePlayer(p, boss.getCurrentActivation())
     *   oleh BubbleAttack.execute.
     * - Serangan tidak merusak block.
     * Kondisi gagal:
     * - Gelembung sudah tidak aktif: tidak melakukan apa-apa.
     * - game null: tidak melakukan apa-apa.
     * Contoh:
     * - Start (11,6), target (8,6), lintasan 3 tile: gelembung melangkah setiap 0,25 detik ke (10,6), (9,6), (8,6).
     * - Start (11,6), target (10,8): bergerak ke (10,6) dulu, lalu (10,7), (10,8).
     * - Start (11,6), target (11,9): gelembung berhenti di (11,8), sebelum (11,9) yang Indestructible Block.
     * Dipakai oleh: BubbleAttack.execute.
     */
    public void update(double dt, Game game) {
        traversedTiles.clear();
        if (!active || game == null || dt < 0.0) {
            return;
        }

        moveCooldown -= dt;
        while (active && moveCooldown <= 0.0) {
            Position next = path.remove(0);
            if (!game.getCurrentMap().isInside(next)
                    || !game.getCurrentMap().isWalkable(next)
                    || game.getBlockAt(next) != null) {
                active = false;
                break;
            }
            int dx = next.getX() - position.getX();
            int dy = next.getY() - position.getY();
            if (dx < 0) {
                direction = Direction.LEFT;
            } else if (dx > 0) {
                direction = Direction.RIGHT;
            } else if (dy < 0) {
                direction = Direction.UP;
            } else if (dy > 0) {
                direction = Direction.DOWN;
            }
            position = next;
            traversedTiles.add(position);
            if (position.equals(target) || path.isEmpty()) {
                active = false;
            } else {
                moveCooldown += stepDuration;
            }
        }
    }

    public Position getPosition() {
        return position;
    }

    public Position getTarget() {
        return target;
    }

    public Direction getDirection() {
        return direction;
    }

    public double getMoveCooldown() {
        return moveCooldown;
    }

    public boolean isActive() {
        return active;
    }

    public List<Position> getTraversedTiles() {
        return new ArrayList<>(traversedTiles);
    }

    private static List<Position> createDirectPath(Position start, Position target) {
        if (start == null || target == null) {
            throw new IllegalArgumentException("Posisi gelembung tidak boleh null");
        }
        List<Position> path = new ArrayList<>();
        int x = start.getX();
        int y = start.getY();
        while (x != target.getX()) {
            x += x < target.getX() ? 1 : -1;
            path.add(new Position(x, y));
        }
        while (y != target.getY()) {
            y += y < target.getY() ? 1 : -1;
            path.add(new Position(x, y));
        }
        return path;
    }
}
