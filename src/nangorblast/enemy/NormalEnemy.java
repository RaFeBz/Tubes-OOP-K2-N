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
     * Bergerak satu langkah mengikuti patrolPath secara bolak-balik.
     */
    protected void patrol(Game game) {
        // TODO
    }

    public List<Position> getPatrolPath() {
        return patrolPath;
    }
}
