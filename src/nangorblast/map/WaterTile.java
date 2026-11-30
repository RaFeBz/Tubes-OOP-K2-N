package nangorblast.map;

import nangorblast.core.Position;

/**
 * Air yang bisa dimasuki, tapi speed player turun 50% selama di atasnya.
 */
public class WaterTile extends Tile {

    public static final double SPEED_FACTOR = 0.5;

    public WaterTile(Position pos) {
        super(pos);
    }

    @Override
    public double speedModifier() {
        // TODO
        return NORMAL_SPEED_MODIFIER;
    }
}
