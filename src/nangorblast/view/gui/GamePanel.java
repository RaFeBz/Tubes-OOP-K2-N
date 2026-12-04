package nangorblast.view.gui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.JPanel;
import javax.swing.Timer;

import nangorblast.bonus.Achievement;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Rank;
import nangorblast.core.Position;
import nangorblast.map.MapLoader;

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
    public static final int PANEL_WIDTH = MAP_COLUMNS * SpriteRenderer.TILE_SIZE;
    public static final int PANEL_HEIGHT = ScreenRenderer.HUD_HEIGHT + MAP_ROWS * SpriteRenderer.TILE_SIZE;
    // Jeda timer animasi (milidetik), sekitar 30 frame per detik.
    public static final int ANIMATION_DELAY_MILLIS = 33;
    public static final double MILLIS_PER_SECOND = 1000.0;
    // Jeda kemunculan teks lanjutan "NANI?!" di layar LOSE (detik).
    public static final double RESULT_DELAY_SECONDS = 1.0;

    /**
     * Layar yang sedang ditampilkan panel.
     */
    private enum Screen {
        MENU,
        HOW_TO_PLAY,
        GAME,
        PAUSE,
        NAME_INPUT,
        RESULT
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
    private List<HighScoreEntry> leaderboard;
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
    private String resultPrimaryMessage;
    private String resultDelayedMessage;
    private double resultElapsed;
    private boolean resultDelayedTriggered;

    public GamePanel() {
        this.sprites = new SpriteRenderer();
        this.screens = new ScreenRenderer(sprites);
        this.effects = new ScreenEffects(sprites);
        this.animation = new AnimationState();
        this.retroBuffer = new BufferedImage(PANEL_WIDTH, PANEL_HEIGHT, BufferedImage.TYPE_INT_RGB);
        this.screen = Screen.MENU;
        this.snapshot = null;
        this.errorMessage = null;
        this.leaderboard = new ArrayList<>();
        this.unlockedAchievements = new HashSet<>();
        this.nameInputLetters = new char[] {'A', 'A', 'A'};
        this.resultRank = Rank.C;
        this.roundAchievements = new ArrayList<>();
        this.retroMode = false;
        this.resultPrimaryMessage = null;
        this.resultDelayedMessage = null;
        this.resultElapsed = 0.0;
        this.resultDelayedTriggered = false;
        this.animationTimer = new Timer(ANIMATION_DELAY_MILLIS, e -> onAnimationTick());
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setBackground(Palette.HUD_BACKGROUND);
        setFocusable(true);
        animationTimer.start();
    }

    /**
     * Satu detak timer animasi: majukan jam animasi dan efek, lalu gambar ulang.
     */
    private void onAnimationTick() {
        double dt = ANIMATION_DELAY_MILLIS / MILLIS_PER_SECOND;
        animation.update(dt, snapshot);
        effects.update(dt);
        if (screen == Screen.RESULT) {
            resultElapsed += dt;
            triggerResultPunchlineIfReady();
        }
        repaint();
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
        changeScreen(Screen.MENU);
    }

    public void showHowToPlay() {
        changeScreen(Screen.HOW_TO_PLAY);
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
        changeScreen(Screen.PAUSE);
    }

    public void showResult(FrameSnapshot frame) {
        animation.observe(frame, effects);
        effects.clearBigText();
        this.snapshot = frame;
        this.resultElapsed = 0.0;
        this.resultDelayedTriggered = false;
        changeScreen(Screen.RESULT);
    }

    /**
     * Pesan error tampil di layar yang sedang aktif tanpa mengganti layarnya. Hilang saat layar berganti.
     */
    public void showError(String message) {
        this.errorMessage = message;
        repaint();
    }

    public void setLeaderboard(List<HighScoreEntry> entries) {
        this.leaderboard = (entries == null) ? new ArrayList<>() : new ArrayList<>(entries);
        if (screen == Screen.MENU) {
            repaint();
        }
    }

    public void setUnlockedAchievements(Set<Achievement> unlocked) {
        this.unlockedAchievements = (unlocked == null) ? new HashSet<>() : new HashSet<>(unlocked);
        if (screen == Screen.HOW_TO_PLAY) {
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
            this.errorMessage = null;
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
            this.errorMessage = null;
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
        switch (screen) {
            case MENU:
                screens.drawMenu(g2, PANEL_WIDTH, PANEL_HEIGHT, errorMessage, time, leaderboard);
                break;
            case HOW_TO_PLAY:
                screens.drawHowToPlay(g2, PANEL_WIDTH, PANEL_HEIGHT, time, unlockedAchievements);
                break;
            case GAME:
                drawGame(g2);
                break;
            case PAUSE:
                drawGame(g2);
                screens.drawPauseOverlay(g2, PANEL_WIDTH, PANEL_HEIGHT, errorMessage);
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
                    screens.drawResult(g2, snapshot, PANEL_WIDTH, PANEL_HEIGHT, errorMessage,
                            resultRank, roundAchievements, enemyPoints, bossPoints, lifeBonus, timerBonus,
                            time, resultPrimaryMessage, delayed, delayedElapsed,
                            effects.getShakeX(), effects.getShakeY());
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
        screens.drawHud(g2, snapshot, PANEL_WIDTH, animation);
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
