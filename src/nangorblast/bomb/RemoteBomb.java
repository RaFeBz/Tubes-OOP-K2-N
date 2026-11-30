package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Bomb tanpa fuse. Hanya meledak saat DETONATE atau terkena ledakan lain.
 */
public class RemoteBomb extends Bomb {

    public static final int BOSS_DAMAGE = 1;

    public RemoteBomb(Position pos, Player owner, int blastRange) {
        super(pos, owner, blastRange);
        this.type = BombType.REMOTE;
        this.fuseTime = 0.0;
    }

    @Override
    public void update(double dt, Game game) {
        // TODO
    }

    @Override
    public void trigger() {
        // TODO
    }

    @Override
    public int getBossDamage() {
        return BOSS_DAMAGE;
    }
}
