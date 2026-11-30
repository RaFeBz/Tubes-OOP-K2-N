package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.core.Position;

/**
 * Block yang tidak bisa dihancurkan dan tidak bisa ditempati bomb.
 */
public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position pos) {
        super(pos);
    }

    @Override
    public boolean isDestructible(BombType bomb) {
        // TODO
        return false;
    }
}
