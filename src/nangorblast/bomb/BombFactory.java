package nangorblast.bomb;

import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Membuat objek Bomb sesuai BombType (Factory pattern).
 */
public class BombFactory {

    /**
     * Membuat bomb baru sesuai jenisnya.
     * Aturan (F02):
     * - NORMAL menghasilkan NormalBomb, PUMPED menghasilkan PumpedBomb, REMOTE menghasilkan RemoteBomb.
     * - blastRange bomb diambil dari owner.getBlastRange(). Pumped menambah range sendiri di constructor-nya.
     * - Bomb terikat ke owner (kontrak no. 8).
     * - Method ini hanya membuat objek. Pengecekan kapasitas, tile, dan Remote Detonator dilakukan Game.placeBomb.
     * Kondisi gagal:
     * - type, pos, atau owner null: melempar IllegalArgumentException (kontrak no. 15).
     * Contoh:
     * - create(NORMAL, (2,3), p1) dengan blastRange p1 = 1: NormalBomb di (2,3) range 1, owner p1.
     * - create(PUMPED, (2,3), p1) dengan blastRange p1 = 1: PumpedBomb di (2,3) range 3.
     * Dipakai oleh: Game.placeBomb.
     */
    public Bomb create(BombType type, Position pos, Player owner) {
        if (type == null || pos == null || owner == null) {
            throw new IllegalArgumentException("Jenis bomb, posisi, dan pemilik tidak boleh null");
        }
        int range = owner.getBlastRange();
        switch (type) {
            case PUMPED:
                return new PumpedBomb(pos, owner, range);
            case REMOTE:
                return new RemoteBomb(pos, owner, range);
            case NORMAL:
            default:
                return new NormalBomb(pos, owner, range);
        }
    }
}
