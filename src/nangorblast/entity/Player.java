package nangorblast.entity;

import java.util.HashSet;
import java.util.Set;

import nangorblast.bomb.BombType;
import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.powerup.PowerUp;

/**
 * Karakter yang dikendalikan pemain (Deeper). Di mode co-op ada dua objek Player.
 */
public class Player extends GameEntity {

    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int START_BOMB_CAPACITY = 1;
    public static final int MAX_BOMB_CAPACITY = 3;
    public static final int START_BLAST_RANGE = 1;
    public static final int MAX_BLAST_RANGE = 5;
    public static final double INVULNERABLE_DURATION = 1.5;
    // Speed dalam tile per detik. Speed Up menambah 50% dari BASE_SPEED, maksimal +100%.
    public static final double BASE_SPEED = 4.0;
    public static final double SPEED_UP_STEP = 2.0;
    public static final double MAX_SPEED = 8.0;

    private final Position spawn;
    private Direction direction;
    private int lives;
    private int bombCapacity;
    private int activeBombs;
    private int blastRange;
    private double speed;
    private boolean invulnerable;
    private double invulnerableTimer;
    private boolean remoteUnlocked;
    private BombType selectedBomb;
    private final Set<Object> damagedBy;

    public Player(Position spawn) {
        super(spawn);
        this.spawn = spawn;
        this.direction = Direction.DOWN;
        this.lives = START_LIVES;
        this.bombCapacity = START_BOMB_CAPACITY;
        this.activeBombs = 0;
        this.blastRange = START_BLAST_RANGE;
        this.speed = BASE_SPEED;
        this.invulnerable = false;
        this.invulnerableTimer = 0.0;
        this.remoteUnlocked = false;
        this.selectedBomb = BombType.NORMAL;
        this.damagedBy = new HashSet<>();
    }

    public void move(Direction d) {
        // TODO
    }

    @Override
    public void update(double dt, Game game) {
        // TODO: kurangi invulnerableTimer
    }

    /**
     * Mengurangi 1 nyawa, kecuali sedang invulnerable atau source sudah pernah memberi damage.
     */
    public void takeDamage(Object source) {
        // TODO
    }

    /**
     * Mengosongkan damagedBy, dipanggil saat sumber damage sudah selesai.
     */
    public void clearDamageSources() {
        // TODO
    }

    public void respawn(Position spawn) {
        // TODO
    }

    public void applyPowerUp(PowerUp p) {
        // TODO
    }

    public boolean canPlaceBomb() {
        // TODO
        return false;
    }

    public void onBombPlaced() {
        // TODO
    }

    public void onBombExploded() {
        // TODO
    }

    public boolean isAlive() {
        // TODO
        return false;
    }

    public Position getSpawn() {
        return spawn;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getLives() {
        return lives;
    }

    public int getBombCapacity() {
        return bombCapacity;
    }

    public int getActiveBombs() {
        return activeBombs;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isInvulnerable() {
        return invulnerable;
    }

    public double getInvulnerableTimer() {
        return invulnerableTimer;
    }

    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    public BombType getSelectedBomb() {
        return selectedBomb;
    }

    public void setSelectedBomb(BombType selectedBomb) {
        this.selectedBomb = selectedBomb;
    }

    public Set<Object> getDamagedBy() {
        return damagedBy;
    }
}
