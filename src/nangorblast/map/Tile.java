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

    /**
     * Apakah tile ini bisa dilalui berdasarkan jenis tile saja. Default: bisa. Block dicek terpisah oleh Game.
     */
    public boolean isWalkable() {
        return true;
    }

    /**
     * Apakah tile ini menghentikan penyebaran ledakan. Default: tidak (Water juga tidak menghalangi).
     */
    public boolean blocksExplosion() {
        return false;
    }

    /**
     * Pengali speed player selama berada di tile ini.
     */
    public double speedModifier() {
        return NORMAL_SPEED_MODIFIER;
    }

    /**
     * Dipanggil sekali saat player masuk ke tile ini (bukan saat diam di atasnya). Default: tidak ada efek.
     */
    public void onEnter(Player p, GameMap map) {
        // Tile biasa tidak punya efek saat dimasuki. SwitchTile meng-override method ini.
    }

    /**
     * Memperbarui tile yang punya perilaku berbasis waktu. Default: tidak ada.
     */
    public void update(double dt) {
        // Belum ada tile yang berubah karena waktu. Gate diproses lewat GameMap.updateGates.
    }

    /**
     * Simbol tile ini di tampilan map, sesuai legenda file map (konstanta di MapLoader).
     */
    public abstract char getSymbol();

    public Position getPosition() {
        return position;
    }
}
