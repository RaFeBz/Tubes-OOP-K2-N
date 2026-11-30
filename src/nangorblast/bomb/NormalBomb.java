package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Bomb default: fuse 3 detik, range sama dengan blastRange player.
 */
public class NormalBomb extends Bomb {

    public static final double FUSE_TIME = 3.0;
    public static final int BOSS_DAMAGE = 1;

    public NormalBomb(Position pos, Player owner, int blastRange) {
        super(pos, owner, blastRange);
        this.type = BombType.NORMAL;
        this.fuseTime = FUSE_TIME;
    }

    @Override
    public void update(double dt, Game game) {
        // TODO
    }

    @Override
    public int getBossDamage() {
        return BOSS_DAMAGE;
    }
}
