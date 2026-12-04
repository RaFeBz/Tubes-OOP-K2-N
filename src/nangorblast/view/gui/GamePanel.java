package nangorblast.view.gui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.JPanel;
import javax.swing.Timer;

import nangorblast.bonus.Achievement;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Rank;
import nangorblast.core.Position;
import nangorblast.map.MapLoader;
import nangorblast.powerup.PowerUpType;

/**
 * Kanvas GUI (B01). Menyimpan layar yang sedang tampil dan snapshot terakhir, lalu menggambarnya di paintComponent.
 * Selain frame dari render-loop (sekitar 20 per detik), panel punya javax.swing.Timer sendiri (sekitar 30 per detik)
 * untuk animasi: ombak, denyut, kedipan, dan efek layar tetap bergerak walaupun state game belum berubah.
 * Semua method di class ini hanya dipanggil dari thread Swing (EDT): SwingView memakai invokeLater, dan
 * javax.swing.Timer memang menjalankan tugasnya di EDT. Karena itu atribut di sini tidak perlu synchronized.
 */
public class GamePanel extends JPanel {

    public static final int MAP_COLUMNS = 14;
    public static final int MAP_ROWS = 10;
    public static final int EDITOR_MIN_X = 1;
    public static final int EDITOR_MAX_X = MAP_COLUMNS - 2;
    public static final int EDITOR_MIN_Y = 1;
    public static final int EDITOR_MAX_Y = MAP_ROWS - 2;
    public static final int PANEL_WIDTH = MAP_COLUMNS * SpriteRenderer.TILE_SIZE;
    public static final int PANEL_HEIGHT = ScreenRenderer.HUD_HEIGHT + MAP_ROWS * SpriteRenderer.TILE_SIZE;
    // Jeda timer animasi (milidetik), sekitar 30 frame per detik.
    public static final int ANIMATION_DELAY_MILLIS = 33;
    public static final double MILLIS_PER_SECOND = 1000.0;
    // Jeda kemunculan teks lanjutan "NANI?!" di layar LOSE (detik).
    public static final double RESULT_DELAY_SECONDS = 1.0;
    // Jeda antar bunyi tick saat angka rincian skor sedang naik di layar hasil (detik).
    public static final double SCORE_TICK_INTERVAL_SECONDS = 0.055;
    // Durasi tampil dan fade-out otomatis untuk pop-up error & pesan status sementara (detik).
    public static final double ERROR_DISPLAY_SECONDS = 2.5;
    public static final double ERROR_FADE_SECONDS = 0.35;
    public static final double MAP_MAKER_MESSAGE_SECONDS = 3.5;
    public static final double MAP_MAKER_MULTILINE_MESSAGE_SECONDS = 5.0;

    /**
     * Layar yang sedang ditampilkan panel.
     */
    private enum Screen {
        MENU,
        HOW_TO_PLAY,
        LEADERBOARD,
        ACHIEVEMENTS,
        MAP_MAKER,
        MAP_SELECTION,
        GAME,
        PAUSE,
        NAME_INPUT,
        RESULT
    }

    /**
     * Data pratinjau map (layout char[][] dan ringkasan metadata) untuk Live Preview Pilih Map 2-panel.
     * Dibuat dan di-cache di luar EDT oleh SwingView sehingga perpindahan kursor 0 lag.
     */
    public static final class MapPreview {

        private final String displayName;
        private final boolean defaultMap;
        private final char[][] layout;
        private final int width;
        private final int height;
        private final int normalEnemyCount;
        private final int bossCount;
        private final int waterCount;
        private final int crateCount;
        private final int gateCount;
        private final int switchCount;

        public MapPreview(String displayName, boolean defaultMap, char[][] layout) {
            this.displayName = (displayName == null) ? "" : displayName;
            this.defaultMap = defaultMap;
            this.layout = copyLayout(layout);
            int rows = (this.layout == null) ? 0 : this.layout.length;
            int cols = (rows > 0 && this.layout[0] != null) ? this.layout[0].length : 0;
            this.width = cols;
            this.height = rows;
            int enemies = 0;
            int bosses = 0;
            int water = 0;
            int crates = 0;
            int gates = 0;
            int switches = 0;
            if (this.layout != null) {
                for (int y = 0; y < this.layout.length; y++) {
                    char[] row = this.layout[y];
                    if (row == null) {
                        continue;
                    }
                    for (int x = 0; x < row.length; x++) {
                        char c = row[x];
                        if (c == MapLoader.ENEMY_SPAWN) {
                            enemies++;
                        } else if (c == MapLoader.BOSS_SPAWN) {
                            bosses++;
                        } else if (c == MapLoader.WATER) {
                            water++;
                        } else if (c == MapLoader.DESTRUCTIBLE || c == MapLoader.REINFORCED) {
                            crates++;
                        } else if (c == MapLoader.GATE_CLOSED || c == MapLoader.GATE_OPEN) {
                            gates++;
                        } else if (c == MapLoader.SWITCH) {
                            switches++;
                        }
                    }
                }
            }
            this.normalEnemyCount = enemies;
            this.bossCount = bosses;
            this.waterCount = water;
            this.crateCount = crates;
            this.gateCount = gates;
            this.switchCount = switches;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isDefaultMap() {
            return defaultMap;
        }

        public boolean hasLayout() {
            return layout != null && height > 0 && width > 0;
        }

        public char[][] getLayout() {
            return layout;
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        public int getNormalEnemyCount() {
            return normalEnemyCount;
        }

        public int getBossCount() {
            return bossCount;
        }

        public int getWaterCount() {
            return waterCount;
        }

        public int getCrateCount() {
            return crateCount;
        }

        public int getGateCount() {
            return gateCount;
        }

        public int getSwitchCount() {
            return switchCount;
        }
    }

    private final SpriteRenderer sprites;
    private final ScreenRenderer screens;
    private final ScreenEffects effects;
    private final AnimationState animation;
    private final Timer animationTimer;
    // Buffer offscreen 672x552 untuk filter palet 4 warna Game Boy saat mode retro aktif.
    private final BufferedImage retroBuffer;
    private Screen screen;
    // Snapshot terakhir yang digambar di layar GAME, PAUSE, NAME_INPUT, dan RESULT.
    private FrameSnapshot snapshot;
    // Pesan error yang tampil di bawah menu, atau null kalau tidak ada.
    private String errorMessage;
    private double errorRemainingSeconds;
    private List<HighScoreEntry> leaderboard;
    private List<String> leaderboardMapNames;
    private int leaderboardMapIndex;
    private Set<Achievement> unlockedAchievements;
    private int nameInputScore;
    private int nameInputSeconds;
    private char[] nameInputLetters;
    private int nameInputCursor;
    private Rank resultRank;
    private List<Achievement> roundAchievements;
    private int enemyPoints;
    private int bossPoints;
    private int lifeBonus;
    private int timerBonus;
    private boolean retroMode;
    private boolean muted;
    private String resultPrimaryMessage;
    private String resultDelayedMessage;
    private double resultElapsed;
    private boolean resultDelayedTriggered;
    private boolean rankStampTriggered;
    private int lastResultDisplayedSum;
    private double scoreTickElapsed;
    private Runnable scoreTickSound;
    private Runnable rankStampSound;
    // State salinan untuk layar Map Maker dan Pilih Map (B03), hanya diakses di EDT.
    private char[][] mapMakerLayout;
    private Map<Position, PowerUpType> mapMakerHiddenPowerUps;
    private String mapMakerStatus;
    private String mapMakerMessage;
    private double mapMakerMessageRemainingSeconds;
    private int mapMakerCursorX;
    private int mapMakerCursorY;
    private int mapMakerBrushIndex;
    private List<String> mapSelectionNames;
    private List<MapPreview> mapSelectionPreviews;
    private String mapSelectionMessage;
    private double mapSelectionMessageRemainingSeconds;
    private int mapSelectionIndex;
    private int menuCursor;
    private int pauseCursor;
    private int resultCursor;
    private boolean exitConfirmVisible;
    private int exitConfirmCursor;

    public GamePanel() {
        this.sprites = new SpriteRenderer();
        this.screens = new ScreenRenderer(sprites);
        this.effects = new ScreenEffects(sprites);
        this.animation = new AnimationState();
        this.retroBuffer = new BufferedImage(PANEL_WIDTH, PANEL_HEIGHT, BufferedImage.TYPE_INT_RGB);
        this.screen = Screen.MENU;
        this.snapshot = null;
        this.errorMessage = null;
        this.errorRemainingSeconds = 0.0;
        this.leaderboard = new ArrayList<>();
        this.leaderboardMapNames = new ArrayList<>();
        this.leaderboardMapIndex = 0;
        this.unlockedAchievements = new HashSet<>();
        this.nameInputLetters = new char[] {'A', 'A', 'A'};
        this.resultRank = Rank.C;
        this.roundAchievements = new ArrayList<>();
        this.retroMode = false;
        this.muted = false;
        this.resultPrimaryMessage = null;
        this.resultDelayedMessage = null;
        this.resultElapsed = 0.0;
        this.resultDelayedTriggered = false;
        this.rankStampTriggered = false;
        this.lastResultDisplayedSum = 0;
        this.scoreTickElapsed = SCORE_TICK_INTERVAL_SECONDS;
        this.scoreTickSound = null;
        this.rankStampSound = null;
        this.mapMakerLayout = null;
        this.mapMakerHiddenPowerUps = new HashMap<>();
        this.mapMakerStatus = "";
        this.mapMakerMessage = "";
        this.mapMakerMessageRemainingSeconds = 0.0;
        this.mapMakerCursorX = EDITOR_MIN_X;
        this.mapMakerCursorY = EDITOR_MIN_Y;
        this.mapMakerBrushIndex = 0;
        this.mapSelectionNames = new ArrayList<>();
        this.mapSelectionPreviews = new ArrayList<>();
        this.mapSelectionMessage = "";
        this.mapSelectionMessageRemainingSeconds = 0.0;
        this.mapSelectionIndex = 1;
        this.menuCursor = 0;
        this.pauseCursor = 0;
        this.resultCursor = 0;
        this.exitConfirmVisible = false;
        this.exitConfirmCursor = 0;
        this.animationTimer = new Timer(ANIMATION_DELAY_MILLIS, e -> onAnimationTick());
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setBackground(Palette.HUD_BACKGROUND);
        setFocusable(true);
        animationTimer.start();
    }

    /**
     * Satu detak timer animasi: majukan jam animasi, efek, dan timer pesan sementara, lalu gambar ulang.
     */
    private void onAnimationTick() {
        double dt = ANIMATION_DELAY_MILLIS / MILLIS_PER_SECOND;
        animation.update(dt, snapshot);
        effects.update(dt);
        updateTemporaryMessages(dt);
        if (screen == Screen.RESULT) {
            resultElapsed += dt;
            updateResultAnimation(dt);
            triggerResultPunchlineIfReady();
        }
        repaint();
    }

    /**
     * Memicu callback SFX SCORE_TICK selama rincian skor masih naik dan SFX RANK_STAMP + screen shake
     * tepat saat stempel Rank mulai membanting masuk.
     */
    private void updateResultAnimation(double dt) {
        int currentSum = ScreenRenderer.computeResultDisplayedSum(
                resultElapsed, enemyPoints, bossPoints, lifeBonus, timerBonus);
        scoreTickElapsed += dt;
        if (currentSum > lastResultDisplayedSum) {
            lastResultDisplayedSum = currentSum;
            if (scoreTickElapsed >= SCORE_TICK_INTERVAL_SECONDS) {
                scoreTickElapsed = 0.0;
                if (scoreTickSound != null) {
                    scoreTickSound.run();
                }
            }
        }
        double rankSlamStart = ScreenRenderer.computeResultRankSlamStart(
                enemyPoints, bossPoints, lifeBonus, timerBonus);
        if (!rankStampTriggered && resultElapsed >= rankSlamStart) {
            rankStampTriggered = true;
            effects.shake(ScreenEffects.RANK_STAMP_SHAKE_PIXELS, ScreenEffects.RANK_STAMP_SHAKE_SECONDS);
            if (rankStampSound != null) {
                rankStampSound.run();
            }
        }
    }

    /**
     * Melompat langsung ke kondisi akhir animasi layar hasil bila pemain mulai menavigasi tombol.
     */
    private void completeResultAnimation() {
        double finishedAt = ScreenRenderer.computeResultAnimationTotal(
                enemyPoints, bossPoints, lifeBonus, timerBonus) + 0.5;
        if (resultElapsed < finishedAt) {
            resultElapsed = finishedAt;
            lastResultDisplayedSum = enemyPoints + bossPoints + lifeBonus + timerBonus;
            rankStampTriggered = true;
        }
    }

    /**
     * Mengurangi sisa waktu pop-up error dan pesan sementara di semua layar GUI, lalu menghapusnya saat habis.
     */
    private void updateTemporaryMessages(double dt) {
        if (errorMessage != null && !errorMessage.isEmpty()) {
            errorRemainingSeconds -= dt;
            if (errorRemainingSeconds <= 0.0) {
                clearErrorMessage();
            }
        }
        if (mapSelectionMessage != null && !mapSelectionMessage.isEmpty()) {
            mapSelectionMessageRemainingSeconds -= dt;
            if (mapSelectionMessageRemainingSeconds <= 0.0) {
                clearMapSelectionMessage();
            }
        }
        if (mapMakerMessage != null && !mapMakerMessage.isEmpty()) {
            mapMakerMessageRemainingSeconds -= dt;
            if (mapMakerMessageRemainingSeconds <= 0.0) {
                clearMapMakerMessage();
            }
        }
    }

    private void clearErrorMessage() {
        this.errorMessage = null;
        this.errorRemainingSeconds = 0.0;
    }

    private void clearMapSelectionMessage() {
        this.mapSelectionMessage = "";
        this.mapSelectionMessageRemainingSeconds = 0.0;
    }

    private void clearMapMakerMessage() {
        this.mapMakerMessage = "";
        this.mapMakerMessageRemainingSeconds = 0.0;
    }

    private static float computeFadeAlpha(double remainingSeconds) {
        if (remainingSeconds <= 0.0) {
            return 0.0f;
        }
        if (remainingSeconds >= ERROR_FADE_SECONDS) {
            return 1.0f;
        }
        return (float) (remainingSeconds / ERROR_FADE_SECONDS);
    }

    /**
     * Memicu kilatan merah singkat dan goyangan layar ringan tepat sekali saat punchline "NANI?!" muncul.
     */
    private void triggerResultPunchlineIfReady() {
        if (resultDelayedTriggered
                || resultDelayedMessage == null
                || resultDelayedMessage.isEmpty()
                || resultElapsed < RESULT_DELAY_SECONDS) {
            return;
        }
        resultDelayedTriggered = true;
        effects.flash(Palette.DAMAGE_FLASH, ScreenEffects.NANI_FLASH_ALPHA, ScreenEffects.NANI_FLASH_SECONDS);
        effects.shake(ScreenEffects.NANI_SHAKE_PIXELS, ScreenEffects.NANI_SHAKE_SECONDS);
    }

    /**
     * Mengatur ukuran panel agar muat di ruang maxWidth x maxHeight (piksel layar).
     * Ukuran normal PANEL_WIDTH x PANEL_HEIGHT dipakai kalau muat. Kalau tidak (layar kecil atau skala Windows besar),
     * ukuran dikecilkan dengan rasio yang sama, dan paintComponent ikut mengecilkan gambar.
     */
    public void fitInside(int maxWidth, int maxHeight) {
        double scale = Math.min(1.0, Math.min(maxWidth / (double) PANEL_WIDTH, maxHeight / (double) PANEL_HEIGHT));
        setPreferredSize(new Dimension((int) (PANEL_WIDTH * scale), (int) (PANEL_HEIGHT * scale)));
    }

    /**
     * Menghentikan timer animasi. Wajib dipanggil sebelum window ditutup, karena timer yang masih jalan membuat
     * thread Swing tetap hidup dan program tidak bisa keluar.
     */
    public void stopAnimation() {
        animationTimer.stop();
    }

    public void showMenu() {
        this.exitConfirmVisible = false;
        this.exitConfirmCursor = 0;
        changeScreen(Screen.MENU);
    }

    /**
     * Menampilkan modal konfirmasi keluar di atas Menu Utama (0 = Batal, 1 = Keluar). Dipanggil di EDT.
     */
    public void showExitConfirm(int selectedIndex) {
        int clamped = Math.max(0, Math.min(ScreenRenderer.EXIT_CONFIRM_OPTION_COUNT - 1, selectedIndex));
        this.exitConfirmCursor = clamped;
        this.exitConfirmVisible = true;
        clearErrorMessage();
        if (screen != Screen.MENU) {
            changeScreen(Screen.MENU);
            this.exitConfirmVisible = true;
        } else {
            repaint();
        }
    }

    public void showHowToPlay() {
        changeScreen(Screen.HOW_TO_PLAY);
    }

    public void showLeaderboard() {
        changeScreen(Screen.LEADERBOARD);
    }

    public void showAchievements() {
        changeScreen(Screen.ACHIEVEMENTS);
    }

    public void setMenuCursor(int index) {
        int clamped = Math.max(0, Math.min(ScreenRenderer.MAIN_MENU_COUNT - 1, index));
        this.menuCursor = clamped;
        if (screen == Screen.MENU) {
            clearErrorMessage();
            repaint();
        }
    }

    public void setPauseCursor(int index) {
        int clamped = Math.max(0, Math.min(ScreenRenderer.PAUSE_MENU_COUNT - 1, index));
        this.pauseCursor = clamped;
        if (screen == Screen.PAUSE) {
            clearErrorMessage();
            repaint();
        }
    }

    public void setResultCursor(int index) {
        int clamped = Math.max(0, Math.min(ScreenRenderer.RESULT_MENU_COUNT - 1, index));
        this.resultCursor = clamped;
        if (screen == Screen.RESULT) {
            completeResultAnimation();
            clearErrorMessage();
            repaint();
        }
    }

    /**
     * Mendaftarkan callback SFX untuk layar hasil (tick angka skor dan bantingan stempel Rank). Dipanggil di EDT.
     */
    public void setResultSounds(Runnable scoreTickSound, Runnable rankStampSound) {
        this.scoreTickSound = scoreTickSound;
        this.rankStampSound = rankStampSound;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        repaint();
    }

    /**
     * Menampilkan layar Map Maker (B03) dari salinan layout dan hidden power-up. Dipanggil di EDT.
     * Kursor dan kuas direset ke awal hanya saat baru masuk dari layar lain agar posisi tetap terjaga saat mengedit.
     */
    public void showMapMaker(char[][] layout, Map<Position, PowerUpType> hiddenPowerUps,
            String status, String message) {
        boolean entering = (screen != Screen.MAP_MAKER);
        this.mapMakerLayout = copyLayout(layout);
        this.mapMakerHiddenPowerUps = (hiddenPowerUps == null)
                ? new HashMap<>() : new HashMap<>(hiddenPowerUps);
        this.mapMakerStatus = (status == null) ? "" : status;
        if (message == null || message.trim().isEmpty()) {
            clearMapMakerMessage();
        } else {
            this.mapMakerMessage = message;
            this.mapMakerMessageRemainingSeconds = message.contains("\n")
                    ? MAP_MAKER_MULTILINE_MESSAGE_SECONDS
                    : MAP_MAKER_MESSAGE_SECONDS;
        }
        if (entering) {
            this.mapMakerCursorX = EDITOR_MIN_X;
            this.mapMakerCursorY = EDITOR_MIN_Y;
            this.mapMakerBrushIndex = 0;
        }
        changeScreen(Screen.MAP_MAKER);
    }

    /**
     * Menampilkan layar pemilihan map (B03) dari salinan daftar nama map tanpa pratinjau.
     */
    public void showMapSelection(List<String> mapNames, String message) {
        showMapSelection(mapNames, null, message);
    }

    /**
     * Menampilkan layar pemilihan map 2-panel (B03) beserta data pratinjau map yang sudah di-cache. Dipanggil di EDT.
     * Pilihan tersorot mulai dari 1 (Blue Resort) saat baru masuk layar ini.
     */
    public void showMapSelection(List<String> mapNames, List<MapPreview> previews, String message) {
        boolean entering = (screen != Screen.MAP_SELECTION);
        this.mapSelectionNames = (mapNames == null) ? new ArrayList<>() : new ArrayList<>(mapNames);
        this.mapSelectionPreviews = (previews == null) ? new ArrayList<>() : new ArrayList<>(previews);
        if (message == null || message.trim().isEmpty()) {
            clearMapSelectionMessage();
        } else {
            this.mapSelectionMessage = message;
            this.mapSelectionMessageRemainingSeconds = ERROR_DISPLAY_SECONDS;
        }
        if (entering) {
            this.mapSelectionIndex = this.mapSelectionNames.isEmpty() ? 0 : 1;
        } else if (this.mapSelectionIndex > this.mapSelectionNames.size()) {
            this.mapSelectionIndex = this.mapSelectionNames.isEmpty() ? 0 : 1;
        }
        changeScreen(Screen.MAP_SELECTION);
    }

    public boolean isMapMakerScreen() {
        return screen == Screen.MAP_MAKER;
    }

    public boolean isMapSelectionScreen() {
        return screen == Screen.MAP_SELECTION;
    }

    /**
     * Menggeser kursor grid Map Maker di area dalam yang bisa diedit (x = 1..12, y = 1..8). Dipanggil di EDT.
     * Mengembalikan true jika koordinat kursor benar-benar berubah.
     */
    public boolean moveMapMakerCursor(int dx, int dy) {
        int nextX = Math.max(EDITOR_MIN_X, Math.min(EDITOR_MAX_X, mapMakerCursorX + dx));
        int nextY = Math.max(EDITOR_MIN_Y, Math.min(EDITOR_MAX_Y, mapMakerCursorY + dy));
        boolean moved = (nextX != mapMakerCursorX || nextY != mapMakerCursorY);
        boolean clearedMessage = !mapMakerMessage.isEmpty();
        clearMapMakerMessage();
        if (moved || clearedMessage) {
            mapMakerCursorX = nextX;
            mapMakerCursorY = nextY;
            repaint();
        }
        return moved;
    }

    /**
     * Memutar indeks kuas simbol legenda Map Maker maju atau mundur secara melingkar. Dipanggil di EDT.
     */
    public void cycleMapMakerBrush(int delta) {
        int count = ScreenRenderer.EDITOR_BRUSH_COUNT;
        int next = ((mapMakerBrushIndex + delta) % count + count) % count;
        mapMakerBrushIndex = next;
        clearMapMakerMessage();
        repaint();
    }

    public int getMapMakerCursorX() {
        return mapMakerCursorX;
    }

    public int getMapMakerCursorY() {
        return mapMakerCursorY;
    }

    public char getMapMakerBrushSymbol() {
        return ScreenRenderer.getEditorBrushSymbol(mapMakerBrushIndex);
    }

    public PowerUpType getMapMakerHiddenPowerUpAtCursor() {
        return mapMakerHiddenPowerUps.get(new Position(mapMakerCursorX, mapMakerCursorY));
    }

    /**
     * Memindah sorotan daftar map mengikuti urutan tampilan: 1..N lalu 0 (Kembali ke menu), melingkar. Dipanggil di EDT.
     * Mengembalikan true jika indeks pilihan benar-benar berubah.
     */
    public boolean moveMapSelection(int delta) {
        clearMapSelectionMessage();
        int count = mapSelectionNames.size();
        if (count == 0) {
            mapSelectionIndex = 0;
            repaint();
            return false;
        }
        int previous = mapSelectionIndex;
        int total = count + 1;
        int order = (mapSelectionIndex == 0) ? count : (mapSelectionIndex - 1);
        int nextOrder = ((order + delta) % total + total) % total;
        mapSelectionIndex = (nextOrder == count) ? 0 : (nextOrder + 1);
        repaint();
        return mapSelectionIndex != previous;
    }

    public int getMapSelectionIndex() {
        return mapSelectionIndex;
    }

    public int getMapSelectionCount() {
        return mapSelectionNames.size();
    }

    private static char[][] copyLayout(char[][] layout) {
        if (layout == null) {
            return null;
        }
        char[][] copy = new char[layout.length][];
        for (int y = 0; y < layout.length; y++) {
            copy[y] = (layout[y] == null) ? null : layout[y].clone();
        }
        return copy;
    }

    /**
     * Menampilkan frame game terbaru. Dipanggil sekitar 20 kali per detik oleh render-loop (lewat invokeLater).
     * Kalau sebelumnya bukan layar game, berarti ronde baru dimulai, jadi ingatan animasi dikosongkan dulu.
     */
    public void showGame(FrameSnapshot frame) {
        boolean newRound = screen != Screen.GAME && screen != Screen.PAUSE;
        if (newRound) {
            animation.reset();
        }
        boolean wasTsunamiActive = !newRound && snapshot != null && snapshot.isTsunamiActive();
        animation.observe(frame, effects);
        if (frame != null && frame.isTsunamiActive() && !wasTsunamiActive) {
            effects.triggerTsunamiImpact();
        }
        this.snapshot = frame;
        changeScreen(Screen.GAME);
    }

    public void showPause() {
        if (screen != Screen.PAUSE) {
            this.pauseCursor = 0;
        }
        changeScreen(Screen.PAUSE);
    }

    public void showResult(FrameSnapshot frame) {
        animation.observe(frame, effects);
        effects.clearBigText();
        this.snapshot = frame;
        this.resultElapsed = 0.0;
        this.resultDelayedTriggered = false;
        this.rankStampTriggered = false;
        this.lastResultDisplayedSum = 0;
        this.scoreTickElapsed = SCORE_TICK_INTERVAL_SECONDS;
        this.resultCursor = 0;
        changeScreen(Screen.RESULT);
    }

    /**
     * Pesan error tampil di layar yang sedang aktif tanpa mengganti layarnya, lalu otomatis memudar dan hilang
     * setelah ERROR_DISPLAY_SECONDS detik, atau langsung hilang saat layar berganti / kursor digerakkan.
     */
    public void showError(String message) {
        if (message == null || message.trim().isEmpty()) {
            clearErrorMessage();
        } else {
            this.errorMessage = message;
            this.errorRemainingSeconds = ERROR_DISPLAY_SECONDS;
        }
        repaint();
    }

    public void setLeaderboard(List<HighScoreEntry> entries) {
        this.leaderboard = (entries == null) ? new ArrayList<>() : new ArrayList<>(entries);
        if (screen == Screen.LEADERBOARD) {
            repaint();
        }
    }

    /**
     * Memperbarui daftar map, indeks map aktif, dan entri Top 5 pada layar Leaderboard per map.
     */
    public void setLeaderboardView(List<String> mapNames, int selectedMapIndex, List<HighScoreEntry> entries) {
        this.leaderboardMapNames = (mapNames == null) ? new ArrayList<>() : new ArrayList<>(mapNames);
        int maxIndex = Math.max(0, this.leaderboardMapNames.size() - 1);
        this.leaderboardMapIndex = Math.max(0, Math.min(maxIndex, selectedMapIndex));
        this.leaderboard = (entries == null) ? new ArrayList<>() : new ArrayList<>(entries);
        if (screen == Screen.LEADERBOARD) {
            repaint();
        }
    }

    public void setUnlockedAchievements(Set<Achievement> unlocked) {
        this.unlockedAchievements = (unlocked == null) ? new HashSet<>() : new HashSet<>(unlocked);
        if (screen == Screen.ACHIEVEMENTS) {
            repaint();
        }
    }

    public void showAchievementToast(Achievement achievement) {
        effects.enqueueToast(achievement);
        repaint();
    }

    public void showNameInput(int score, int remainingSeconds, char[] letters, int cursorIndex) {
        this.nameInputScore = score;
        this.nameInputSeconds = remainingSeconds;
        this.nameInputLetters = (letters == null) ? new char[0] : letters.clone();
        this.nameInputCursor = cursorIndex;
        changeScreen(Screen.NAME_INPUT);
    }

    public void setResultSummary(Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus) {
        this.resultRank = (rank != null) ? rank : Rank.C;
        this.roundAchievements = (roundAchievements == null)
                ? new ArrayList<>() : new ArrayList<>(roundAchievements);
        this.enemyPoints = enemyPoints;
        this.bossPoints = bossPoints;
        this.lifeBonus = lifeBonus;
        this.timerBonus = timerBonus;
    }

    public void setRetroMode(boolean enabled) {
        this.retroMode = enabled;
        setBackground(enabled ? Palette.RETRO_DARKEST : Palette.HUD_BACKGROUND);
        repaint();
    }

    public void showBannerText(String text, boolean bigShake) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (screen == Screen.MENU) {
            clearErrorMessage();
        }
        effects.showBannerText(text, bigShake ? Palette.LOGO_TOP : Palette.HUD_ACCENT);
        if (bigShake) {
            effects.shake(ScreenEffects.BIG_SHAKE_PIXELS, ScreenEffects.BIG_SHAKE_SECONDS);
        }
        repaint();
    }

    public void setResultMessage(String primaryMessage, String delayedMessage) {
        this.resultPrimaryMessage = primaryMessage;
        this.resultDelayedMessage = delayedMessage;
        this.resultDelayedTriggered = false;
    }

    /**
     * Mengganti layar. Pergantian ke layar lain memakai fade dari hitam, kecuali buka-tutup pause supaya
     * pemain tidak kehilangan pandangan ke map.
     */
    private void changeScreen(Screen next) {
        boolean pauseToggle = (screen == Screen.GAME && next == Screen.PAUSE)
                || (screen == Screen.PAUSE && next == Screen.GAME);
        if (next != screen && !pauseToggle) {
            effects.startFade();
        }
        if (next != screen) {
            clearErrorMessage();
        }
        if (next != Screen.MENU) {
            this.exitConfirmVisible = false;
        }
        this.screen = next;
        repaint();
    }

    /**
     * Menggambar layar aktif. Graphics disalin dulu supaya pengaturan (warna, stroke) tidak bocor ke komponen lain.
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            applyRenderingHints(g2);
            fitToPanel(g2);
            if (retroMode) {
                renderRetroFrame(g2);
            } else {
                drawScreen(g2);
                effects.drawOverlay(g2, PANEL_WIDTH, PANEL_HEIGHT);
            }
        } finally {
            g2.dispose();
        }
    }

    /**
     * Menggambar seluruh layar ke buffer offscreen, memetakan setiap piksel ke 4 warna retro Game Boy
     * berdasarkan kecerahannya, lalu menampilkannya ke kanvas utama.
     */
    private void renderRetroFrame(Graphics2D target) {
        Graphics2D bufferG = retroBuffer.createGraphics();
        try {
            applyRenderingHints(bufferG);
            drawScreen(bufferG);
            effects.drawOverlay(bufferG, PANEL_WIDTH, PANEL_HEIGHT);
        } finally {
            bufferG.dispose();
        }
        int[] pixels = ((DataBufferInt) retroBuffer.getRaster().getDataBuffer()).getData();
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = Palette.toRetroRgb(pixels[i]);
        }
        target.drawImage(retroBuffer, 0, 0, null);
    }

    /**
     * Nearest neighbor menjaga piksel sprite tetap kotak tajam saat diperbesar 3x (gaya pixel art).
     * Antialiasing dipakai untuk bentuk bulat dan teks supaya tidak bergerigi.
     */
    private void applyRenderingHints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
    }

    /**
     * Semua gambar dibuat dalam ukuran tetap PANEL_WIDTH x PANEL_HEIGHT. Kalau ukuran panel sebenarnya berbeda,
     * gambar di-scale dengan rasio yang sama dan diletakkan di tengah, jadi seluruh map selalu tampil utuh.
     */
    private void fitToPanel(Graphics2D g2) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        double scale = Math.min(getWidth() / (double) PANEL_WIDTH, getHeight() / (double) PANEL_HEIGHT);
        double offsetX = (getWidth() - PANEL_WIDTH * scale) / 2.0;
        double offsetY = (getHeight() - PANEL_HEIGHT * scale) / 2.0;
        g2.translate(offsetX, offsetY);
        g2.scale(scale, scale);
    }

    private void drawScreen(Graphics2D g2) {
        double time = animation.getTime();
        float errorAlpha = computeFadeAlpha(errorRemainingSeconds);
        switch (screen) {
            case MENU:
                screens.drawMenu(g2, PANEL_WIDTH, PANEL_HEIGHT, errorMessage, errorAlpha, menuCursor, muted, time);
                if (exitConfirmVisible) {
                    screens.drawExitConfirmOverlay(g2, PANEL_WIDTH, PANEL_HEIGHT, exitConfirmCursor, time);
                }
                break;
            case HOW_TO_PLAY:
                screens.drawHowToPlay(g2, PANEL_WIDTH, PANEL_HEIGHT, time);
                break;
            case LEADERBOARD:
                screens.drawLeaderboard(g2, PANEL_WIDTH, PANEL_HEIGHT,
                        leaderboardMapNames, leaderboardMapIndex, leaderboard, time);
                break;
            case ACHIEVEMENTS:
                screens.drawAchievements(g2, PANEL_WIDTH, PANEL_HEIGHT, unlockedAchievements, time);
                break;
            case MAP_MAKER:
                screens.drawMapMaker(g2, PANEL_WIDTH, PANEL_HEIGHT,
                        mapMakerLayout, mapMakerHiddenPowerUps, mapMakerStatus, mapMakerMessage,
                        computeFadeAlpha(mapMakerMessageRemainingSeconds),
                        mapMakerCursorX, mapMakerCursorY, mapMakerBrushIndex, time);
                break;
            case MAP_SELECTION:
                screens.drawMapSelection(g2, PANEL_WIDTH, PANEL_HEIGHT,
                        mapSelectionNames, mapSelectionPreviews, mapSelectionMessage,
                        computeFadeAlpha(mapSelectionMessageRemainingSeconds), mapSelectionIndex, time);
                break;
            case GAME:
                drawGame(g2);
                break;
            case PAUSE:
                drawGame(g2);
                screens.drawPauseOverlay(g2, PANEL_WIDTH, PANEL_HEIGHT, errorMessage, errorAlpha, pauseCursor, time);
                break;
            case NAME_INPUT:
                drawGame(g2);
                screens.drawNameInput(g2, PANEL_WIDTH, PANEL_HEIGHT,
                        nameInputScore, nameInputSeconds, nameInputLetters, nameInputCursor, time);
                break;
            case RESULT:
                drawGame(g2);
                if (snapshot != null) {
                    boolean showDelayed = resultElapsed >= RESULT_DELAY_SECONDS
                            && resultDelayedMessage != null && !resultDelayedMessage.isEmpty();
                    String delayed = showDelayed ? resultDelayedMessage : null;
                    double delayedElapsed = showDelayed ? (resultElapsed - RESULT_DELAY_SECONDS) : 0.0;
                    screens.drawResult(g2, snapshot, PANEL_WIDTH, PANEL_HEIGHT, errorMessage, errorAlpha,
                            resultRank, roundAchievements, enemyPoints, bossPoints, lifeBonus, timerBonus,
                            time, resultElapsed, resultPrimaryMessage, delayed, delayedElapsed,
                            effects.getShakeX(), effects.getShakeY(), resultCursor);
                }
                break;
            default:
                break;
        }
    }

    /**
     * HUD digambar diam, sedangkan map ikut layar goyang. Dengan begitu angka nyawa dan timer tetap mudah dibaca.
     */
    private void drawGame(Graphics2D g2) {
        if (snapshot == null) {
            return;
        }
        Graphics2D mapGraphics = (Graphics2D) g2.create();
        try {
            mapGraphics.clipRect(0, ScreenRenderer.HUD_HEIGHT, PANEL_WIDTH, PANEL_HEIGHT - ScreenRenderer.HUD_HEIGHT);
            mapGraphics.translate(effects.getShakeX(), effects.getShakeY());
            drawMap(mapGraphics);
        } finally {
            mapGraphics.dispose();
        }
        screens.drawHud(g2, snapshot, PANEL_WIDTH, animation, muted);
    }

    /**
     * Urutan menggambar (yang belakang menimpa yang depan): tile, exit, power-up, block, area serangan boss,
     * ledakan, bomb, warning, gelembung, enemy, boss, lalu player. Bahaya digambar di bawah makhluk supaya
     * posisi player selalu terlihat.
     */
    private void drawMap(Graphics2D g2) {
        double time = animation.getTime();
        drawTiles(g2, time);
        Position exit = snapshot.getExit();
        if (exit != null) {
            sprites.drawExit(g2, pixelX(exit), pixelY(exit), snapshot.isExitOpen(), time);
        }
        for (FrameSnapshot.Cell cell : snapshot.getPowerUps()) {
            Position p = cell.getPosition();
            sprites.drawPowerUp(g2, cell.getSymbol(), pixelX(p), pixelY(p), time, seed(p));
        }
        for (FrameSnapshot.Cell cell : snapshot.getBlocks()) {
            sprites.drawBlock(g2, cell.getSymbol(), pixelX(cell.getPosition()), pixelY(cell.getPosition()));
        }
        if (snapshot.isTsunamiActive()) {
            drawTsunamiTiles(g2, time);
        } else {
            for (Position p : snapshot.getAttackTiles()) {
                sprites.drawAttack(g2, snapshot.getAttackStyle(), pixelX(p), pixelY(p), time);
            }
        }
        for (FrameSnapshot.Cell cell : snapshot.getExplosionTiles()) {
            sprites.drawExplosion(g2, cell, pixelX(cell.getPosition()), pixelY(cell.getPosition()));
        }
        for (FrameSnapshot.Cell cell : snapshot.getBombs()) {
            Position p = cell.getPosition();
            sprites.drawBomb(g2, cell.getSymbol(), cell.getValue(), pixelX(p), pixelY(p), time);
        }
        for (Position p : snapshot.getWarningTiles()) {
            sprites.drawWarning(g2, pixelX(p), pixelY(p), time);
        }
        for (Position p : snapshot.getBubbleTiles()) {
            sprites.drawBubble(g2, pixelX(p), pixelY(p), time);
        }
        for (FrameSnapshot.Cell cell : snapshot.getEnemies()) {
            Position p = cell.getPosition();
            sprites.drawEnemy(g2, cell.getSymbol(), pixelX(p), pixelY(p), time, seed(p));
        }
        FrameSnapshot.BossInfo boss = snapshot.getBoss();
        if (boss != null) {
            sprites.drawBoss(g2, boss, pixelX(boss.getPosition()), pixelY(boss.getPosition()), animation);
        }
        for (FrameSnapshot.PlayerInfo player : snapshot.getPlayers()) {
            if (player.isAlive()) {
                sprites.drawPlayer(g2, player, pixelX(player.getPosition()), pixelY(player.getPosition()), animation);
            }
        }
    }

    /**
     * Menggambar seluruh jalur Tsunami dengan mengetahui tepi luar baris/kolom agar highlight cyan dan
     * percikan buih hanya muncul di pinggir luar jalur (termasuk saat fase 2 memakai 2 jalur berdampingan).
     */
    private void drawTsunamiTiles(Graphics2D g2, double time) {
        List<Position> tiles = snapshot.getAttackTiles();
        Set<Position> occupied = new HashSet<>(tiles);
        boolean horizontal = snapshot.isTsunamiHorizontal();
        for (Position p : tiles) {
            boolean edgeStart;
            boolean edgeEnd;
            if (horizontal) {
                edgeStart = !occupied.contains(new Position(p.getX(), p.getY() - 1));
                edgeEnd = !occupied.contains(new Position(p.getX(), p.getY() + 1));
            } else {
                edgeStart = !occupied.contains(new Position(p.getX() - 1, p.getY()));
                edgeEnd = !occupied.contains(new Position(p.getX() + 1, p.getY()));
            }
            sprites.drawTsunami(g2, pixelX(p), pixelY(p), p.getX(), p.getY(),
                    horizontal, edgeStart, edgeEnd, time);
        }
    }

    /**
     * Menggambar tile dasar sesuai simbolnya: air, Switch, Gate, atau lantai pasir.
     */
    private void drawTiles(Graphics2D g2, double time) {
        for (int y = 0; y < snapshot.getHeight(); y++) {
            for (int x = 0; x < snapshot.getWidth(); x++) {
                int px = x * SpriteRenderer.TILE_SIZE;
                int py = ScreenRenderer.HUD_HEIGHT + y * SpriteRenderer.TILE_SIZE;
                char symbol = snapshot.getTile(x, y);
                switch (symbol) {
                    case MapLoader.WATER:
                        sprites.drawWater(g2, px, py, y, time);
                        break;
                    case MapLoader.SWITCH:
                        sprites.drawSwitch(g2, px, py, animation.isSwitchGlowing(), time);
                        break;
                    case MapLoader.GATE_CLOSED:
                    case MapLoader.GATE_OPEN:
                        sprites.drawGate(g2, px, py, symbol, snapshot.isPendingClose(x, y));
                        break;
                    default:
                        sprites.drawFloor(g2, px, py, (x + y) % 2 == 1);
                        break;
                }
            }
        }
    }

    // Angka tetap per posisi, supaya animasi tiap objek tidak bergerak serempak.
    private int seed(Position p) {
        return p.getX() * 7 + p.getY() * 13;
    }

    // Mengubah kolom map (x) menjadi piksel.
    private int pixelX(Position p) {
        return p.getX() * SpriteRenderer.TILE_SIZE;
    }

    // Mengubah baris map (y) menjadi piksel. Map digambar di bawah HUD.
    private int pixelY(Position p) {
        return ScreenRenderer.HUD_HEIGHT + p.getY() * SpriteRenderer.TILE_SIZE;
    }
}
