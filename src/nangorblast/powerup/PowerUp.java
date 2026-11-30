package nangorblast.powerup;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;

/**
 * Item di map yang memberi efek ke player yang mengambilnya.
 */
public class PowerUp extends GameEntity {

    private final PowerUpType type;

    public PowerUp(Position pos, PowerUpType type) {
        super(pos);
        this.type = type;
    }

    public PowerUpType getType() {
        return type;
    }

    /**
     * Menerapkan efek power-up ke player p.
     */
    public void applyTo(Player p) {
        // TODO
    }

    @Override
    public void update(double dt, Game game) {
        // TODO
    }
}
