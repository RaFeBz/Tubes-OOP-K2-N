package nangorblast.core;

import java.util.logging.Logger;

/**
 * Satu-satunya pintu untuk menulis log game ke logs/game.log (Singleton, materi 17-1, kontrak no. 5).
 * Log tidak ditulis ke console supaya tampilan map tidak rusak.
 */
public class GameLogger {

    public static final String LOG_DIRECTORY = "logs";
    public static final String LOG_FILE = "logs/game.log";
    public static final String LOGGER_NAME = "nangorblast";

    // Dibuat sekali saat class dimuat, sama seperti contoh SingleObject di materi 17-1.
    private static GameLogger instance = new GameLogger();

    private final Logger logger;

    /**
     * Constructor private supaya objek GameLogger hanya bisa didapat lewat getInstance().
     * Aturan (kontrak no. 5):
     * - Siapkan java.util.logging.Logger yang menulis ke LOG_FILE, bukan ke console.
     * - Buat folder LOG_DIRECTORY kalau belum ada.
     * - Setiap baris log mencantumkan nama thread (Thread.currentThread().getName()).
     * Kondisi gagal:
     * - PIC memutuskan: kalau file log tidak bisa dibuat (IOException), lempar IllegalStateException dengan
     *   pesan "File log tidak bisa dibuat" dan IOException-nya sebagai cause (chained exception).
     *   Exception tidak boleh ditelan.
     * Contoh:
     * - Setelah game berjalan, logs/game.log berisi baris seperti "[enemy-loop] INFO: Enemy di (11,2) mengejar P1".
     */
    private GameLogger() {
        this.logger = Logger.getLogger(LOGGER_NAME);
        // TODO: pasang FileHandler ke LOG_FILE dan matikan output ke console
    }

    /**
     * Mengembalikan satu-satunya objek GameLogger.
     */
    public static GameLogger getInstance() {
        return instance;
    }

    /**
     * Menulis pesan informasi ke log, diawali nama thread pemanggil.
     * Aturan (kontrak no. 5):
     * - Format: "[nama-thread] pesan".
     * Kondisi gagal:
     * - message null: tidak melakukan apa-apa.
     * Contoh:
     * - Dari thread bomb-map-loop, info("Bomb meledak di (3,5)"): log berisi "[bomb-map-loop] Bomb meledak di (3,5)".
     * Dipakai oleh: listener event, Game, MapLoader, dan class lain yang perlu mencatat kejadian.
     */
    public void info(String message) {
        // TODO
    }

    /**
     * Menulis peringatan ke log, diawali nama thread pemanggil.
     * Aturan (kontrak no. 5):
     * - Format sama dengan info, tapi level WARNING.
     * Kondisi gagal:
     * - message null: tidak melakukan apa-apa.
     * Contoh:
     * - Game.findRespawnTile tidak menemukan tile kosong: warning("Tidak ada tile kosong untuk respawn P1").
     * Dipakai oleh: Game.findRespawnTile dan class lain.
     */
    public void warning(String message) {
        // TODO
    }

    /**
     * Menulis error beserta exception penyebabnya ke log.
     * Aturan (kontrak no. 5, materi 12):
     * - Format sama dengan info, level SEVERE, dan stack trace cause ikut tercatat.
     * - Dipakai saat exception sudah ditangani tapi tetap perlu dicatat, supaya exception tidak ditelan diam-diam.
     * Kondisi gagal:
     * - message null: tidak melakukan apa-apa.
     * Contoh:
     * - MapLoader gagal membaca file: error("Map tidak valid", e).
     * Dipakai oleh: GameController saat menampilkan error ke pemain.
     */
    public void error(String message, Throwable cause) {
        // TODO
    }
}
