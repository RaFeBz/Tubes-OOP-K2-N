package nangorblast.core;

import java.util.ArrayList;
import java.util.Iterator;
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

    /**
     * Menambahkan satu entity ke daftar.
     * Aturan:
     * - Entity yang ditambahkan ikut di-update dan dirender mulai siklus berikutnya.
     * Kondisi gagal:
     * - item null: tidak melakukan apa-apa.
     * Contoh:
     * - Setelah add(bomb), getActive() berisi bomb tersebut.
     * Dipakai oleh: Game (initialize, placeBomb, saat explosion atau power-up muncul).
     */
    public void add(T item) {
        if (item == null) {
            return;
        }
        items.add(item);
    }

    /**
     * Mengeluarkan satu entity dari daftar.
     * Aturan:
     * - Hanya entity yang sama persis (objek yang sama) yang dikeluarkan.
     * Kondisi gagal:
     * - item tidak ada di daftar: tidak melakukan apa-apa.
     * Contoh:
     * - Setelah remove(bomb), getActive() tidak lagi berisi bomb tersebut.
     * Dipakai oleh: Game.
     */
    public void remove(T item) {
        items.remove(item);
    }

    /**
     * Mengembalikan daftar entity yang isActive()-nya true.
     * Aturan:
     * - Entity yang sudah dinonaktifkan (deactivate) tidak ikut dikembalikan.
     * - Hasilnya list baru, jadi mengubah list hasil tidak mengubah isi manager.
     * Kondisi gagal:
     * - Daftar kosong: mengembalikan list kosong, bukan null.
     * Contoh:
     * - Ada 3 enemy dan 1 sudah mati: getActive() berisi 2 enemy.
     * Dipakai oleh: Game.getEnemies, getBombs, getExplosions, getBlocks, getPowerUps.
     */
    public List<T> getActive() {
        List<T> result = new ArrayList<>();
        for (T item : items) {
            if (item.isActive()) {
                result.add(item);
            }
        }
        return result;
    }

    /**
     * Membuang semua entity yang sudah tidak aktif dari daftar.
     * Aturan:
     * - Entity aktif tetap ada dan urutannya tidak berubah.
     * Kondisi gagal:
     * - Tidak ada entity tidak aktif: daftar tidak berubah.
     * Contoh:
     * - Explosion yang durasinya habis dan sudah di-deactivate hilang dari daftar setelah method ini dipanggil.
     * Dipakai oleh: Game atau GameEngine di akhir siklus update.
     */
    public void removeInactive() {
        // Pakai Iterator supaya aman menghapus elemen sambil menelusuri list (materi 14).
        Iterator<T> it = items.iterator();
        while (it.hasNext()) {
            if (!it.next().isActive()) {
                it.remove();
            }
        }
    }

    /**
     * Mengosongkan seluruh daftar.
     * Aturan:
     * - Dipakai saat restart: daftar bomb dan explosion harus kosong lagi (F00).
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Setelah clear(), getActive() mengembalikan list kosong.
     * Dipakai oleh: Game.initialize, Game.restart.
     */
    public void clear() {
        items.clear();
    }
}
