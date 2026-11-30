package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Menyerang seluruh baris atau kolom yang melewati player saat warning. Fase 2: dua garis.
 */
public class Tsunami implements AttackPattern {

    public static final int LINES = 1;
    public static final int PHASE_2_LINES = 2;
    public static final double DURATION = 1.5;

    private int lines;

    public Tsunami() {
        this.lines = LINES;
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
