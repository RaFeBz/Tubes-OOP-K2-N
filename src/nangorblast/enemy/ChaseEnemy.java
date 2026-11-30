package nangorblast.enemy;

import java.util.List;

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

    @Override
    public void update(double dt, Game game) {
        // TODO
    }

    private void chase(Player target) {
        // TODO
    }

    private void returnToPatrol() {
        // TODO
    }

    public EnemyState getState() {
        return state;
    }

    public int getDetectionRange() {
        return detectionRange;
    }
}
