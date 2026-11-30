package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.core.Position;

/**
 * Block yang menghentikan semua ledakan tapi hanya hancur oleh Pumped Bomb.
 */
public class ReinforcedBlock extends Block {

    public ReinforcedBlock(Position pos) {
        super(pos);
    }

    @Override
    public boolean isDestructible(BombType bomb) {
        // TODO
        return false;
    }
}
