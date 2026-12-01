package nangorblast.entity;

import nangorblast.core.Game;
import nangorblast.core.Position;

/**
 * Induk semua objek yang punya posisi dan di-update tiap siklus game.
 */
public abstract class GameEntity {

    protected Position position;
    protected boolean active;

    public GameEntity(Position position) {
        this.position = position;
        this.active = true;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position p) {
        this.position = p;
    }

    public boolean isActive() {
        return active;
    }

    /**
     * Menandai entity tidak aktif supaya tidak di-update lagi dan nanti dibuang oleh EntityManager.
     * Aturan:
     * - Setelah dipanggil, isActive() bernilai false.
     * Kondisi gagal:
     * - Entity sudah tidak aktif: tidak melakukan apa-apa.
     * Contoh:
     * - Enemy yang health-nya 0 di-deactivate, lalu tidak muncul lagi di Game.getEnemies().
     * - Explosion yang durasi 0,5 detiknya habis di-deactivate.
     * Dipakai oleh: Block.destroy, Enemy.takeDamage, Explosion.update, PowerUp saat diambil.
     */
    public void deactivate() {
        active = false;
    }

    /**
     * Memperbarui state entity. dt dalam detik.
     */
    public abstract void update(double dt, Game game);
}
