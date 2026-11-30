package nangorblast.enemy.boss;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;

/**
 * Projectile Bubble Attack. Bergerak horizontal atau vertikal, berhenti di block atau target.
 */
public class Bubble {

    // Tile per detik.
    public static final double SPEED = 6.0;

    private Position position;
    private final Position target;
    private Direction direction;
    private final double speed;
    private double moveCooldown;
    private boolean active;

    public Bubble(Position start, Position target) {
        this.position = start;
        this.target = target;
        this.speed = SPEED;
        this.moveCooldown = 0.0;
        this.active = true;
    }

    /**
     * Menggerakkan gelembung mendekati target. dt dalam detik.
     * Aturan (F05, kontrak no. 14 dan 15):
     * - Gelembung bergerak horizontal dulu, lalu vertikal, dari start menuju target.
     * - Gelembung berhenti (tidak aktif) sebelum block atau Gate CLOSED, atau saat sampai di target.
     * - moveCooldown berkurang sebesar dt. Gelembung hanya melangkah 1 tile kalau moveCooldown <= 0.
     * - Kecepatan diatur supaya gelembung tiba tepat di akhir lintasan saat BubbleAttack.DURATION (0,75 detik)
     *   habis: kecepatan = jumlah tile lintasan / 0,75, jadi moveCooldown = 0,75 / jumlah tile lintasan.
     *   Kontrak no. 15 ini menggantikan Bubble.SPEED dari kontrak no. 12 untuk gerak gelembung.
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
        // TODO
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
}
