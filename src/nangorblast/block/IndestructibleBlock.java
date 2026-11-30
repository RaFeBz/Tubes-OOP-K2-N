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

    /**
     * Menentukan apakah block ini hancur oleh bomb jenis tertentu.
     * Aturan (F03):
     * - Indestructible Block tidak pernah hancur oleh jenis bomb apa pun.
     * Kondisi gagal:
     * - Selalu return false.
     * Contoh:
     * - isDestructible(NORMAL): false.
     * - isDestructible(PUMPED): false.
     * Dipakai oleh: Explosion.spread.
     */
    @Override
    public boolean isDestructible(BombType bomb) {
        // TODO
        return false;
    }
}
