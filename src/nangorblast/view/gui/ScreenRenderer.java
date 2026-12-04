package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Set;

import nangorblast.bomb.BombType;
import nangorblast.bonus.Achievement;
import nangorblast.bonus.EasterEggManager;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Leaderboard;
import nangorblast.bonus.Rank;
import nangorblast.core.Game;
import nangorblast.core.GameState;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.map.MapLoader;

/**
 * Menggambar seluruh layar dan HUD bergaya arcade 16-bit: menu utama, How to Play, pause,
 * input nama arcade, layar hasil WIN/LOSE, HUD permainan, dan pesan error.
 * Nomor tombol sama dengan CliView agar alur CLI dan GUI tetap konsisten.
 */
public class ScreenRenderer {

    public static final int HUD_HEIGHT = 72;
    public static final Font SUBTITLE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 15);
    public static final Font TEXT_FONT = new Font(Font.MONOSPACED, Font.BOLD, 14);
    public static final Font SMALL_FONT = new Font(Font.MONOSPACED, Font.BOLD, 11);
    public static final Font TIP_FONT = new Font(Font.MONOSPACED, Font.BOLD, 10);
    public static final Font HUD_FONT = new Font(Font.MONOSPACED, Font.BOLD, 15);
    public static final Font SCORE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 24);

    public static final int LINE_HEIGHT = 20;
    public static final int MARGIN = 24;
    public static final int ICON = 16;
    public static final int UI_ICON_SCALE = 2;
    public static final int UI_ICON_PIXELS = SpriteLibrary.UI_ICON_SIZE * UI_ICON_SCALE;
    public static final int TIMER_BAR_WIDTH = 150;
    public static final int TIMER_BAR_HEIGHT = 10;
    public static final double LOW_TIME_SECONDS = 60.0;
    public static final int BOSS_BAR_WIDTH = 200;
    public static final int BOSS_BAR_HEIGHT = 8;

    // Skala huruf pixel-art untuk logo, judul layar, input nama, dan stempel ranking.
    public static final int LOGO_PIXEL_SCALE = 6;
    public static final int HEADING_PIXEL_SCALE = 3;
    public static final int LARGE_HEADING_SCALE = 4;
    public static final int NAME_LETTER_SCALE = 6;
    public static final int RANK_STAMP_SCALE = 6;

    // Ukuran panel layar menu, pause, input nama, dan hasil.
    public static final int MENU_BOX_WIDTH = 298;
    public static final int LEADERBOARD_BOX_WIDTH = 306;
    public static final int PANEL_GAP = 20;
    public static final int MENU_PANEL_HEIGHT = 270;
    public static final int MENU_PANEL_Y = 142;
    public static final int KEYCAP_WIDTH = 28;
    public static final int KEYCAP_HEIGHT = 26;
    public static final int PAUSE_BOX_WIDTH = 356;
    public static final int PAUSE_BOX_HEIGHT = 246;
    public static final int NAME_BOX_WIDTH = 468;
    public static final int NAME_BOX_HEIGHT = 304;
    public static final int LETTER_SLOT_WIDTH = 72;
    public static final int LETTER_SLOT_HEIGHT = 78;
    public static final int LETTER_SLOT_GAP = 26;
    public static final int RESULT_BOX_WIDTH = 524;
    public static final int RESULT_BOX_HEIGHT = 492;
    public static final int RESULT_BOX_Y = 18;
    public static final int MENU_TIP_HEIGHT = 38;
    public static final int MENU_TIP_Y = 486;
    public static final int RESULT_MESSAGE_MAX_WIDTH = 386;
    public static final int RANK_BADGE_SIZE = 82;
    public static final int LEGEND_COLUMN_WIDTH = 88;
    public static final int TOP_MEDAL_COUNT = 3;

    // Parameter animasi layar judul dan efek kilau.
    public static final double TITLE_BOB_SPEED = 2.2;
    public static final int TITLE_BOB_PIXELS = 4;
    public static final double MENU_WAVE_SPEED = 1.5;
    public static final double SPARKLE_SPEED = 3.5;
    public static final double BUBBLE_RISE_SPEED = 26.0;
    public static final double ARROW_BOB_SPEED = 6.0;

    // Parameter efek pop dan getar punchline "NANI?!" di layar hasil.
    public static final int NANI_PIXEL_SCALE = 3;
    public static final double NANI_POP_SECONDS = 0.30;
    public static final double NANI_POP_RISE_RATIO = 0.35;
    public static final double NANI_POP_START_SCALE = 0.65;
    public static final double NANI_POP_PEAK_SCALE = 1.22;
    public static final double NANI_JITTER_PIXELS = 2.5;
    public static final double NANI_JITTER_FREQ_X = 95.0;
    public static final double NANI_JITTER_FREQ_Y = 120.0;
    public static final int NANI_SHADOW_OFFSET = 3;
    public static final int NANI_SPARK_OFFSET_X = 12;
    public static final int NANI_SPARK_SECOND_X = 22;
    public static final int NANI_SUBTITLE_Y_OFFSET = 63;
    public static final int DEFAULT_SUBTITLE_Y_OFFSET = 68;
    public static final int NANI_TEXT_Y_OFFSET = 72;

    private static final String[] MENU_KEYS = {"1", "2", "3", "4", "0"};
    private static final String[] MENU_LABELS = {
        "Start Game",
        "Start Co-op",
        "Map Maker",
        "How to Play",
        "Exit"
    };

    private static final String[] PAUSE_KEYS = {"1", "2", "3"};
    private static final String[] PAUSE_LABELS = {
        "Lanjut",
        "Restart",
        "Kembali ke menu"
    };

    private static final String EMPTY_LEADERBOARD_SLOT = "---  00000  --s";

    // Posisi horizontal dan radius gelembung dekorasi Blue Resort yang deterministik.
    private static final int[] BUBBLE_X = {42, 118, 210, 326, 444, 548, 624, 276};
    private static final int[] BUBBLE_RADIUS = {4, 6, 5, 7, 4, 6, 5, 4};
    private static final double[] BUBBLE_PHASE = {0.0, 1.3, 2.7, 0.8, 3.4, 1.9, 2.2, 4.1};

    private final SpriteRenderer sprites;

    public ScreenRenderer(SpriteRenderer sprites) {
        this.sprites = sprites;
    }

    /**
     * Layar judul 16-bit: latar Blue Resort dengan ombak dan gelembung naik, logo pixel gradasi matahari,
     * Deeper dan musuh di sisi kiri-kanan, panel MENU dengan keycap 3D, serta TOP 5 LEADERBOARD.
     */
    public void drawMenu(Graphics2D g, int width, int height, String error, double time,
            List<HighScoreEntry> leaderboard, String menuTip) {
        drawSeaBackground(g, width, height);
        drawWaves(g, width, height, time);
        drawRisingBubbles(g, width, height, time);

        drawTitleCast(g, width, time);
        int bob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * TITLE_BOB_PIXELS);
        int logoY = 26 + bob;
        PixelFont.drawGradientCentered(g, "NANGOR BLAST", 0, width, logoY, LOGO_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 5);
        drawLogoSparkles(g, width, logoY, time);
        PixelUi.drawRibbon(g, width / 2, 86, 204, 26, "BLUE RESORT",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_TEXT);

        int totalWidth = MENU_BOX_WIDTH + PANEL_GAP + LEADERBOARD_BOX_WIDTH;
        int leftX = (width - totalWidth) / 2;
        int rightX = leftX + MENU_BOX_WIDTH + PANEL_GAP;

        drawMenuPanel(g, leftX, MENU_PANEL_Y, MENU_BOX_WIDTH, MENU_PANEL_HEIGHT);
        drawLeaderboardPanel(g, rightX, MENU_PANEL_Y, LEADERBOARD_BOX_WIDTH, MENU_PANEL_HEIGHT, leaderboard);

        drawErrorBanner(g, error, width, MENU_PANEL_Y + MENU_PANEL_HEIGHT + 10);
        drawMenuTipBox(g, menuTip, leftX, MENU_TIP_Y, totalWidth, MENU_TIP_HEIGHT);
        drawShadowedCentered(g, "K2-N  |  IF2010 2026", SMALL_FONT, Palette.HUD_TEXT, width, height - 10);
    }

    private void drawMenuTipBox(Graphics2D g, String tip, int x, int y, int width, int height) {
        if (tip == null || tip.isEmpty()) {
            return;
        }
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        String fullText = "TIPS: " + tip;
        g.setFont(TIP_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int maxTextWidth = width - 24;
        if (metrics.stringWidth(fullText) <= maxTextWidth) {
            g.setColor(Palette.HUD_ACCENT);
            drawCenteredIn(g, fullText, TIP_FONT, x, width, y + 23);
            return;
        }
        String[] twoLines = splitIntoTwoLines(fullText, metrics, maxTextWidth);
        g.setColor(Palette.HUD_ACCENT);
        drawCenteredIn(g, twoLines[0], TIP_FONT, x, width, y + 16);
        g.setColor(Palette.HUD_TEXT);
        drawCenteredIn(g, twoLines[1], TIP_FONT, x, width, y + 30);
    }

    private String[] splitIntoTwoLines(String text, FontMetrics metrics, int maxWidth) {
        String[] words = text.split(" ");
        StringBuilder first = new StringBuilder();
        StringBuilder second = new StringBuilder();
        boolean onSecond = false;
        for (String word : words) {
            if (!onSecond) {
                String candidate = first.length() == 0 ? word : first + " " + word;
                if (metrics.stringWidth(candidate) <= maxWidth || first.length() == 0) {
                    if (first.length() > 0) {
                        first.append(' ');
                    }
                    first.append(word);
                } else {
                    onSecond = true;
                    second.append(word);
                }
            } else {
                if (second.length() > 0) {
                    second.append(' ');
                }
                second.append(word);
            }
        }
        return new String[] {first.toString(), second.toString()};
    }

    private void drawTitleCast(Graphics2D g, int width, double time) {
        int leftBob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * 2.0);
        int rightBob = (int) Math.round(Math.cos(time * TITLE_BOB_SPEED) * 2.0);
        // Sisi kiri: ubur-ubur Patrol, Deeper P1, dan Normal Bomb bersumbu menyala.
        sprites.drawEnemy(g, FrameSnapshot.PATROL_ENEMY, 16, 14, time, 0);
        sprites.drawPlayerIcon(g, 0, 14, 72 + leftBob, false);
        sprites.drawBomb(g, FrameSnapshot.NORMAL_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1.0, 62, 82, time);
        // Sisi kanan: ubur-ubur Chase, Pumped Bomb, dan Deeper P2 menghadap kiri.
        sprites.drawEnemy(g, FrameSnapshot.CHASE_ENEMY, width - 64, 14, time, 2);
        sprites.drawBomb(g, FrameSnapshot.PUMPED_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1.0,
                width - 110, 82, time + 0.4);
        sprites.drawPlayerIcon(g, 1, width - 62, 72 + rightBob, true);
    }

    private void drawLogoSparkles(Graphics2D g, int width, int logoY, double time) {
        int logoW = PixelFont.measureWidth("NANGOR BLAST", LOGO_PIXEL_SCALE);
        int startX = (width - logoW) / 2;
        int[] sparkX = {startX - 8, startX + logoW + 4, startX + logoW / 3, startX + (logoW * 3) / 4};
        int[] sparkY = {logoY + 4, logoY + 34, logoY - 4, logoY + 2};
        for (int i = 0; i < sparkX.length; i++) {
            double pulse = Math.sin(time * SPARKLE_SPEED + i * 1.7);
            int arm = (pulse > 0.35) ? 3 : (pulse > -0.25 ? 2 : 0);
            if (arm > 0) {
                PixelUi.drawSparkle(g, sparkX[i], sparkY[i], arm, PixelUi.SMALL_UNIT,
                        Palette.WHITE, Palette.LOGO_TOP);
            }
        }
    }

    private void drawMenuPanel(Graphics2D g, int x, int y, int width, int height) {
        PixelUi.drawPanel(g, x, y, width, height);
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 128, 24, "MENU",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int rowY = y + 30;
        int rowStep = 38;
        int slotX = x + 16;
        int slotW = width - 32;
        for (int i = 0; i < MENU_LABELS.length; i++) {
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(slotX, rowY, slotW, 32);
            boolean primary = (i == 0 || i == 1);
            PixelUi.drawKeycap(g, slotX + 4, rowY + 3, KEYCAP_WIDTH, KEYCAP_HEIGHT, MENU_KEYS[i], primary);
            sprites.drawMenuIcon(g, i, slotX + 40, rowY + 4, UI_ICON_SCALE);
            g.setColor(primary ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
            drawText(g, MENU_LABELS[i], TEXT_FONT, slotX + 74, rowY + 21);
            rowY += rowStep;
        }
        g.setColor(Palette.WATER_WAVE);
        drawCenteredIn(g, "Pilih [0-4]  |  [M] Mute", SMALL_FONT, x, width, y + height - 16);
    }

    private void drawLeaderboardPanel(Graphics2D g, int x, int y, int width, int height,
            List<HighScoreEntry> leaderboard) {
        PixelUi.drawPanel(g, x, y, width, height);
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 244, 24, "TOP 5 LEADERBOARD",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int innerX = x + 16;
        int innerW = width - 32;
        g.setColor(Palette.WATER_WAVE);
        drawText(g, "RNK", SMALL_FONT, innerX + 6, y + 32);
        drawText(g, "NAMA  SCORE   TIME", SMALL_FONT, innerX + 42, y + 32);
        PixelUi.drawDivider(g, innerX, y + 38, innerW);

        int rowY = y + 48;
        int rowStep = 38;
        for (int i = 0; i < Leaderboard.MAX_ENTRIES; i++) {
            boolean filled = leaderboard != null && i < leaderboard.size();
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(innerX, rowY, innerW, 32);
            if (filled && i == 0) {
                g.setColor(Palette.withAlpha(Palette.MEDAL_GOLD, 35));
                g.fillRect(innerX, rowY, innerW, 32);
            }
            if (i < TOP_MEDAL_COUNT) {
                sprites.drawMedalIcon(g, i, innerX + 6, rowY + 4, UI_ICON_SCALE);
            } else {
                Color badgeColor = filled ? Palette.WATER_WAVE : Palette.HUD_DIM;
                PixelFont.drawCentered(g, "#" + (i + 1), innerX + 4, 28, rowY + 9, PixelUi.SMALL_UNIT,
                        badgeColor, null, 1);
            }
            if (filled) {
                HighScoreEntry entry = leaderboard.get(i);
                g.setColor(leaderboardRowColor(i));
                String row = String.format("%-3s  %05d  %3ds",
                        entry.getName(), entry.getScore(), entry.getRemainingSeconds());
                drawText(g, row, TEXT_FONT, innerX + 42, rowY + 21);
            } else {
                g.setColor(Palette.HUD_DIM);
                drawText(g, EMPTY_LEADERBOARD_SLOT, TEXT_FONT, innerX + 42, rowY + 21);
            }
            rowY += rowStep;
        }
        g.setColor(Palette.HUD_DIM);
        drawCenteredIn(g, "REKOR TERBAIK BLUE RESORT", SMALL_FONT, x, width, y + height - 16);
    }

    private Color leaderboardRowColor(int rankIndex) {
        if (rankIndex == 0) {
            return Palette.MEDAL_GOLD;
        }
        if (rankIndex == 1) {
            return Palette.MEDAL_SILVER_LIGHT;
        }
        if (rankIndex == 2) {
            return Palette.MEDAL_BRONZE_LIGHT;
        }
        return Palette.HUD_TEXT;
    }

    private void drawSeaBackground(Graphics2D g, int width, int height) {
        g.setPaint(new GradientPaint(0, 0, Palette.HUD_BACKGROUND, 0, height, Palette.WATER_DARK));
        g.fillRect(0, 0, width, height);
    }

    /**
     * Tiga lapis ombak sinus parallax di bagian bawah layar.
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

    /**
     * Gelembung pixel kecil yang naik pelan dari ombak Blue Resort di belakang panel.
     */
    private void drawRisingBubbles(Graphics2D g, int width, int height, double time) {
        int travelHeight = height + 40;
        for (int i = 0; i < BUBBLE_X.length; i++) {
            double cycle = (time * BUBBLE_RISE_SPEED + BUBBLE_PHASE[i] * 95.0) % travelHeight;
            int by = height - (int) cycle;
            int sway = (int) Math.round(Math.sin(time * 2.0 + BUBBLE_PHASE[i]) * 6.0);
            int bx = Math.max(8, Math.min(width - 16, BUBBLE_X[i] + sway));
            int size = BUBBLE_RADIUS[i] * 2;
            g.setColor(Palette.withAlpha(Palette.WATER_WAVE, 110));
            g.fillRect(bx, by, size, size);
            g.setColor(Palette.withAlpha(Palette.WHITE, 170));
            g.fillRect(bx + 2, by + 2, 2, 2);
        }
    }

    /**
     * Layar How to Play: judul pixel, ringkasan tujuan, kontrol P1/P2, legenda sprite, dan koleksi
     * 7 achievement dengan ikon pixel-art (atau gembok terkunci) dalam 2 kolom rapi.
     */
    public void drawHowToPlay(Graphics2D g, int width, int height, double time, Set<Achievement> unlocked) {
        drawSeaBackground(g, width, height);
        drawRisingBubbles(g, width, height, time);

        PixelFont.drawGradientCentered(g, "HOW TO PLAY", 0, width, 12, HEADING_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);
        g.setColor(Palette.HUD_TEXT);
        drawCentered(g, "Kalahkan 5 ubur-ubur dan Leviathan, lalu capai pelampung", SMALL_FONT, width, 48);
        drawCentered(g, "sebelum timer 300 detik habis.", SMALL_FONT, width, 62);

        drawControlsPanel(g, 18, 72, width - 36, 102);
        drawLegendPanel(g, 18, 180, width - 36, 154, time);
        drawAchievementCollection(g, 18, 352, width - 36, 162, unlocked);

        drawShadowedCentered(g, "Tekan tombol apa saja untuk kembali ke menu.", TEXT_FONT,
                Palette.HUD_ACCENT, width, height - 14);
    }

    private void drawControlsPanel(Graphics2D g, int x, int y, int width, int height) {
        PixelUi.drawPanel(g, x, y, width, height,
                Palette.UI_BORDER_STEEL, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        int leftColX = x + 18;
        int rightColX = x + width / 2 + 8;
        int colY = y + 26;
        drawControlColumn(g, "P1", Palette.P1_SUIT, Palette.OUTLINE, leftColX, colY,
                "WASD   gerak   | B   pasang bomb",
                "R/E/T  Normal / Pumped / Remote",
                "Q      ledakkan semua Remote Bomb");
        drawControlColumn(g, "P2", Palette.P2_SUIT, Palette.WHITE, rightColX, colY,
                "IJKL   gerak   | N   pasang bomb",
                "U/O/Y  Normal / Pumped / Remote",
                "P      ledakkan semua Remote Bomb");
        PixelUi.drawDivider(g, x + 16, y + height - 28, width - 32);
        g.setColor(Palette.WATER_WAVE);
        drawCenteredIn(g, "Esc/X: Pause  |  Pause: 1 Lanjut 2 Restart 3 Menu  |  M: Mute",
                SMALL_FONT, x, width, y + height - 12);
    }

    private void drawControlColumn(Graphics2D g, String tag, Color badgeColor, Color tagColor, int x, int y,
            String line1, String line2, String line3) {
        PixelUi.fillSteppedRect(g, x, y - 14, 30, 18, PixelUi.SMALL_UNIT, Palette.OUTLINE);
        g.setColor(badgeColor);
        g.fillRect(x + 2, y - 12, 26, 14);
        PixelFont.drawCentered(g, tag, x + 2, 26, y - 9, 1, tagColor, null, 0);
        g.setColor(Palette.HUD_TEXT);
        drawText(g, line1, SMALL_FONT, x + 36, y);
        drawText(g, line2, SMALL_FONT, x + 36, y + 16);
        drawText(g, line3, SMALL_FONT, x + 36, y + 32);
    }

    private void drawLegendPanel(Graphics2D g, int x, int y, int width, int height, double time) {
        PixelUi.drawPanel(g, x, y, width, height,
                Palette.UI_BORDER_STEEL, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        int tile = SpriteRenderer.TILE_SIZE;
        int top = y + 12;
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

    private void drawAchievementCollection(Graphics2D g, int x, int y, int width, int height,
            Set<Achievement> unlocked) {
        PixelUi.drawPanel(g, x, y, width, height);
        Achievement[] all = Achievement.values();
        int unlockedCount = (unlocked == null) ? 0 : unlocked.size();
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 240, 22,
                "ACHIEVEMENTS " + unlockedCount + "/" + all.length,
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int leftColumnCount = (all.length + 1) / 2;
        int colWidth = (width - 36) / 2;
        int startY = y + 24;
        int rowStep = 32;
        int socketSize = UI_ICON_PIXELS + 4;
        for (int i = 0; i < all.length; i++) {
            int col = (i < leftColumnCount) ? 0 : 1;
            int row = (col == 0) ? i : i - leftColumnCount;
            int itemX = x + 18 + col * colWidth;
            int itemY = startY + row * rowStep;
            boolean hasUnlocked = unlocked != null && unlocked.contains(all[i]);
            drawAchievementItem(g, all[i], hasUnlocked, itemX, itemY, colWidth - 10, socketSize);
        }
    }

    private void drawAchievementItem(Graphics2D g, Achievement achievement, boolean unlocked,
            int x, int y, int width, int socketSize) {
        g.setColor(Palette.UI_PANEL_SLOT);
        g.fillRect(x, y, width, socketSize);
        Color borderLight = unlocked ? Palette.UI_BORDER_GOLD_LIGHT : Palette.LOCK_MID;
        Color borderDark = unlocked ? Palette.UI_BORDER_GOLD_DARK : Palette.LOCK_DARK;
        PixelUi.drawSubPanel(g, x, y, socketSize, socketSize, Palette.HUD_BACKGROUND, borderLight, borderDark);
        sprites.drawAchievementIcon(g, achievement, unlocked, x + 2, y + 2, UI_ICON_SCALE);
        g.setColor(unlocked ? Palette.HUD_TEXT : Palette.HUD_DIM);
        String label = unlocked ? achievement.getTitle() : "???";
        drawText(g, label, SMALL_FONT, x + socketSize + 8, y + 18);
    }

    private int legendX(int column) {
        int startX = 28;
        return startX + column * LEGEND_COLUMN_WIDTH + (LEGEND_COLUMN_WIDTH - SpriteRenderer.TILE_SIZE) / 2;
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

    /**
     * Menu pause 16-bit: layar game digelapkan, panel berbingkai emas dengan keycap 3D di tengah.
     */
    public void drawPauseOverlay(Graphics2D g, int width, int height, String error) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - PAUSE_BOX_WIDTH) / 2;
        int boxY = (height - PAUSE_BOX_HEIGHT) / 2;
        PixelUi.drawPanel(g, boxX, boxY, PAUSE_BOX_WIDTH, PAUSE_BOX_HEIGHT);

        PixelFont.drawGradientCentered(g, "PAUSED", boxX, PAUSE_BOX_WIDTH, boxY + 24, LARGE_HEADING_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);
        PixelUi.drawDivider(g, boxX + 20, boxY + 64, PAUSE_BOX_WIDTH - 40);

        int rowY = boxY + 80;
        int rowStep = 40;
        int slotX = boxX + 32;
        int slotW = PAUSE_BOX_WIDTH - 64;
        for (int i = 0; i < PAUSE_LABELS.length; i++) {
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(slotX, rowY, slotW, 32);
            PixelUi.drawKeycap(g, slotX + 6, rowY + 3, KEYCAP_WIDTH, KEYCAP_HEIGHT, PAUSE_KEYS[i], i == 0);
            g.setColor(i == 0 ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
            drawText(g, PAUSE_LABELS[i], TEXT_FONT, slotX + 46, rowY + 21);
            rowY += rowStep;
        }
        g.setColor(Palette.WATER_WAVE);
        drawCenteredIn(g, "[M] Mute / Unmute", SMALL_FONT, boxX, PAUSE_BOX_WIDTH, boxY + PAUSE_BOX_HEIGHT - 18);
        drawErrorBanner(g, error, width, boxY + PAUSE_BOX_HEIGHT + 14);
    }

    /**
     * Layar isi nama 3 huruf gaya arcade setelah WIN yang masuk Top 5 leaderboard.
     */
    public void drawNameInput(Graphics2D g, int width, int height,
            int score, int remainingSeconds, char[] letters, int cursorIndex, double time) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - NAME_BOX_WIDTH) / 2;
        int boxY = (height - NAME_BOX_HEIGHT) / 2;
        PixelUi.drawPanel(g, boxX, boxY, NAME_BOX_WIDTH, NAME_BOX_HEIGHT);
        PixelUi.drawRibbon(g, width / 2, boxY - 12, 212, 24, "ARCADE RECORD",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        PixelFont.drawGradientCentered(g, "NEW HIGH SCORE!", boxX, NAME_BOX_WIDTH, boxY + 28, HEADING_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);
        int sparkArm = (Math.sin(time * SPARKLE_SPEED) > 0) ? 2 : 1;
        PixelUi.drawSparkle(g, boxX + 36, boxY + 36, sparkArm, PixelUi.SMALL_UNIT, Palette.WHITE, Palette.LOGO_TOP);
        PixelUi.drawSparkle(g, boxX + NAME_BOX_WIDTH - 40, boxY + 36, sparkArm, PixelUi.SMALL_UNIT,
                Palette.WHITE, Palette.LOGO_TOP);

        g.setColor(Palette.HUD_TEXT);
        String info = "SCORE " + score + "   |   SISA TIMER " + remainingSeconds + "s";
        drawCentered(g, info, TEXT_FONT, width, boxY + 74);

        int count = (letters == null) ? 0 : letters.length;
        int totalSlotsWidth = count * LETTER_SLOT_WIDTH + Math.max(0, count - 1) * LETTER_SLOT_GAP;
        int startX = (width - totalSlotsWidth) / 2;
        int slotY = boxY + 110;
        int arrowBob = (int) Math.round(Math.sin(time * ARROW_BOB_SPEED) * 3.0);
        for (int i = 0; i < count; i++) {
            int slotX = startX + i * (LETTER_SLOT_WIDTH + LETTER_SLOT_GAP);
            drawLetterSlot(g, slotX, slotY, letters[i], i == cursorIndex, arrowBob);
        }

        drawNameInputHints(g, boxX, boxY + NAME_BOX_HEIGHT - 44, NAME_BOX_WIDTH);
    }

    private void drawLetterSlot(Graphics2D g, int x, int y, char letter, boolean active, int arrowBob) {
        Color borderLight = active ? Palette.UI_BORDER_GOLD_LIGHT : Palette.UI_BORDER_STEEL_LIGHT;
        Color borderDark = active ? Palette.UI_BORDER_GOLD_DARK : Palette.UI_BORDER_STEEL_DARK;
        Color fill = active ? Palette.UI_PANEL_INNER : Palette.UI_PANEL_SLOT;
        PixelUi.drawSubPanel(g, x, y, LETTER_SLOT_WIDTH, LETTER_SLOT_HEIGHT, fill, borderLight, borderDark);

        int textY = y + (LETTER_SLOT_HEIGHT - PixelFont.measureHeight(NAME_LETTER_SCALE)) / 2;
        Color letterColor = active ? Palette.HUD_ACCENT : Palette.HUD_TEXT;
        PixelFont.drawCentered(g, String.valueOf(letter), x, LETTER_SLOT_WIDTH, textY,
                NAME_LETTER_SCALE, letterColor, Palette.OUTLINE, 3);

        if (active) {
            int centerX = x + LETTER_SLOT_WIDTH / 2;
            PixelUi.drawPixelArrow(g, centerX, y - 14 - arrowBob, true, Palette.HUD_ACCENT);
            PixelUi.drawPixelArrow(g, centerX, y + LETTER_SLOT_HEIGHT + 12 + arrowBob, false, Palette.HUD_ACCENT);
        }
    }

    private void drawNameInputHints(Graphics2D g, int boxX, int y, int boxWidth) {
        int startX = boxX + 20;
        PixelUi.drawKeycap(g, startX, y, 52, KEYCAP_HEIGHT, "W/S", false);
        g.setColor(Palette.WATER_WAVE);
        drawText(g, "Huruf", SMALL_FONT, startX + 58, y + 17);

        int midX = boxX + 166;
        PixelUi.drawKeycap(g, midX, y, 52, KEYCAP_HEIGHT, "A/D", false);
        g.setColor(Palette.WATER_WAVE);
        drawText(g, "Geser", SMALL_FONT, midX + 58, y + 17);

        int rightX = boxX + 320;
        PixelUi.drawKeycap(g, rightX, y, KEYCAP_WIDTH, KEYCAP_HEIGHT, "B", true);
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "Simpan", SMALL_FONT, rightX + 36, y + 17);
    }

    /**
     * Layar hasil WIN/LOSE: judul pixel tegas, stempel Rank besar (S/A/B/C), rincian skor,
     * daftar achievement ronde ini dengan ikon pixel-art, dan pilihan tombol keycap 3D.
     */
    public void drawResult(Graphics2D g, FrameSnapshot snapshot, int width, int height, String error,
            Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus, double time,
            String primaryMessage, String delayedMessage, double delayedElapsed, int shakeX, int shakeY) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - RESULT_BOX_WIDTH) / 2 + shakeX;
        int boxY = RESULT_BOX_Y + shakeY;
        PixelUi.drawPanel(g, boxX, boxY, RESULT_BOX_WIDTH, RESULT_BOX_HEIGHT);

        boolean win = snapshot.getGameState() == GameState.WIN;
        Color topColor = win ? Palette.LOGO_TOP : Palette.RANK_C_LIGHT;
        Color midColor = win ? Palette.LOGO_MID : Palette.RANK_C;
        Color bottomColor = win ? Palette.LOGO_BOTTOM : Palette.RANK_C_DARK;
        PixelFont.drawGradientText(g, win ? "MENANG!" : "KALAH!", boxX + 24, boxY + 16, LARGE_HEADING_SCALE,
                topColor, midColor, bottomColor, Palette.OUTLINE, Palette.LOGO_SHADOW, 4);

        String subtitle = (primaryMessage != null && !primaryMessage.isEmpty())
                ? primaryMessage
                : (win ? EasterEggManager.TEXT_WIN_DEFAULT : EasterEggManager.TEXT_LOSE_DEFAULT);
        boolean plusUltra = EasterEggManager.TEXT_WIN_ONE_LIFE.equals(subtitle);
        boolean hasDelayed = delayedMessage != null && !delayedMessage.isEmpty();
        int subtitleY = boxY + (hasDelayed ? NANI_SUBTITLE_Y_OFFSET : DEFAULT_SUBTITLE_Y_OFFSET);
        g.setColor(plusUltra ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
        drawResultMessageLine(g, subtitle, boxX + 24, subtitleY, RESULT_MESSAGE_MAX_WIDTH);
        if (hasDelayed) {
            drawDelayedPunchline(g, delayedMessage, boxX + 24, boxY + NANI_TEXT_Y_OFFSET, delayedElapsed, time);
        }

        Rank displayRank = (rank != null) ? rank : Rank.C;
        drawRankStamp(g, boxX + RESULT_BOX_WIDTH - RANK_BADGE_SIZE - 20, boxY + 14, displayRank, time);

        drawScoreBreakdown(g, boxX + 20, boxY + 102, RESULT_BOX_WIDTH - 40,
                enemyPoints, bossPoints, lifeBonus, timerBonus, snapshot.getScore());

        int achievementsHeight = win ? 132 : 204;
        drawRoundAchievements(g, boxX + 20, boxY + 224, RESULT_BOX_WIDTH - 40, achievementsHeight, roundAchievements);

        if (win) {
            drawWinCredits(g, boxX + 20, boxY + 362, RESULT_BOX_WIDTH - 40, 76);
        }

        drawResultChoices(g, boxX, boxY + RESULT_BOX_HEIGHT - 42, RESULT_BOX_WIDTH);
        drawErrorBanner(g, error, width, boxY + RESULT_BOX_HEIGHT + 6);
    }

    /**
     * Menampilkan punchline "NANI?!" bergaya pixel-art besar dengan gradasi merah-kuning menyala,
     * outline gelap, hard shadow, serta efek pop dan getar singkat selama 0,3 detik pertama.
     */
    private void drawDelayedPunchline(Graphics2D g, String text, int x, int y, double elapsed, double time) {
        int textW = PixelFont.measureWidth(text, NANI_PIXEL_SCALE);
        int textH = PixelFont.measureHeight(NANI_PIXEL_SCALE);
        double scale = 1.0;
        int jitterX = 0;
        int jitterY = 0;
        boolean inBurst = elapsed >= 0.0 && elapsed < NANI_POP_SECONDS;
        if (inBurst) {
            double progress = elapsed / NANI_POP_SECONDS;
            if (progress < NANI_POP_RISE_RATIO) {
                double t = progress / NANI_POP_RISE_RATIO;
                double eased = 1.0 - (1.0 - t) * (1.0 - t);
                scale = NANI_POP_START_SCALE + (NANI_POP_PEAK_SCALE - NANI_POP_START_SCALE) * eased;
            } else {
                double t = (progress - NANI_POP_RISE_RATIO) / (1.0 - NANI_POP_RISE_RATIO);
                scale = NANI_POP_PEAK_SCALE - (NANI_POP_PEAK_SCALE - 1.0) * t;
            }
            double decay = 1.0 - progress;
            jitterX = (int) Math.round(Math.sin(elapsed * NANI_JITTER_FREQ_X) * NANI_JITTER_PIXELS * decay);
            jitterY = (int) Math.round(Math.cos(elapsed * NANI_JITTER_FREQ_Y) * NANI_JITTER_PIXELS * decay);
        }

        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            // Poros skala di tepi kiri agar saat membesar (pop) tidak menabrak bingkai kiri panel.
            copy.translate(x + jitterX, y + textH / 2.0 + jitterY);
            copy.scale(scale, scale);
            PixelFont.drawGradientText(copy, text, 0, -textH / 2, NANI_PIXEL_SCALE,
                    Palette.NANI_TEXT_TOP, Palette.NANI_TEXT_MID, Palette.NANI_TEXT_BOTTOM,
                    Palette.OUTLINE, Palette.OUTLINE, NANI_SHADOW_OFFSET);
            int mainArm = inBurst ? 3 : ((Math.sin(time * SPARKLE_SPEED) > 0.0) ? 2 : 1);
            PixelUi.drawSparkle(copy, textW + NANI_SPARK_OFFSET_X, -4, mainArm,
                    PixelUi.SMALL_UNIT, Palette.WHITE, Palette.NANI_TEXT_MID);
            if (inBurst) {
                PixelUi.drawSparkle(copy, textW + NANI_SPARK_SECOND_X, 6, 2,
                        PixelUi.SMALL_UNIT, Palette.NANI_TEXT_TOP, Palette.NANI_TEXT_BOTTOM);
            }
        } finally {
            copy.dispose();
        }
    }

    private void drawResultMessageLine(Graphics2D g, String text, int x, int y, int maxWidth) {
        g.setFont(SMALL_FONT);
        if (g.getFontMetrics().stringWidth(text) <= maxWidth) {
            g.drawString(text, x, y);
            return;
        }
        g.setFont(TIP_FONT);
        g.drawString(text, x, y);
    }

    private void drawWinCredits(Graphics2D g, int x, int y, int width, int height) {
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);
        String[] members = EasterEggManager.getCreditMembers();
        String rowOne = members[0] + "  |  " + members[1];
        String rowTwo = members[2] + "  |  " + members[3];
        g.setColor(Palette.HUD_ACCENT);
        drawCenteredIn(g, "KREDIT TIM K2-N", SMALL_FONT, x, width, y + 17);
        g.setColor(Palette.HUD_TEXT);
        drawCenteredIn(g, rowOne, TIP_FONT, x, width, y + 34);
        drawCenteredIn(g, rowTwo, TIP_FONT, x, width, y + 49);
        g.setColor(Palette.WATER_WAVE);
        drawCenteredIn(g, EasterEggManager.CREDITS_CLOSING, SMALL_FONT, x, width, y + 66);
    }

    private void drawRankStamp(Graphics2D g, int x, int y, Rank rank, double time) {
        Color mid = rankMidColor(rank);
        Color light = rankLightColor(rank);
        Color dark = rankDarkColor(rank);
        PixelUi.drawPanel(g, x, y, RANK_BADGE_SIZE, RANK_BADGE_SIZE, mid, light, dark);
        PixelFont.drawCentered(g, "RANK", x, RANK_BADGE_SIZE, y + 12, 1, light, null, 1);
        int letterY = y + 25;
        PixelFont.drawGradientCentered(g, rank.name(), x, RANK_BADGE_SIZE, letterY, RANK_STAMP_SCALE,
                light, mid, dark, Palette.OUTLINE, Palette.OUTLINE, 3);
        if (rank == Rank.S) {
            int arm = (Math.sin(time * SPARKLE_SPEED) > 0) ? 3 : 2;
            PixelUi.drawSparkle(g, x + 8, y + 8, arm, PixelUi.SMALL_UNIT, Palette.WHITE, Palette.RANK_S_LIGHT);
            PixelUi.drawSparkle(g, x + RANK_BADGE_SIZE - 10, y + RANK_BADGE_SIZE - 10, arm, PixelUi.SMALL_UNIT,
                    Palette.WHITE, Palette.RANK_S_LIGHT);
        }
    }

    private Color rankMidColor(Rank rank) {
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

    private Color rankLightColor(Rank rank) {
        switch (rank) {
            case S:
                return Palette.RANK_S_LIGHT;
            case A:
                return Palette.RANK_A_LIGHT;
            case B:
                return Palette.RANK_B_LIGHT;
            default:
                return Palette.RANK_C_LIGHT;
        }
    }

    private Color rankDarkColor(Rank rank) {
        switch (rank) {
            case S:
                return Palette.RANK_S_DARK;
            case A:
                return Palette.RANK_A_DARK;
            case B:
                return Palette.RANK_B_DARK;
            default:
                return Palette.RANK_C_DARK;
        }
    }

    private void drawScoreBreakdown(Graphics2D g, int x, int y, int width,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus, int totalScore) {
        PixelUi.drawSubPanel(g, x, y, width, 114,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        int textX = x + 16;
        int textW = width - 32;
        drawScoreRow(g, textX, textW, y + 20, "Normal Enemy", "+" + enemyPoints, Palette.HUD_TEXT);
        drawScoreRow(g, textX, textW, y + 37, "Leviathan Boss", "+" + bossPoints, Palette.HUD_TEXT);
        drawScoreRow(g, textX, textW, y + 54, "Bonus Nyawa", "+" + lifeBonus, Palette.HUD_TEXT);
        drawScoreRow(g, textX, textW, y + 71, "Bonus Timer", "+" + timerBonus, Palette.HUD_TEXT);
        PixelUi.drawDivider(g, textX, y + 79, textW);
        drawScoreRow(g, textX, textW, y + 101, "TOTAL SCORE", String.valueOf(totalScore), Palette.HUD_ACCENT);
    }

    private void drawScoreRow(Graphics2D g, int x, int width, int y, String label, String value, Color color) {
        g.setColor(color);
        g.setFont(TEXT_FONT);
        g.drawString(label, x, y);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(value, x + width - metrics.stringWidth(value), y);
    }

    private void drawRoundAchievements(Graphics2D g, int x, int y, int width, int height,
            List<Achievement> roundAchievements) {
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "ACHIEVEMENT RONDE INI", SMALL_FONT, x + 14, y + 18);
        if (roundAchievements == null || roundAchievements.isEmpty()) {
            sprites.drawAchievementIcon(g, null, false, x + 14, y + 30, UI_ICON_SCALE);
            g.setColor(Palette.HUD_DIM);
            drawText(g, "Tidak ada achievement baru di ronde ini", SMALL_FONT, x + 46, y + 46);
            return;
        }
        int colWidth = (width - 28) / 2;
        int leftCount = (roundAchievements.size() + 1) / 2;
        int socketSize = UI_ICON_PIXELS + 4;
        for (int i = 0; i < roundAchievements.size(); i++) {
            int col = (i < leftCount) ? 0 : 1;
            int row = (col == 0) ? i : i - leftCount;
            int itemX = x + 14 + col * colWidth;
            int itemY = y + 24 + row * 26;
            Achievement ach = roundAchievements.get(i);
            PixelUi.drawSubPanel(g, itemX, itemY, socketSize, socketSize,
                    Palette.HUD_BACKGROUND, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);
            sprites.drawAchievementIcon(g, ach, true, itemX + 2, itemY + 2, UI_ICON_SCALE);
            g.setColor(Palette.HUD_TEXT);
            drawText(g, ach.getTitle(), SMALL_FONT, itemX + socketSize + 8, itemY + 15);
        }
    }

    private void drawResultChoices(Graphics2D g, int boxX, int y, int boxWidth) {
        int leftX = boxX + 76;
        PixelUi.drawKeycap(g, leftX, y, KEYCAP_WIDTH, KEYCAP_HEIGHT, "1", true);
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "Main lagi", TEXT_FONT, leftX + 36, y + 18);

        int rightX = boxX + 258;
        PixelUi.drawKeycap(g, rightX, y, KEYCAP_WIDTH, KEYCAP_HEIGHT, "2", false);
        g.setColor(Palette.HUD_TEXT);
        drawText(g, "Kembali ke menu", TEXT_FONT, rightX + 36, y + 18);
    }

    /**
     * HUD di atas map: nyawa & bom per player di kiri, score di tengah, timer di kanan,
     * serta bar nyawa Leviathan di bawah setelah arena boss dimasuki.
     */
    public void drawHud(Graphics2D g, FrameSnapshot snapshot, int width, AnimationState anim) {
        g.setColor(Palette.HUD_BACKGROUND);
        g.fillRect(0, 0, width, HUD_HEIGHT);
        g.setColor(Palette.UI_BORDER_GOLD_DARK);
        g.fillRect(0, HUD_HEIGHT - 4, width, 2);
        g.setColor(Palette.OUTLINE);
        g.fillRect(0, HUD_HEIGHT - 2, width, 2);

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
        g.setColor(Palette.OUTLINE);
        g.fillRect(barX - 2, 30, TIMER_BAR_WIDTH + 4, TIMER_BAR_HEIGHT + 4);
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

    private void drawErrorBanner(Graphics2D g, String error, int width, int topY) {
        if (error == null) {
            return;
        }
        String[] lines = error.split("\n");
        g.setFont(SMALL_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int maxLineWidth = 0;
        for (String line : lines) {
            maxLineWidth = Math.max(maxLineWidth, metrics.stringWidth(line));
        }
        int bannerW = Math.min(width - MARGIN * 2, maxLineWidth + 32);
        int bannerH = lines.length * 16 + 14;
        int bannerX = (width - bannerW) / 2;
        PixelUi.drawSubPanel(g, bannerX, topY, bannerW, bannerH,
                Palette.UI_ERROR_BG, Palette.ERROR_TEXT, Palette.UI_ERROR_BORDER);
        g.setColor(Palette.HUD_TEXT);
        int lineY = topY + 18;
        for (String line : lines) {
            drawCenteredIn(g, line, SMALL_FONT, bannerX, bannerW, lineY);
            lineY += 16;
        }
    }

    private void drawShadowedCentered(Graphics2D g, String text, Font font, Color color, int width, int y) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        int x = (width - metrics.stringWidth(text)) / 2;
        g.setColor(Palette.OUTLINE);
        g.drawString(text, x + 2, y + 2);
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
}
