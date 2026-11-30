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
     * Menandai entity tidak aktif supaya dibuang oleh EntityManager.
     */
    public void deactivate() {
        // TODO
    }

    /**
     * Memperbarui state entity. dt dalam detik.
     */
    public abstract void update(double dt, Game game);
}
