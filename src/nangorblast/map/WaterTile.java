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

    /**
     * Speed player dikali 0,5 selama berada di Water Tile (F07).
     */
    @Override
    public double speedModifier() {
        return SPEED_FACTOR;
    }

    @Override
    public char getSymbol() {
        return MapLoader.WATER;
    }
}
