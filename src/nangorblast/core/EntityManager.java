package nangorblast.core;

import java.util.ArrayList;
import java.util.List;

import nangorblast.entity.GameEntity;

/**
 * Wadah generik untuk sekumpulan entity sejenis (enemy, bomb, explosion, block, power-up).
 */
public class EntityManager<T extends GameEntity> {

    private final List<T> items;

    public EntityManager() {
        this.items = new ArrayList<>();
    }

    public void add(T item) {
        // TODO
    }

    public void remove(T item) {
        // TODO
    }

    /**
     * Mengembalikan entity yang masih aktif.
     */
    public List<T> getActive() {
        // TODO
        return new ArrayList<>();
    }

    /**
     * Menghapus entity yang sudah tidak aktif dari daftar.
     */
    public void removeInactive() {
        // TODO
    }

    public void clear() {
        // TODO
    }
}
