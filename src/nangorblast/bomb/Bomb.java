package nangorblast.bomb;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;

/**
 * Induk semua jenis bomb. Subclass menentukan fuse dan damage ke boss.
 */
public abstract class Bomb extends GameEntity {

    protected Player owner;
    protected BombType type;
    protected double fuseTime;
    // Sisa fuse dalam detik. Diisi subclass di constructor, lalu berkurang di tickFuse.
    protected double fuseTimer;
    protected int blastRange;
    protected boolean triggered;
    protected boolean exploded;

    public Bomb(Position pos, Player owner, int blastRange) {
        super(pos);
        this.owner = owner;
        this.blastRange = blastRange;
        this.triggered = false;
        this.exploded = false;
    }

    @Override
    public abstract void update(double dt, Game game);

    /**
     * Menandai bomb supaya meledak, karena fuse habis, terkena ledakan lain, atau DETONATE.
     * Aturan (F02, F03):
     * - Bomb yang terkena explosion lain langsung meledak (chain).
     * - Bomb yang sudah triggered tidak boleh dipicu ulang, supaya chain ledakan tidak macet.
     * Kondisi gagal:
     * - Bomb sudah triggered atau sudah meledak: tidak melakukan apa-apa.
     * Contoh:
     * - NormalBomb dengan sisa fuse 2.0 terkena explosion: isTriggered() jadi true.
     * - trigger() dipanggil dua kali: pemanggilan kedua tidak berpengaruh.
     * Dipakai oleh: subclass saat fuse habis, Game.explodeBomb (chain), Game.detonateRemote.
     */
    public void trigger() {
        if (triggered || exploded) {
            return;
        }
        triggered = true;
    }

    /**
     * Mengurangi sisa fuse sebesar dt detik, lalu men-trigger bomb saat fuse habis.
     * Dipakai NormalBomb dan PumpedBomb supaya logika fuse tidak ditulis dua kali.
     */
    protected void tickFuse(double dt) {
        if (triggered || exploded) {
            return;
        }
        fuseTimer -= dt;
        if (fuseTimer <= 0.0) {
            fuseTimer = 0.0;
            trigger();
        }
    }

    public boolean isTriggered() {
        return triggered;
    }

    public boolean isExploded() {
        return exploded;
    }

    /**
     * Mengubah bomb menjadi satu Explosion.
     * Aturan (F02, F03, kontrak no. 11 dan 14):
     * - Satu bomb hanya menghasilkan satu Explosion.
     * - Explosion dibuat dengan new Explosion(this), jadi posisi, range, owner, dan BombType diambil dari bomb ini.
     * - Setelah meledak, exploded menjadi true dan bomb tidak aktif lagi.
     * - Method ini tidak mengirim event dan tidak mengembalikan kapasitas owner. Keduanya dilakukan Game.explodeBomb.
     * Kondisi gagal:
     * - Bomb sudah pernah meledak: return null.
     * Contoh:
     * - NormalBomb di (3,5) dengan range 2: menghasilkan Explosion di (3,5) range 2 tipe NORMAL.
     * - explode() dipanggil kedua kali: null.
     * Dipakai oleh: Game.explodeBomb.
     */
    public Explosion explode() {
        if (exploded) {
            return null;
        }
        triggered = true;
        exploded = true;
        deactivate();
        return new Explosion(this);
    }

    /**
     * Damage yang diberikan ke boss saat terkena ledakan bomb ini.
     */
    public abstract int getBossDamage();

    public Player getOwner() {
        return owner;
    }

    public BombType getType() {
        return type;
    }

    public double getFuseTime() {
        return fuseTime;
    }

    public double getFuseTimer() {
        return fuseTimer;
    }

    public int getBlastRange() {
        return blastRange;
    }
}
