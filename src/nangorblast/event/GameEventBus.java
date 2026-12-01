package nangorblast.event;

import java.util.ArrayList;
import java.util.List;

/**
 * Meneruskan setiap event ke semua listener yang terdaftar (Event Notification, kontrak no. 10).
 */
public class GameEventBus {

    private final List<GameEventListener> listeners;

    public GameEventBus() {
        this.listeners = new ArrayList<>();
    }

    /**
     * Mendaftarkan listener supaya menerima event berikutnya.
     * Aturan (kontrak no. 10):
     * - Listener disimpan di akhir daftar, jadi urutan menerima event sama dengan urutan subscribe.
     * - Listener yang sama tidak didaftarkan dua kali.
     * Kondisi gagal (return false, daftar tidak berubah):
     * - l null.
     * - l sudah terdaftar.
     * Contoh:
     * - subscribe(scoreManager) pertama kali: true.
     * - subscribe(scoreManager) kedua kali: false.
     * Dipakai oleh: Game.initialize.
     */
    public boolean subscribe(GameEventListener l) {
        if (l == null || listeners.contains(l)) {
            return false;
        }
        listeners.add(l);
        return true;
    }

    /**
     * Mengeluarkan listener dari daftar sehingga tidak menerima event lagi.
     * Aturan (kontrak no. 10):
     * - Urutan listener lain tidak berubah.
     * Kondisi gagal (return false):
     * - l null atau tidak terdaftar.
     * Contoh:
     * - unsubscribe(scoreManager) setelah subscribe: true, lalu publish tidak lagi memanggil scoreManager.
     * Dipakai oleh: Game.restart.
     */
    public boolean unsubscribe(GameEventListener l) {
        if (l == null) {
            return false;
        }
        return listeners.remove(l);
    }

    /**
     * Mengirim event ke semua listener yang terdaftar.
     * Aturan (kontrak no. 10):
     * - Panggil onEvent(event) ke setiap listener sesuai urutan subscribe, dengan for-each.
     * - Nilai kembalian adalah jumlah listener yang menerima event.
     * - Nama method sengaja bukan notify, karena bentrok dengan Object.notify().
     * Kondisi gagal:
     * - event null: tidak memanggil listener mana pun, return 0.
     * Contoh:
     * - 2 listener terdaftar, publish(ENEMY_KILLED): kedua listener menerima event, return 2.
     * - Tidak ada listener: return 0.
     * Dipakai oleh: Game (satu-satunya pengirim event, kontrak no. 14).
     */
    public int publish(GameEvent event) {
        if (event == null) {
            return 0;
        }
        int delivered = 0;
        for (GameEventListener listener : listeners) {
            listener.onEvent(event);
            delivered++;
        }
        return delivered;
    }
}
