package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Bomb tanpa fuse. Hanya meledak saat DETONATE atau terkena ledakan lain.
 */
public class RemoteBomb extends Bomb {

    public static final int BOSS_DAMAGE = 1;

    public RemoteBomb(Position pos, Player owner, int blastRange) {
        super(pos, owner, blastRange);
        this.type = BombType.REMOTE;
        this.fuseTime = 0.0;
    }

    /**
     * Memperbarui Remote Bomb setiap siklus.
     * Aturan (F02):
     * - Remote Bomb tidak punya fuse, jadi tidak pernah meledak sendiri karena waktu.
     * - AGENTS.md tidak mengatur perilaku Remote Bomb yang bergantung waktu, jadi method ini dibiarkan kosong.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Remote Bomb dibiarkan 60 detik tanpa DETONATE: tetap belum meledak.
     * Dipakai oleh: GameEngine (bomb-map-loop).
     */
    @Override
    public void update(double dt, Game game) {
        // Sengaja kosong: Remote Bomb tidak punya fuse.
    }

    // trigger() tidak di-override: perilakunya sama dengan Bomb.trigger() (kontrak no. 15).

    @Override
    public int getBossDamage() {
        return BOSS_DAMAGE;
    }
}
