package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;

/**
 * Induk semua jenis bomb. Subclass menentukan fuse dan damage ke boss.
 */
public abstract class Bomb extends GameEntity {

    protected Player owner;
    protected BombType type;
    protected double fuseTime;
    protected int blastRange;
    protected boolean triggered;
    protected boolean exploded;

    public Bomb(Position pos, Player owner, int blastRange) {
        super(pos);
        this.owner = owner;
        this.blastRange = blastRange;
        this.triggered = false;
        this.exploded = false;
    }

    @Override
    public abstract void update(double dt, Game game);

    /**
     * Menandai bomb untuk meledak (karena fuse habis, chain, atau detonate).
     */
    public void trigger() {
        // TODO
    }

    public boolean isTriggered() {
        return triggered;
    }

    public boolean isExploded() {
        return exploded;
    }

    /**
     * Membuat satu Explosion dari bomb ini. Satu bomb hanya menghasilkan satu Explosion.
     */
    public Explosion explode() {
        // TODO
        return null;
    }

    /**
     * Damage yang diberikan ke boss saat terkena ledakan bomb ini.
     */
    public abstract int getBossDamage();

    public Player getOwner() {
        return owner;
    }

    public BombType getType() {
        return type;
    }

    public double getFuseTime() {
        return fuseTime;
    }

    public int getBlastRange() {
        return blastRange;
    }
}
