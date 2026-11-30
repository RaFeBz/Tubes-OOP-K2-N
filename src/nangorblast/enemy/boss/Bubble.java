package nangorblast.enemy.boss;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;

/**
 * Projectile Bubble Attack. Bergerak horizontal atau vertikal, berhenti di block atau target.
 */
public class Bubble {

    // Tile per detik.
    public static final double SPEED = 6.0;

    private Position position;
    private final Position target;
    private Direction direction;
    private final double speed;
    private boolean active;

    public Bubble(Position start, Position target) {
        this.position = start;
        this.target = target;
        this.speed = SPEED;
        this.active = true;
    }

    public void update(double dt, Game game) {
        // TODO
    }

    public Position getPosition() {
        return position;
    }

    public Position getTarget() {
        return target;
    }

    public Direction getDirection() {
        return direction;
    }

    public boolean isActive() {
        return active;
    }
}
