package nangorblast.view.gui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JPanel;

import nangorblast.core.Position;

/**
 * Kanvas GUI (B01). Menyimpan layar yang sedang tampil dan snapshot terakhir, lalu menggambarnya di paintComponent.
 * Semua method di class ini hanya boleh dipanggil dari thread Swing (EDT). SwingView memastikannya lewat
 * SwingUtilities.invokeLater, jadi atribut di sini tidak perlu synchronized.
 */
public class GamePanel extends JPanel {

    public static final int MAP_COLUMNS = 14;
    public static final int MAP_ROWS = 10;
    public static final int PANEL_WIDTH = MAP_COLUMNS * SpriteRenderer.TILE_SIZE;
    public static final int PANEL_HEIGHT = ScreenRenderer.HUD_HEIGHT + MAP_ROWS * SpriteRenderer.TILE_SIZE;

    /**
     * Layar yang sedang ditampilkan panel.
     */
    private enum Screen {
        MENU,
        HOW_TO_PLAY,
        GAME,
        PAUSE,
        RESULT
    }

    private final SpriteRenderer sprites;
    private final ScreenRenderer screens;
    private Screen screen;
    // Snapshot terakhir yang digambar di layar GAME, PAUSE, dan RESULT.
    private FrameSnapshot snapshot;
    // Pesan error yang tampil di bawah menu, atau null kalau tidak ada.
    private String errorMessage;

    public GamePanel() {
        this.sprites = new SpriteRenderer();
        this.screens = new ScreenRenderer(sprites);
        this.screen = Screen.MENU;
        this.snapshot = null;
        this.errorMessage = null;
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setBackground(Palette.HUD_BACKGROUND);
        setFocusable(true);
    }

    public void showMenu() {
        changeScreen(Screen.MENU);
    }

    public void showHowToPlay() {
        changeScreen(Screen.HOW_TO_PLAY);
    }

    /**
     * Menampilkan frame game terbaru. Dipanggil sekitar 20 kali per detik oleh render-loop (lewat invokeLater).
     */
    public void showGame(FrameSnapshot frame) {
        this.snapshot = frame;
        changeScreen(Screen.GAME);
    }

    public void showPause() {
        changeScreen(Screen.PAUSE);
    }

    public void showResult(FrameSnapshot frame) {
        this.snapshot = frame;
        changeScreen(Screen.RESULT);
    }

    /**
     * Pesan error tampil di layar yang sedang aktif tanpa mengganti layarnya. Hilang saat layar berganti.
     */
    public void showError(String message) {
        this.errorMessage = message;
        repaint();
    }

    private void changeScreen(Screen next) {
        this.screen = next;
        this.errorMessage = null;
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
            drawScreen(g2);
        } finally {
            g2.dispose();
        }
    }

    /**
     * Nearest neighbor menjaga piksel tetap tajam saat gambar di-scale (gaya pixel art).
     * Antialiasing tetap dipakai untuk bentuk dan teks supaya lingkaran tidak bergerigi.
     */
    private void applyRenderingHints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private void drawScreen(Graphics2D g2) {
        switch (screen) {
            case MENU:
                screens.drawMenu(g2, PANEL_WIDTH, PANEL_HEIGHT, errorMessage);
                break;
            case HOW_TO_PLAY:
                screens.drawHowToPlay(g2, PANEL_WIDTH, PANEL_HEIGHT);
                break;
            case GAME:
                drawGame(g2);
                break;
            case PAUSE:
                drawGame(g2);
                screens.drawPauseOverlay(g2, PANEL_WIDTH, PANEL_HEIGHT, errorMessage);
                break;
            case RESULT:
                drawGame(g2);
                if (snapshot != null) {
                    screens.drawResult(g2, snapshot, PANEL_WIDTH, PANEL_HEIGHT, errorMessage);
                }
                break;
            default:
                break;
        }
    }

    private void drawGame(Graphics2D g2) {
        if (snapshot == null) {
            return;
        }
        screens.drawHud(g2, snapshot, PANEL_WIDTH);
        drawMap(g2);
    }

    /**
     * Urutan menggambar sama dengan CliView (yang belakang menimpa yang depan): tile, exit, power-up, block, bomb,
     * explosion, warning boss, gelembung, enemy, boss, lalu player.
     */
    private void drawMap(Graphics2D g2) {
        drawTiles(g2);
        Position exit = snapshot.getExit();
        if (exit != null) {
            sprites.drawExit(g2, pixelX(exit), pixelY(exit));
        }
        for (FrameSnapshot.Cell cell : snapshot.getPowerUps()) {
            sprites.drawPowerUp(g2, cell.getSymbol(), pixelX(cell.getPosition()), pixelY(cell.getPosition()));
        }
        for (FrameSnapshot.Cell cell : snapshot.getBlocks()) {
            sprites.drawBlock(g2, cell.getSymbol(), pixelX(cell.getPosition()), pixelY(cell.getPosition()));
        }
        for (FrameSnapshot.Cell cell : snapshot.getBombs()) {
            sprites.drawBomb(g2, cell.getSymbol(), pixelX(cell.getPosition()), pixelY(cell.getPosition()));
        }
        for (Position p : snapshot.getExplosionTiles()) {
            sprites.drawExplosion(g2, pixelX(p), pixelY(p));
        }
        for (Position p : snapshot.getWarningTiles()) {
            sprites.drawWarning(g2, pixelX(p), pixelY(p));
        }
        for (Position p : snapshot.getBubbleTiles()) {
            sprites.drawBubble(g2, pixelX(p), pixelY(p));
        }
        for (FrameSnapshot.Cell cell : snapshot.getEnemies()) {
            sprites.drawEnemy(g2, cell.getSymbol(), pixelX(cell.getPosition()), pixelY(cell.getPosition()));
        }
        FrameSnapshot.BossInfo boss = snapshot.getBoss();
        if (boss != null) {
            sprites.drawBoss(g2, boss, pixelX(boss.getPosition()), pixelY(boss.getPosition()));
        }
        for (FrameSnapshot.PlayerInfo player : snapshot.getPlayers()) {
            if (player.isAlive()) {
                sprites.drawPlayer(g2, player, pixelX(player.getPosition()), pixelY(player.getPosition()));
            }
        }
    }

    private void drawTiles(Graphics2D g2) {
        for (int y = 0; y < snapshot.getHeight(); y++) {
            for (int x = 0; x < snapshot.getWidth(); x++) {
                int px = x * SpriteRenderer.TILE_SIZE;
                int py = ScreenRenderer.HUD_HEIGHT + y * SpriteRenderer.TILE_SIZE;
                boolean alternate = (x + y) % 2 == 1;
                sprites.drawTile(g2, snapshot.getTile(x, y), px, py, snapshot.isPendingClose(x, y), alternate);
            }
        }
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
