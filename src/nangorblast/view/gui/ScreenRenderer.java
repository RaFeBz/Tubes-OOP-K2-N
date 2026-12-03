package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.util.List;
import java.util.Set;

import nangorblast.bomb.BombType;
import nangorblast.bonus.Achievement;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Rank;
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
    public static final Font RANK_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 38);
    public static final Font LETTER_FONT = new Font(Font.MONOSPACED, Font.BOLD, 42);
    public static final int LINE_HEIGHT = 20;
    public static final int COMPACT_LINE_HEIGHT = 18;
    public static final int MARGIN = 24;
    public static final int ICON = 16;
    public static final int TIMER_BAR_WIDTH = 150;
    public static final int TIMER_BAR_HEIGHT = 10;
    public static final double LOW_TIME_SECONDS = 60.0;
    public static final int BOSS_BAR_WIDTH = 200;
    public static final int BOSS_BAR_HEIGHT = 8;
    public static final int BOX_WIDTH = 360;
    public static final int BOX_ARC = 18;
    public static final int MENU_BOX_WIDTH = 276;
    public static final int LEADERBOARD_BOX_WIDTH = 312;
    public static final int PANEL_GAP = 20;
    public static final int MENU_PANEL_HEIGHT = 216;
    public static final int NAME_BOX_WIDTH = 440;
    public static final int NAME_BOX_HEIGHT = 276;
    public static final int LETTER_SLOT_WIDTH = 64;
    public static final int LETTER_SLOT_HEIGHT = 72;
    public static final int LETTER_SLOT_GAP = 24;
    public static final int RESULT_BOX_WIDTH = 484;
    public static final int RESULT_BOX_HEIGHT = 408;
    public static final int RANK_BADGE_SIZE = 68;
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
     * Layar judul: latar laut bergradasi, judul, daftar menu di kiri, dan Top 5 Leaderboard di kanan.
     */
    public void drawMenu(Graphics2D g, int width, int height, String error, double time,
            List<HighScoreEntry> leaderboard) {
        drawSeaBackground(g, width, height);
        drawWaves(g, width, height, time);
        int bob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * TITLE_BOB_PIXELS);
        drawShadowedCentered(g, "NANGOR BLAST", TITLE_FONT, Palette.HUD_ACCENT, width, 102 + bob);
        drawShadowedCentered(g, "Blue Resort", SUBTITLE_FONT, Palette.WATER_WAVE, width, 136);
        sprites.drawEnemy(g, FrameSnapshot.PATROL_ENEMY, MARGIN * 2, 54, time, 0);
        sprites.drawEnemy(g, FrameSnapshot.CHASE_ENEMY, width - MARGIN * 2 - SpriteRenderer.TILE_SIZE, 54, time, 1);

        int totalWidth = MENU_BOX_WIDTH + PANEL_GAP + LEADERBOARD_BOX_WIDTH;
        int leftX = (width - totalWidth) / 2;
        int rightX = leftX + MENU_BOX_WIDTH + PANEL_GAP;
        int boxY = 172;

        drawBox(g, leftX, boxY, MENU_BOX_WIDTH, MENU_PANEL_HEIGHT);
        g.setColor(Palette.HUD_ACCENT);
        drawCenteredIn(g, "MENU", SUBTITLE_FONT, leftX, MENU_BOX_WIDTH, boxY + 34);
        g.setColor(Palette.HUD_TEXT);
        int lineY = boxY + 66;
        for (String line : MENU_LINES) {
            drawText(g, line, TEXT_FONT, leftX + 40, lineY);
            lineY += LINE_HEIGHT + 2;
        }
        g.setColor(Palette.WATER_WAVE);
        drawCenteredIn(g, "Pilih menu (0-4)", SMALL_FONT, leftX, MENU_BOX_WIDTH, boxY + MENU_PANEL_HEIGHT - 16);

        drawLeaderboardBox(g, rightX, boxY, LEADERBOARD_BOX_WIDTH, MENU_PANEL_HEIGHT, leaderboard);

        drawError(g, error, width, boxY + MENU_PANEL_HEIGHT + 30);
        g.setColor(Palette.HUD_TEXT);
        drawCentered(g, "K2-N · IF2010 2026", SMALL_FONT, width, height - 12);
    }

    private void drawLeaderboardBox(Graphics2D g, int x, int y, int width, int height,
            List<HighScoreEntry> leaderboard) {
        drawBox(g, x, y, width, height);
        g.setColor(Palette.HUD_ACCENT);
        drawCenteredIn(g, "TOP 5 LEADERBOARD", SUBTITLE_FONT, x, width, y + 34);
        if (leaderboard == null || leaderboard.isEmpty()) {
            g.setColor(Palette.HUD_DIM);
            drawCenteredIn(g, "Belum ada skor", TEXT_FONT, x, width, y + height / 2 + 12);
            return;
        }
        int rowY = y + 68;
        for (int i = 0; i < leaderboard.size(); i++) {
            HighScoreEntry entry = leaderboard.get(i);
            g.setColor(i == 0 ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
            String row = String.format("%d. %-3s  %5d  %3ds",
                    i + 1, entry.getName(), entry.getScore(), entry.getRemainingSeconds());
            drawText(g, row, TEXT_FONT, x + 28, rowY);
            rowY += LINE_HEIGHT + 6;
        }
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
     * Tujuan game, kontrol P1 dan P2, legenda gambar, dan koleksi achievement di bagian bawah.
     */
    public void drawHowToPlay(Graphics2D g, int width, int height, double time, Set<Achievement> unlocked) {
        drawSeaBackground(g, width, height);
        drawShadowedCentered(g, "HOW TO PLAY", HEADING_FONT, Palette.HUD_ACCENT, width, 34);
        g.setColor(Palette.HUD_TEXT);
        drawCentered(g, "Kalahkan 5 ubur-ubur dan Leviathan, lalu capai pelampung", TEXT_FONT, width, 58);
        drawCentered(g, "sebelum timer 300 detik habis.", TEXT_FONT, width, 76);
        int columnY = 104;
        drawControlColumn(g, "P1", Palette.P1_SUIT, MARGIN, columnY,
                "W A S D  gerak", "B        pasang bomb", "R E T    Normal/Pumped/Remote", "Q        ledakkan Remote");
        drawControlColumn(g, "P2", Palette.P2_SUIT, width / 2 + MARGIN / 2, columnY,
                "I J K L  gerak", "N        pasang bomb", "U O Y    Normal/Pumped/Remote", "P        ledakkan Remote");
        g.setColor(Palette.HUD_TEXT);
        int y = columnY + COMPACT_LINE_HEIGHT * 5 + 4;
        drawText(g, "Main: Esc/X pause   Pause: 1 lanjut 2 restart 3 menu", SMALL_FONT, MARGIN, y);
        drawText(g, "WIN/LOSE: 1 main lagi 2 menu   M: mute/unmute", SMALL_FONT, MARGIN, y + 16);
        drawLegend(g, y + 26, time);
        drawAchievementCollection(g, MARGIN, 384, width - MARGIN * 2, 130, unlocked);
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, "Tekan tombol apa saja untuk kembali ke menu.", TEXT_FONT, width, height - 14);
    }

    private void drawControlColumn(Graphics2D g, String title, Color color, int x, int y, String line1,
            String line2, String line3, String line4) {
        g.setColor(color);
        drawText(g, title, SUBTITLE_FONT, x, y);
        g.setColor(Palette.HUD_TEXT);
        drawText(g, line1, SMALL_FONT, x, y + COMPACT_LINE_HEIGHT);
        drawText(g, line2, SMALL_FONT, x, y + COMPACT_LINE_HEIGHT * 2);
        drawText(g, line3, SMALL_FONT, x, y + COMPACT_LINE_HEIGHT * 3);
        drawText(g, line4, SMALL_FONT, x, y + COMPACT_LINE_HEIGHT * 4);
    }

    private void drawAchievementCollection(Graphics2D g, int x, int y, int width, int height,
            Set<Achievement> unlocked) {
        drawBox(g, x, y, width, height);
        Achievement[] all = Achievement.values();
        int unlockedCount = (unlocked == null) ? 0 : unlocked.size();
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "ACHIEVEMENTS (" + unlockedCount + "/" + all.length + ")", TEXT_FONT, x + 16, y + 24);
        int leftColumnCount = (all.length + 1) / 2;
        int colWidth = (width - 32) / 2;
        for (int i = 0; i < all.length; i++) {
            int col = (i < leftColumnCount) ? 0 : 1;
            int row = (col == 0) ? i : i - leftColumnCount;
            int itemX = x + 16 + col * colWidth;
            int itemY = y + 48 + row * 22;
            boolean hasUnlocked = unlocked != null && unlocked.contains(all[i]);
            g.setColor(hasUnlocked ? Palette.HUD_TEXT : Palette.HUD_DIM);
            String label = hasUnlocked ? "* " + all[i].getTitle() : "- ???";
            drawText(g, label, SMALL_FONT, itemX, itemY);
        }
    }

    /**
     * Dua baris legenda: gambar 48 x 48 lalu namanya di bawah.
     */
    private void drawLegend(Graphics2D g, int top, double time) {
        int tile = SpriteRenderer.TILE_SIZE;
        int rowTwo = top + tile + 22;
        sprites.drawPlayerIcon(g, 0, legendX(0), top);
        sprites.drawEnemy(g, FrameSnapshot.PATROL_ENEMY, legendX(1), top, time, 0);
        sprites.drawEnemy(g, FrameSnapshot.CHASE_ENEMY, legendX(2), top, time, 1);
        sprites.drawBossIcon(g, legendX(3), top, time);
        sprites.drawBomb(g, FrameSnapshot.NORMAL_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1, legendX(4), top, time);
        sprites.drawBomb(g, FrameSnapshot.PUMPED_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1, legendX(5), top, time);
        sprites.drawBomb(g, FrameSnapshot.REMOTE_BOMB, 0, legendX(6), top, time);
        String[] rowOneNames = {"Deeper", "Patrol", "Chase", "Leviathan", "Normal", "Pumped", "Remote"};
        drawLegendNames(g, rowOneNames, top + tile + 13);
        sprites.drawBlock(g, MapLoader.INDESTRUCTIBLE, legendX(0), rowTwo);
        sprites.drawBlock(g, MapLoader.DESTRUCTIBLE, legendX(1), rowTwo);
        sprites.drawWater(g, legendX(2), rowTwo, 0, time);
        sprites.drawGate(g, legendX(3), rowTwo, MapLoader.GATE_CLOSED, false);
        sprites.drawSwitch(g, legendX(4), rowTwo, false, time);
        sprites.drawExit(g, legendX(5), rowTwo, false, time);
        sprites.drawPowerUp(g, 'f', legendX(6), rowTwo, time, 0);
        String[] rowTwoNames = {"Karang", "Peti", "Air", "Gerbang", "Switch", "Exit", "Power-up"};
        drawLegendNames(g, rowTwoNames, rowTwo + tile + 13);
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
     * Layar isi nama 3 huruf gaya arcade setelah WIN yang masuk Top 5 leaderboard.
     */
    public void drawNameInput(Graphics2D g, int width, int height,
            int score, int remainingSeconds, char[] letters, int cursorIndex) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - NAME_BOX_WIDTH) / 2;
        int boxY = (height - NAME_BOX_HEIGHT) / 2;
        drawBox(g, boxX, boxY, NAME_BOX_WIDTH, NAME_BOX_HEIGHT);
        drawShadowedCentered(g, "NEW HIGH SCORE!", HEADING_FONT, Palette.HUD_ACCENT, width, boxY + 46);
        g.setColor(Palette.HUD_TEXT);
        String info = "Score " + score + "   |   Sisa Timer " + remainingSeconds + "s";
        drawCentered(g, info, TEXT_FONT, width, boxY + 78);

        int count = (letters == null) ? 0 : letters.length;
        int totalSlotsWidth = count * LETTER_SLOT_WIDTH + Math.max(0, count - 1) * LETTER_SLOT_GAP;
        int startX = (width - totalSlotsWidth) / 2;
        int slotY = boxY + 114;
        for (int i = 0; i < count; i++) {
            int slotX = startX + i * (LETTER_SLOT_WIDTH + LETTER_SLOT_GAP);
            boolean active = (i == cursorIndex);
            drawLetterSlot(g, slotX, slotY, letters[i], active);
        }

        g.setColor(Palette.WATER_WAVE);
        drawCentered(g, "W/S: Huruf   A/D: Geser   B: Simpan", TEXT_FONT, width, boxY + 244);
    }

    private void drawLetterSlot(Graphics2D g, int x, int y, char letter, boolean active) {
        g.setColor(Palette.HUD_PANEL);
        g.fillRoundRect(x, y, LETTER_SLOT_WIDTH, LETTER_SLOT_HEIGHT, 10, 10);
        g.setColor(active ? Palette.HUD_ACCENT : Palette.HUD_DIM);
        g.drawRoundRect(x, y, LETTER_SLOT_WIDTH, LETTER_SLOT_HEIGHT, 10, 10);

        g.setFont(LETTER_FONT);
        FontMetrics metrics = g.getFontMetrics();
        String text = String.valueOf(letter);
        int textX = x + (LETTER_SLOT_WIDTH - metrics.stringWidth(text)) / 2;
        int textY = y + (LETTER_SLOT_HEIGHT + metrics.getAscent()) / 2 - 4;
        g.setColor(active ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
        g.drawString(text, textX, textY);

        if (active) {
            int centerX = x + LETTER_SLOT_WIDTH / 2;
            g.setColor(Palette.HUD_ACCENT);
            drawArrow(g, centerX, y - 14, true);
            drawArrow(g, centerX, y + LETTER_SLOT_HEIGHT + 14, false);
        }
    }

    private void drawArrow(Graphics2D g, int centerX, int tipY, boolean pointUp) {
        int baseY = pointUp ? tipY + 8 : tipY - 8;
        Polygon arrow = new Polygon();
        arrow.addPoint(centerX, tipY);
        arrow.addPoint(centerX - 7, baseY);
        arrow.addPoint(centerX + 7, baseY);
        g.fillPolygon(arrow);
    }

    /**
     * Layar hasil: judul MENANG/KALAH, badge ranking, rincian skor, achievement ronde ini, dan pilihan.
     */
    public void drawResult(Graphics2D g, FrameSnapshot snapshot, int width, int height, String error,
            Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - RESULT_BOX_WIDTH) / 2;
        int boxY = 64;
        drawBox(g, boxX, boxY, RESULT_BOX_WIDTH, RESULT_BOX_HEIGHT);

        boolean win = snapshot.getGameState() == GameState.WIN;
        Color titleColor = win ? Palette.HUD_ACCENT : Palette.ERROR_TEXT;
        g.setColor(Palette.OUTLINE);
        drawText(g, win ? "MENANG!" : "KALAH!", HEADING_FONT, boxX + 28, boxY + 46);
        g.setColor(titleColor);
        drawText(g, win ? "MENANG!" : "KALAH!", HEADING_FONT, boxX + 26, boxY + 44);
        g.setColor(Palette.HUD_TEXT);
        String subtitle = win ? "Deeper berhasil keluar dari Blue Resort." : "Coba lagi, Deeper!";
        drawText(g, subtitle, SMALL_FONT, boxX + 26, boxY + 68);

        Rank displayRank = (rank != null) ? rank : Rank.C;
        drawRankBadge(g, boxX + RESULT_BOX_WIDTH - RANK_BADGE_SIZE - 26, boxY + 18, displayRank);

        int breakdownY = boxY + 110;
        drawScoreRow(g, boxX + 28, RESULT_BOX_WIDTH - 56, breakdownY, "Normal Enemy", "+" + enemyPoints, Palette.HUD_TEXT);
        drawScoreRow(g, boxX + 28, RESULT_BOX_WIDTH - 56, breakdownY + 20, "Leviathan Boss", "+" + bossPoints, Palette.HUD_TEXT);
        drawScoreRow(g, boxX + 28, RESULT_BOX_WIDTH - 56, breakdownY + 40, "Bonus Nyawa", "+" + lifeBonus, Palette.HUD_TEXT);
        drawScoreRow(g, boxX + 28, RESULT_BOX_WIDTH - 56, breakdownY + 60, "Bonus Timer", "+" + timerBonus, Palette.HUD_TEXT);
        g.setColor(Palette.HUD_DIM);
        g.drawLine(boxX + 28, breakdownY + 72, boxX + RESULT_BOX_WIDTH - 28, breakdownY + 72);
        drawScoreRow(g, boxX + 28, RESULT_BOX_WIDTH - 56, breakdownY + 94,
                "TOTAL SCORE", String.valueOf(snapshot.getScore()), Palette.HUD_ACCENT);

        drawRoundAchievements(g, boxX + 28, breakdownY + 124, RESULT_BOX_WIDTH - 56, roundAchievements);

        g.setColor(Palette.HUD_TEXT);
        drawCenteredIn(g, RESULT_CHOICES[0] + "      " + RESULT_CHOICES[1],
                TEXT_FONT, boxX, RESULT_BOX_WIDTH, boxY + RESULT_BOX_HEIGHT - 22);
        drawError(g, error, width, boxY + RESULT_BOX_HEIGHT + 28);
    }

    private void drawRankBadge(Graphics2D g, int x, int y, Rank rank) {
        Color color = rankColor(rank);
        g.setColor(Palette.HUD_PANEL);
        g.fillRoundRect(x, y, RANK_BADGE_SIZE, RANK_BADGE_SIZE, 12, 12);
        g.setColor(color);
        g.drawRoundRect(x, y, RANK_BADGE_SIZE, RANK_BADGE_SIZE, 12, 12);
        drawCenteredIn(g, "RANK", SMALL_FONT, x, RANK_BADGE_SIZE, y + 16);
        drawCenteredIn(g, rank.name(), RANK_FONT, x, RANK_BADGE_SIZE, y + 54);
    }

    private Color rankColor(Rank rank) {
        switch (rank) {
            case S:
                return Palette.RANK_S;
            case A:
                return Palette.RANK_A;
            case B:
                return Palette.RANK_B;
            default:
                return Palette.RANK_C;
        }
    }

    private void drawScoreRow(Graphics2D g, int x, int width, int y, String label, String value, Color color) {
        g.setColor(color);
        g.setFont(TEXT_FONT);
        g.drawString(label, x, y);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(value, x + width - metrics.stringWidth(value), y);
    }

    private void drawRoundAchievements(Graphics2D g, int x, int y, int width, List<Achievement> roundAchievements) {
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "ACHIEVEMENT RONDE INI", SMALL_FONT, x, y);
        if (roundAchievements == null || roundAchievements.isEmpty()) {
            g.setColor(Palette.HUD_DIM);
            drawText(g, "- Tidak ada achievement baru", SMALL_FONT, x, y + 20);
            return;
        }
        int colWidth = width / 2;
        int leftCount = (roundAchievements.size() + 1) / 2;
        for (int i = 0; i < roundAchievements.size(); i++) {
            int col = (i < leftCount) ? 0 : 1;
            int row = (col == 0) ? i : i - leftCount;
            g.setColor(Palette.HUD_TEXT);
            drawText(g, "* " + roundAchievements.get(i).getTitle(), SMALL_FONT, x + col * colWidth, y + 20 + row * 18);
        }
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
        drawCenteredIn(g, text, font, 0, width, y);
    }

    private void drawCenteredIn(Graphics2D g, String text, Font font, int x, int width, int y) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, x + (width - metrics.stringWidth(text)) / 2, y);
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
