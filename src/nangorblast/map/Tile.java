package nangorblast.map;

import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Induk semua jenis lantai map. Subclass mengatur apakah tile bisa dilalui dan efeknya.
 */
public abstract class Tile {

    public static final double NORMAL_SPEED_MODIFIER = 1.0;

    protected Position position;

    public Tile(Position position) {
        this.position = position;
    }

    public boolean isWalkable() {
        // TODO
        return true;
    }

    public boolean blocksExplosion() {
        // TODO
        return false;
    }

    /**
     * Pengali speed player selama berada di tile ini.
     */
    public double speedModifier() {
        return NORMAL_SPEED_MODIFIER;
    }

    /**
     * Dipanggil sekali saat player masuk ke tile ini (bukan saat diam di atasnya).
     */
    public void onEnter(Player p, GameMap map) {
        // TODO
    }

    public void update(double dt) {
        // TODO
    }

    public Position getPosition() {
        return position;
    }
}
