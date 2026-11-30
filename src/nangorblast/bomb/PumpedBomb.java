package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Bomb besar: fuse 4,5 detik, range blastRange + 2 (maks 7), bisa menghancurkan Reinforced Block.
 */
public class PumpedBomb extends Bomb {

    public static final double FUSE_TIME = 4.5;
    public static final int EXTRA_RANGE = 2;
    public static final int MAX_RANGE = 7;
    public static final int BOSS_DAMAGE = 2;

    public PumpedBomb(Position pos, Player owner, int blastRange) {
        super(pos, owner, blastRange);
        this.type = BombType.PUMPED;
        this.fuseTime = FUSE_TIME;
        // TODO: hitung range = min(blastRange + EXTRA_RANGE, MAX_RANGE)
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
