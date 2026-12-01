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

    /**
     * Men-toggle semua Gate di map. Kedua Switch fungsinya sama (F07).
     * Game memanggil method ini hanya saat player masuk ke tile, bukan saat diam di atasnya.
     * map null diabaikan (kontrak no. 15).
     */
    @Override
    public void onEnter(Player p, GameMap map) {
        if (map == null) {
            return;
        }
        map.toggleGates();
    }

    @Override
    public char getSymbol() {
        return MapLoader.SWITCH;
    }
}
