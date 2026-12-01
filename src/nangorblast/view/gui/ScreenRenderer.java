package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;

import nangorblast.bomb.BombType;
import nangorblast.core.Game;
import nangorblast.core.GameState;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.map.MapLoader;

/**
 * Menggambar layar dan HUD (BONUS_DESIGN.md bagian 2.4 dan 2.6): menu utama, How to Play, menu pause,
 * layar hasil, HUD, dan pesan error. Nomor tombol sama dengan CliView, jadi CLI dan GUI dimainkan dengan cara sama.
 */
public class ScreenRenderer {

    public static final int HUD_HEIGHT = 72;
    public static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 52);
    public static final Font HEADING_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 26);
    public static final Font SUBTITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 20);
    public static final Font TEXT_FONT = new Font(Font.MONOSPACED, Font.BOLD, 14);
    public static final Font SMALL_FONT = new Font(Font.MONOSPACED, Font.BOLD, 11);
    public static final Font HUD_FONT = new Font(Font.MONOSPACED, Font.BOLD, 15);
    public static final Font SCORE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 24);
    public static final int LINE_HEIGHT = 20;
    public static final int MARGIN = 24;
    public static final int ICON = 16;
    public static final int TIMER_BAR_WIDTH = 150;
    public static final int TIMER_BAR_HEIGHT = 10;
    public static final double LOW_TIME_SECONDS = 60.0;
    public static final int BOSS_BAR_WIDTH = 200;
    public static final int BOSS_BAR_HEIGHT = 8;
    public static final int BOX_WIDTH = 360;
    public static final int BOX_ARC = 18;
    public static final double TITLE_BOB_SPEED = 2.0;
    public static final int TITLE_BOB_PIXELS = 4;
    public static final double MENU_WAVE_SPEED = 1.5;
    public static final int LEGEND_COLUMN_WIDTH = 92;

    private static final String[] MENU_LINES = {
        "1  Start Game",
        "2  Start Co-op",
        "3  Map Maker",
        "4  How to Play",
        "0  Exit"
    };

    private static final String[] PAUSE_LINES = {
        "1  Lanjut",
        "2  Restart",
        "3  Kembali ke menu"
    };

    private static final String[] RESULT_CHOICES = {
        "1  Main lagi",
        "2  Kembali ke menu"
    };

    private final SpriteRenderer sprites;

    public ScreenRenderer(SpriteRenderer sprites) {
        this.sprites = sprites;
    }

    // ===== Menu utama =====

    /**
     * Layar judul: latar laut bergradasi, judul yang naik turun pelan, dua ubur-ubur, ombak di bawah,
     * daftar menu di dalam kotak, dan footer. Pesan error tampil merah di bawah menu.
     */
    public void drawMenu(Graphics2D g, int width, int height, String error, double time) {
        drawSeaBackground(g, width, height);
        drawWaves(g, width, height, time);
        int bob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * TITLE_BOB_PIXELS);
        drawShadowedCentered(g, "NANGOR BLAST", TITLE_FONT, Palette.HUD_ACCENT, width, 110 + bob);
        drawShadowedCentered(g, "Blue Resort", SUBTITLE_FONT, Palette.WATER_WAVE, width, 145);
        sprites.drawEnemy(g, FrameSnapshot.PATROL_ENEMY, MARGIN * 2, 60, time, 0);
        sprites.drawEnemy(g, FrameSnapshot.CHASE_ENEMY, width - MARGIN * 2 - SpriteRenderer.TILE_SIZE, 60, time, 1);
        // Tinggi kotak: semua baris menu, satu baris petunjuk, dan margin atas bawah.
        int boxHeight = (MENU_LINES.length + 1) * LINE_HEIGHT + MARGIN * 2;
        int boxY = 180;
        drawBox(g, (width - BOX_WIDTH) / 2, boxY, BOX_WIDTH, boxHeight);
        g.setColor(Palette.HUD_TEXT);
        int y = drawLinesCentered(g, MENU_LINES, TEXT_FONT, width, boxY + MARGIN + LINE_HEIGHT / 2);
        g.setColor(Palette.WATER_WAVE);
        drawCentered(g, "Pilih menu (0-4)", SMALL_FONT, width, y + LINE_HEIGHT / 2);
        drawError(g, error, width, boxY + boxHeight + LINE_HEIGHT * 2);
        g.setColor(Palette.HUD_TEXT);
        drawCentered(g, "K2-N · IF2010 2026", SMALL_FONT, width, height - 12);
    }

    private void drawSeaBackground(Graphics2D g, int width, int height) {
        g.setPaint(new GradientPaint(0, 0, Palette.HUD_BACKGROUND, 0, height, Palette.WATER_DARK));
        g.fillRect(0, 0, width, height);
    }

    /**
     * Tiga lapis ombak sinus di bagian bawah layar. Setiap lapis bergerak dengan kecepatan berbeda (parallax).
     */
    private void drawWaves(Graphics2D g, int width, int height, double time) {
        Color[] colors = {Palette.WATER_DARK, Palette.WATER, Palette.WATER_WAVE};
        for (int layer = 0; layer < colors.length; layer++) {
            int baseY = height - 120 + layer * 30;
            Polygon wave = new Polygon();
            wave.addPoint(0, height);
            for (int x = 0; x <= width; x += 8) {
                double phase = x / 50.0 + time * MENU_WAVE_SPEED * (layer + 1);
                wave.addPoint(x, baseY + (int) (Math.sin(phase) * 8));
            }
            wave.addPoint(width, height);
            g.setColor(Palette.withAlpha(colors[layer], 150));
            g.fillPolygon(wave);
        }
    }

    // ===== How to Play =====

    /**
     * Tujuan game, kontrol P1 dan P2 dalam dua kolom, tombol umum, dan legenda gambar beserta namanya.
     */
    public void drawHowToPlay(Graphics2D g, int width, int height, double time) {
        drawSeaBackground(g, width, height);
        drawShadowedCentered(g, "HOW TO PLAY", HEADING_FONT, Palette.HUD_ACCENT, width, 40);
        g.setColor(Palette.HUD_TEXT);
        drawCentered(g, "Kalahkan 5 ubur-ubur dan Leviathan, lalu capai pelampung", TEXT_FONT, width, 72);
        drawCentered(g, "sebelum timer 300 detik habis.", TEXT_FONT, width, 72 + LINE_HEIGHT);
        int columnY = 125;
        drawControlColumn(g, "P1", Palette.P1_SUIT, MARGIN, columnY,
                "W A S D  gerak", "B        pasang bomb", "R E T    Normal/Pumped/Remote", "Q        ledakkan Remote");
        drawControlColumn(g, "P2", Palette.P2_SUIT, width / 2 + MARGIN / 2, columnY,
                "I J K L  gerak", "N        pasang bomb", "U O Y    Normal/Pumped/Remote", "P        ledakkan Remote");
        g.setColor(Palette.HUD_TEXT);
        int y = columnY + LINE_HEIGHT * 5;
        drawText(g, "Main: Esc/X pause   Pause: 1 lanjut 2 restart 3 menu", TEXT_FONT, MARGIN, y);
        drawText(g, "WIN/LOSE: 1 main lagi 2 menu   M: mute/unmute", TEXT_FONT, MARGIN, y + LINE_HEIGHT);
        drawLegend(g, y + LINE_HEIGHT * 2, time);
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, "Tekan tombol apa saja untuk kembali ke menu.", TEXT_FONT, width, height - 20);
    }

    private void drawControlColumn(Graphics2D g, String title, Color color, int x, int y, String line1,
            String line2, String line3, String line4) {
        g.setColor(color);
        drawText(g, title, SUBTITLE_FONT, x, y);
        g.setColor(Palette.HUD_TEXT);
        drawText(g, line1, TEXT_FONT, x, y + LINE_HEIGHT);
        drawText(g, line2, TEXT_FONT, x, y + LINE_HEIGHT * 2);
        drawText(g, line3, TEXT_FONT, x, y + LINE_HEIGHT * 3);
        drawText(g, line4, TEXT_FONT, x, y + LINE_HEIGHT * 4);
    }

    /**
     * Dua baris legenda: gambar 48 x 48 lalu namanya di bawah.
     */
    private void drawLegend(Graphics2D g, int top, double time) {
        int tile = SpriteRenderer.TILE_SIZE;
        int rowTwo = top + tile + LINE_HEIGHT * 2;
        sprites.drawPlayerIcon(g, 0, legendX(0), top);
        sprites.drawEnemy(g, FrameSnapshot.PATROL_ENEMY, legendX(1), top, time, 0);
        sprites.drawEnemy(g, FrameSnapshot.CHASE_ENEMY, legendX(2), top, time, 1);
        sprites.drawBossIcon(g, legendX(3), top, time);
        sprites.drawBomb(g, FrameSnapshot.NORMAL_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1, legendX(4), top, time);
        sprites.drawBomb(g, FrameSnapshot.PUMPED_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1, legendX(5), top, time);
        sprites.drawBomb(g, FrameSnapshot.REMOTE_BOMB, 0, legendX(6), top, time);
        String[] rowOneNames = {"Deeper", "Patrol", "Chase", "Leviathan", "Normal", "Pumped", "Remote"};
        drawLegendNames(g, rowOneNames, top + tile + LINE_HEIGHT - 4);
        sprites.drawBlock(g, MapLoader.INDESTRUCTIBLE, legendX(0), rowTwo);
        sprites.drawBlock(g, MapLoader.DESTRUCTIBLE, legendX(1), rowTwo);
        sprites.drawWater(g, legendX(2), rowTwo, 0, time);
        sprites.drawGate(g, legendX(3), rowTwo, MapLoader.GATE_CLOSED, false);
        sprites.drawSwitch(g, legendX(4), rowTwo, false, time);
        sprites.drawExit(g, legendX(5), rowTwo, false, time);
        sprites.drawPowerUp(g, 'f', legendX(6), rowTwo, time, 0);
        String[] rowTwoNames = {"Karang", "Peti", "Air", "Gerbang", "Switch", "Exit", "Power-up"};
        drawLegendNames(g, rowTwoNames, rowTwo + tile + LINE_HEIGHT - 4);
    }

    private int legendX(int column) {
        return MARGIN + column * LEGEND_COLUMN_WIDTH + (LEGEND_COLUMN_WIDTH - SpriteRenderer.TILE_SIZE) / 2;
    }

    private void drawLegendNames(Graphics2D g, String[] names, int y) {
        g.setFont(SMALL_FONT);
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(Palette.HUD_TEXT);
        for (int i = 0; i < names.length; i++) {
            int centerX = legendX(i) + SpriteRenderer.TILE_SIZE / 2;
            g.drawString(names[i], centerX - metrics.stringWidth(names[i]) / 2, y);
        }
    }

    // ===== Pause dan hasil =====

    /**
     * Menu pause: layar game digelapkan, lalu kotak pilihan di tengah.
     */
    public void drawPauseOverlay(Graphics2D g, int width, int height, String error) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxHeight = 200;
        int boxY = (height - boxHeight) / 2;
        drawBox(g, (width - BOX_WIDTH) / 2, boxY, BOX_WIDTH, boxHeight);
        drawShadowedCentered(g, "PAUSE", HEADING_FONT, Palette.HUD_ACCENT, width, boxY + 50);
        g.setColor(Palette.HUD_TEXT);
        drawLinesCentered(g, PAUSE_LINES, TEXT_FONT, width, boxY + 95);
        drawError(g, error, width, boxY + boxHeight + LINE_HEIGHT * 2);
    }

    /**
     * Layar hasil: judul MENANG atau KALAH, score akhir, lalu pilihan main lagi atau kembali ke menu.
     */
    public void drawResult(Graphics2D g, FrameSnapshot snapshot, int width, int height, String error) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxHeight = 260;
        int boxY = (height - boxHeight) / 2;
        drawBox(g, (width - BOX_WIDTH) / 2, boxY, BOX_WIDTH, boxHeight);
        boolean win = snapshot.getGameState() == GameState.WIN;
        Color titleColor = win ? Palette.HUD_ACCENT : Palette.ERROR_TEXT;
        drawShadowedCentered(g, win ? "MENANG!" : "KALAH!", TITLE_FONT, titleColor, width, boxY + 70);
        g.setColor(Palette.HUD_TEXT);
        String subtitle = win ? "Deeper berhasil keluar dari Blue Resort." : "Coba lagi, Deeper!";
        drawCentered(g, subtitle, TEXT_FONT, width, boxY + 105);
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, "Score akhir " + snapshot.getScore(), SCORE_FONT, width, boxY + 150);
        g.setColor(Palette.HUD_TEXT);
        drawLinesCentered(g, RESULT_CHOICES, TEXT_FONT, width, boxY + 195);
        drawError(g, error, width, boxY + boxHeight + LINE_HEIGHT * 2);
    }

    // ===== HUD =====

    /**
     * HUD di atas map:
     * - kiri, per player: label berwarna baju, ikon hati sesuai nyawa, ikon bomb sesuai kapasitas (yang sedang
     *   terpakai diredupkan), dan jenis bomb terpilih;
     * - tengah: score dengan angka yang naik bertahap;
     * - kanan: timer sebagai angka dan bar, merah dan berdenyut saat sisa di bawah 60 detik;
     * - bawah tengah: bar nyawa Leviathan, setelah ada player yang pernah masuk arena boss.
     */
    public void drawHud(Graphics2D g, FrameSnapshot snapshot, int width, AnimationState anim) {
        g.setColor(Palette.HUD_BACKGROUND);
        g.fillRect(0, 0, width, HUD_HEIGHT);
        g.setColor(Palette.HUD_PANEL);
        g.fillRect(0, HUD_HEIGHT - 3, width, 3);
        int rowY = 10;
        for (FrameSnapshot.PlayerInfo player : snapshot.getPlayers()) {
            drawPlayerHud(g, player, MARGIN / 2, rowY);
            rowY += ICON + 10;
        }
        g.setColor(Palette.WATER_WAVE);
        drawCentered(g, "SCORE", SMALL_FONT, width, 18);
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, String.valueOf(anim.getDisplayedScore()), SCORE_FONT, width, 42);
        drawTimer(g, snapshot.getTimer(), width, anim.getTime());
        FrameSnapshot.BossInfo boss = snapshot.getBoss();
        if (boss != null && anim.isBossSeen()) {
            drawBossBar(g, boss, width);
        }
    }

    private void drawPlayerHud(Graphics2D g, FrameSnapshot.PlayerInfo player, int x, int y) {
        g.setColor(sprites.suitColor(player.getIndex()));
        drawText(g, "P" + (player.getIndex() + 1), HUD_FONT, x, y + ICON - 3);
        int iconX = x + 28;
        for (int i = 0; i < player.getLives(); i++) {
            sprites.drawHeartIcon(g, iconX, y);
            iconX += ICON;
        }
        iconX += 8;
        char selected = bombSymbol(player.getSelectedBomb());
        int freeBombs = player.getBombCapacity() - player.getActiveBombs();
        for (int i = 0; i < player.getBombCapacity(); i++) {
            sprites.drawBombIcon(g, selected, iconX, y, i >= freeBombs);
            iconX += ICON;
        }
        g.setColor(Palette.HUD_TEXT);
        drawText(g, String.valueOf(player.getSelectedBomb()), SMALL_FONT, iconX + 6, y + ICON - 4);
    }

    private static char bombSymbol(BombType type) {
        if (type == BombType.PUMPED) {
            return FrameSnapshot.PUMPED_BOMB;
        }
        if (type == BombType.REMOTE) {
            return FrameSnapshot.REMOTE_BOMB;
        }
        return FrameSnapshot.NORMAL_BOMB;
    }

    private void drawTimer(Graphics2D g, double timer, int width, double time) {
        int barX = width - TIMER_BAR_WIDTH - MARGIN / 2;
        boolean low = timer < LOW_TIME_SECONDS;
        g.setColor(low ? Palette.ERROR_TEXT : Palette.HUD_TEXT);
        drawText(g, "TIMER " + (int) timer, HUD_FONT, barX, 24);
        double ratio = Math.max(0.0, Math.min(1.0, timer / Game.START_TIMER));
        g.setColor(Palette.HUD_PANEL);
        g.fillRect(barX, 32, TIMER_BAR_WIDTH, TIMER_BAR_HEIGHT);
        Color barColor = Palette.WATER_WAVE;
        if (low) {
            int alpha = 150 + (int) (105 * Math.abs(Math.sin(time * 6.0)));
            barColor = Palette.withAlpha(Palette.ERROR_TEXT, alpha);
        }
        g.setColor(barColor);
        g.fillRect(barX, 32, (int) (TIMER_BAR_WIDTH * ratio), TIMER_BAR_HEIGHT);
    }

    // Bar 8 segmen nyawa Leviathan. Merah di fase 2.
    private void drawBossBar(Graphics2D g, FrameSnapshot.BossInfo boss, int width) {
        int barX = (width - BOSS_BAR_WIDTH) / 2;
        int barY = HUD_HEIGHT - BOSS_BAR_HEIGHT - 8;
        g.setColor(Palette.HUD_TEXT);
        drawText(g, "LEVIATHAN", SMALL_FONT, barX - 72, barY + BOSS_BAR_HEIGHT);
        int segment = BOSS_BAR_WIDTH / Leviathan.MAX_HEALTH;
        Color fill = boss.getPhase() >= 2 ? Palette.ERROR_TEXT : Palette.BOSS_FIN;
        for (int i = 0; i < Leviathan.MAX_HEALTH; i++) {
            g.setColor(i < boss.getHealth() ? fill : Palette.HUD_PANEL);
            g.fillRect(barX + i * segment, barY, segment - 2, BOSS_BAR_HEIGHT);
        }
    }

    // ===== Helper teks dan kotak =====

    private void drawError(Graphics2D g, String error, int width, int y) {
        if (error == null) {
            return;
        }
        g.setColor(Palette.ERROR_TEXT);
        // Pesan bisa berisi beberapa baris (misalnya error map lalu "tekan tombol apa saja").
        drawLinesCentered(g, error.split("\n"), TEXT_FONT, width, y);
    }

    // Kotak panel bersudut bulat dengan garis tepi emas.
    private void drawBox(Graphics2D g, int x, int y, int width, int height) {
        g.setColor(Palette.withAlpha(Palette.HUD_BACKGROUND, 235));
        g.fillRoundRect(x, y, width, height, BOX_ARC, BOX_ARC);
        g.setColor(Palette.HUD_ACCENT);
        g.drawRoundRect(x, y, width, height, BOX_ARC, BOX_ARC);
    }

    private void drawShadowedCentered(Graphics2D g, String text, Font font, Color color, int width, int y) {
        g.setColor(Palette.OUTLINE);
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        int x = (width - metrics.stringWidth(text)) / 2;
        g.drawString(text, x + 3, y + 3);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private void drawCentered(Graphics2D g, String text, Font font, int width, int y) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (width - metrics.stringWidth(text)) / 2, y);
    }

    private void drawText(Graphics2D g, String text, Font font, int x, int y) {
        g.setFont(font);
        g.drawString(text, x, y);
    }

    /**
     * Menggambar beberapa baris di tengah layar. Mengembalikan posisi y setelah baris terakhir.
     */
    private int drawLinesCentered(Graphics2D g, String[] lines, Font font, int width, int startY) {
        int y = startY;
        for (String line : lines) {
            drawCentered(g, line, font, width, y);
            y += LINE_HEIGHT;
        }
        return y;
    }
}
