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

    @Override
    public void update(double dt, Game game) {
        // TODO
    }
}
