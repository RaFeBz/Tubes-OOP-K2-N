package nangorblast.map;

import nangorblast.core.Position;

/**
 * Lantai biasa yang bisa dilalui.
 */
public class FloorTile extends Tile {

    public FloorTile(Position pos) {
        super(pos);
    }

    @Override
    public boolean isWalkable() {
        // TODO
        return true;
    }
}
