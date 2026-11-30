package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.bomb.Bomb;
import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.enemy.Enemy;
import nangorblast.entity.Player;

/**
 * Induk boss: siklus WARNING, ACTIVE, COOLDOWN dan dua fase berdasarkan health.
 */
public abstract class BossEnemy extends Enemy {

    public static final int PHASE_2_HEALTH = 4;
    public static final double WARNING_DURATION = 1.0;
    public static final double COOLDOWN_DURATION = 5.0;
    public static final double VULNERABLE_DURATION = 4.0;
    public static final int SCORE_VALUE = 500;
    // Tile per detik.
    public static final double SPEED = 1.0;

    protected int maxHealth;
    protected int currentPhase;
    protected Direction direction;
    protected AttackPattern currentPattern;
    protected AttackPattern lastPattern;
    protected BossAttackState attackState;
    protected Position lockedTarget;
    protected List<Position> lockedTiles;
    protected double warningTimer;
    protected double attackTimer;
    protected double cooldownTimer;
    protected double attackCooldown;
    protected double vulnerableTimer;
    protected boolean vulnerable;

    public BossEnemy(Position pos, int maxHealth) {
        super(pos, maxHealth, SPEED, SCORE_VALUE);
        this.maxHealth = maxHealth;
        this.currentPhase = 1;
        this.direction = Direction.DOWN;
        this.attackState = BossAttackState.COOLDOWN;
        this.lockedTiles = new ArrayList<>();
        this.attackCooldown = COOLDOWN_DURATION;
        this.vulnerable = false;
    }

    @Override
    public void update(double dt, Game game) {
        // TODO
    }

    /**
     * Mengaktifkan tampilan '!' di lockedTiles selama WARNING.
     */
    public void showWarning() {
        // TODO
    }

    /**
     * Mengunci posisi target dan tile serangan saat warning dimulai.
     */
    protected void lockTarget(Player target) {
        // TODO
    }

    /**
     * Mengurangi health sesuai bomb.getBossDamage(), hanya kalau sedang vulnerable.
     */
    public void takeDamage(Bomb bomb) {
        // TODO
    }

    private void enterPhase2() {
        // TODO
    }

    /**
     * Memilih pola berikutnya secara acak, tidak sama dengan pola sebelumnya kalau ada pilihan lain.
     */
    protected abstract AttackPattern chooseAttack();

    public abstract List<AttackPattern> getPatterns();

    public boolean isVulnerable() {
        return vulnerable;
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public Direction getDirection() {
        return direction;
    }

    public BossAttackState getAttackState() {
        return attackState;
    }

    public List<Position> getLockedTiles() {
        return lockedTiles;
    }
}
