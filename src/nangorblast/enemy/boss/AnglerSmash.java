package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Menyerang garis lurus ke arah hadap boss. Berhenti saat kena block.
 */
public class AnglerSmash implements AttackPattern {

    public static final int LENGTH = 3;
    public static final int PHASE_2_LENGTH = 4;
    public static final double DURATION = 1.0;

    private int length;

    public AnglerSmash() {
        this.length = LENGTH;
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
