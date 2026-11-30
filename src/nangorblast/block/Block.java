package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;

/**
 * Induk semua block. Block aktif menghalangi gerak dan penyebaran ledakan.
 */
public abstract class Block extends GameEntity {

    public Block(Position pos) {
        super(pos);
    }

    /**
     * Apakah block ini hancur kalau terkena ledakan dari bomb jenis tersebut.
     */
    public abstract boolean isDestructible(BombType bomb);

    public void destroy() {
        // TODO
    }

    @Override
    public void update(double dt, Game game) {
        // TODO
    }
}
