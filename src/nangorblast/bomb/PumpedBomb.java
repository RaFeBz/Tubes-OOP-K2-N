package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Bomb besar: fuse 4,5 detik, range blastRange + 2 (maks 7), bisa menghancurkan Reinforced Block.
 */
public class PumpedBomb extends Bomb {

    public static final double FUSE_TIME = 4.5;
    public static final int EXTRA_RANGE = 2;
    public static final int MAX_RANGE = 7;
    public static final int BOSS_DAMAGE = 2;

    /**
     * Membuat Pumped Bomb dari blastRange player pemiliknya.
     * Aturan (F02):
     * - Range ledakan = blastRange player + EXTRA_RANGE (2), maksimal MAX_RANGE (7).
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - blastRange player 1: range bomb 3.
     * - blastRange player 4: range bomb 6.
     * - blastRange player 5: range bomb 7 (tepat di batas MAX_RANGE).
     * Dipakai oleh: BombFactory.create.
     */
    public PumpedBomb(Position pos, Player owner, int blastRange) {
        super(pos, owner, blastRange);
        this.type = BombType.PUMPED;
        this.fuseTime = FUSE_TIME;
        this.fuseTimer = FUSE_TIME;
        this.blastRange = Math.min(blastRange + EXTRA_RANGE, MAX_RANGE);
    }

    /**
     * Menjalankan fuse Pumped Bomb. dt dalam detik.
     * Aturan (F02):
     * - Fuse 4,5 detik (FUSE_TIME). Sisa fuse berkurang sebesar dt.
     * - Saat sisa fuse mencapai 0 atau kurang, bomb di-trigger.
     * Kondisi gagal:
     * - Bomb sudah triggered atau sudah meledak: tidak melakukan apa-apa.
     * Contoh:
     * - Baru dipasang, total dt 4.0: belum triggered.
     * - Baru dipasang, total dt 4.5: triggered.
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
