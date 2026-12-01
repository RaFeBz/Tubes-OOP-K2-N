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

    /**
     * Menentukan apakah block ini hancur oleh bomb jenis tertentu.
     * Aturan (F03):
     * - Reinforced Block menghentikan semua jenis ledakan, tapi hanya hancur oleh Pumped Bomb.
     * - Blue Resort tidak punya Reinforced Block, tapi class ini tetap dipakai untuk map lain (misalnya dari Map Maker).
     * Kondisi gagal:
     * - bomb bukan PUMPED: return false.
     * Contoh:
     * - isDestructible(PUMPED): true.
     * - isDestructible(NORMAL): false.
     * - isDestructible(REMOTE): false.
     * Dipakai oleh: Explosion.spread.
     */
    @Override
    public boolean isDestructible(BombType bomb) {
        if (bomb == null) {
            return false;
        }
        return bomb == BombType.PUMPED;
    }
}