package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Menyerang 8 tile di sekeliling boss, termasuk diagonal.
 */
public class TailSplash implements AttackPattern {

    public static final int RADIUS = 1;
    public static final double DURATION = 1.0;
    public static final double PHASE_2_DURATION = 0.5;

    private final int radius;

    public TailSplash() {
        this.radius = RADIUS;
    }

    @Override
    public List<Position> getWarningTiles(BossEnemy boss, Player target) {
        // TODO
        return new ArrayList<>();
    }

    @Override
    public void execute(Game game) {
        // TODO
    }

    @Override
    public double getDuration(int phase) {
        // TODO
        return DURATION;
    }

    @Override
    public boolean grantsVulnerability() {
        // TODO
        return false;
    }
}
