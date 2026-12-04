package nangorblast.view;

import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import nangorblast.bonus.Achievement;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Rank;
import nangorblast.core.Game;
import nangorblast.input.SwingInputHandler;
import nangorblast.view.gui.FrameSnapshot;
import nangorblast.view.gui.GamePanel;

/**
 * Tampilan GUI dengan Java Swing (B01).
 * Aturan thread (kontrak no. 3, BONUS_DESIGN.md bagian 1):
 * - buildFrame dipanggil render-loop di dalam synchronized (lock), jadi di situ state game disalin ke FrameSnapshot.
 * - Komponen Swing hanya boleh diubah di thread Swing (EDT). Karena itu setiap method tampilan menitipkan
 *   pekerjaannya ke EDT lewat SwingUtilities.invokeLater. Pekerjaan dijalankan EDT sesuai urutan dititipkan.
 */
public class SwingView implements GameView {

    public static final String WINDOW_TITLE = "Nangor Blast";

    private final SwingInputHandler input;
    // Thread yang menjalankan GameController. Di-interrupt saat window ditutup supaya program berhenti rapi.
    private final Thread controllerThread;
    // Snapshot hasil buildFrame terakhir. Hanya dibaca dan ditulis thread render-loop (buildFrame lalu showFrame).
    private FrameSnapshot latestSnapshot;
    // Dua atribut ini dibuat dan dipakai hanya di EDT (lihat createWindow).
    private JFrame window;
    private GamePanel panel;

    /**
     * Membuat window di EDT. Melempar IllegalArgumentException kalau input atau controllerThread null (kontrak no. 15).
     */
    public SwingView(SwingInputHandler input, Thread controllerThread) {
        if (input == null || controllerThread == null) {
            throw new IllegalArgumentException("Input dan controllerThread tidak boleh null");
        }
        this.input = input;
        this.controllerThread = controllerThread;
        this.latestSnapshot = null;
        SwingUtilities.invokeLater(() -> createWindow());
    }

    /**
     * Membuat JFrame berisi GamePanel. Dijalankan di EDT.
     * Tombol close tidak langsung mematikan program: thread controller di-interrupt, sehingga GameController
     * menghentikan engine (interrupt lalu join) seperti saat Ctrl+C di mode CLI, lalu Main menutup window.
     */
    private void createWindow() {
        panel = new GamePanel();
        panel.addKeyListener(input);
        panel.addFocusListener(input);
        window = new JFrame(WINDOW_TITLE);
        window.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowDeactivated(WindowEvent e) {
                input.clearHeldKeys();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                controllerThread.interrupt();
            }
        });
        window.add(panel);
        // setResizable dipanggil sebelum pack, karena di Windows tebal bingkai jendela berubah saat diubah.
        window.setResizable(false);
        // pack pertama membuat bingkai jendela (insets) diketahui, lalu ukuran panel disesuaikan dengan layar.
        window.pack();
        fitPanelToScreen();
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
        // Di Windows, bingkai jendela kadang berubah setelah tampil. Kalau isi panel jadi tidak pas, pack ulang.
        if (!panel.getSize().equals(panel.getPreferredSize())) {
            window.pack();
        }
        panel.requestFocusInWindow();
    }

    /**
     * Membatasi ukuran panel supaya jendela (panel ditambah bingkai) muat di area layar yang bisa dipakai,
     * yaitu layar tanpa taskbar. Ukuran jendela tetap diatur pack(), bukan setSize.
     */
    private void fitPanelToScreen() {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Insets frame = window.getInsets();
        int maxWidth = usable.width - frame.left - frame.right;
        int maxHeight = usable.height - frame.top - frame.bottom;
        panel.fitInside(maxWidth, maxHeight);
    }

    @Override
    public void showMenu() {
        SwingUtilities.invokeLater(() -> panel.showMenu());
    }

    @Override
    public void showHowToPlay() {
        SwingUtilities.invokeLater(() -> panel.showHowToPlay());
    }

    /**
     * Menyalin state game ke FrameSnapshot baru, tanpa menyentuh komponen Swing.
     * Snapshot disimpan untuk showFrame. Teks yang dikembalikan (score dan timer) dipakai sebagai judul window.
     * Kondisi gagal: game null, return string kosong.
     * Dipakai oleh: GameEngine.RenderLoop, di dalam synchronized (lock).
     */
    @Override
    public String buildFrame(Game game) {
        if (game == null) {
            return "";
        }
        latestSnapshot = new FrameSnapshot(game);
        return WINDOW_TITLE + " - Score " + latestSnapshot.getScore()
                + " - Timer " + (int) latestSnapshot.getTimer();
    }

    /**
     * Menyerahkan snapshot terakhir ke panel lewat invokeLater, lalu panel menggambar ulang di EDT.
     * Kondisi gagal: frame null atau belum ada snapshot, tidak melakukan apa-apa.
     * Dipakai oleh: GameEngine.RenderLoop, di luar synchronized (lock).
     */
    @Override
    public void showFrame(String frame) {
        if (frame == null || latestSnapshot == null) {
            return;
        }
        FrameSnapshot snapshot = latestSnapshot;
        SwingUtilities.invokeLater(() -> {
            window.setTitle(frame);
            panel.showGame(snapshot);
        });
    }

    @Override
    public void showPauseMenu() {
        SwingUtilities.invokeLater(() -> panel.showPause());
    }

    @Override
    public void showError(String message) {
        SwingUtilities.invokeLater(() -> panel.showError(message));
    }

    /**
     * Menampilkan hasil WIN atau LOSE. Dipanggil GameController setelah engine berhenti, jadi game aman dibaca
     * tanpa lock (tidak ada thread lain yang mengubahnya).
     */
    @Override
    public void showGameOver(Game game) {
        if (game == null) {
            return;
        }
        FrameSnapshot snapshot = new FrameSnapshot(game);
        SwingUtilities.invokeLater(() -> panel.showResult(snapshot));
    }

    @Override
    public void setLeaderboard(List<HighScoreEntry> entries) {
        List<HighScoreEntry> copy = (entries == null) ? new ArrayList<>() : new ArrayList<>(entries);
        SwingUtilities.invokeLater(() -> panel.setLeaderboard(copy));
    }

    @Override
    public void setUnlockedAchievements(Set<Achievement> unlocked) {
        Set<Achievement> copy = (unlocked == null) ? new HashSet<>() : new HashSet<>(unlocked);
        SwingUtilities.invokeLater(() -> panel.setUnlockedAchievements(copy));
    }

    @Override
    public void showAchievementToast(Achievement achievement) {
        if (achievement == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> panel.showAchievementToast(achievement));
    }

    @Override
    public void showNameInput(int score, int remainingSeconds, char[] letters, int cursorIndex) {
        char[] copy = (letters == null) ? new char[0] : letters.clone();
        SwingUtilities.invokeLater(() -> panel.showNameInput(score, remainingSeconds, copy, cursorIndex));
    }

    @Override
    public void setResultSummary(Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus) {
        List<Achievement> copy = (roundAchievements == null)
                ? new ArrayList<>() : new ArrayList<>(roundAchievements);
        SwingUtilities.invokeLater(() -> panel.setResultSummary(
                rank, copy, enemyPoints, bossPoints, lifeBonus, timerBonus));
    }

    @Override
    public void setRetroMode(boolean enabled) {
        SwingUtilities.invokeLater(() -> panel.setRetroMode(enabled));
    }

    @Override
    public void setMenuTip(String tip) {
        SwingUtilities.invokeLater(() -> panel.setMenuTip(tip));
    }

    @Override
    public void showBannerText(String text, boolean bigShake) {
        if (text == null || text.isEmpty()) {
            return;
        }
        SwingUtilities.invokeLater(() -> panel.showBannerText(text, bigShake));
    }

    @Override
    public void setResultMessage(String primaryMessage, String delayedMessage) {
        SwingUtilities.invokeLater(() -> panel.setResultMessage(primaryMessage, delayedMessage));
    }

    /**
     * Menghentikan timer animasi lalu menutup window. Dipanggil Main saat program selesai. Setelah semua window
     * ditutup dan tidak ada timer yang berjalan, thread Swing ikut berhenti dan program bisa keluar.
     */
    public void close() {
        SwingUtilities.invokeLater(() -> {
            panel.stopAnimation();
            window.dispose();
        });
    }
}
