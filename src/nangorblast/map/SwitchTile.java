package nangorblast.map;

import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Saat player masuk, semua Gate di map berganti state (OPEN dan CLOSED).
 */
public class SwitchTile extends Tile {

    public SwitchTile(Position pos) {
        super(pos);
    }

    @Override
    public void onEnter(Player p, GameMap map) {
        // TODO: map.toggleGates()
    }
}
