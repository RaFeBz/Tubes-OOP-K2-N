package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Menembakkan gelembung ke posisi player saat warning. Fase 2: dua gelembung ke dua target.
 */
public class BubbleAttack implements AttackPattern {

    public static final int BUBBLES = 1;
    public static final int PHASE_2_BUBBLES = 2;
    public static final double DURATION = 0.75;

    private int bubbles;
    private final List<Bubble> projectiles;

    public BubbleAttack() {
        this.bubbles = BUBBLES;
        this.projectiles = new ArrayList<>();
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

    public List<Bubble> getProjectiles() {
        return projectiles;
    }
}
