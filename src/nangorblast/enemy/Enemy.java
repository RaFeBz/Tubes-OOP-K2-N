package nangorblast.enemy;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;

/**
 * Induk semua musuh, baik Normal Enemy maupun boss.
 */
public abstract class Enemy extends GameEntity {

    protected int health;
    protected double speed;
    protected int scoreValue;

    public Enemy(Position pos, int health, double speed, int scoreValue) {
        super(pos);
        this.health = health;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    public void takeDamage(int d) {
        // TODO
    }

    public void move(Game game) {
        // TODO
    }

    public int getHealth() {
        return health;
    }

    /**
     * Poin yang didapat saat enemy ini dikalahkan.
     */
    public int getScoreValue() {
        return scoreValue;
    }

    @Override
    public abstract void update(double dt, Game game);
}
