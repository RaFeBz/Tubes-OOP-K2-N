package nangorblast.view;

import javax.swing.JFrame;
import javax.swing.JTextArea;

import nangorblast.core.Game;

/**
 * Tampilan GUI dengan Java Swing (B01).
 */
public class SwingView implements GameView {

    public static final String WINDOW_TITLE = "Nangor Blast";

    private JFrame window;
    // Komponen teks monospace tempat frame ditampilkan (kontrak no. 3).
    private JTextArea frameArea;

    public SwingView() {
        // TODO: buat window dan frameArea di sini saat B01 dikerjakan
    }

    @Override
    public void showMenu() {
        // TODO
    }

    @Override
    public void showHowToPlay() {
        // TODO
    }

    /**
     * Membangun teks satu frame (map dan HUD) dari state game, tanpa menyentuh komponen Swing.
     * Aturan (kontrak no. 3, B01):
     * - Isi frame sama dengan CliView.buildFrame, karena logic dan tampilan dasar tidak berubah di mode GUI.
     * - Hanya membaca state dan menyusun teks dengan StringBuilder.
     * Kondisi gagal:
     * - game null: return string kosong.
     * Contoh:
     * - Awal permainan Blue Resort: 10 baris map lalu HUD, sama seperti tampilan CLI.
     * Dipakai oleh: GameEngine.RenderLoop, di dalam synchronized (lock).
     */
    @Override
    public String buildFrame(Game game) {
        // TODO
        return "";
    }

    /**
     * Menampilkan frame di frameArea (komponen teks monospace).
     * Aturan (kontrak no. 3, B01):
     * - Ganti isi frameArea dengan teks frame.
     * - PIC memutuskan: perubahan komponen Swing dilakukan lewat SwingUtilities.invokeLater, karena method ini
     *   dipanggil dari thread render-loop, bukan dari thread Swing.
     * Kondisi gagal:
     * - frame null: tidak melakukan apa-apa.
     * Contoh:
     * - showFrame(buildFrame(game)): window berisi map dan HUD terbaru.
     * Dipakai oleh: GameEngine.RenderLoop, di luar synchronized (lock).
     */
    @Override
    public void showFrame(String frame) {
        // TODO
    }

    @Override
    public void showPauseMenu() {
        // TODO
    }

    @Override
    public void showError(String message) {
        // TODO
    }

    @Override
    public void showGameOver(Game game) {
        // TODO
    }
}
