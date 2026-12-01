package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Bomb default: fuse 3 detik, range sama dengan blastRange player.
 */
public class NormalBomb extends Bomb {

    public static final double FUSE_TIME = 3.0;
    public static final int BOSS_DAMAGE = 1;

    public NormalBomb(Position pos, Player owner, int blastRange) {
        super(pos, owner, blastRange);
        this.type = BombType.NORMAL;
        this.fuseTime = FUSE_TIME;
        this.fuseTimer = FUSE_TIME;
    }

    /**
     * Menjalankan fuse Normal Bomb. dt dalam detik.
     * Aturan (F02):
     * - Fuse 3 detik (FUSE_TIME). Sisa fuse berkurang sebesar dt.
     * - Saat sisa fuse mencapai 0 atau kurang, bomb di-trigger.
     * - Fuse berhenti saat game PAUSED (kontrak no. 3), karena update tidak dipanggil.
     * Kondisi gagal:
     * - Bomb sudah triggered atau sudah meledak: tidak melakukan apa-apa.
     * Contoh:
     * - Baru dipasang, update(1.0) tiga kali: setelah update ketiga, bomb triggered.
     * - Sisa fuse 2.5 lalu terkena explosion: langsung triggered tanpa menunggu fuse.
     * Dipakai oleh: GameEngine (bomb-map-loop).
     */
    @Override
    public void update(double dt, Game game) {
        tickFuse(dt);
    }

    @Override
    public int getBossDamage() {
        return BOSS_DAMAGE;
    }
}
