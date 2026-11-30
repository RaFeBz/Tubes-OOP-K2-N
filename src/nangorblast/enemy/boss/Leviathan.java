package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Position;

/**
 * Boss Blue Resort. Vulnerable setelah Tail Splash dan Tsunami.
 */
public class Leviathan extends BossEnemy {

    public static final int MAX_HEALTH = 8;

    private final List<AttackPattern> patterns;

    public Leviathan(Position pos) {
        super(pos, MAX_HEALTH);
        this.patterns = new ArrayList<>();
        // TODO: isi patterns dengan TailSplash, AnglerSmash, BubbleAttack, Tsunami
    }

    @Override
    protected AttackPattern chooseAttack() {
        // TODO
        return null;
    }

    @Override
    public List<AttackPattern> getPatterns() {
        return patterns;
    }

    public boolean isVulnerableAfter(AttackPattern p) {
        // TODO
        return false;
    }
}
