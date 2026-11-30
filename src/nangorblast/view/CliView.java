package nangorblast.view;

import java.util.HashMap;
import java.util.Map;

import org.jline.terminal.Terminal;

import nangorblast.core.Game;

/**
 * Tampilan berbasis teks di terminal.
 */
public class CliView implements GameView {

    private final Terminal terminal;
    // Simbol untuk tiap class entity, misalnya Player ke 'P'.
    private final Map<Class<?>, Character> symbols;

    public CliView(Terminal terminal) {
        this.terminal = terminal;
        this.symbols = new HashMap<>();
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
     * Membangun teks satu frame: map lalu HUD.
     * Aturan (kontrak no. 3, F09):
     * - Hanya membaca state game dan menyusun teks dengan StringBuilder. Tidak mencetak ke terminal.
     * - Map 14×10 disusun lewat appendMap, lalu HUD (nyawa tiap player, score, timer, jenis bomb terpilih)
     *   lewat appendHud.
     * - Simbol mengikuti legenda di AGENTS.md: block, tile, spawn, '*' explosion, '!' warning boss,
     *   simbol power-up dari PowerUpType.getSymbol(), dan simbol berbeda untuk tiap jenis bomb.
     * Kondisi gagal:
     * - game null: return string kosong.
     * Contoh:
     * - Awal permainan Blue Resort: 10 baris map seperti layout, lalu HUD "Nyawa: 3  Score: 0  Timer: 300  Bomb: NORMAL".
     * Dipakai oleh: GameEngine.RenderLoop, di dalam synchronized (lock).
     */
    @Override
    public String buildFrame(Game game) {
        // TODO
        return "";
    }

    /**
     * Mencetak frame ke terminal.
     * Aturan (kontrak no. 3):
     * - Bersihkan layar terminal dulu, lalu cetak frame sekaligus dalam satu kali tulis supaya tidak berkedip.
     * Kondisi gagal:
     * - frame null: tidak melakukan apa-apa.
     * Contoh:
     * - showFrame(buildFrame(game)): layar berisi map dan HUD terbaru.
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

    /**
     * Menambahkan 10 baris map ke sb. Entity (player, enemy, boss, bomb, explosion, power-up, warning) digambar
     * di atas tile dasarnya.
     */
    private void appendMap(StringBuilder sb, Game game) {
        // TODO
    }

    /**
     * Menambahkan baris HUD ke sb: nyawa tiap player, score, sisa timer, dan jenis bomb terpilih tiap player.
     */
    private void appendHud(StringBuilder sb, Game game) {
        // TODO
    }
}
