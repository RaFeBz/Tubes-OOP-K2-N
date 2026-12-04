package nangorblast.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import nangorblast.bonus.Achievement;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Rank;
import nangorblast.controller.GameController;
import nangorblast.controller.MapSelector;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.input.SwingInputHandler;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
import nangorblast.mapmaker.MapCatalog;
import nangorblast.mapmaker.MapEditor;
import nangorblast.powerup.PowerUpType;
import nangorblast.view.gui.FrameSnapshot;
import nangorblast.view.gui.GameFonts;
import nangorblast.view.gui.GamePanel;
import nangorblast.view.gui.Palette;

/**
 * Tampilan GUI dengan Java Swing (B01).
 * Aturan thread (kontrak no. 3, BONUS_DESIGN.md bagian 1):
 * - buildFrame dipanggil render-loop di dalam synchronized (lock), jadi di situ state game disalin ke FrameSnapshot.
 * - Komponen Swing hanya boleh diubah di thread Swing (EDT). Karena itu setiap method tampilan menitipkan
 *   pekerjaannya ke EDT lewat SwingUtilities.invokeLater. Pekerjaan dijalankan EDT sesuai urutan dititipkan.
 */
public class SwingView implements GameView, MapMakerView, MapSelectionView {

    public static final String WINDOW_TITLE = "Nangor Blast";
    public static final int INPUT_BAR_HEIGHT = 42;
    public static final int INPUT_BAR_HGAP = 8;
    public static final int INPUT_BAR_BORDER_TOP = 2;
    public static final int INPUT_BAR_PAD_V = 6;
    public static final int INPUT_BAR_PAD_H = 12;
    public static final int INPUT_FIELD_BORDER = 2;
    public static final int INPUT_FIELD_PAD_V = 3;
    public static final int INPUT_FIELD_PAD_H = 8;
    public static final Font INPUT_FONT = GameFonts.INPUT;
    public static final Font INPUT_HINT_FONT = GameFonts.INPUT_HINT;
    public static final String INPUT_ENTER_HINT = "[ENTER] / [ESC]";
    public static final String MAP_MAKER_PROMPT = "> ";
    public static final String DEFAULT_MAP_DISPLAY_NAME = "Blue Resort";
    // Jeda minimum antar SFX navigasi kursor agar key-repeat OS tidak memicu spam suara (60 ms).
    public static final long NAVIGATION_SOUND_COOLDOWN_NANOS = 60_000_000L;

    // Urutan siklus hidden power-up saat tombol H ditekan di Map Maker.
    private static final PowerUpType[] HIDDEN_POWERUP_CYCLE = {
        PowerUpType.REMOTE_DETONATOR,
        PowerUpType.BOMB_UP,
        PowerUpType.FIRE_UP,
        PowerUpType.SPEED_UP,
        PowerUpType.HEART
    };

    /**
     * Mode pembacaan input untuk readLine pada EDT.
     */
    private enum ReadMode {
        NONE,
        MAP_MAKER_CURSOR,
        MAP_SELECTION_CURSOR,
        TEXT_INPUT
    }

    private final SwingInputHandler input;
    // Thread yang menjalankan GameController. Di-interrupt saat window ditutup supaya program berhenti rapi.
    private final Thread controllerThread;
    // Lock tunggal untuk sinkronisasi readLine (thread controller) dan input EDT (kursor atau inputField).
    private final Object lineLock;
    private String pendingLine;
    private boolean lineReady;
    private boolean awaitingLine;
    private long inputSession;
    private boolean closed;
    // Snapshot hasil buildFrame terakhir. Hanya dibaca dan ditulis thread render-loop (buildFrame lalu showFrame).
    private FrameSnapshot latestSnapshot;
    // Cache layout pratinjau map berdasarkan path dan lastModified agar perpindahan kursor Pilih Map 0 lag.
    private final Map<String, CachedMapPreview> mapPreviewCache;
    // Komponen Swing dan state interaksi di bawah ini dibuat dan dipakai hanya di EDT (lihat createWindow).
    private JFrame window;
    private GamePanel panel;
    private JPanel inputBar;
    private JLabel promptLabel;
    private JTextField inputField;
    private JLabel enterHintLabel;
    private boolean retroMode;
    private boolean gameInputAttached;
    private ReadMode activeReadMode;
    private long activeSession;
    // Callback SFX ringan untuk perpindahan kursor serta animasi skor dan stempel Rank (disetel dari Main).
    private Runnable navigationSound;
    private Runnable scoreTickSound;
    private Runnable rankStampSound;
    private long lastNavigationSoundNanos;

    /**
     * Membuat window di EDT. Melempar IllegalArgumentException kalau input atau controllerThread null (kontrak no. 15).
     */
    public SwingView(SwingInputHandler input, Thread controllerThread) {
        if (input == null || controllerThread == null) {
            throw new IllegalArgumentException("Input dan controllerThread tidak boleh null");
        }
        this.input = input;
        this.controllerThread = controllerThread;
        this.lineLock = new Object();
        this.pendingLine = null;
        this.lineReady = false;
        this.awaitingLine = false;
        this.inputSession = 0L;
        this.closed = false;
        this.latestSnapshot = null;
        this.mapPreviewCache = new HashMap<>();
        this.retroMode = false;
        this.gameInputAttached = false;
        this.activeReadMode = ReadMode.NONE;
        this.activeSession = 0L;
        this.navigationSound = null;
        this.scoreTickSound = null;
        this.rankStampSound = null;
        this.lastNavigationSoundNanos = 0L;
        SwingUtilities.invokeLater(() -> createWindow());
    }

    /**
     * Mendaftarkan callback suara navigasi untuk perpindahan kursor Pilih Map dan Map Maker.
     * Memakai Runnable agar SwingView tidak bergantung langsung ke AudioManager (DIP).
     */
    public void setNavigationSound(Runnable navigationSound) {
        synchronized (lineLock) {
            this.navigationSound = navigationSound;
        }
    }

    /**
     * Mendaftarkan callback SFX tick saat angka skor naik di layar hasil (DIP, tanpa bergantung ke AudioManager).
     */
    public void setScoreTickSound(Runnable scoreTickSound) {
        synchronized (lineLock) {
            this.scoreTickSound = scoreTickSound;
        }
        SwingUtilities.invokeLater(() -> syncResultSoundsToPanel());
    }

    /**
     * Mendaftarkan callback SFX bantingan stempel Rank di layar hasil.
     */
    public void setRankStampSound(Runnable rankStampSound) {
        synchronized (lineLock) {
            this.rankStampSound = rankStampSound;
        }
        SwingUtilities.invokeLater(() -> syncResultSoundsToPanel());
    }

    private void syncResultSoundsToPanel() {
        if (panel == null) {
            return;
        }
        Runnable tick;
        Runnable stamp;
        synchronized (lineLock) {
            tick = this.scoreTickSound;
            stamp = this.rankStampSound;
        }
        panel.setResultSounds(tick, stamp);
    }

    private void playNavigationSound() {
        long now = System.nanoTime();
        if (now - lastNavigationSoundNanos < NAVIGATION_SOUND_COOLDOWN_NANOS) {
            return;
        }
        Runnable callback;
        synchronized (lineLock) {
            callback = this.navigationSound;
        }
        if (callback != null) {
            lastNavigationSoundNanos = now;
            callback.run();
        }
    }

    /**
     * Membuat JFrame berisi GamePanel di tengah dan bar input teks (tersembunyi) di bawah. Dijalankan di EDT.
     * Tombol close tidak langsung mematikan program: thread controller di-interrupt, sehingga GameController
     * menghentikan engine (interrupt lalu join) seperti saat Ctrl+C di mode CLI, lalu Main menutup window.
     */
    private void createWindow() {
        panel = new GamePanel();
        syncResultSoundsToPanel();
        panel.addKeyListener(input);
        gameInputAttached = true;
        panel.addKeyListener(new InteractiveKeyListener());
        panel.addFocusListener(input);
        inputBar = createInputBar();
        window = new JFrame(WINDOW_TITLE);
        window.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowActivated(WindowEvent e) {
                if (activeReadMode == ReadMode.TEXT_INPUT
                        && inputBar != null && inputBar.isVisible() && inputField != null) {
                    inputField.requestFocusInWindow();
                } else if (panel != null) {
                    panel.requestFocusInWindow();
                }
            }

            @Override
            public void windowDeactivated(WindowEvent e) {
                input.clearHeldKeys();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                controllerThread.interrupt();
            }
        });
        window.setLayout(new BorderLayout());
        window.add(panel, BorderLayout.CENTER);
        window.add(inputBar, BorderLayout.SOUTH);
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
     * Membuat bar input teks bergaya gelap retro di bagian bawah jendela untuk Map Maker dan Pilih Map (B03).
     * Disembunyikan saat menu dan game berlangsung agar ukuran jendela tetap ringkas.
     */
    private JPanel createInputBar() {
        JPanel bar = new JPanel(new BorderLayout(INPUT_BAR_HGAP, 0));
        bar.setPreferredSize(new Dimension(0, INPUT_BAR_HEIGHT));
        promptLabel = new JLabel();
        promptLabel.setFont(INPUT_FONT);
        inputField = new JTextField();
        inputField.setFont(INPUT_FONT);
        inputField.addActionListener(e -> onTextInputSubmitted());
        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    onTextInputCancelled();
                }
            }
        });
        enterHintLabel = new JLabel(INPUT_ENTER_HINT);
        enterHintLabel.setFont(INPUT_HINT_FONT);
        bar.add(promptLabel, BorderLayout.WEST);
        bar.add(inputField, BorderLayout.CENTER);
        bar.add(enterHintLabel, BorderLayout.EAST);
        applyInputBarTheme(bar, retroMode);
        bar.setVisible(false);
        return bar;
    }

    private void applyInputBarTheme(JPanel bar, boolean retro) {
        if (bar == null || promptLabel == null || inputField == null || enterHintLabel == null) {
            return;
        }
        Color barBg = retro ? Palette.RETRO_DARKEST : Palette.HUD_BACKGROUND;
        Color topBorder = retro ? Palette.RETRO_LIGHT : Palette.UI_BORDER_GOLD_DARK;
        Color promptColor = retro ? Palette.RETRO_LIGHTEST : Palette.HUD_ACCENT;
        Color fieldBg = retro ? Palette.RETRO_DARK : Palette.UI_PANEL_SLOT;
        Color fieldFg = retro ? Palette.RETRO_LIGHTEST : Palette.HUD_TEXT;
        Color fieldBorder = retro ? Palette.RETRO_LIGHT : Palette.UI_BORDER_STEEL;
        Color hintColor = retro ? Palette.RETRO_LIGHT : Palette.WATER_WAVE;

        bar.setBackground(barBg);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(INPUT_BAR_BORDER_TOP, 0, 0, 0, topBorder),
                BorderFactory.createEmptyBorder(INPUT_BAR_PAD_V, INPUT_BAR_PAD_H,
                        INPUT_BAR_PAD_V, INPUT_BAR_PAD_H)));
        promptLabel.setForeground(promptColor);
        inputField.setBackground(fieldBg);
        inputField.setForeground(fieldFg);
        inputField.setCaretColor(promptColor);
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fieldBorder, INPUT_FIELD_BORDER),
                BorderFactory.createEmptyBorder(INPUT_FIELD_PAD_V, INPUT_FIELD_PAD_H,
                        INPUT_FIELD_PAD_V, INPUT_FIELD_PAD_H)));
        enterHintLabel.setForeground(hintColor);
    }

    /**
     * Membatasi ukuran panel supaya jendela (panel ditambah bingkai dan ruang bar input) muat di area layar
     * yang bisa dipakai, yaitu layar tanpa taskbar. Ukuran jendela tetap diatur pack(), bukan setSize.
     */
    private void fitPanelToScreen() {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Insets frame = window.getInsets();
        int maxWidth = Math.max(1, usable.width - frame.left - frame.right);
        // Sisakan tinggi input bar supaya GamePanel tidak pernah terpotong saat input bar muncul.
        int maxHeight = Math.max(1, usable.height - frame.top - frame.bottom - INPUT_BAR_HEIGHT);
        panel.fitInside(maxWidth, maxHeight);
    }

    @Override
    public void showMenu() {
        SwingUtilities.invokeLater(() -> {
            if (window != null) {
                window.setTitle(WINDOW_TITLE);
            }
            exitInteractiveMode();
            panel.showMenu();
        });
    }

    @Override
    public void showExitConfirm(int selectedIndex) {
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showExitConfirm(selectedIndex);
        });
    }

    @Override
    public void showHowToPlay() {
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showHowToPlay();
        });
    }

    @Override
    public void showLeaderboard() {
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showLeaderboard();
        });
    }

    @Override
    public void showAchievements() {
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showAchievements();
        });
    }

    @Override
    public void setMenuCursor(int index) {
        SwingUtilities.invokeLater(() -> {
            if (panel != null) {
                panel.setMenuCursor(index);
            }
        });
    }

    @Override
    public void setPauseCursor(int index) {
        SwingUtilities.invokeLater(() -> {
            if (panel != null) {
                panel.setPauseCursor(index);
            }
        });
    }

    @Override
    public void setResultCursor(int index) {
        SwingUtilities.invokeLater(() -> {
            if (panel != null) {
                panel.setResultCursor(index);
            }
        });
    }

    /**
     * Menyalin layout dan hidden power-up sebelum diserahkan ke EDT agar MapEditor tidak dibaca lintas thread.
     * SwingInputHandler dilepas sementara agar tombol editor tidak bocor ke menu/game.
     * editor null diabaikan (kontrak MapMakerView).
     */
    @Override
    public void showEditor(MapEditor editor, String status, String message) {
        if (editor == null) {
            return;
        }
        char[][] sourceLayout = editor.getLayout();
        char[][] layoutCopy = null;
        if (sourceLayout != null) {
            layoutCopy = new char[sourceLayout.length][];
            for (int y = 0; y < sourceLayout.length; y++) {
                layoutCopy[y] = (sourceLayout[y] == null) ? null : sourceLayout[y].clone();
            }
        }
        final char[][] finalLayout = layoutCopy;
        Map<Position, PowerUpType> sourceHidden = editor.getHiddenPowerUps();
        Map<Position, PowerUpType> hiddenCopy = (sourceHidden == null)
                ? new HashMap<>() : new HashMap<>(sourceHidden);
        SwingUtilities.invokeLater(() -> {
            if (window != null) {
                window.setTitle(WINDOW_TITLE + " - Map Maker");
            }
            detachGameInputListener();
            panel.showMapMaker(finalLayout, hiddenCopy, status, message);
        });
    }

    /**
     * Menyalin daftar nama map, memuat dan men-cache layout char[][] pratinjau di luar EDT,
     * lalu menampilkannya di layar Pilih Map 2-panel pada EDT agar perpindahan kursor instan 0 lag.
     * SwingInputHandler dilepas sementara agar navigasi daftar map tidak bocor ke menu/game.
     * mapNames null diabaikan (kontrak MapSelectionView).
     */
    @Override
    public void showMapSelection(List<String> mapNames, String message) {
        if (mapNames == null) {
            return;
        }
        List<String> namesCopy = new ArrayList<>(mapNames);
        List<GamePanel.MapPreview> previewsCopy = buildMapPreviews(namesCopy);
        SwingUtilities.invokeLater(() -> {
            if (window != null) {
                window.setTitle(WINDOW_TITLE + " - Pilih Map");
            }
            detachGameInputListener();
            panel.showMapSelection(namesCopy, previewsCopy, message);
        });
    }

    private List<GamePanel.MapPreview> buildMapPreviews(List<String> mapNames) {
        List<GamePanel.MapPreview> previews = new ArrayList<>();
        for (int i = 0; i < mapNames.size(); i++) {
            String name = mapNames.get(i);
            boolean isDefault = (i == 0 && MapSelector.DEFAULT_MAP_LABEL.equals(name));
            String path = isDefault ? GameController.DEFAULT_MAP_PATH : MapCatalog.pathOf(name);
            String displayName = isDefault ? DEFAULT_MAP_DISPLAY_NAME : name;
            previews.add(loadCachedPreview(path, displayName, isDefault));
        }
        return previews;
    }

    private GamePanel.MapPreview loadCachedPreview(String path, String displayName, boolean isDefault) {
        File file = new File(path);
        long lastModified = file.isFile() ? file.lastModified() : -1L;
        CachedMapPreview cached = mapPreviewCache.get(path);
        if (cached != null && cached.lastModified == lastModified) {
            return cached.preview;
        }
        char[][] layout = readLayoutGrid(file);
        GamePanel.MapPreview preview = new GamePanel.MapPreview(displayName, isDefault, layout);
        mapPreviewCache.put(path, new CachedMapPreview(lastModified, preview));
        return preview;
    }

    /**
     * Membaca bagian [layout] file map secara aman menjadi char[10][14] untuk Live Preview.
     * Mengembalikan null jika file tidak bisa dibaca atau format layout tidak lengkap.
     */
    private static char[][] readLayoutGrid(File file) {
        if (file == null || !file.isFile()) {
            return null;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
        List<String> rows = new ArrayList<>();
        boolean inLayout = false;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                inLayout = MapLoader.LAYOUT_SECTION.equals(line);
                continue;
            }
            if (!inLayout) {
                continue;
            }
            if (line.length() != GameMap.WIDTH) {
                return null;
            }
            rows.add(line);
            if (rows.size() == GameMap.HEIGHT) {
                break;
            }
        }
        if (rows.size() != GameMap.HEIGHT) {
            return null;
        }
        char[][] grid = new char[GameMap.HEIGHT][GameMap.WIDTH];
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            grid[y] = rows.get(y).toCharArray();
        }
        return grid;
    }

    private static final class CachedMapPreview {
        private final long lastModified;
        private final GamePanel.MapPreview preview;

        private CachedMapPreview(long lastModified, GamePanel.MapPreview preview) {
            this.lastModified = lastModified;
            this.preview = preview;
        }
    }

    /**
     * Menunggu satu baris perintah dari GUI menggunakan synchronized + wait() pada lineLock.
     * Pada Map Maker prompt "> " dan layar Pilih Map, input dibaca langsung lewat kursor keyboard di GamePanel
     * tanpa menampilkan JTextField. Untuk prompt lain (misalnya "Nama map: "), bar input teks ditampilkan.
     * Mengembalikan null kalau view sudah ditutup, dan meneruskan InterruptedException jika thread di-interrupt.
     */
    @Override
    public String readLine(String prompt) throws InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        input.clearHeldKeys();
        long session;
        synchronized (lineLock) {
            if (closed) {
                return null;
            }
            lineReady = false;
            pendingLine = null;
            awaitingLine = true;
            inputSession++;
            session = inputSession;
        }
        String promptText = (prompt == null) ? "" : prompt;
        SwingUtilities.invokeLater(() -> beginReadSession(promptText, session));
        try {
            synchronized (lineLock) {
                while (!lineReady && !closed) {
                    lineLock.wait();
                }
                if (closed && !lineReady) {
                    return null;
                }
                String result = pendingLine;
                pendingLine = null;
                lineReady = false;
                return result;
            }
        } finally {
            synchronized (lineLock) {
                if (inputSession == session) {
                    awaitingLine = false;
                }
            }
            input.clearHeldKeys();
            SwingUtilities.invokeLater(() -> endReadSessionIfIdle(session));
        }
    }

    private void beginReadSession(String promptText, long session) {
        if (window == null || panel == null || inputBar == null) {
            return;
        }
        synchronized (lineLock) {
            if (!awaitingLine || inputSession != session || closed) {
                return;
            }
        }
        detachGameInputListener();
        activeSession = session;
        activeReadMode = resolveReadMode(promptText);
        if (activeReadMode == ReadMode.TEXT_INPUT) {
            promptLabel.setText(promptText);
            inputField.setText("");
            if (!inputBar.isVisible()) {
                inputBar.setVisible(true);
                packWindowIfNeeded();
            } else {
                inputBar.revalidate();
                inputBar.repaint();
            }
            inputField.requestFocusInWindow();
        } else {
            hideInputBarAndPack();
            panel.requestFocusInWindow();
        }
    }

    private ReadMode resolveReadMode(String promptText) {
        if (panel.isMapMakerScreen()) {
            return MAP_MAKER_PROMPT.equals(promptText) ? ReadMode.MAP_MAKER_CURSOR : ReadMode.TEXT_INPUT;
        }
        if (panel.isMapSelectionScreen()) {
            return ReadMode.MAP_SELECTION_CURSOR;
        }
        return ReadMode.TEXT_INPUT;
    }

    private boolean submitLine(String text, long session) {
        synchronized (lineLock) {
            if (!awaitingLine || lineReady || closed || inputSession != session) {
                return false;
            }
            pendingLine = text;
            lineReady = true;
            awaitingLine = false;
            lineLock.notifyAll();
            return true;
        }
    }

    private void onTextInputSubmitted() {
        if (activeReadMode != ReadMode.TEXT_INPUT) {
            return;
        }
        String text = inputField.getText();
        if (submitLine(text, activeSession)) {
            activeReadMode = ReadMode.NONE;
            hideInputBarAndPack();
            panel.requestFocusInWindow();
        }
    }

    private void onTextInputCancelled() {
        if (activeReadMode != ReadMode.TEXT_INPUT) {
            return;
        }
        if (submitLine("", activeSession)) {
            activeReadMode = ReadMode.NONE;
            hideInputBarAndPack();
            panel.requestFocusInWindow();
        }
    }

    private void endReadSessionIfIdle(long session) {
        if (window == null || panel == null || inputBar == null) {
            return;
        }
        synchronized (lineLock) {
            if (awaitingLine && !closed) {
                return;
            }
        }
        if (activeSession == session) {
            activeReadMode = ReadMode.NONE;
        }
        hideInputBarAndPack();
        panel.requestFocusInWindow();
    }

    private void hideInputBarAndPack() {
        if (inputField != null) {
            inputField.setText("");
        }
        if (inputBar != null && inputBar.isVisible()) {
            inputBar.setVisible(false);
        }
        packWindowIfNeeded();
    }

    private void detachGameInputListener() {
        if (panel != null && gameInputAttached) {
            panel.removeKeyListener(input);
            gameInputAttached = false;
        }
        input.clearHeldKeys();
    }

    private void attachGameInputListener() {
        if (panel != null && !gameInputAttached) {
            input.clearHeldKeys();
            panel.addKeyListener(input);
            gameInputAttached = true;
        }
    }

    private void exitInteractiveMode() {
        if (window == null || panel == null || inputBar == null) {
            return;
        }
        synchronized (lineLock) {
            if (awaitingLine && !closed) {
                return;
            }
        }
        activeReadMode = ReadMode.NONE;
        hideInputBarAndPack();
        attachGameInputListener();
        panel.requestFocusInWindow();
    }

    private void packWindowIfNeeded() {
        if (window == null) {
            return;
        }
        Dimension preferred = window.getPreferredSize();
        if (!window.getSize().equals(preferred)) {
            window.pack();
        }
    }

    private static PowerUpType nextHiddenPowerUp(PowerUpType current) {
        if (current == null) {
            return HIDDEN_POWERUP_CYCLE[0];
        }
        for (int i = 0; i < HIDDEN_POWERUP_CYCLE.length; i++) {
            if (HIDDEN_POWERUP_CYCLE[i] == current) {
                return HIDDEN_POWERUP_CYCLE[(i + 1) % HIDDEN_POWERUP_CYCLE.length];
            }
        }
        return HIDDEN_POWERUP_CYCLE[0];
    }

    private static int extractDigitKey(int keyCode) {
        if (keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9) {
            return keyCode - KeyEvent.VK_0;
        }
        if (keyCode >= KeyEvent.VK_NUMPAD0 && keyCode <= KeyEvent.VK_NUMPAD9) {
            return keyCode - KeyEvent.VK_NUMPAD0;
        }
        return -1;
    }

    /**
     * Listener keyboard khusus mode interaktif Map Maker dan Pilih Map di EDT.
     * Hanya aktif ketika activeReadMode berada di mode kursor agar tidak mengganggu menu/game.
     */
    private class InteractiveKeyListener extends KeyAdapter {

        @Override
        public void keyPressed(KeyEvent e) {
            if (panel == null) {
                return;
            }
            if (activeReadMode == ReadMode.MAP_MAKER_CURSOR) {
                handleMapMakerKey(e);
            } else if (activeReadMode == ReadMode.MAP_SELECTION_CURSOR) {
                handleMapSelectionKey(e);
            }
        }

        private void handleMapMakerKey(KeyEvent e) {
            int keyCode = e.getKeyCode();
            if (keyCode == KeyEvent.VK_F || (keyCode == KeyEvent.VK_S && e.isControlDown())) {
                submitLine("s", activeSession);
                return;
            }
            if (keyCode == KeyEvent.VK_W || keyCode == KeyEvent.VK_UP) {
                if (panel.moveMapMakerCursor(0, -1)) {
                    playNavigationSound();
                }
            } else if (keyCode == KeyEvent.VK_S || keyCode == KeyEvent.VK_DOWN) {
                if (panel.moveMapMakerCursor(0, 1)) {
                    playNavigationSound();
                }
            } else if (keyCode == KeyEvent.VK_A || keyCode == KeyEvent.VK_LEFT) {
                if (panel.moveMapMakerCursor(-1, 0)) {
                    playNavigationSound();
                }
            } else if (keyCode == KeyEvent.VK_D || keyCode == KeyEvent.VK_RIGHT) {
                if (panel.moveMapMakerCursor(1, 0)) {
                    playNavigationSound();
                }
            } else if (keyCode == KeyEvent.VK_Q || keyCode == KeyEvent.VK_OPEN_BRACKET) {
                panel.cycleMapMakerBrush(-1);
                playNavigationSound();
            } else if (keyCode == KeyEvent.VK_E || keyCode == KeyEvent.VK_CLOSE_BRACKET) {
                panel.cycleMapMakerBrush(1);
                playNavigationSound();
            } else if (keyCode == KeyEvent.VK_SPACE || keyCode == KeyEvent.VK_ENTER) {
                String cmd = panel.getMapMakerCursorX() + " " + panel.getMapMakerCursorY()
                        + " " + panel.getMapMakerBrushSymbol();
                submitLine(cmd, activeSession);
            } else if (keyCode == KeyEvent.VK_BACK_SPACE || keyCode == KeyEvent.VK_DELETE) {
                String cmd = panel.getMapMakerCursorX() + " " + panel.getMapMakerCursorY()
                        + " " + MapLoader.FLOOR;
                submitLine(cmd, activeSession);
            } else if (keyCode == KeyEvent.VK_H) {
                PowerUpType next = nextHiddenPowerUp(panel.getMapMakerHiddenPowerUpAtCursor());
                String cmd = "h " + panel.getMapMakerCursorX() + " " + panel.getMapMakerCursorY()
                        + " " + next.name();
                submitLine(cmd, activeSession);
            } else if (keyCode == KeyEvent.VK_ESCAPE) {
                submitLine("q", activeSession);
            }
        }

        private void handleMapSelectionKey(KeyEvent e) {
            int keyCode = e.getKeyCode();
            if (keyCode == KeyEvent.VK_W || keyCode == KeyEvent.VK_UP) {
                if (panel.moveMapSelection(-1)) {
                    playNavigationSound();
                }
            } else if (keyCode == KeyEvent.VK_S || keyCode == KeyEvent.VK_DOWN) {
                if (panel.moveMapSelection(1)) {
                    playNavigationSound();
                }
            } else if (keyCode == KeyEvent.VK_SPACE || keyCode == KeyEvent.VK_ENTER) {
                submitLine(String.valueOf(panel.getMapSelectionIndex()), activeSession);
            } else if (keyCode == KeyEvent.VK_ESCAPE) {
                submitLine("0", activeSession);
            } else {
                int digit = extractDigitKey(keyCode);
                if (digit >= 0 && (digit == 0 || digit <= panel.getMapSelectionCount())) {
                    submitLine(String.valueOf(digit), activeSession);
                }
            }
        }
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
            if (!gameInputAttached || activeReadMode != ReadMode.NONE
                    || (inputBar != null && inputBar.isVisible())) {
                exitInteractiveMode();
            } else if (window != null && !window.getSize().equals(window.getPreferredSize())) {
                window.pack();
                panel.requestFocusInWindow();
            }
            window.setTitle(frame);
            panel.showGame(snapshot);
        });
    }

    @Override
    public void showPauseMenu() {
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showPause();
        });
    }

    @Override
    public void showError(String message) {
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showError(message);
        });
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
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showResult(snapshot);
        });
    }

    @Override
    public void setLeaderboard(List<HighScoreEntry> entries) {
        List<HighScoreEntry> copy = (entries == null) ? new ArrayList<>() : new ArrayList<>(entries);
        SwingUtilities.invokeLater(() -> panel.setLeaderboard(copy));
    }

    @Override
    public void setLeaderboardView(List<String> mapNames, int selectedMapIndex, List<HighScoreEntry> entries) {
        List<String> namesCopy = (mapNames == null) ? new ArrayList<>() : new ArrayList<>(mapNames);
        List<HighScoreEntry> entriesCopy = (entries == null) ? new ArrayList<>() : new ArrayList<>(entries);
        SwingUtilities.invokeLater(() -> panel.setLeaderboardView(namesCopy, selectedMapIndex, entriesCopy));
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
        SwingUtilities.invokeLater(() -> {
            exitInteractiveMode();
            panel.showNameInput(score, remainingSeconds, copy, cursorIndex);
        });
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
        SwingUtilities.invokeLater(() -> {
            this.retroMode = enabled;
            applyInputBarTheme(inputBar, enabled);
            panel.setRetroMode(enabled);
        });
    }

    @Override
    public void setMuted(boolean muted) {
        SwingUtilities.invokeLater(() -> {
            if (panel != null) {
                panel.setMuted(muted);
            }
        });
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
     * Menghentikan timer animasi, membangunkan thread yang mungkin menunggu di readLine, lalu menutup window.
     * Dipanggil Main saat program selesai. Setelah semua window ditutup dan tidak ada timer yang berjalan,
     * thread Swing ikut berhenti dan program bisa keluar.
     */
    public void close() {
        synchronized (lineLock) {
            closed = true;
            awaitingLine = false;
            lineLock.notifyAll();
        }
        SwingUtilities.invokeLater(() -> {
            if (panel != null) {
                panel.stopAnimation();
            }
            if (window != null) {
                window.dispose();
            }
        });
    }
}
