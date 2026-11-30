package nangorblast.view;

import nangorblast.core.Game;

/**
 * Tampilan game (View di MVC). Logic game hanya menampilkan sesuatu lewat interface ini.
 */
public interface GameView {

    void showMenu();

    void showHowToPlay();

    /**
     * Membaca state game dan membangun teks satu frame (map dan HUD) dengan StringBuilder, tanpa mencetak apa pun.
     * Dipanggil di dalam synchronized (lock) oleh render-loop (kontrak no. 3).
     */
    String buildFrame(Game game);

    /**
     * Menampilkan frame hasil buildFrame ke layar. Dipanggil di luar synchronized (lock) supaya thread lain
     * tidak menunggu proses cetak (kontrak no. 3).
     */
    void showFrame(String frame);

    void showPauseMenu();

    void showError(String message);

    /**
     * Menampilkan hasil WIN atau LOSE beserta score akhir.
     */
    void showGameOver(Game game);
}
