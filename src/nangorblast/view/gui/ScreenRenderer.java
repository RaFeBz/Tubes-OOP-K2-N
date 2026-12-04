package nangorblast.view.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import nangorblast.bomb.BombType;
import nangorblast.bonus.Achievement;
import nangorblast.bonus.EasterEggManager;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Leaderboard;
import nangorblast.bonus.Rank;
import nangorblast.controller.MapSelector;
import nangorblast.core.Game;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
import nangorblast.map.MapValidator;
import nangorblast.powerup.PowerUpType;

/**
 * Menggambar seluruh layar dan HUD bergaya arcade 16-bit: menu utama terpusat, How to Play,
 * Leaderboard tersendiri, Achievements tersendiri, Pilih Map 2-panel dengan Live Preview,
 * Map Maker, pause, input nama arcade, layar hasil WIN/LOSE, HUD permainan, dan pesan error.
 * Nomor tombol sama dengan CliView agar alur CLI dan GUI tetap konsisten.
 */
public class ScreenRenderer {

    public static final int HUD_HEIGHT = 72;
    public static final Font HEADING_FONT = GameFonts.HEADING;
    public static final Font SUBTITLE_FONT = GameFonts.SUBTITLE;
    public static final Font TEXT_FONT = GameFonts.BODY;
    public static final Font BODY_MEDIUM_FONT = GameFonts.BODY_MEDIUM;
    public static final Font SMALL_FONT = GameFonts.LABEL;
    public static final Font LABEL_MEDIUM_FONT = GameFonts.LABEL_MEDIUM;
    public static final Font TIP_FONT = GameFonts.SMALL;
    public static final Font TIP_MEDIUM_FONT = GameFonts.SMALL_MEDIUM;
    public static final Font MICRO_FONT = GameFonts.MICRO;
    public static final Font EDITOR_HINT_FONT = GameFonts.bold(10.5f);
    public static final Font HUD_FONT = GameFonts.HUD;
    public static final Font SCORE_FONT = GameFonts.SCORE;

    public static final int LINE_HEIGHT = 20;
    public static final int MARGIN = 24;
    public static final int ICON = 16;
    public static final int UI_ICON_SCALE = 2;
    public static final int UI_ICON_PIXELS = SpriteLibrary.UI_ICON_SIZE * UI_ICON_SCALE;
    public static final int LARGE_UI_ICON_SCALE = 3;
    public static final int LARGE_UI_ICON_PIXELS = SpriteLibrary.UI_ICON_SIZE * LARGE_UI_ICON_SCALE;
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

    // Jumlah pilihan di layar menu utama, pause, layar hasil, dan modal konfirmasi keluar.
    public static final int MAIN_MENU_COUNT = 7;
    public static final int PAUSE_MENU_COUNT = 3;
    public static final int RESULT_MENU_COUNT = 2;
    public static final int EXIT_CONFIRM_OPTION_COUNT = 2;

    // Ukuran panel layar menu utama, leaderboard, achievements, pause, input nama, hasil, dan modal keluar.
    public static final int MENU_BOX_WIDTH = 388;
    public static final int MENU_PANEL_HEIGHT = 358;
    public static final int MENU_PANEL_Y = 120;
    public static final int LEADERBOARD_PANEL_WIDTH = 548;
    public static final int LEADERBOARD_SELECTOR_Y = 56;
    public static final int LEADERBOARD_SELECTOR_HEIGHT = 38;
    public static final int LEADERBOARD_PANEL_HEIGHT = 376;
    public static final int LEADERBOARD_PANEL_Y = 102;
    public static final int ACHIEVEMENT_PANEL_WIDTH = 636;
    public static final int ACHIEVEMENT_PANEL_HEIGHT = 426;
    public static final int ACHIEVEMENT_PANEL_Y = 66;
    public static final int KEYCAP_WIDTH = 28;
    public static final int KEYCAP_HEIGHT = 26;
    public static final int KEYCAP_HINT_HEIGHT = 21;
    public static final int KEYCAP_HINT_PAD_X = 6;
    public static final int KEYCAP_HINT_MIN_WIDTH = 22;
    public static final int KEYCAP_HINT_LABEL_GAP = 6;
    public static final int KEYCAP_HINT_ITEM_GAP = 14;
    public static final int PAUSE_BOX_WIDTH = 396;
    public static final int PAUSE_BOX_HEIGHT = 278;
    public static final int EXIT_CONFIRM_BOX_WIDTH = 430;
    public static final int EXIT_CONFIRM_BOX_HEIGHT = 218;
    public static final int NAME_BOX_WIDTH = 496;
    public static final int NAME_BOX_HEIGHT = 316;
    public static final int LETTER_SLOT_WIDTH = 74;
    public static final int LETTER_SLOT_HEIGHT = 80;
    public static final int LETTER_SLOT_GAP = 26;
    public static final int RESULT_BOX_WIDTH = 540;
    public static final int RESULT_BOX_HEIGHT = 500;
    public static final int RESULT_BOX_Y = 14;
    public static final int RESULT_MESSAGE_MAX_WIDTH = 396;
    public static final int RANK_BADGE_SIZE = 82;
    public static final int MUTE_BADGE_WIDTH = 74;
    public static final int MUTE_BADGE_HEIGHT = 20;
    public static final int LEGEND_COLUMNS = 7;
    public static final int TOP_MEDAL_COUNT = 3;

    // Timing sekuens animasi layar hasil (judul pop-in -> 4 baris count-up -> bantingan stempel Rank).
    public static final double RESULT_TITLE_POP_SECONDS = 0.18;
    public static final double RESULT_TALLY_START_SECONDS = 0.18;
    public static final double RESULT_ROW_NONZERO_SECONDS = 0.32;
    public static final double RESULT_ROW_ZERO_SECONDS = 0.08;
    public static final double RESULT_RANK_PRE_DELAY_SECONDS = 0.09;
    public static final double RESULT_RANK_SLAM_SECONDS = 0.24;
    public static final double RESULT_RANK_SPARK_START_SECONDS = 0.05;
    public static final double RESULT_RANK_SPARK_SECONDS = 0.44;
    public static final double RESULT_ANIMATION_SETTLED = 10.0;

    // Ukuran panel layar Map Maker dan Pilih Map 2-panel (B03).
    public static final int EDITOR_CELL_SIZE = 32;
    public static final int EDITOR_MARGIN = 12;
    public static final int EDITOR_STATUS_Y = 30;
    public static final int EDITOR_STATUS_HEIGHT = 30;
    public static final int EDITOR_TOP_Y = 66;
    public static final int EDITOR_MIDDLE_HEIGHT = 348;
    public static final int EDITOR_GRID_PANEL_WIDTH = 476;
    public static final int EDITOR_SIDEBAR_GAP = 6;
    public static final int EDITOR_GRID_OFFSET_X = 18;
    public static final int EDITOR_GRID_OFFSET_Y = 20;
    public static final int EDITOR_MSG_Y = 420;
    public static final int EDITOR_MSG_HEIGHT = 122;
    public static final int EDITOR_MSG_LINE_STEP = 18;
    public static final int EDITOR_MAX_HIDDEN_ROWS = 5;
    public static final int EDITOR_MINI_ICON_SIZE = 16;
    public static final int MAP_SELECT_MARGIN = 14;
    public static final int MAP_SELECT_PANEL_GAP = 12;
    public static final int MAP_SELECT_LEFT_WIDTH = 264;
    public static final int MAP_SELECT_PANEL_Y = 74;
    public static final int MAP_SELECT_PANEL_HEIGHT = 402;
    public static final int MAP_SELECT_VISIBLE_ROWS = 6;
    public static final int MAP_PREVIEW_CELL_SIZE = 24;
    public static final int EDITOR_BRUSH_COUNT = 12;
    public static final int EDITOR_LEGEND_ROWS = 6;
    public static final double CURSOR_PULSE_SPEED = 7.0;
    public static final String FOOTER_TEXT = "K2-N \u00B7 IF2010 2026";

    private static final String EDITOR_ERROR_PREFIX = "[!]";
    private static final String EDITOR_SUCCESS_PREFIX = "OK:";
    private static final char[] EDITOR_BRUSH_SYMBOLS = {
        MapLoader.DESTRUCTIBLE, MapLoader.REINFORCED, MapLoader.INDESTRUCTIBLE,
        MapLoader.FLOOR, MapLoader.WATER, MapLoader.SWITCH,
        MapLoader.GATE_CLOSED, MapLoader.GATE_OPEN, MapLoader.PLAYER_SPAWN,
        MapLoader.ENEMY_SPAWN, MapLoader.BOSS_SPAWN, MapLoader.EXIT
    };
    private static final String[] EDITOR_BRUSH_LABELS = {
        "D Peti", "R Besi", "# Karang", ". Lantai", "W Air", "S Switch",
        "G Tutup", "g Buka", "P Deeper", "E Enemy", "B Leviathan", "X Exit"
    };
    private static final String[] EDITOR_BRUSH_SHORT_NAMES = {
        "Peti", "Besi", "Karang", "Lantai", "Air", "Switch",
        "Tutup", "Buka", "Deeper", "Enemy", "Boss", "Exit"
    };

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
    public static final int NANI_SUBTITLE_Y_OFFSET = 62;
    public static final int DEFAULT_SUBTITLE_Y_OFFSET = 68;
    public static final int NANI_TEXT_Y_OFFSET = 72;

    private static final String[] MENU_KEYS = {"1", "2", "3", "4", "5", "6", "0"};
    private static final String[] MENU_LABELS = {
        "Start Game",
        "Start Co-op",
        "Map Maker",
        "How to Play",
        "Leaderboard",
        "Achievements",
        "Exit"
    };

    private static final String[] PAUSE_KEYS = {"1", "2", "3"};
    private static final String[] PAUSE_LABELS = {
        "Lanjut",
        "Restart",
        "Kembali ke menu"
    };

    // Pasangan keycap badge seragam untuk seluruh layar GUI (tanpa pemisah "|").
    private static final String[] MENU_HINT_KEYS = {"W/S", "Enter", "0-6", "M"};
    private static final String[] MENU_HINT_LABELS = {"Pilih", "Buka", "Pintasan", "Mute"};
    private static final String[] MAP_SELECT_HINT_KEYS = {"W/S", "Enter", "0-9", "Esc"};
    private static final String[] MAP_SELECT_HINT_LABELS = {"Pilih", "Main", "Pintasan", "Kembali"};
    private static final String[] BACK_PREVIEW_HINT_KEYS = {"Enter", "Esc"};
    private static final String[] BACK_PREVIEW_HINT_LABELS = {"Kembali", "Batal"};
    private static final String[] LEADERBOARD_HINT_KEYS = {"A/D", "Esc / Enter"};
    private static final String[] LEADERBOARD_HINT_LABELS = {"Ganti Map", "Kembali"};
    private static final String[] ACHIEVEMENTS_HINT_KEYS = {"Esc / Enter"};
    private static final String[] ACHIEVEMENTS_HINT_LABELS = {"Kembali ke Menu"};
    private static final String[] HTP_CONTROLS_HINT_KEYS = {"Esc / X", "M", "W/S + Enter"};
    private static final String[] HTP_CONTROLS_HINT_LABELS = {"Pause", "Mute / Unmute", "Menu"};
    private static final String[] HTP_RETURN_HINT_KEYS = {"Tombol Apa Saja"};
    private static final String[] HTP_RETURN_HINT_LABELS = {"Kembali ke Menu"};
    private static final String[] PAUSE_HINT_KEYS = {"W/S", "Enter", "Esc"};
    private static final String[] PAUSE_HINT_LABELS = {"Pilih", "Konfirmasi", "Lanjut"};
    private static final String[] NAME_INPUT_HINT_KEYS = {"W/S", "A/D", "Spasi / Enter"};
    private static final String[] NAME_INPUT_HINT_LABELS = {"Huruf", "Posisi", "Simpan"};
    private static final String[] RESULT_HINT_KEYS = {"A/D", "Enter"};
    private static final String[] RESULT_HINT_LABELS = {"Pilih", "Konfirmasi"};
    private static final String[] EXIT_CONFIRM_HINT_KEYS = {"A/D", "Enter", "Esc"};
    private static final String[] EXIT_CONFIRM_HINT_LABELS = {"Pilih", "Konfirmasi", "Batal"};

    // Posisi horizontal dan radius gelembung dekorasi Blue Resort yang deterministik.
    private static final int[] BUBBLE_X = {42, 118, 210, 326, 444, 548, 624, 276};
    private static final int[] BUBBLE_RADIUS = {4, 6, 5, 7, 4, 6, 5, 4};
    private static final double[] BUBBLE_PHASE = {0.0, 1.3, 2.7, 0.8, 3.4, 1.9, 2.2, 4.1};

    private final SpriteRenderer sprites;

    public ScreenRenderer(SpriteRenderer sprites) {
        this.sprites = sprites;
    }

    /**
     * Mengembalikan simbol legenda untuk indeks kuas Map Maker (0 sampai EDITOR_BRUSH_COUNT - 1).
     */
    public static char getEditorBrushSymbol(int index) {
        return EDITOR_BRUSH_SYMBOLS[normalizeBrushIndex(index)];
    }

    /**
     * Mengembalikan label ringkas untuk indeks kuas Map Maker (misalnya "D Peti").
     */
    public static String getEditorBrushLabel(int index) {
        return EDITOR_BRUSH_LABELS[normalizeBrushIndex(index)];
    }

    private static int normalizeBrushIndex(int index) {
        int mod = index % EDITOR_BRUSH_COUNT;
        return (mod < 0) ? (mod + EDITOR_BRUSH_COUNT) : mod;
    }

    /**
     * Layar judul 16-bit: latar Blue Resort dengan ombak, diorama kiri-kanan, gelembung naik,
     * logo pixel gradasi matahari, Deeper dan musuh, serta satu panel MENU terpusat dengan 7 opsi.
     */
    public void drawMenu(Graphics2D g, int width, int height, String error, int selectedIndex, double time) {
        drawMenu(g, width, height, error, 1.0f, selectedIndex, false, time);
    }

    /**
     * Layar judul 16-bit dengan dukungan alpha fade-out pada banner error sementara.
     */
    public void drawMenu(Graphics2D g, int width, int height, String error, float errorAlpha,
            int selectedIndex, double time) {
        drawMenu(g, width, height, error, errorAlpha, selectedIndex, false, time);
    }

    /**
     * Layar judul 16-bit lengkap dengan diorama Blue Resort kiri-kanan dan lencana status MUTED.
     */
    public void drawMenu(Graphics2D g, int width, int height, String error, float errorAlpha,
            int selectedIndex, boolean muted, double time) {
        drawSeaBackground(g, width, height);
        drawWaveLayers(g, width, height, time, 0, 2);
        drawRisingBubbles(g, width, height, time);
        drawMenuDiorama(g, width, height, time);
        drawWaveLayers(g, width, height, time, 2, 3);

        drawTitleCast(g, width, time);
        int bob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * TITLE_BOB_PIXELS);
        int logoY = 18 + bob;
        PixelFont.drawGradientCentered(g, "NANGOR BLAST", 0, width, logoY, LOGO_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 5);
        drawLogoSparkles(g, width, logoY, time);
        PixelUi.drawRibbon(g, width / 2, 78, 204, 24, "BLUE RESORT",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_TEXT);

        int boxX = (width - MENU_BOX_WIDTH) / 2;
        drawMainMenuPanel(g, boxX, MENU_PANEL_Y, MENU_BOX_WIDTH, MENU_PANEL_HEIGHT, selectedIndex, time);

        drawErrorBanner(g, error, errorAlpha, width, MENU_PANEL_Y + MENU_PANEL_HEIGHT + 8);
        drawFooter(g, width, height);
        if (muted) {
            drawMuteBadge(g, width - MUTE_BADGE_WIDTH - 12, height - MUTE_BADGE_HEIGHT - 8);
        }
    }

    /**
     * Dekorasi diorama 16-bit khas Blue Resort di ruang kiri dan kanan bawah-tengah di belakang panel MENU:
     * sisi kiri berisi karang bertingkat, rumput laut bergoyang, gerbang bambu, peti kayu, kerang switch,
     * dan pelampung Exit mengapung; sisi kanan menampilkan karang pantai, peti kayu, dan boss Leviathan
     * muncul dari balik ombak disertai gelembung naik.
     */
    private void drawMenuDiorama(Graphics2D g, int width, int height, double time) {
        drawLeftMenuDiorama(g, height, time);
        drawRightMenuDiorama(g, width, height, time);
    }

    private void drawLeftMenuDiorama(Graphics2D g, int height, double time) {
        // Rumput laut pixel-art bergoyang pelan di belakang karang kiri.
        drawSeaweedStalk(g, 18, 378, 10, 0.0, time, Palette.BOSS_FIN_DARK, Palette.GATE);
        drawSeaweedStalk(g, 48, 378, 8, 1.4, time, Palette.GATE_LINE, Palette.GATE_LIGHT);
        drawSeaweedStalk(g, 98, 412, 9, 2.5, time, Palette.BOSS_FIN_DARK, Palette.GATE);

        // Pilar gerbang bambu dan tumpukan peti kayu di atas teras karang kiri (ukuran kelipatan 16px).
        drawDioramaTile(g, MapLoader.GATE_CLOSED, 6, 310, 32, time);
        drawDioramaTile(g, MapLoader.GATE_CLOSED, 6, 342, 32, time);
        drawDioramaTile(g, MapLoader.DESTRUCTIBLE, 40, 342, 32, time);
        drawDioramaTile(g, MapLoader.DESTRUCTIBLE, 72, 342, 32, time);
        drawDioramaTile(g, MapLoader.DESTRUCTIBLE, 56, 310, 32, time);

        // Gundukan karang batu bertingkat dan lapisan pasir pantai kiri.
        drawSteppedReefMound(g, 0, 374, 108, height - 374, true);
        // Teras pasir kedua di kiri tengah agar Switch kerang duduk alami di atas pasir pantai.
        drawSteppedReefMound(g, 0, 424, 68, height - 424, true);
        drawSteppedReefMound(g, 0, 466, 134, height - 466, false);

        // Switch kerang di atas teras pasir kedua kiri.
        drawDioramaTile(g, MapLoader.SWITCH, 14, 398, 32, time);

        // Pelampung Exit mengapung pelan di ombak kiri bawah disertai garis buih.
        int buoyBob = (int) Math.round(Math.sin(time * 2.4) * 3.0);
        int buoyX = 76;
        int buoyY = 442 + buoyBob;
        sprites.drawExit(g, buoyX, buoyY, false, time);
        g.setColor(Palette.withAlpha(Palette.TSUNAMI_FOAM, 185));
        g.fillRect(buoyX + 6, buoyY + 42, 36, 3);
        g.setColor(Palette.withAlpha(Palette.WATER_WAVE, 175));
        g.fillRect(buoyX - 2, buoyY + 46, 52, 2);
    }

    private void drawRightMenuDiorama(Graphics2D g, int width, int height, double time) {
        // Rumput laut pixel-art di sisi kanan belakang.
        drawSeaweedStalk(g, width - 22, 414, 11, 0.9, time, Palette.BOSS_FIN_DARK, Palette.GATE);
        drawSeaweedStalk(g, width - 52, 420, 8, 2.2, time, Palette.GATE_LINE, Palette.GATE_LIGHT);

        // Sosok boss Leviathan (2x skala sprite asli = 96x96) muncul dramatis dari balik ombak menghadap kiri.
        int leviSize = SpriteRenderer.TILE_SIZE * 2;
        int leviBob = (int) Math.round(Math.sin(time * 1.8) * 5.0);
        int leviX = width - leviSize - 16;
        int leviY = 278 + leviBob;
        drawDioramaLeviathan(g, leviX, leviY, leviSize, time);

        // Gelembung air kecil naik di sekitar Leviathan.
        drawLeviathanBubbles(g, leviX, leviSize, time);

        // Riak buih pixel melengkung di garis air Leviathan (tanpa kotak persegi mengambang).
        int surfY = 368 + (int) Math.round(Math.sin(time * 2.6) * 2.0);
        g.setColor(Palette.withAlpha(Palette.WATER_WAVE, 195));
        g.fillRect(leviX + 2, surfY + 3, leviSize - 6, 4);
        g.fillRect(leviX - 6, surfY + 6, leviSize + 8, 3);
        g.setColor(Palette.withAlpha(Palette.TSUNAMI_FOAM, 225));
        g.fillRect(leviX + 6, surfY, 22, 3);
        g.fillRect(leviX + 36, surfY - 2, 28, 3);
        g.fillRect(leviX + 72, surfY + 1, 20, 3);

        // Gundukan karang pantai kanan bertingkat dengan 2 peti kayu rapi di atas teras pasir.
        drawSteppedReefMound(g, width - 114, 434, 114, height - 434, true);
        drawSteppedReefMound(g, width - 134, 476, 134, height - 476, false);
        drawDioramaTile(g, MapLoader.DESTRUCTIBLE, width - 90, 402, 32, time);
        drawDioramaTile(g, MapLoader.DESTRUCTIBLE, width - 54, 402, 32, time);
    }

    private void drawDioramaLeviathan(Graphics2D g, int x, int y, int size, double time) {
        double scale = size / (double) SpriteRenderer.TILE_SIZE;
        Graphics2D cg = (Graphics2D) g.create();
        try {
            // Klip di garis ombak bawah agar bayangan oval bawaan drawBossIcon tenggelam di bawah air.
            cg.clipRect(x - 6, y - 6, size + 12, size - 4);
            cg.translate(x + size, y);
            cg.scale(-scale, scale);
            sprites.drawBossIcon(cg, 0, 0, time);
        } finally {
            cg.dispose();
        }
    }

    private void drawLeviathanBubbles(Graphics2D g, int leviX, int leviSize, double time) {
        int[] offsetX = {-6, 18, leviSize - 18, leviSize + 4};
        double[] phases = {0.2, 1.8, 3.1, 4.7};
        int[] sizes = {6, 8, 6, 5};
        for (int i = 0; i < offsetX.length; i++) {
            double cycle = (time * 32.0 + phases[i] * 38.0) % 130.0;
            int by = 370 - (int) cycle;
            int sway = (int) Math.round(Math.sin(time * 3.0 + phases[i]) * 4.0);
            int bx = leviX + offsetX[i] + sway;
            int s = sizes[i];
            g.setColor(Palette.OUTLINE);
            g.fillRect(bx - 1, by - 1, s + 2, s + 2);
            g.setColor(Palette.withAlpha(Palette.WATER_WAVE, 195));
            g.fillRect(bx, by, s, s);
            g.setColor(Palette.WHITE);
            g.fillRect(bx + 1, by + 1, 2, 2);
        }
    }

    private void drawSeaweedStalk(Graphics2D g, int baseX, int baseY, int segments,
            double phase, double time, Color darkColor, Color lightColor) {
        int segH = 11;
        int segW = 9;
        for (int i = 0; i < segments; i++) {
            double sway = Math.sin(time * 2.1 + phase + i * 0.55) * (1.5 + i * 0.65);
            int sx = baseX + (int) Math.round(sway);
            int sy = baseY - (i + 1) * segH;
            g.setColor(Palette.OUTLINE);
            g.fillRect(sx - 2, sy - 1, segW + 4, segH + 2);
            g.setColor(darkColor);
            g.fillRect(sx, sy, segW, segH);
            g.setColor(lightColor);
            g.fillRect(sx + (i % 2 == 0 ? 1 : 4), sy + 2, 3, segH - 3);
        }
    }

    private void drawSteppedReefMound(Graphics2D g, int x, int y, int width, int height, boolean withSandCap) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int notch = 9;
        g.setColor(Palette.OUTLINE);
        g.fillRect(x + notch, y - 3, Math.max(0, width - notch), height + 3);
        g.fillRect(x, y + notch - 3, width, Math.max(0, height - notch + 3));

        g.setColor(Palette.CORAL_SHADOW);
        g.fillRect(x + notch, y, Math.max(0, width - notch - 3), height);
        g.fillRect(x, y + notch, Math.max(0, width - 3), Math.max(0, height - notch));

        g.setColor(Palette.CORAL);
        g.fillRect(x + notch, y, Math.max(0, width - notch - 9), Math.max(0, height - 6));
        g.fillRect(x, y + notch, Math.max(0, width - 9), Math.max(0, height - notch - 6));

        // Tekstur batu karang pixel-art agar selaras dengan tile IndestructibleBlock.
        g.setColor(Palette.CORAL_LIGHT);
        g.fillRect(x + notch + 6, y + 24, 12, 6);
        g.fillRect(x + 18, y + 48, 15, 6);
        g.setColor(Palette.CORAL_SHADOW);
        g.fillRect(x + 30, y + 36, 9, 9);
        if (width > 80) {
            g.fillRect(x + width - 36, y + 54, 12, 9);
        }

        if (withSandCap) {
            int capH = Math.min(20, height);
            g.setColor(Palette.SAND_DARK);
            g.fillRect(x + notch, y, Math.max(0, width - notch - 3), capH);
            g.setColor(Palette.SAND);
            g.fillRect(x + notch, y, Math.max(0, width - notch - 6), Math.max(4, capH - 5));
            g.setColor(Palette.SAND_LIGHT);
            g.fillRect(x + notch + 3, y + 2, Math.max(0, width - notch - 18), 4);
        }
    }

    private void drawDioramaTile(Graphics2D g, char symbol, int x, int y, int size, double time) {
        drawScaledMapTile(g, symbol, 0, 0, x, y, size, time);
    }

    private void drawTitleCast(Graphics2D g, int width, double time) {
        int leftBob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * 2.0);
        int rightBob = (int) Math.round(Math.cos(time * TITLE_BOB_SPEED) * 2.0);
        // Sisi kiri: ubur-ubur Patrol, Deeper P1, dan Normal Bomb bersumbu menyala.
        sprites.drawEnemy(g, FrameSnapshot.PATROL_ENEMY, 18, 16, time, 0);
        sprites.drawPlayerIcon(g, 0, 18, 76 + leftBob, false);
        sprites.drawBomb(g, FrameSnapshot.NORMAL_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1.0, 68, 86, time);
        // Sisi kanan: ubur-ubur Chase, Pumped Bomb, dan Deeper P2 menghadap kiri.
        sprites.drawEnemy(g, FrameSnapshot.CHASE_ENEMY, width - 66, 16, time, 2);
        sprites.drawBomb(g, FrameSnapshot.PUMPED_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1.0,
                width - 116, 86, time + 0.4);
        sprites.drawPlayerIcon(g, 1, width - 66, 76 + rightBob, true);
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

    private void drawMainMenuPanel(Graphics2D g, int x, int y, int width, int height,
            int selectedIndex, double time) {
        PixelUi.drawPanel(g, x, y, width, height);
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 136, 24, "MENU",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int slotX = x + 18;
        int slotW = width - 36;
        int slotH = 36;
        int rowStep = 41;
        int rowY = y + 22;
        FontMetrics fm = g.getFontMetrics(TEXT_FONT);

        for (int i = 0; i < MENU_LABELS.length; i++) {
            boolean selected = (i == selectedIndex);
            drawSelectionSlot(g, slotX, rowY, slotW, slotH, selected, false, time);
            PixelUi.drawKeycap(g, slotX + 22, rowY + (slotH - KEYCAP_HEIGHT) / 2,
                    KEYCAP_WIDTH, KEYCAP_HEIGHT, MENU_KEYS[i], selected);
            drawMainMenuIcon(g, i, slotX + 58, rowY + (slotH - UI_ICON_PIXELS) / 2);
            g.setColor(selected ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
            int textY = baselineCenter(rowY, slotH, fm);
            drawText(g, MENU_LABELS[i], TEXT_FONT, slotX + 92, textY);
            rowY += rowStep;
        }

        PixelUi.drawDivider(g, slotX, y + height - 42, slotW);
        drawKeycapHintRow(g, x + width / 2, y + height - 34, MENU_HINT_KEYS, MENU_HINT_LABELS, slotW);
    }

    private void drawMainMenuIcon(Graphics2D g, int menuIndex, int x, int y) {
        if (menuIndex <= 3) {
            sprites.drawMenuIcon(g, menuIndex, x, y, UI_ICON_SCALE);
        } else if (menuIndex == 4) {
            sprites.drawMedalIcon(g, 0, x, y, UI_ICON_SCALE);
        } else if (menuIndex == 5) {
            sprites.drawAchievementIcon(g, Achievement.PLUS_ULTRA, true, x, y, UI_ICON_SCALE);
        } else {
            sprites.drawMenuIcon(g, 4, x, y, UI_ICON_SCALE);
        }
    }

    /**
     * Layar khusus TOP 5 LEADERBOARD (delegasi ke tampilan per map default Blue Resort).
     */
    public void drawLeaderboard(Graphics2D g, int width, int height,
            List<HighScoreEntry> leaderboard, double time) {
        List<String> defaultMaps = new ArrayList<>();
        defaultMaps.add(MapSelector.DEFAULT_MAP_LABEL);
        drawLeaderboard(g, width, height, defaultMaps, 0, leaderboard, time);
    }

    /**
     * Layar khusus TOP 5 LEADERBOARD per map: bar selector map horizontal berbingkai 16-bit di atas tabel,
     * tabel Top 5 bersih dan lega dengan medali top 3, serta petunjuk navigasi kiri/kanan di bawah.
     */
    public void drawLeaderboard(Graphics2D g, int width, int height,
            List<String> mapNames, int selectedMapIndex,
            List<HighScoreEntry> leaderboard, double time) {
        drawSeaBackground(g, width, height);
        drawWaves(g, width, height, time);
        drawRisingBubbles(g, width, height, time);

        PixelFont.drawGradientCentered(g, "LEADERBOARD", 0, width, 14, LARGE_HEADING_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 4);

        int boxX = (width - LEADERBOARD_PANEL_WIDTH) / 2;
        drawLeaderboardSelectorBar(g, boxX, LEADERBOARD_SELECTOR_Y, LEADERBOARD_PANEL_WIDTH,
                LEADERBOARD_SELECTOR_HEIGHT, mapNames, selectedMapIndex, time);

        int boxY = LEADERBOARD_PANEL_Y;
        PixelUi.drawPanel(g, boxX, boxY, LEADERBOARD_PANEL_WIDTH, LEADERBOARD_PANEL_HEIGHT);

        int innerX = boxX + 20;
        int innerW = LEADERBOARD_PANEL_WIDTH - 40;
        int colRankX = innerX + 12;
        int colNameX = innerX + 86;
        int colScoreRightX = innerX + 340;
        int colTimeRightX = innerX + innerW - 18;

        g.setColor(Palette.WATER_WAVE);
        drawText(g, "RANK", SMALL_FONT, colRankX + 2, boxY + 28);
        drawText(g, "NAMA", SMALL_FONT, colNameX, boxY + 28);
        drawRightAligned(g, "SCORE", SMALL_FONT, colScoreRightX, boxY + 28);
        drawRightAligned(g, "SISA WAKTU", SMALL_FONT, colTimeRightX, boxY + 28);
        PixelUi.drawDivider(g, innerX, boxY + 38, innerW);

        int rowY = boxY + 48;
        int rowH = 54;
        int rowStep = 60;
        FontMetrics entryFm = g.getFontMetrics(HEADING_FONT);
        FontMetrics timeFm = g.getFontMetrics(SUBTITLE_FONT);
        boolean anyFilled = leaderboard != null && !leaderboard.isEmpty();

        for (int i = 0; i < Leaderboard.MAX_ENTRIES; i++) {
            boolean filled = leaderboard != null && i < leaderboard.size();
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(innerX, rowY, innerW, rowH);
            if (filled && i == 0) {
                g.setColor(Palette.withAlpha(Palette.MEDAL_GOLD, 34));
                g.fillRect(innerX, rowY, innerW, rowH);
                g.setColor(Palette.UI_BORDER_GOLD);
                g.drawRect(innerX, rowY, innerW - 1, rowH - 1);
            } else {
                g.setColor(Palette.UI_BORDER_STEEL_DARK);
                g.drawRect(innerX, rowY, innerW - 1, rowH - 1);
            }

            if (i < TOP_MEDAL_COUNT) {
                sprites.drawMedalIcon(g, i, colRankX + 4, rowY + (rowH - LARGE_UI_ICON_PIXELS) / 2,
                        LARGE_UI_ICON_SCALE);
            } else {
                Color badgeColor = filled ? Palette.WATER_WAVE : Palette.HUD_DIM;
                PixelFont.drawCentered(g, "#" + (i + 1), colRankX, 44,
                        rowY + (rowH - PixelFont.measureHeight(PixelUi.SMALL_UNIT)) / 2,
                        PixelUi.SMALL_UNIT, badgeColor, null, 1);
            }

            int mainBaseline = baselineCenter(rowY, rowH, entryFm);
            int timeBaseline = baselineCenter(rowY, rowH, timeFm);
            if (filled) {
                HighScoreEntry entry = leaderboard.get(i);
                Color rowColor = leaderboardRowColor(i);
                g.setColor(rowColor);
                drawText(g, entry.getName(), HEADING_FONT, colNameX, mainBaseline);
                drawRightAligned(g, String.format("%05d", entry.getScore()),
                        HEADING_FONT, colScoreRightX, mainBaseline);
                g.setColor(i == 0 ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
                drawRightAligned(g, entry.getRemainingSeconds() + " dtk",
                        SUBTITLE_FONT, colTimeRightX, timeBaseline);
            } else {
                g.setColor(Palette.HUD_DIM);
                drawText(g, "---", HEADING_FONT, colNameX, mainBaseline);
                drawRightAligned(g, "00000", HEADING_FONT, colScoreRightX, mainBaseline);
                drawRightAligned(g, "-- dtk", SUBTITLE_FONT, colTimeRightX, timeBaseline);
            }
            rowY += rowStep;
        }

        if (!anyFilled) {
            g.setColor(Palette.HUD_MUTED_TEXT);
            drawCenteredIn(g, "Belum ada rekor di map ini.", TIP_FONT,
                    boxX, LEADERBOARD_PANEL_WIDTH, boxY + LEADERBOARD_PANEL_HEIGHT - 12);
        }

        drawKeycapHintRow(g, width / 2, height - 58, LEADERBOARD_HINT_KEYS, LEADERBOARD_HINT_LABELS);
        drawFooter(g, width, height);
    }

    /**
     * Bar selector map persegi panjang horizontal berbingkai 16-bit tepat di atas tabel Top 5:
     * panah kiri, nama map + badge DEFAULT/CUSTOM + indikator halaman di tengah, dan panah kanan.
     */
    private void drawLeaderboardSelectorBar(Graphics2D g, int x, int y, int width, int height,
            List<String> mapNames, int selectedMapIndex, double time) {
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_INNER, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);

        int mapCount = (mapNames == null || mapNames.isEmpty()) ? 1 : mapNames.size();
        int activeIndex = Math.max(0, Math.min(mapCount - 1, selectedMapIndex));
        boolean canSwitch = mapCount > 1;
        String rawName = (mapNames == null || mapNames.isEmpty())
                ? MapSelector.DEFAULT_MAP_LABEL
                : mapNames.get(activeIndex);
        boolean isDefault = (activeIndex == 0 && MapSelector.DEFAULT_MAP_LABEL.equals(rawName));
        String displayName = isDefault ? "Blue Resort" : rawName;
        String pageLabel = (activeIndex + 1) + " / " + mapCount;

        int centerY = y + height / 2;
        int arrowBob = canSwitch ? (int) Math.round(Math.sin(time * ARROW_BOB_SPEED) * 1.5) : 0;
        Color arrowColor = canSwitch ? Palette.HUD_ACCENT : Palette.HUD_DIM;
        drawLeftPixelArrow(g, x + 16 - arrowBob, centerY, arrowColor);
        drawRightPixelArrow(g, x + width - 24 + arrowBob, centerY, arrowColor);

        FontMetrics nameFm = g.getFontMetrics(SUBTITLE_FONT);
        FontMetrics pageFm = g.getFontMetrics(SMALL_FONT);
        int badgeW = 70;
        int badgeH = 20;
        int gap = 12;
        int pageW = pageFm.stringWidth(pageLabel);
        int availableCenterW = width - 84;
        int maxNameW = Math.max(80, availableCenterW - badgeW - pageW - gap * 2);
        String fittedName = fitText(displayName, nameFm, maxNameW);
        int nameW = nameFm.stringWidth(fittedName);

        int totalW = nameW + gap + badgeW + gap + pageW;
        int startX = x + (width - totalW) / 2;

        g.setColor(Palette.HUD_ACCENT);
        drawText(g, fittedName, SUBTITLE_FONT, startX, baselineCenter(y, height, nameFm));

        int badgeX = startX + nameW + gap;
        int badgeY = y + (height - badgeH) / 2;
        drawStatusBadge(g, badgeX, badgeY, badgeW, badgeH,
                isDefault ? "DEFAULT" : "CUSTOM",
                isDefault ? Palette.UI_RIBBON_BG : Palette.UI_BADGE_CUSTOM_BG,
                isDefault ? Palette.UI_BORDER_GOLD : Palette.UI_BADGE_CUSTOM_BORDER,
                isDefault ? Palette.HUD_ACCENT : Palette.WHITE);

        int pageX = badgeX + badgeW + gap;
        g.setColor(Palette.WATER_WAVE);
        drawText(g, pageLabel, SMALL_FONT, pageX, baselineCenter(y, height, pageFm));
    }

    /**
     * Layar khusus ACHIEVEMENTS: header + progres X/7, progress bar, ikon trofi/gembok 36x36 yang jelas,
     * serta nama, deskripsi, dan status TERBUKA/TERKUNCI tiap achievement.
     */
    public void drawAchievements(Graphics2D g, int width, int height,
            Set<Achievement> unlocked, double time) {
        drawSeaBackground(g, width, height);
        drawWaves(g, width, height, time);
        drawRisingBubbles(g, width, height, time);

        PixelFont.drawGradientCentered(g, "ACHIEVEMENTS", 0, width, 12, HEADING_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);

        Achievement[] all = Achievement.values();
        int unlockedCount = (unlocked == null) ? 0 : unlocked.size();

        int boxX = (width - ACHIEVEMENT_PANEL_WIDTH) / 2;
        int boxY = ACHIEVEMENT_PANEL_Y;
        PixelUi.drawPanel(g, boxX, boxY, ACHIEVEMENT_PANEL_WIDTH, ACHIEVEMENT_PANEL_HEIGHT);
        PixelUi.drawRibbon(g, width / 2, boxY - 12, 214, 24,
                "PROGRES " + unlockedCount + "/" + all.length,
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int innerX = boxX + 18;
        int innerW = ACHIEVEMENT_PANEL_WIDTH - 36;
        drawAchievementProgressBar(g, innerX, boxY + 22, innerW, 12, unlockedCount, all.length);

        int rowY = boxY + 42;
        int rowH = 48;
        int rowStep = 53;
        int socketSize = LARGE_UI_ICON_PIXELS + 6;
        FontMetrics titleFm = g.getFontMetrics(TEXT_FONT);
        FontMetrics descFm = g.getFontMetrics(TIP_MEDIUM_FONT);

        for (int i = 0; i < all.length; i++) {
            Achievement ach = all[i];
            boolean isUnlocked = unlocked != null && unlocked.contains(ach);
            drawAchievementRow(g, ach, isUnlocked, innerX, rowY, innerW, rowH, socketSize, titleFm, descFm);
            rowY += rowStep;
        }

        drawKeycapHintRow(g, width / 2, height - 50, ACHIEVEMENTS_HINT_KEYS, ACHIEVEMENTS_HINT_LABELS);
        drawFooter(g, width, height);
    }

    private void drawAchievementProgressBar(Graphics2D g, int x, int y, int width, int height,
            int unlockedCount, int total) {
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, width, height);
        g.setColor(Palette.UI_PANEL_SLOT);
        g.fillRect(x + 2, y + 2, width - 4, height - 4);
        double ratio = (total <= 0) ? 0.0 : Math.min(1.0, unlockedCount / (double) total);
        int fillW = (int) Math.round((width - 4) * ratio);
        if (fillW > 0) {
            g.setColor(Palette.UI_BORDER_GOLD);
            g.fillRect(x + 2, y + 2, fillW, height - 4);
            g.setColor(Palette.UI_BORDER_GOLD_LIGHT);
            g.fillRect(x + 2, y + 2, fillW, 2);
        }
    }

    private void drawAchievementRow(Graphics2D g, Achievement achievement, boolean unlocked,
            int x, int y, int width, int height, int socketSize, FontMetrics titleFm, FontMetrics descFm) {
        g.setColor(unlocked ? Palette.UI_PANEL_INNER : Palette.UI_PANEL_SLOT);
        g.fillRect(x, y, width, height);
        g.setColor(unlocked ? Palette.UI_BORDER_GOLD : Palette.UI_BORDER_STEEL_DARK);
        g.drawRect(x, y, width - 1, height - 1);

        int socketX = x + 6;
        int socketY = y + (height - socketSize) / 2;
        Color borderLight = unlocked ? Palette.UI_BORDER_GOLD_LIGHT : Palette.LOCK_LIGHT;
        Color borderDark = unlocked ? Palette.UI_BORDER_GOLD_DARK : Palette.LOCK_DARK;
        PixelUi.drawSubPanel(g, socketX, socketY, socketSize, socketSize,
                Palette.HUD_BACKGROUND, borderLight, borderDark);
        sprites.drawAchievementIcon(g, achievement, unlocked, socketX + 3, socketY + 3, LARGE_UI_ICON_SCALE);

        int badgeW = 90;
        int badgeH = 24;
        int badgeX = x + width - badgeW - 10;
        int badgeY = y + (height - badgeH) / 2;
        drawStatusBadge(g, badgeX, badgeY, badgeW, badgeH,
                unlocked ? "TERBUKA" : "TERKUNCI",
                unlocked ? Palette.UI_BADGE_UNLOCKED_BG : Palette.HUD_BACKGROUND,
                unlocked ? Palette.UI_BADGE_UNLOCKED_BORDER : Palette.LOCK_MID,
                unlocked ? Palette.WHITE : Palette.HUD_MUTED_TEXT);

        int textX = socketX + socketSize + 12;
        int maxTextW = badgeX - textX - 10;
        g.setColor(unlocked ? Palette.HUD_ACCENT : Palette.HUD_MUTED_TEXT);
        drawText(g, fitText(achievement.getTitle(), titleFm, maxTextW), TEXT_FONT, textX, y + 21);
        g.setColor(unlocked ? Palette.HUD_TEXT : Palette.HUD_MUTED_TEXT);
        drawText(g, fitText(achievement.getDescription(), descFm, maxTextW), TIP_MEDIUM_FONT, textX, y + 40);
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
        drawWaveLayers(g, width, height, time, 0, 3);
    }

    private void drawWaveLayers(Graphics2D g, int width, int height, double time, int fromLayer, int toLayerExclusive) {
        Color[] colors = {Palette.WATER_DARK, Palette.WATER, Palette.WATER_WAVE};
        int start = Math.max(0, fromLayer);
        int end = Math.min(colors.length, toLayerExclusive);
        for (int layer = start; layer < end; layer++) {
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
     * Layar How to Play lega (tanpa kotak Achievements): tujuan game, kontrol P1/P2 + Pause/Mute,
     * dan legenda 14 sprite dengan ikon besar dan label jelas terbaca.
     */
    public void drawHowToPlay(Graphics2D g, int width, int height, double time) {
        drawSeaBackground(g, width, height);
        drawRisingBubbles(g, width, height, time);

        PixelFont.drawGradientCentered(g, "HOW TO PLAY", 0, width, 12, HEADING_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);
        g.setColor(Palette.HUD_TEXT);
        drawCentered(g, "Kalahkan 5 Normal Enemy dan boss Leviathan, lalu capai pintu keluar (X)",
                SMALL_FONT, width, 52);
        drawCentered(g, "sebelum timer 300 detik habis.",
                SMALL_FONT, width, 70);

        drawControlsPanel(g, 18, 92, width - 36, 158);
        drawLegendPanel(g, 18, 272, width - 36, 220, time);

        drawKeycapHintRow(g, width / 2, height - 50, HTP_RETURN_HINT_KEYS, HTP_RETURN_HINT_LABELS);
        drawFooter(g, width, height);
    }

    private void drawControlsPanel(Graphics2D g, int x, int y, int width, int height) {
        PixelUi.drawPanel(g, x, y, width, height,
                Palette.UI_BORDER_STEEL, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 144, 22, "KONTROL",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int leftColX = x + 20;
        int rightColX = x + width / 2 + 12;
        int colY = y + 34;
        drawControlColumn(g, "P1", Palette.P1_SUIT, Palette.OUTLINE, leftColX, colY,
                "WASD / B", "Gerak / Pasang bomb",
                "R / E / T", "Normal / Pumped / Remote",
                "Q", "Ledakkan Remote Bomb");
        drawControlColumn(g, "P2", Palette.P2_SUIT, Palette.WHITE, rightColX, colY,
                "IJKL / N", "Gerak / Pasang bomb",
                "U / O / Y", "Normal / Pumped / Remote",
                "P", "Ledakkan Remote Bomb");

        PixelUi.drawDivider(g, x + 18, y + height - 42, width - 36);
        drawKeycapHintRow(g, x + width / 2, y + height - 34,
                HTP_CONTROLS_HINT_KEYS, HTP_CONTROLS_HINT_LABELS, width - 36);
    }

    private void drawControlColumn(Graphics2D g, String tag, Color badgeColor, Color tagColor, int x, int y,
            String key1, String desc1, String key2, String desc2, String key3, String desc3) {
        PixelUi.fillSteppedRect(g, x, y - 15, 34, 20, PixelUi.SMALL_UNIT, Palette.OUTLINE);
        g.setColor(badgeColor);
        g.fillRect(x + 2, y - 13, 30, 16);
        PixelFont.drawCentered(g, tag, x + 2, 30, y - 9, 1, tagColor, null, 0);

        int keyX = x + 42;
        int descX = keyX + 78;
        drawKeyDescLine(g, keyX, descX, y, key1, desc1);
        drawKeyDescLine(g, keyX, descX, y + 26, key2, desc2);
        drawKeyDescLine(g, keyX, descX, y + 52, key3, desc3);
    }

    private void drawKeyDescLine(Graphics2D g, int keyX, int descX, int y, String key, String desc) {
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, key, SMALL_FONT, keyX, y);
        g.setColor(Palette.HUD_TEXT);
        drawText(g, desc, LABEL_MEDIUM_FONT, descX, y);
    }

    private void drawLegendPanel(Graphics2D g, int x, int y, int width, int height, double time) {
        PixelUi.drawPanel(g, x, y, width, height,
                Palette.UI_BORDER_STEEL, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 204, 22, "LEGENDA OBJEK",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int tile = SpriteRenderer.TILE_SIZE;
        int innerX = x + 16;
        int innerW = width - 32;
        int rowOneY = y + 26;
        int rowTwoY = y + 122;

        drawLegendTileBackdrop(g, innerX, innerW, rowOneY);
        sprites.drawPlayerIcon(g, 0, legendX(innerX, innerW, 0), rowOneY);
        sprites.drawEnemy(g, FrameSnapshot.PATROL_ENEMY, legendX(innerX, innerW, 1), rowOneY, time, 0);
        sprites.drawEnemy(g, FrameSnapshot.CHASE_ENEMY, legendX(innerX, innerW, 2), rowOneY, time, 1);
        sprites.drawBossIcon(g, legendX(innerX, innerW, 3), rowOneY, time);
        sprites.drawBomb(g, FrameSnapshot.NORMAL_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1,
                legendX(innerX, innerW, 4), rowOneY, time);
        sprites.drawBomb(g, FrameSnapshot.PUMPED_BOMB, SpriteRenderer.FUSE_WARNING_SECONDS + 1,
                legendX(innerX, innerW, 5), rowOneY, time);
        sprites.drawBomb(g, FrameSnapshot.REMOTE_BOMB, 0, legendX(innerX, innerW, 6), rowOneY, time);
        String[] rowOneNames = {"Deeper", "Patrol", "Chase", "Leviathan", "Normal", "Pumped", "Remote"};
        drawLegendNames(g, innerX, innerW, rowOneNames, rowOneY + tile + 19);

        drawLegendTileBackdrop(g, innerX, innerW, rowTwoY);
        sprites.drawBlock(g, MapLoader.INDESTRUCTIBLE, legendX(innerX, innerW, 0), rowTwoY);
        sprites.drawBlock(g, MapLoader.DESTRUCTIBLE, legendX(innerX, innerW, 1), rowTwoY);
        sprites.drawWater(g, legendX(innerX, innerW, 2), rowTwoY, 0, time);
        sprites.drawGate(g, legendX(innerX, innerW, 3), rowTwoY, MapLoader.GATE_CLOSED, false);
        sprites.drawSwitch(g, legendX(innerX, innerW, 4), rowTwoY, false, time);
        sprites.drawExit(g, legendX(innerX, innerW, 5), rowTwoY, false, time);
        sprites.drawPowerUp(g, 'f', legendX(innerX, innerW, 6), rowTwoY, time, 0);
        String[] rowTwoNames = {"Karang", "Peti", "Air", "Gerbang", "Switch", "Exit", "Power-up"};
        drawLegendNames(g, innerX, innerW, rowTwoNames, rowTwoY + tile + 19);
    }

    private void drawLegendTileBackdrop(Graphics2D g, int innerX, int innerW, int rowY) {
        int tile = SpriteRenderer.TILE_SIZE;
        for (int i = 0; i < LEGEND_COLUMNS; i++) {
            int sx = legendX(innerX, innerW, i) - 3;
            int sy = rowY - 3;
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(sx, sy, tile + 6, tile + 6);
            g.setColor(Palette.UI_BORDER_STEEL_DARK);
            g.drawRect(sx, sy, tile + 5, tile + 5);
        }
    }

    private int legendX(int innerX, int innerW, int column) {
        int colW = innerW / LEGEND_COLUMNS;
        return innerX + column * colW + (colW - SpriteRenderer.TILE_SIZE) / 2;
    }

    private void drawLegendNames(Graphics2D g, int innerX, int innerW, String[] names, int y) {
        g.setFont(SMALL_FONT);
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(Palette.HUD_TEXT);
        for (int i = 0; i < names.length; i++) {
            int centerX = legendX(innerX, innerW, i) + SpriteRenderer.TILE_SIZE / 2;
            g.drawString(names[i], centerX - metrics.stringWidth(names[i]) / 2, y);
        }
    }

    /**
     * Layar Map Maker (B03) bergaya 16-bit Blue Resort: judul pixel, baris status spawn + kursor & kuas aktif,
     * pratinjau grid 14x10 dengan kursor berdenyut dan sprite asli, panel kontrol + legenda kuas + hidden power-up,
     * serta kotak pesan status/error multi-baris di bawah.
     */
    public void drawMapMaker(Graphics2D g, int width, int height, char[][] layout,
            Map<Position, PowerUpType> hiddenPowerUps, String status, String message,
            int cursorX, int cursorY, int brushIndex, double time) {
        drawMapMaker(g, width, height, layout, hiddenPowerUps, status, message, 1.0f,
                cursorX, cursorY, brushIndex, time);
    }

    /**
     * Layar Map Maker (B03) dengan dukungan alpha fade-out untuk pesan status/error sementara.
     */
    public void drawMapMaker(Graphics2D g, int width, int height, char[][] layout,
            Map<Position, PowerUpType> hiddenPowerUps, String status, String message, float messageAlpha,
            int cursorX, int cursorY, int brushIndex, double time) {
        drawSeaBackground(g, width, height);
        drawRisingBubbles(g, width, height, time);

        PixelFont.drawGradientCentered(g, "MAP MAKER", 0, width, 5, HEADING_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);

        int activeBrush = normalizeBrushIndex(brushIndex);
        drawEditorStatusBar(g, EDITOR_MARGIN, EDITOR_STATUS_Y, width - EDITOR_MARGIN * 2,
                EDITOR_STATUS_HEIGHT, layout, hiddenPowerUps, cursorX, cursorY, activeBrush, time);

        drawEditorGridPanel(g, EDITOR_MARGIN, EDITOR_TOP_Y, EDITOR_GRID_PANEL_WIDTH,
                EDITOR_MIDDLE_HEIGHT, layout, hiddenPowerUps, cursorX, cursorY, time);

        int sidebarX = EDITOR_MARGIN + EDITOR_GRID_PANEL_WIDTH + EDITOR_SIDEBAR_GAP;
        int sidebarW = width - sidebarX - EDITOR_MARGIN;
        drawEditorSidebar(g, sidebarX, EDITOR_TOP_Y, sidebarW, EDITOR_MIDDLE_HEIGHT,
                hiddenPowerUps, activeBrush, time);

        drawEditorMessageBox(g, EDITOR_MARGIN, EDITOR_MSG_Y, width - EDITOR_MARGIN * 2,
                EDITOR_MSG_HEIGHT, message, messageAlpha);
    }

    /**
     * Bar status atas Map Maker: 5 kotak badge syarat terpisah berstatus traffic-light di kiri
     * ([P], [E], [B], [X], [Remote]) dan kotak Kursor + ikon sprite 16x16 kuas aktif di kanan,
     * semuanya memiliki posisi Y dan tinggi yang 100% sejajar.
     */
    private void drawEditorStatusBar(Graphics2D g, int x, int y, int width, int height,
            char[][] layout, Map<Position, PowerUpType> hiddenPowerUps,
            int cursorX, int cursorY, int brushIndex, double time) {
        int playerCount = countLayoutSymbol(layout, MapLoader.PLAYER_SPAWN);
        int enemyCount = countLayoutSymbol(layout, MapLoader.ENEMY_SPAWN);
        int bossCount = countLayoutSymbol(layout, MapLoader.BOSS_SPAWN);
        int exitCount = countLayoutSymbol(layout, MapLoader.EXIT);
        boolean hasRemote = hiddenPowerUps != null
                && hiddenPowerUps.containsValue(PowerUpType.REMOTE_DETONATOR);

        int badgeGap = 5;
        int spawnBadgeW = 56;
        int remoteBadgeW = 114;
        int bx = x;

        drawRequirementBadge(g, bx, y, spawnBadgeW, height,
                "P " + playerCount + "/" + MapValidator.REQUIRED_PLAYER_SPAWNS,
                playerCount, MapValidator.REQUIRED_PLAYER_SPAWNS);
        bx += spawnBadgeW + badgeGap;
        drawRequirementBadge(g, bx, y, spawnBadgeW, height,
                "E " + enemyCount + "/" + MapValidator.REQUIRED_ENEMY_SPAWNS,
                enemyCount, MapValidator.REQUIRED_ENEMY_SPAWNS);
        bx += spawnBadgeW + badgeGap;
        drawRequirementBadge(g, bx, y, spawnBadgeW, height,
                "B " + bossCount + "/" + MapValidator.REQUIRED_BOSS_SPAWNS,
                bossCount, MapValidator.REQUIRED_BOSS_SPAWNS);
        bx += spawnBadgeW + badgeGap;
        drawRequirementBadge(g, bx, y, spawnBadgeW, height,
                "X " + exitCount + "/" + MapValidator.REQUIRED_EXITS,
                exitCount, MapValidator.REQUIRED_EXITS);
        bx += spawnBadgeW + badgeGap;
        drawRemoteBadge(g, bx, y, remoteBadgeW, height, hasRemote);

        int cursorBoxX = bx + remoteBadgeW + 8;
        int cursorBoxW = x + width - cursorBoxX;
        drawEditorCursorBrushBox(g, cursorBoxX, y, cursorBoxW, height, cursorX, cursorY, brushIndex, time);
    }

    private void drawRequirementBadge(Graphics2D g, int x, int y, int width, int height,
            String label, int current, int required) {
        Color bg;
        Color border;
        Color textColor;
        if (current == required) {
            bg = Palette.UI_STATUS_OK_BG;
            border = Palette.UI_STATUS_OK_BORDER;
            textColor = Palette.UI_STATUS_OK_TEXT;
        } else if (current > required) {
            bg = Palette.UI_STATUS_OVER_BG;
            border = Palette.UI_STATUS_OVER_BORDER;
            textColor = Palette.ERROR_TEXT;
        } else {
            bg = Palette.UI_STATUS_PENDING_BG;
            border = Palette.UI_STATUS_PENDING_BORDER;
            textColor = Palette.UI_STATUS_PENDING_TEXT;
        }
        drawEditorStatusPill(g, x, y, width, height, label, bg, border, textColor);
    }

    private void drawRemoteBadge(Graphics2D g, int x, int y, int width, int height, boolean hasRemote) {
        String label = hasRemote ? "Remote: Ada" : "Remote: Belum";
        Color bg = hasRemote ? Palette.UI_STATUS_OK_BG : Palette.UI_STATUS_PENDING_BG;
        Color border = hasRemote ? Palette.UI_STATUS_OK_BORDER : Palette.UI_STATUS_PENDING_BORDER;
        Color textColor = hasRemote ? Palette.UI_STATUS_OK_TEXT : Palette.UI_STATUS_PENDING_TEXT;
        drawEditorStatusPill(g, x, y, width, height, label, bg, border, textColor);
    }

    private void drawEditorStatusPill(Graphics2D g, int x, int y, int width, int height,
            String label, Color bg, Color border, Color textColor) {
        PixelUi.fillSteppedRect(g, x, y, width, height, PixelUi.SMALL_UNIT, Palette.OUTLINE);
        g.setColor(border);
        g.fillRect(x + 2, y + 2, width - 4, height - 4);
        g.setColor(bg);
        g.fillRect(x + 4, y + 4, width - 8, height - 8);
        FontMetrics fm = g.getFontMetrics(TIP_FONT);
        g.setColor(textColor);
        drawCenteredIn(g, label, TIP_FONT, x, width, baselineCenter(y, height, fm));
    }

    private void drawEditorCursorBrushBox(Graphics2D g, int x, int y, int width, int height,
            int cursorX, int cursorY, int brushIndex, double time) {
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_INNER, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);

        FontMetrics fm = g.getFontMetrics(TIP_FONT);
        int textY = baselineCenter(y, height, fm);
        String prefix = "Kursor ";
        String coords = "(" + cursorX + "," + cursorY + ")";
        int textStartX = x + 10;
        g.setColor(Palette.WATER_WAVE);
        drawText(g, prefix, TIP_FONT, textStartX, textY);
        int coordsX = textStartX + fm.stringWidth(prefix);
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, coords, TIP_FONT, coordsX, textY);

        int dividerX = x + 108;
        g.setColor(Palette.OUTLINE);
        g.fillRect(dividerX, y + 6, 1, height - 12);
        g.setColor(Palette.UI_BORDER_STEEL);
        g.fillRect(dividerX + 1, y + 6, 1, height - 12);

        int iconSize = EDITOR_MINI_ICON_SIZE;
        int iconX = dividerX + 10;
        int iconY = y + (height - iconSize) / 2;
        g.setColor(Palette.OUTLINE);
        g.fillRect(iconX - 1, iconY - 1, iconSize + 2, iconSize + 2);
        drawScaledMapTile(g, EDITOR_BRUSH_SYMBOLS[brushIndex], 0, 0, iconX, iconY, iconSize, time);

        int labelX = iconX + iconSize + 8;
        int maxLabelW = Math.max(30, x + width - labelX - 8);
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, fitText(EDITOR_BRUSH_LABELS[brushIndex], fm, maxLabelW), TIP_FONT, labelX, textY);
    }

    private static int countLayoutSymbol(char[][] layout, char symbol) {
        if (layout == null) {
            return 0;
        }
        int count = 0;
        for (int row = 0; row < layout.length; row++) {
            char[] line = layout[row];
            if (line == null) {
                continue;
            }
            for (int col = 0; col < line.length; col++) {
                if (line[col] == symbol) {
                    count++;
                }
            }
        }
        return count;
    }

    private void drawEditorGridPanel(Graphics2D g, int x, int y, int width, int height,
            char[][] layout, Map<Position, PowerUpType> hiddenPowerUps,
            int cursorX, int cursorY, double time) {
        PixelUi.drawPanel(g, x, y, width, height);
        int gridX = x + EDITOR_GRID_OFFSET_X;
        int gridY = y + EDITOR_GRID_OFFSET_Y;

        g.setFont(MICRO_FONT);
        FontMetrics metrics = g.getFontMetrics();
        for (int col = 0; col < GameMap.WIDTH; col++) {
            String label = String.valueOf(col);
            int lx = gridX + col * EDITOR_CELL_SIZE + (EDITOR_CELL_SIZE - metrics.stringWidth(label)) / 2;
            g.setColor(col == cursorX ? Palette.HUD_ACCENT : Palette.WATER_WAVE);
            g.drawString(label, lx, gridY - 4);
        }
        for (int row = 0; row < GameMap.HEIGHT; row++) {
            String label = String.valueOf(row);
            int lx = gridX - metrics.stringWidth(label) - 5;
            int ly = baselineCenter(gridY + row * EDITOR_CELL_SIZE, EDITOR_CELL_SIZE, metrics);
            g.setColor(row == cursorY ? Palette.HUD_ACCENT : Palette.WATER_WAVE);
            g.drawString(label, lx, ly);
        }

        int gridW = GameMap.WIDTH * EDITOR_CELL_SIZE;
        int gridH = GameMap.HEIGHT * EDITOR_CELL_SIZE;
        g.setColor(Palette.OUTLINE);
        g.fillRect(gridX - 1, gridY - 1, gridW + 2, gridH + 2);

        for (int row = 0; row < GameMap.HEIGHT; row++) {
            for (int col = 0; col < GameMap.WIDTH; col++) {
                char symbol = readLayoutCell(layout, col, row);
                int cellX = gridX + col * EDITOR_CELL_SIZE;
                int cellY = gridY + row * EDITOR_CELL_SIZE;
                PowerUpType hidden = (hiddenPowerUps == null) ? null : hiddenPowerUps.get(new Position(col, row));
                drawScaledMapTile(g, symbol, col, row, cellX, cellY, EDITOR_CELL_SIZE, time);
                if (symbol == MapLoader.DESTRUCTIBLE && hidden != null) {
                    drawHiddenPowerUpMarker(g, hidden, cellX, cellY, time);
                }
            }
        }

        // Garis kisi tipis supaya pembacaan koordinat (x, y) cepat dan akurat.
        g.setColor(Palette.withAlpha(Palette.OUTLINE, 95));
        for (int col = 1; col < GameMap.WIDTH; col++) {
            int gx = gridX + col * EDITOR_CELL_SIZE;
            g.drawLine(gx, gridY, gx, gridY + gridH - 1);
        }
        for (int row = 1; row < GameMap.HEIGHT; row++) {
            int gy = gridY + row * EDITOR_CELL_SIZE;
            g.drawLine(gridX, gy, gridX + gridW - 1, gy);
        }

        if (cursorX >= 0 && cursorX < GameMap.WIDTH && cursorY >= 0 && cursorY < GameMap.HEIGHT) {
            int activeX = gridX + cursorX * EDITOR_CELL_SIZE;
            int activeY = gridY + cursorY * EDITOR_CELL_SIZE;
            drawEditorCursor(g, activeX, activeY, time);
        }
    }

    /**
     * Bingkai kursor grid berdenyut kuning/putih dengan outline gelap dan siku sudut tegas
     * agar tetap kontras di atas pasir terang, air, maupun blok gelap.
     */
    private void drawEditorCursor(Graphics2D g, int cellX, int cellY, double time) {
        double pulse = 0.5 + 0.5 * Math.sin(time * CURSOR_PULSE_SPEED);
        int fillAlpha = 20 + (int) (26 * pulse);
        g.setColor(Palette.withAlpha(Palette.WHITE, fillAlpha));
        g.fillRect(cellX + 2, cellY + 2, EDITOR_CELL_SIZE - 4, EDITOR_CELL_SIZE - 4);

        g.setColor(Palette.OUTLINE);
        g.drawRect(cellX, cellY, EDITOR_CELL_SIZE - 1, EDITOR_CELL_SIZE - 1);

        Color frameColor = blendColor(Palette.HUD_ACCENT, Palette.WHITE, pulse);
        g.setColor(frameColor);
        g.drawRect(cellX + 1, cellY + 1, EDITOR_CELL_SIZE - 3, EDITOR_CELL_SIZE - 3);
        g.drawRect(cellX + 2, cellY + 2, EDITOR_CELL_SIZE - 5, EDITOR_CELL_SIZE - 5);

        int arm = 7;
        Color cornerColor = (pulse > 0.5) ? Palette.WHITE : Palette.HUD_ACCENT;
        g.setColor(cornerColor);
        g.fillRect(cellX + 1, cellY + 1, arm, 2);
        g.fillRect(cellX + 1, cellY + 1, 2, arm);
        g.fillRect(cellX + EDITOR_CELL_SIZE - arm - 1, cellY + 1, arm, 2);
        g.fillRect(cellX + EDITOR_CELL_SIZE - 3, cellY + 1, 2, arm);
        g.fillRect(cellX + 1, cellY + EDITOR_CELL_SIZE - 3, arm, 2);
        g.fillRect(cellX + 1, cellY + EDITOR_CELL_SIZE - arm - 1, 2, arm);
        g.fillRect(cellX + EDITOR_CELL_SIZE - arm - 1, cellY + EDITOR_CELL_SIZE - 3, arm, 2);
        g.fillRect(cellX + EDITOR_CELL_SIZE - 3, cellY + EDITOR_CELL_SIZE - arm - 1, 2, arm);
    }

    private Color blendColor(Color from, Color to, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        int r = (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * clamped);
        int gr = (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * clamped);
        int b = (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * clamped);
        return new Color(r, gr, b);
    }

    private char readLayoutCell(char[][] layout, int col, int row) {
        if (layout == null || row < 0 || row >= layout.length) {
            return MapLoader.FLOOR;
        }
        if (layout[row] == null || col < 0 || col >= layout[row].length) {
            return MapLoader.FLOOR;
        }
        return layout[row][col];
    }

    /**
     * Menggambar satu tile layout memakai SpriteRenderer pada ukuran cellSize x cellSize.
     * Dipakai bersama oleh Map Maker (32x32) dan Live Preview Pilih Map (24x24).
     */
    private void drawScaledMapTile(Graphics2D g, char symbol, int col, int row,
            int cellX, int cellY, int cellSize, double time) {
        double tileScale = cellSize / (double) SpriteRenderer.TILE_SIZE;
        Graphics2D cg = (Graphics2D) g.create();
        try {
            cg.clipRect(cellX, cellY, cellSize, cellSize);
            cg.translate(cellX, cellY);
            cg.scale(tileScale, tileScale);
            boolean alt = (col + row) % 2 == 1;
            switch (symbol) {
                case MapLoader.WATER:
                    sprites.drawWater(cg, 0, 0, row, time);
                    break;
                case MapLoader.SWITCH:
                    sprites.drawSwitch(cg, 0, 0, false, time);
                    break;
                case MapLoader.GATE_CLOSED:
                case MapLoader.GATE_OPEN:
                    sprites.drawGate(cg, 0, 0, symbol, false);
                    break;
                case MapLoader.INDESTRUCTIBLE:
                case MapLoader.DESTRUCTIBLE:
                case MapLoader.REINFORCED:
                    sprites.drawFloor(cg, 0, 0, alt);
                    sprites.drawBlock(cg, symbol, 0, 0);
                    break;
                case MapLoader.PLAYER_SPAWN:
                    sprites.drawFloor(cg, 0, 0, alt);
                    sprites.drawPlayerIcon(cg, 0, 0, 0);
                    break;
                case MapLoader.ENEMY_SPAWN:
                    sprites.drawFloor(cg, 0, 0, alt);
                    sprites.drawEnemy(cg, FrameSnapshot.PATROL_ENEMY, 0, 0, time, col * 7 + row * 13);
                    break;
                case MapLoader.BOSS_SPAWN:
                    sprites.drawFloor(cg, 0, 0, alt);
                    sprites.drawBossIcon(cg, 0, 0, time);
                    break;
                case MapLoader.EXIT:
                    sprites.drawFloor(cg, 0, 0, alt);
                    sprites.drawExit(cg, 0, 0, false, time);
                    break;
                default:
                    sprites.drawFloor(cg, 0, 0, alt);
                    break;
            }
        } finally {
            cg.dispose();
        }
    }

    private void drawHiddenPowerUpMarker(Graphics2D g, PowerUpType type, int cellX, int cellY, double time) {
        int alpha = 180 + (int) (75 * (0.5 + 0.5 * Math.sin(time * SPARKLE_SPEED)));
        g.setColor(Palette.withAlpha(Palette.POWER_UP, alpha));
        g.drawRect(cellX + 1, cellY + 1, EDITOR_CELL_SIZE - 3, EDITOR_CELL_SIZE - 3);
        g.drawRect(cellX + 2, cellY + 2, EDITOR_CELL_SIZE - 5, EDITOR_CELL_SIZE - 5);

        int badgeSize = 14;
        int bx = cellX + EDITOR_CELL_SIZE - badgeSize - 1;
        int by = cellY + 1;
        g.setColor(Palette.OUTLINE);
        g.fillRect(bx, by, badgeSize, badgeSize);
        g.setColor(Palette.POWER_UP);
        g.fillRect(bx + 1, by + 1, badgeSize - 2, badgeSize - 2);
        g.setColor(Palette.OUTLINE);
        g.setFont(MICRO_FONT);
        String sym = String.valueOf(type.getSymbol());
        FontMetrics fm = g.getFontMetrics();
        int tx = bx + (badgeSize - fm.stringWidth(sym)) / 2;
        int ty = baselineCenter(by, badgeSize, fm);
        g.drawString(sym, tx, ty);
    }

    private void drawEditorSidebar(Graphics2D g, int x, int y, int width, int height,
            Map<Position, PowerUpType> hiddenPowerUps, int activeBrush, double time) {
        PixelUi.drawPanel(g, x, y, width, height,
                Palette.UI_BORDER_STEEL, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        int innerX = x + 10;
        int innerW = width - 20;

        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "LEGENDA KUAS", SMALL_FONT, innerX + 2, y + 26);
        int colGap = 4;
        int colW = (innerW - colGap) / 2;
        int legendY = y + 34;
        int legendStep = 29;
        int slotH = 27;
        for (int row = 0; row < EDITOR_LEGEND_ROWS; row++) {
            int leftIndex = row;
            int rightIndex = row + EDITOR_LEGEND_ROWS;
            int rowY = legendY + row * legendStep;
            drawEditorLegendEntry(g, innerX, rowY, colW, slotH, leftIndex, leftIndex == activeBrush, time);
            drawEditorLegendEntry(g, innerX + colW + colGap, rowY, colW, slotH,
                    rightIndex, rightIndex == activeBrush, time);
        }

        PixelUi.drawDivider(g, innerX, y + 214, innerW);

        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "HIDDEN POWER-UP", SMALL_FONT, innerX + 2, y + 233);
        drawEditorHiddenList(g, innerX + 2, y + 252, innerW - 2, hiddenPowerUps);
    }

    private void drawEditorLegendEntry(Graphics2D g, int x, int y, int width, int height,
            int brushIndex, boolean selected, double time) {
        if (selected) {
            g.setColor(Palette.UI_PANEL_INNER);
            g.fillRect(x, y, width, height);
            g.setColor(Palette.withAlpha(Palette.UI_BORDER_GOLD, 42));
            g.fillRect(x + 1, y + 1, width - 2, height - 2);
            double pulse = 0.5 + 0.5 * Math.sin(time * CURSOR_PULSE_SPEED);
            Color border = blendColor(Palette.UI_BORDER_GOLD, Palette.UI_BORDER_GOLD_LIGHT, pulse);
            g.setColor(border);
            g.drawRect(x, y, width - 1, height - 1);
        } else {
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(x, y, width, height);
            g.setColor(Palette.UI_BORDER_STEEL_DARK);
            g.drawRect(x, y, width - 1, height - 1);
        }

        int iconSize = EDITOR_MINI_ICON_SIZE;
        int iconX = x + 4;
        int iconY = y + (height - iconSize) / 2;
        g.setColor(Palette.OUTLINE);
        g.fillRect(iconX - 1, iconY - 1, iconSize + 2, iconSize + 2);
        drawScaledMapTile(g, EDITOR_BRUSH_SYMBOLS[brushIndex], 0, 0, iconX, iconY, iconSize, time);

        int textX = iconX + iconSize + 5;
        int maxTextW = Math.max(18, x + width - textX - 2);
        g.setFont(MICRO_FONT);
        FontMetrics fm = g.getFontMetrics();
        String symbolText = String.valueOf(EDITOR_BRUSH_SYMBOLS[brushIndex]);
        g.setColor(selected ? Palette.HUD_ACCENT : Palette.WATER_WAVE);
        g.drawString(symbolText, textX, y + 10);
        g.setColor(selected ? Palette.WHITE : Palette.HUD_TEXT);
        g.drawString(fitText(EDITOR_BRUSH_SHORT_NAMES[brushIndex], fm, maxTextW), textX, y + 23);
    }

    private void drawMiniRightArrow(Graphics2D g, int x, int centerY, Color color) {
        g.setColor(color);
        g.fillRect(x, centerY - 3, 2, 7);
        g.fillRect(x + 2, centerY - 2, 1, 5);
        g.fillRect(x + 3, centerY - 1, 1, 3);
        g.fillRect(x + 4, centerY, 1, 1);
    }

    private void drawLeftPixelArrow(Graphics2D g, int x, int centerY, Color color) {
        int u = PixelUi.SMALL_UNIT;
        int levels = 4;
        for (int col = 0; col < levels; col++) {
            int halfRows = col;
            int rx = x + col * u;
            int ry = centerY - halfRows * u - u / 2;
            int rh = (halfRows * 2 + 1) * u;
            g.setColor(Palette.OUTLINE);
            g.fillRect(rx, ry - u, u, rh + u * 2);
            g.setColor(color);
            g.fillRect(rx, ry, u, rh);
        }
    }

    private void drawRightPixelArrow(Graphics2D g, int x, int centerY, Color color) {
        int u = PixelUi.SMALL_UNIT;
        int levels = 4;
        for (int col = 0; col < levels; col++) {
            int halfRows = levels - 1 - col;
            int rx = x + col * u;
            int ry = centerY - halfRows * u - u / 2;
            int rh = (halfRows * 2 + 1) * u;
            g.setColor(Palette.OUTLINE);
            g.fillRect(rx, ry - u, u, rh + u * 2);
            g.setColor(color);
            g.fillRect(rx, ry, u, rh);
        }
    }

    private void drawEditorHiddenList(Graphics2D g, int x, int startY, int maxWidth,
            Map<Position, PowerUpType> hiddenPowerUps) {
        List<String> entries = new ArrayList<>();
        if (hiddenPowerUps != null) {
            for (int row = 0; row < GameMap.HEIGHT; row++) {
                for (int col = 0; col < GameMap.WIDTH; col++) {
                    Position pos = new Position(col, row);
                    PowerUpType type = hiddenPowerUps.get(pos);
                    if (type != null) {
                        entries.add("(" + col + "," + row + ") " + formatPowerUpName(type));
                    }
                }
            }
        }
        if (entries.isEmpty()) {
            g.setColor(Palette.HUD_MUTED_TEXT);
            drawText(g, "Belum ada item.", TIP_MEDIUM_FONT, x, startY);
            g.setColor(Palette.WATER_WAVE);
            drawText(g, "Arahkan ke peti (D)", MICRO_FONT, x, startY + 20);
            drawText(g, "lalu tekan H.", MICRO_FONT, x, startY + 35);
            return;
        }
        int step = 17;
        int visible = Math.min(entries.size(), EDITOR_MAX_HIDDEN_ROWS);
        boolean overflow = entries.size() > EDITOR_MAX_HIDDEN_ROWS;
        int limit = overflow ? EDITOR_MAX_HIDDEN_ROWS - 1 : visible;
        FontMetrics tipMetrics = g.getFontMetrics(TIP_MEDIUM_FONT);
        for (int i = 0; i < limit; i++) {
            g.setColor(Palette.POWER_UP_LIGHT);
            drawText(g, fitText(entries.get(i), tipMetrics, maxWidth), TIP_MEDIUM_FONT, x, startY + i * step);
        }
        if (overflow) {
            int extra = entries.size() - limit;
            g.setColor(Palette.WATER_WAVE);
            drawText(g, "+" + extra + " lainnya...", MICRO_FONT, x, startY + limit * step);
        }
    }

    private static String formatPowerUpName(PowerUpType type) {
        switch (type) {
            case REMOTE_DETONATOR:
                return "Remote Det.";
            case BOMB_UP:
                return "Bomb Up";
            case FIRE_UP:
                return "Fire Up";
            case SPEED_UP:
                return "Speed Up";
            case HEART:
                return "Heart";
            default:
                return type.name();
        }
    }

    private void drawEditorMessageBox(Graphics2D g, int x, int y, int width, int height,
            String message, float messageAlpha) {
        boolean hasMessage = message != null && !message.trim().isEmpty() && messageAlpha > 0.0f;
        int textX = x + 14;
        int textMaxW = width - 28;
        int topTextY = y + 22;

        if (!hasMessage) {
            drawEditorInstructionsBox(g, x, y, width, height, textX, topTextY);
            return;
        }

        float clampedAlpha = Math.max(0.0f, Math.min(1.0f, messageAlpha));
        if (clampedAlpha < 1.0f) {
            drawEditorInstructionsBox(g, x, y, width, height, textX, topTextY);
        }

        boolean isError = message.trim().startsWith(EDITOR_ERROR_PREFIX);
        boolean isSuccess = message.trim().startsWith(EDITOR_SUCCESS_PREFIX);
        Color fill = Palette.UI_PANEL_SLOT;
        Color borderLight = Palette.UI_BORDER_STEEL_LIGHT;
        Color borderDark = Palette.UI_BORDER_STEEL_DARK;
        if (isError) {
            fill = Palette.UI_ERROR_BG;
            borderLight = Palette.ERROR_TEXT;
            borderDark = Palette.UI_ERROR_BORDER;
        } else if (isSuccess) {
            fill = Palette.UI_SUCCESS_BG;
            borderLight = Palette.GATE_LIGHT;
            borderDark = Palette.GATE_LINE;
        }

        Graphics2D copy = (Graphics2D) g.create();
        try {
            if (clampedAlpha < 1.0f) {
                copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clampedAlpha));
            }
            PixelUi.drawSubPanel(copy, x, y, width, height, fill, borderLight, borderDark);
            int maxLines = Math.max(1, (height - 16) / EDITOR_MSG_LINE_STEP);
            copy.setFont(TIP_FONT);
            FontMetrics metrics = copy.getFontMetrics();
            List<String> lines = wrapLines(message, metrics, textMaxW);
            int drawCount = Math.min(lines.size(), maxLines);
            boolean truncated = lines.size() > maxLines;
            int normalCount = truncated ? maxLines - 1 : drawCount;
            for (int i = 0; i < normalCount; i++) {
                if (isError && i == 0) {
                    copy.setColor(Palette.ERROR_TEXT);
                } else if (isSuccess && i == 0) {
                    copy.setColor(Palette.GATE_LIGHT);
                } else {
                    copy.setColor(Palette.HUD_TEXT);
                }
                copy.drawString(fitText(lines.get(i), metrics, textMaxW),
                        textX, topTextY + i * EDITOR_MSG_LINE_STEP);
            }
            if (truncated) {
                int remaining = lines.size() - normalCount;
                copy.setColor(Palette.HUD_ACCENT);
                copy.drawString("... (+" + remaining + " baris lagi)", textX,
                        topTextY + normalCount * EDITOR_MSG_LINE_STEP);
            }
        } finally {
            copy.dispose();
        }
    }

    /**
     * Kotak bawah PETUNJUK EDITOR dengan grid keycap 16-bit rapi (3 kolom terstruktur tanpa pemisah "|"),
     * sehingga tiap tombol memiliki lencana keycap gelap-berbingkai dengan teks emas dan penjelasan putih sejajar.
     */
    private void drawEditorInstructionsBox(Graphics2D g, int x, int y, int width, int height,
            int textX, int topTextY) {
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, "PETUNJUK EDITOR", SMALL_FONT, textX, y + 20);
        PixelUi.drawDivider(g, textX, y + 27, width - 28);

        int row1Y = y + 35;
        int rowStep = 26;
        int keyH = 21;
        int col1X = textX;
        int col2X = x + 224;
        int col3X = x + 482;

        drawEditorKeycapItem(g, col1X, row1Y, 92, keyH, "WASD / Panah", "Geser kursor");
        drawEditorKeycapItem(g, col1X, row1Y + rowStep, 92, keyH, "Q / E", "Ganti kuas");
        drawEditorKeycapItem(g, col1X, row1Y + rowStep * 2, 92, keyH, "Spasi / Enter", "Pasang kuas");

        drawEditorKeycapItem(g, col2X, row1Y, 74, keyH, "Bksp / Del", "Hapus ke lantai");
        drawEditorKeycapItem(g, col2X, row1Y + rowStep, 74, keyH, "H", "Pasang / ganti power-up");

        drawEditorKeycapItem(g, col3X, row1Y, 44, keyH, "F", "Simpan map");
        drawEditorKeycapItem(g, col3X, row1Y + rowStep, 44, keyH, "Esc", "Kembali ke menu");

        FontMetrics noteFm = g.getFontMetrics(MICRO_FONT);
        g.setColor(Palette.WATER_WAVE);
        drawText(g, "Syarat simpan: 1 P, 5 E, 1 B, 1 X, jalur terhubung, dan 1 Remote Detonator.",
                MICRO_FONT, col2X, baselineCenter(row1Y + rowStep * 2, keyH, noteFm));
    }

    private void drawEditorKeycapItem(Graphics2D g, int x, int y, int keyWidth, int keyHeight,
            String keyLabel, String description) {
        drawKeycapBadge(g, x, y, keyWidth, keyHeight, keyLabel);
        FontMetrics descFm = g.getFontMetrics(TIP_FONT);
        g.setColor(Palette.HUD_TEXT);
        drawText(g, description, TIP_FONT, x + keyWidth + 8, baselineCenter(y, keyHeight, descFm));
    }

    /**
     * Menggambar deretan pasangan lencana keycap (kotak gelap berbingkai + teks emas) diikuti teks
     * keterangan terang berbayangan tipis, otomatis terpusat di sekitar centerX.
     */
    public void drawKeycapHintRow(Graphics2D g, int centerX, int y, String[] keys, String[] labels) {
        drawKeycapHintRow(g, centerX, y, keys, labels, 0);
    }

    /**
     * Varian drawKeycapHintRow dengan batas lebar maksimum agar jarak antar pasangan keycap menyusut
     * rapi saat dipasang di dalam panel yang lebih sempit.
     */
    private void drawKeycapHintRow(Graphics2D g, int centerX, int y, String[] keys, String[] labels, int maxWidth) {
        if (keys == null || labels == null || keys.length == 0 || keys.length != labels.length) {
            return;
        }
        int count = keys.length;
        FontMetrics keyFm = g.getFontMetrics(MICRO_FONT);
        FontMetrics labelFm = g.getFontMetrics(TIP_FONT);
        int[] keyWidths = new int[count];
        int[] labelWidths = new int[count];
        int sumContent = 0;
        for (int i = 0; i < count; i++) {
            keyWidths[i] = Math.max(KEYCAP_HINT_MIN_WIDTH, keyFm.stringWidth(keys[i]) + KEYCAP_HINT_PAD_X * 2);
            labelWidths[i] = labelFm.stringWidth(labels[i]);
            sumContent += keyWidths[i] + labelWidths[i];
        }
        int labelGap = KEYCAP_HINT_LABEL_GAP;
        int itemGap = KEYCAP_HINT_ITEM_GAP;
        int totalW = sumContent + count * labelGap + Math.max(0, count - 1) * itemGap;
        if (maxWidth > 0 && totalW > maxWidth) {
            labelGap = 4;
            int availableForItemGaps = maxWidth - sumContent - count * labelGap;
            if (count > 1) {
                itemGap = Math.max(6, Math.min(KEYCAP_HINT_ITEM_GAP, availableForItemGaps / (count - 1)));
            }
            totalW = sumContent + count * labelGap + Math.max(0, count - 1) * itemGap;
        }

        int cursorX = centerX - totalW / 2;
        int textY = baselineCenter(y, KEYCAP_HINT_HEIGHT, labelFm);
        for (int i = 0; i < count; i++) {
            drawKeycapBadge(g, cursorX, y, keyWidths[i], KEYCAP_HINT_HEIGHT, keys[i]);
            int labelX = cursorX + keyWidths[i] + labelGap;
            g.setFont(TIP_FONT);
            g.setColor(Palette.withAlpha(Palette.OUTLINE, 200));
            g.drawString(labels[i], labelX + 1, textY + 1);
            g.setColor(Palette.HUD_TEXT);
            g.drawString(labels[i], labelX, textY);
            cursorX = labelX + labelWidths[i] + itemGap;
        }
    }

    private void drawKeycapBadge(Graphics2D g, int x, int y, int width, int height, String label) {
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, width, height);
        g.setColor(Palette.UI_BORDER_STEEL);
        g.fillRect(x + 1, y + 1, width - 2, height - 2);
        int faceH = Math.max(8, height - 4);
        g.setColor(Palette.HUD_BACKGROUND);
        g.fillRect(x + 1, y + 1, width - 2, faceH);
        g.setColor(Palette.UI_BORDER_STEEL_LIGHT);
        g.fillRect(x + 1, y + 1, width - 2, 1);
        g.fillRect(x + 1, y + 1, 1, faceH - 1);
        g.setColor(Palette.UI_BORDER_STEEL);
        g.fillRect(x + width - 2, y + 2, 1, faceH - 1);
        FontMetrics fm = g.getFontMetrics(MICRO_FONT);
        g.setColor(Palette.HUD_ACCENT);
        drawCenteredIn(g, label, MICRO_FONT, x + 1, width - 2, baselineCenter(y + 1, faceH, fm));
    }

    /**
     * Layar pemilihan map 2-panel ala stage selector 16-bit (B03):
     * - Panel kiri: daftar map bernomor dengan kursor emas + panah berayun dan opsi 0 Kembali ke menu.
     * - Panel kanan: Live Preview minimap 14x10 (SpriteRenderer) + badge DEFAULT/CUSTOM + ringkasan metadata.
     */
    public void drawMapSelection(Graphics2D g, int width, int height,
            List<String> mapNames, List<GamePanel.MapPreview> previews,
            String message, int selectedIndex, double time) {
        drawMapSelection(g, width, height, mapNames, previews, message, 1.0f, selectedIndex, time);
    }

    /**
     * Layar pemilihan map 2-panel dengan dukungan alpha fade-out untuk pesan error sementara.
     */
    public void drawMapSelection(Graphics2D g, int width, int height,
            List<String> mapNames, List<GamePanel.MapPreview> previews,
            String message, float messageAlpha, int selectedIndex, double time) {
        drawSeaBackground(g, width, height);
        drawWaves(g, width, height, time);
        drawRisingBubbles(g, width, height, time);

        int bob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * 2.5);
        PixelFont.drawGradientCentered(g, "PILIH MAP", 0, width, 16 + bob, LARGE_HEADING_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 4);

        int leftX = MAP_SELECT_MARGIN;
        int leftW = MAP_SELECT_LEFT_WIDTH;
        int rightX = leftX + leftW + MAP_SELECT_PANEL_GAP;
        int rightW = width - rightX - MAP_SELECT_MARGIN;
        int panelY = MAP_SELECT_PANEL_Y;
        int panelH = MAP_SELECT_PANEL_HEIGHT;

        drawMapSelectionListPanel(g, leftX, panelY, leftW, panelH, mapNames, selectedIndex, time);
        drawMapPreviewPanel(g, rightX, panelY, rightW, panelH, mapNames, previews, selectedIndex, time);

        int hintY = panelY + panelH + 16;
        if (message != null && !message.isEmpty() && messageAlpha > 0.0f) {
            if (messageAlpha < 1.0f) {
                drawKeycapHintRow(g, width / 2, hintY, MAP_SELECT_HINT_KEYS, MAP_SELECT_HINT_LABELS);
            }
            drawErrorBanner(g, message, messageAlpha, width, panelY + panelH + 8);
        } else {
            drawKeycapHintRow(g, width / 2, hintY, MAP_SELECT_HINT_KEYS, MAP_SELECT_HINT_LABELS);
        }
        drawFooter(g, width, height);
    }

    private void drawMapSelectionListPanel(Graphics2D g, int x, int y, int width, int height,
            List<String> mapNames, int selectedIndex, double time) {
        PixelUi.drawPanel(g, x, y, width, height);
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 168, 22, "DAFTAR MAP",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        int innerX = x + 14;
        int innerW = width - 28;
        int count = (mapNames == null) ? 0 : mapNames.size();
        int listStartY = y + 26;
        int slotH = 40;
        int rowStep = 45;
        FontMetrics fm = g.getFontMetrics(TEXT_FONT);

        if (count == 0) {
            g.setColor(Palette.HUD_MUTED_TEXT);
            drawCenteredIn(g, "Belum ada map.", TEXT_FONT, x, width, y + 140);
        } else {
            int windowStart = computeScrollWindowStart(selectedIndex, count, MAP_SELECT_VISIBLE_ROWS);
            int windowEnd = Math.min(count, windowStart + MAP_SELECT_VISIBLE_ROWS);
            for (int i = windowStart; i < windowEnd; i++) {
                int slotIdx = i - windowStart;
                int rowY = listStartY + slotIdx * rowStep;
                int choiceNumber = i + 1;
                boolean selected = (choiceNumber == selectedIndex);
                drawSelectionSlot(g, innerX, rowY, innerW, slotH, selected, false, time);

                String num = String.valueOf(choiceNumber);
                int keyW = Math.max(KEYCAP_WIDTH, num.length() * 12 + 12);
                PixelUi.drawKeycap(g, innerX + 20, rowY + (slotH - KEYCAP_HEIGHT) / 2,
                        keyW, KEYCAP_HEIGHT, num, selected);

                String rawName = mapNames.get(i);
                String displayName = (i == 0 && MapSelector.DEFAULT_MAP_LABEL.equals(rawName))
                        ? "Blue Resort" : rawName;
                int textX = innerX + 20 + keyW + 10;
                int textY = baselineCenter(rowY, slotH, fm);
                g.setColor(selected ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
                drawText(g, fitText(displayName, fm, innerW - (textX - innerX) - 8), TEXT_FONT, textX, textY);
            }
            if (count > MAP_SELECT_VISIBLE_ROWS) {
                g.setColor(Palette.WATER_WAVE);
                String pageInfo = (windowStart + 1) + "-" + windowEnd + " / " + count;
                drawCenteredIn(g, pageInfo, MICRO_FONT, x, width, y + height - 76);
            }
        }

        int dividerY = y + height - 66;
        PixelUi.drawDivider(g, innerX, dividerY, innerW);

        int backY = dividerY + 10;
        boolean backSelected = (selectedIndex == 0);
        drawSelectionSlot(g, innerX, backY, innerW, 40, backSelected, false, time);
        PixelUi.drawKeycap(g, innerX + 20, backY + (40 - KEYCAP_HEIGHT) / 2,
                KEYCAP_WIDTH, KEYCAP_HEIGHT, "0", backSelected);
        g.setColor(backSelected ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
        drawText(g, "Kembali ke menu", TEXT_FONT, innerX + 58, baselineCenter(backY, 40, fm));
    }

    private int computeScrollWindowStart(int selectedIndex, int count, int visibleRows) {
        if (count <= visibleRows || selectedIndex <= 0) {
            return 0;
        }
        int zeroIdx = selectedIndex - 1;
        int start = zeroIdx - visibleRows / 2;
        return Math.max(0, Math.min(count - visibleRows, start));
    }

    private void drawMapPreviewPanel(Graphics2D g, int x, int y, int width, int height,
            List<String> mapNames, List<GamePanel.MapPreview> previews, int selectedIndex, double time) {
        PixelUi.drawPanel(g, x, y, width, height,
                Palette.UI_BORDER_STEEL, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        PixelUi.drawRibbon(g, x + width / 2, y - 12, 206, 22, "PRATINJAU MAP",
                Palette.UI_RIBBON_BG, Palette.UI_RIBBON_LIGHT, Palette.UI_RIBBON_DARK, Palette.HUD_ACCENT);

        if (selectedIndex == 0) {
            drawBackToMenuPreview(g, x, y, width, height, time);
            return;
        }

        int idx = selectedIndex - 1;
        GamePanel.MapPreview preview = (previews != null && idx >= 0 && idx < previews.size())
                ? previews.get(idx) : null;
        String fallbackName = (mapNames != null && idx >= 0 && idx < mapNames.size())
                ? mapNames.get(idx) : "Map";
        String title = (preview != null && !preview.getDisplayName().isEmpty())
                ? preview.getDisplayName() : fallbackName;
        boolean isDefault = (preview != null) ? preview.isDefaultMap() : (idx == 0);

        int innerX = x + 16;
        int innerW = width - 32;
        int badgeW = 78;
        int badgeH = 22;
        int badgeX = innerX + innerW - badgeW;
        int badgeY = y + 22;
        drawStatusBadge(g, badgeX, badgeY, badgeW, badgeH,
                isDefault ? "DEFAULT" : "CUSTOM",
                isDefault ? Palette.UI_RIBBON_BG : Palette.UI_BADGE_CUSTOM_BG,
                isDefault ? Palette.UI_BORDER_GOLD : Palette.UI_BADGE_CUSTOM_BORDER,
                isDefault ? Palette.HUD_ACCENT : Palette.WHITE);

        FontMetrics titleFm = g.getFontMetrics(SUBTITLE_FONT);
        g.setColor(Palette.HUD_ACCENT);
        drawText(g, fitText(title, titleFm, badgeX - innerX - 10), SUBTITLE_FONT,
                innerX, baselineCenter(badgeY, badgeH, titleFm));

        int gridW = GameMap.WIDTH * MAP_PREVIEW_CELL_SIZE;
        int gridH = GameMap.HEIGHT * MAP_PREVIEW_CELL_SIZE;
        int gridX = x + (width - gridW) / 2;
        int gridY = y + 52;
        drawMinimapGrid(g, gridX, gridY, gridW, gridH, preview, time);

        int metaY = gridY + gridH + 10;
        int metaH = y + height - metaY - 14;
        drawMapMetadataBox(g, innerX, metaY, innerW, metaH, preview);
    }

    private void drawMinimapGrid(Graphics2D g, int gridX, int gridY, int gridW, int gridH,
            GamePanel.MapPreview preview, double time) {
        g.setColor(Palette.OUTLINE);
        g.fillRect(gridX - 2, gridY - 2, gridW + 4, gridH + 4);
        g.setColor(Palette.UI_BORDER_GOLD_DARK);
        g.drawRect(gridX - 1, gridY - 1, gridW + 1, gridH + 1);

        if (preview == null || !preview.hasLayout()) {
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(gridX, gridY, gridW, gridH);
            g.setColor(Palette.ERROR_TEXT);
            drawCenteredIn(g, "Pratinjau tidak tersedia", SUBTITLE_FONT, gridX, gridW, gridY + gridH / 2 - 4);
            g.setColor(Palette.HUD_MUTED_TEXT);
            drawCenteredIn(g, "File map rusak atau belum lengkap.", SMALL_FONT, gridX, gridW, gridY + gridH / 2 + 20);
            return;
        }

        char[][] layout = preview.getLayout();
        for (int row = 0; row < GameMap.HEIGHT; row++) {
            for (int col = 0; col < GameMap.WIDTH; col++) {
                char symbol = readLayoutCell(layout, col, row);
                int cellX = gridX + col * MAP_PREVIEW_CELL_SIZE;
                int cellY = gridY + row * MAP_PREVIEW_CELL_SIZE;
                drawScaledMapTile(g, symbol, col, row, cellX, cellY, MAP_PREVIEW_CELL_SIZE, time);
            }
        }
    }

    private void drawMapMetadataBox(Graphics2D g, int x, int y, int width, int height,
            GamePanel.MapPreview preview) {
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);

        int leftX = x + 12;
        int rightX = x + width / 2 - 24;
        int row1Y = y + 29;
        int row2Y = y + 56;

        if (preview == null || !preview.hasLayout()) {
            g.setColor(Palette.HUD_MUTED_TEXT);
            drawCenteredIn(g, "Metadata map tidak dapat dibaca.", SMALL_FONT, x, width, y + height / 2 + 5);
            return;
        }

        drawMetaStat(g, leftX, row1Y, "Ukuran: ", preview.getWidth() + "x" + preview.getHeight());
        drawMetaStat(g, rightX, row1Y, "Musuh: ",
                preview.getNormalEnemyCount() + " Normal, " + preview.getBossCount() + " Boss");
        drawMetaStat(g, leftX, row2Y, "Air / Peti: ",
                preview.getWaterCount() + " / " + preview.getCrateCount());
        drawMetaStat(g, rightX, row2Y, "Gerbang / Switch: ",
                preview.getGateCount() + " / " + preview.getSwitchCount());
    }

    private void drawMetaStat(Graphics2D g, int x, int y, String label, String value) {
        g.setFont(SMALL_FONT);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Palette.WATER_WAVE);
        g.drawString(label, x, y);
        g.setColor(Palette.HUD_TEXT);
        g.drawString(value, x + fm.stringWidth(label), y);
    }

    private void drawBackToMenuPreview(Graphics2D g, int x, int y, int width, int height, double time) {
        int centerX = x + width / 2;
        int centerY = y + height / 2;
        int cardW = width - 56;
        int cardH = 186;
        int cardX = x + 28;
        int cardY = centerY - cardH / 2;
        PixelUi.drawSubPanel(g, cardX, cardY, cardW, cardH,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);

        int iconSize = SpriteLibrary.UI_ICON_SIZE * LARGE_UI_ICON_SCALE;
        int bob = (int) Math.round(Math.sin(time * TITLE_BOB_SPEED) * 2.0);
        sprites.drawMenuIcon(g, 4, centerX - iconSize / 2, cardY + 26 + bob, LARGE_UI_ICON_SCALE);

        g.setColor(Palette.HUD_ACCENT);
        drawCenteredIn(g, "KEMBALI KE MENU UTAMA", SUBTITLE_FONT, cardX, cardW, cardY + 96);
        g.setColor(Palette.HUD_TEXT);
        drawCenteredIn(g, "Batal memilih map dan kembali", SMALL_FONT, cardX, cardW, cardY + 122);
        drawKeycapHintRow(g, centerX, cardY + 142, BACK_PREVIEW_HINT_KEYS, BACK_PREVIEW_HINT_LABELS, cardW - 24);
    }

    /**
     * Slot pilihan seragam bergaya 16-bit dengan bingkai emas berdenyut dan panah pixel berayun.
     */
    private void drawSelectionSlot(Graphics2D g, int x, int y, int width, int height,
            boolean selected, boolean compactArrow, double time) {
        if (!selected) {
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(x, y, width, height);
            return;
        }
        g.setColor(Palette.UI_PANEL_INNER);
        g.fillRect(x, y, width, height);
        g.setColor(Palette.withAlpha(Palette.UI_BORDER_GOLD, 38));
        g.fillRect(x + 2, y + 2, width - 4, height - 4);

        double pulse = 0.5 + 0.5 * Math.sin(time * CURSOR_PULSE_SPEED);
        Color borderTop = blendColor(Palette.UI_BORDER_GOLD, Palette.UI_BORDER_GOLD_LIGHT, pulse);
        g.setColor(Palette.OUTLINE);
        g.drawRect(x, y, width - 1, height - 1);
        g.setColor(borderTop);
        g.drawRect(x + 1, y + 1, width - 3, height - 3);
        g.setColor(Palette.UI_BORDER_GOLD_DARK);
        g.drawLine(x + 2, y + height - 2, x + width - 2, y + height - 2);
        g.drawLine(x + width - 2, y + 2, x + width - 2, y + height - 2);

        int arrowBob = (int) Math.round(Math.sin(time * ARROW_BOB_SPEED) * 1.5);
        int centerY = y + height / 2;
        if (compactArrow) {
            drawMiniRightArrow(g, x + 5 + arrowBob, centerY, Palette.HUD_ACCENT);
        } else {
            drawRightPixelArrow(g, x + 6 + arrowBob, centerY, Palette.HUD_ACCENT);
        }
    }

    private void drawStatusBadge(Graphics2D g, int x, int y, int width, int height,
            String text, Color bg, Color border, Color textColor) {
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, width, height);
        g.setColor(border);
        g.fillRect(x + 1, y + 1, width - 2, height - 2);
        g.setColor(bg);
        g.fillRect(x + 3, y + 3, width - 6, height - 6);
        FontMetrics fm = g.getFontMetrics(MICRO_FONT);
        g.setColor(textColor);
        drawCenteredIn(g, text, MICRO_FONT, x, width, baselineCenter(y, height, fm));
    }

    /**
     * Memecah teks multi-baris berdasarkan '\n' dan membungkus baris yang melebihi maxWidth
     * agar pesan validasi panjang tidak terpotong keluar kotak.
     */
    private List<String> wrapLines(String text, FontMetrics metrics, int maxWidth) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return result;
        }
        String[] paragraphs = text.split("\n", -1);
        for (String paragraph : paragraphs) {
            if (paragraph.isEmpty() || metrics.stringWidth(paragraph) <= maxWidth) {
                result.add(paragraph);
                continue;
            }
            String[] words = paragraph.split(" ");
            StringBuilder current = new StringBuilder();
            for (String word : words) {
                if (current.length() == 0) {
                    current.append(word);
                } else if (metrics.stringWidth(current + " " + word) <= maxWidth) {
                    current.append(' ').append(word);
                } else {
                    result.add(current.toString());
                    current = new StringBuilder(word);
                }
            }
            if (current.length() > 0) {
                result.add(current.toString());
            }
        }
        return result;
    }

    private String fitText(String text, FontMetrics metrics, int maxWidth) {
        if (text == null || metrics.stringWidth(text) <= maxWidth) {
            return (text == null) ? "" : text;
        }
        String ellipsis = "...";
        int limit = text.length();
        while (limit > 0 && metrics.stringWidth(text.substring(0, limit) + ellipsis) > maxWidth) {
            limit--;
        }
        return text.substring(0, limit) + ellipsis;
    }

    /**
     * Menu pause 16-bit: layar game digelapkan, panel berbingkai emas dengan sorotan kursor dan keycap 3D.
     */
    public void drawPauseOverlay(Graphics2D g, int width, int height, String error,
            int selectedIndex, double time) {
        drawPauseOverlay(g, width, height, error, 1.0f, selectedIndex, time);
    }

    /**
     * Menu pause 16-bit dengan dukungan alpha fade-out untuk banner error sementara.
     */
    public void drawPauseOverlay(Graphics2D g, int width, int height, String error, float errorAlpha,
            int selectedIndex, double time) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - PAUSE_BOX_WIDTH) / 2;
        int boxY = (height - PAUSE_BOX_HEIGHT) / 2;
        PixelUi.drawPanel(g, boxX, boxY, PAUSE_BOX_WIDTH, PAUSE_BOX_HEIGHT);

        PixelFont.drawGradientCentered(g, "PAUSED", boxX, PAUSE_BOX_WIDTH, boxY + 22, LARGE_HEADING_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);
        PixelUi.drawDivider(g, boxX + 20, boxY + 62, PAUSE_BOX_WIDTH - 40);

        int rowY = boxY + 76;
        int slotH = 38;
        int rowStep = 45;
        int slotX = boxX + 24;
        int slotW = PAUSE_BOX_WIDTH - 48;
        FontMetrics fm = g.getFontMetrics(TEXT_FONT);
        for (int i = 0; i < PAUSE_LABELS.length; i++) {
            boolean selected = (i == selectedIndex);
            drawSelectionSlot(g, slotX, rowY, slotW, slotH, selected, false, time);
            PixelUi.drawKeycap(g, slotX + 22, rowY + (slotH - KEYCAP_HEIGHT) / 2,
                    KEYCAP_WIDTH, KEYCAP_HEIGHT, PAUSE_KEYS[i], selected);
            g.setColor(selected ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
            drawText(g, PAUSE_LABELS[i], TEXT_FONT, slotX + 60, baselineCenter(rowY, slotH, fm));
            rowY += rowStep;
        }
        PixelUi.drawDivider(g, boxX + 20, boxY + PAUSE_BOX_HEIGHT - 44, PAUSE_BOX_WIDTH - 40);
        drawKeycapHintRow(g, boxX + PAUSE_BOX_WIDTH / 2, boxY + PAUSE_BOX_HEIGHT - 34,
                PAUSE_HINT_KEYS, PAUSE_HINT_LABELS, PAUSE_BOX_WIDTH - 36);
        drawErrorBanner(g, error, errorAlpha, width, boxY + PAUSE_BOX_HEIGHT + 12);
    }

    /**
     * Modal pop-up konfirmasi keluar di atas Menu Utama (overlay gelap semi-transparan + kotak 16-bit
     * berbingkai emas, fokus default di Batal (0) dan aksen merah-emas tegas pada tombol Keluar (1)).
     */
    public void drawExitConfirmOverlay(Graphics2D g, int width, int height, int selectedIndex, double time) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - EXIT_CONFIRM_BOX_WIDTH) / 2;
        int boxY = (height - EXIT_CONFIRM_BOX_HEIGHT) / 2;
        PixelUi.drawPanel(g, boxX, boxY, EXIT_CONFIRM_BOX_WIDTH, EXIT_CONFIRM_BOX_HEIGHT);

        PixelFont.drawGradientCentered(g, "KELUAR GAME?", boxX, EXIT_CONFIRM_BOX_WIDTH, boxY + 22,
                HEADING_PIXEL_SCALE, Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);
        PixelUi.drawDivider(g, boxX + 20, boxY + 56, EXIT_CONFIRM_BOX_WIDTH - 40);

        g.setColor(Palette.HUD_TEXT);
        drawCenteredIn(g, "Yakin ingin keluar dari Nangor Blast?", TEXT_FONT,
                boxX, EXIT_CONFIRM_BOX_WIDTH, boxY + 86);

        int btnMargin = 24;
        int btnGap = 16;
        int btnW = (EXIT_CONFIRM_BOX_WIDTH - btnMargin * 2 - btnGap) / 2;
        int btnH = 42;
        int btnY = boxY + 106;
        int leftX = boxX + btnMargin;
        int rightX = leftX + btnW + btnGap;
        boolean cancelSelected = (selectedIndex == 0);
        boolean quitSelected = (selectedIndex == 1);

        drawExitConfirmButton(g, leftX, btnY, btnW, btnH, "Batal", cancelSelected, false, time);
        drawExitConfirmButton(g, rightX, btnY, btnW, btnH, "Keluar", quitSelected, true, time);

        PixelUi.drawDivider(g, boxX + 20, boxY + 164, EXIT_CONFIRM_BOX_WIDTH - 40);
        drawKeycapHintRow(g, boxX + EXIT_CONFIRM_BOX_WIDTH / 2, boxY + 178,
                EXIT_CONFIRM_HINT_KEYS, EXIT_CONFIRM_HINT_LABELS, EXIT_CONFIRM_BOX_WIDTH - 36);
    }

    private void drawExitConfirmButton(Graphics2D g, int x, int y, int width, int height,
            String label, boolean selected, boolean destructive, double time) {
        FontMetrics fm = g.getFontMetrics(TEXT_FONT);
        int textY = baselineCenter(y, height, fm);
        if (!selected) {
            g.setColor(Palette.UI_PANEL_SLOT);
            g.fillRect(x, y, width, height);
            g.setColor(Palette.OUTLINE);
            g.drawRect(x, y, width - 1, height - 1);
            g.setColor(Palette.UI_BORDER_STEEL);
            g.drawRect(x + 1, y + 1, width - 3, height - 3);
            g.setColor(Palette.HUD_TEXT);
            drawCenteredIn(g, label, TEXT_FONT, x, width, textY);
            return;
        }

        if (!destructive) {
            drawSelectionSlot(g, x, y, width, height, true, false, time);
            g.setColor(Palette.HUD_ACCENT);
            drawCenteredIn(g, label, TEXT_FONT, x + 8, width - 8, textY);
            return;
        }

        g.setColor(Palette.UI_DANGER_BG);
        g.fillRect(x, y, width, height);
        g.setColor(Palette.withAlpha(Palette.EXIT_RED, 52));
        g.fillRect(x + 2, y + 2, width - 4, height - 4);

        double pulse = 0.5 + 0.5 * Math.sin(time * CURSOR_PULSE_SPEED);
        Color borderTop = blendColor(Palette.UI_DANGER_BORDER, Palette.HUD_ACCENT, 0.25 + 0.55 * pulse);
        g.setColor(Palette.OUTLINE);
        g.drawRect(x, y, width - 1, height - 1);
        g.setColor(borderTop);
        g.drawRect(x + 1, y + 1, width - 3, height - 3);
        g.drawRect(x + 2, y + 2, width - 5, height - 5);
        g.setColor(Palette.UI_DANGER_BORDER_DARK);
        g.drawLine(x + 2, y + height - 2, x + width - 2, y + height - 2);
        g.drawLine(x + width - 2, y + 2, x + width - 2, y + height - 2);

        int arrowBob = (int) Math.round(Math.sin(time * ARROW_BOB_SPEED) * 1.5);
        drawRightPixelArrow(g, x + 10 + arrowBob, y + height / 2, Palette.HUD_ACCENT);
        g.setColor(Palette.withAlpha(Palette.OUTLINE, 210));
        drawCenteredIn(g, label, TEXT_FONT, x + 9, width - 8, textY + 1);
        g.setColor(Palette.WHITE);
        drawCenteredIn(g, label, TEXT_FONT, x + 8, width - 8, textY);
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

        PixelFont.drawGradientCentered(g, "NEW HIGH SCORE!", boxX, NAME_BOX_WIDTH, boxY + 26, HEADING_PIXEL_SCALE,
                Palette.LOGO_TOP, Palette.LOGO_MID, Palette.LOGO_BOTTOM,
                Palette.OUTLINE, Palette.LOGO_SHADOW, 3);
        int sparkArm = (Math.sin(time * SPARKLE_SPEED) > 0) ? 2 : 1;
        PixelUi.drawSparkle(g, boxX + 36, boxY + 34, sparkArm, PixelUi.SMALL_UNIT, Palette.WHITE, Palette.LOGO_TOP);
        PixelUi.drawSparkle(g, boxX + NAME_BOX_WIDTH - 40, boxY + 34, sparkArm, PixelUi.SMALL_UNIT,
                Palette.WHITE, Palette.LOGO_TOP);

        g.setColor(Palette.HUD_TEXT);
        String info = "SCORE " + score + "   \u00B7   SISA TIMER " + remainingSeconds + "s";
        drawCentered(g, info, SUBTITLE_FONT, width, boxY + 76);

        int count = (letters == null) ? 0 : letters.length;
        int totalSlotsWidth = count * LETTER_SLOT_WIDTH + Math.max(0, count - 1) * LETTER_SLOT_GAP;
        int startX = (width - totalSlotsWidth) / 2;
        int slotY = boxY + 114;
        int arrowBob = (int) Math.round(Math.sin(time * ARROW_BOB_SPEED) * 3.0);
        for (int i = 0; i < count; i++) {
            int slotX = startX + i * (LETTER_SLOT_WIDTH + LETTER_SLOT_GAP);
            drawLetterSlot(g, slotX, slotY, letters[i], i == cursorIndex, arrowBob);
        }

        PixelUi.drawDivider(g, boxX + 20, boxY + NAME_BOX_HEIGHT - 48, NAME_BOX_WIDTH - 40);
        drawKeycapHintRow(g, boxX + NAME_BOX_WIDTH / 2, boxY + NAME_BOX_HEIGHT - 36,
                NAME_INPUT_HINT_KEYS, NAME_INPUT_HINT_LABELS, NAME_BOX_WIDTH - 36);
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

    /**
     * Menghitung waktu mulai bantingan stempel Rank (detik sejak layar hasil muncul).
     * Baris bernilai 0 dilewati cepat (0,08s) agar layar LOSE tidak terasa kosong.
     */
    public static double computeResultRankSlamStart(int enemyPoints, int bossPoints,
            int lifeBonus, int timerBonus) {
        double tallyEnd = RESULT_TALLY_START_SECONDS
                + rowTallyDuration(enemyPoints)
                + rowTallyDuration(bossPoints)
                + rowTallyDuration(lifeBonus)
                + rowTallyDuration(timerBonus);
        return tallyEnd + RESULT_RANK_PRE_DELAY_SECONDS;
    }

    /**
     * Menghitung durasi total animasi layar hasil sampai stempel Rank selesai mendarat.
     */
    public static double computeResultAnimationTotal(int enemyPoints, int bossPoints,
            int lifeBonus, int timerBonus) {
        return computeResultRankSlamStart(enemyPoints, bossPoints, lifeBonus, timerBonus)
                + RESULT_RANK_SLAM_SECONDS;
    }

    /**
     * Menghitung jumlah sementara 4 baris rincian skor pada detik elapsed (dipakai GamePanel untuk SFX tick).
     */
    public static int computeResultDisplayedSum(double elapsed, int enemyPoints, int bossPoints,
            int lifeBonus, int timerBonus) {
        int[] values = {enemyPoints, bossPoints, lifeBonus, timerBonus};
        double cursor = RESULT_TALLY_START_SECONDS;
        int sum = 0;
        for (int i = 0; i < values.length; i++) {
            double dur = rowTallyDuration(values[i]);
            sum += computeRowDisplayedValue(elapsed, cursor, dur, values[i]);
            cursor += dur;
        }
        return sum;
    }

    private static double rowTallyDuration(int value) {
        return (value > 0) ? RESULT_ROW_NONZERO_SECONDS : RESULT_ROW_ZERO_SECONDS;
    }

    private static int computeRowDisplayedValue(double elapsed, double start, double duration, int target) {
        if (target <= 0 || elapsed <= start) {
            return 0;
        }
        if (elapsed >= start + duration) {
            return target;
        }
        double t = (elapsed - start) / duration;
        double eased = 1.0 - (1.0 - t) * (1.0 - t);
        return Math.min(target, Math.max(0, (int) Math.round(target * eased)));
    }

    /**
     * Layar hasil WIN/LOSE: judul pixel tegas, stempel Rank besar (S/A/B/C), rincian skor,
     * daftar achievement ronde ini dengan ikon pixel-art, dan 2 tombol pilihan bersorotan kursor.
     */
    public void drawResult(Graphics2D g, FrameSnapshot snapshot, int width, int height, String error,
            Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus, double time,
            String primaryMessage, String delayedMessage, double delayedElapsed,
            int shakeX, int shakeY, int selectedIndex) {
        drawResult(g, snapshot, width, height, error, 1.0f, rank, roundAchievements,
                enemyPoints, bossPoints, lifeBonus, timerBonus, time, RESULT_ANIMATION_SETTLED,
                primaryMessage, delayedMessage, delayedElapsed, shakeX, shakeY, selectedIndex);
    }

    /**
     * Layar hasil WIN/LOSE dengan dukungan alpha fade-out pada banner error sementara.
     */
    public void drawResult(Graphics2D g, FrameSnapshot snapshot, int width, int height, String error, float errorAlpha,
            Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus, double time,
            String primaryMessage, String delayedMessage, double delayedElapsed,
            int shakeX, int shakeY, int selectedIndex) {
        drawResult(g, snapshot, width, height, error, errorAlpha, rank, roundAchievements,
                enemyPoints, bossPoints, lifeBonus, timerBonus, time, RESULT_ANIMATION_SETTLED,
                primaryMessage, delayedMessage, delayedElapsed, shakeX, shakeY, selectedIndex);
    }

    /**
     * Layar hasil WIN/LOSE lengkap dengan sekuens animasi: judul pop-in, 4 baris count-up skor,
     * serta bantingan stempel Rank (slam) dengan percikan bintang untuk Rank S/A.
     */
    public void drawResult(Graphics2D g, FrameSnapshot snapshot, int width, int height, String error, float errorAlpha,
            Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus, double time, double resultElapsed,
            String primaryMessage, String delayedMessage, double delayedElapsed,
            int shakeX, int shakeY, int selectedIndex) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        int boxX = (width - RESULT_BOX_WIDTH) / 2 + shakeX;
        int boxY = RESULT_BOX_Y + shakeY;
        PixelUi.drawPanel(g, boxX, boxY, RESULT_BOX_WIDTH, RESULT_BOX_HEIGHT);

        boolean win = snapshot.getGameState() == GameState.WIN;
        Color topColor = win ? Palette.LOGO_TOP : Palette.RANK_C_LIGHT;
        Color midColor = win ? Palette.LOGO_MID : Palette.RANK_C;
        Color bottomColor = win ? Palette.LOGO_BOTTOM : Palette.RANK_C_DARK;
        drawAnimatedResultTitle(g, win ? "MENANG!" : "KALAH!", boxX + 24, boxY + 14,
                topColor, midColor, bottomColor, resultElapsed);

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

        drawScoreBreakdown(g, boxX + 20, boxY + 102, RESULT_BOX_WIDTH - 40,
                enemyPoints, bossPoints, lifeBonus, timerBonus, snapshot.getScore(), resultElapsed);

        int achievementsHeight = win ? 130 : 210;
        drawRoundAchievements(g, boxX + 20, boxY + 226, RESULT_BOX_WIDTH - 40, achievementsHeight, roundAchievements);

        if (win) {
            drawWinCredits(g, boxX + 20, boxY + 362, RESULT_BOX_WIDTH - 40, 78);
        }

        drawResultChoices(g, boxX + 20, boxY + RESULT_BOX_HEIGHT - 50, RESULT_BOX_WIDTH - 40, selectedIndex, time);

        // Stempel Rank digambar di lapisan atas agar saat membanting (skala 2x -> 1x) tampil dramatis.
        Rank displayRank = (rank != null) ? rank : Rank.C;
        double rankSlamStart = computeResultRankSlamStart(enemyPoints, bossPoints, lifeBonus, timerBonus);
        drawAnimatedRankStamp(g, boxX + RESULT_BOX_WIDTH - RANK_BADGE_SIZE - 20, boxY + 14,
                displayRank, resultElapsed - rankSlamStart, time);

        int resultHintY = RESULT_BOX_Y + RESULT_BOX_HEIGHT + 10;
        if (error != null && !error.isEmpty() && errorAlpha > 0.0f) {
            if (errorAlpha < 1.0f) {
                drawKeycapHintRow(g, width / 2, resultHintY, RESULT_HINT_KEYS, RESULT_HINT_LABELS);
            }
            drawErrorBanner(g, error, errorAlpha, width, boxY + RESULT_BOX_HEIGHT + 4);
        } else {
            drawKeycapHintRow(g, width / 2, resultHintY, RESULT_HINT_KEYS, RESULT_HINT_LABELS);
        }
    }

    private void drawAnimatedResultTitle(Graphics2D g, String title, int x, int y,
            Color topColor, Color midColor, Color bottomColor, double resultElapsed) {
        double scale = 1.0;
        if (resultElapsed >= 0.0 && resultElapsed < RESULT_TITLE_POP_SECONDS) {
            double progress = resultElapsed / RESULT_TITLE_POP_SECONDS;
            if (progress < 0.60) {
                double t = progress / 0.60;
                double eased = 1.0 - (1.0 - t) * (1.0 - t);
                scale = 0.76 + (1.12 - 0.76) * eased;
            } else {
                double t = (progress - 0.60) / 0.40;
                scale = 1.12 - (1.12 - 1.0) * t;
            }
        }
        int textH = PixelFont.measureHeight(LARGE_HEADING_SCALE);
        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            copy.translate(x, y + textH / 2.0);
            copy.scale(scale, scale);
            PixelFont.drawGradientText(copy, title, 0, -textH / 2, LARGE_HEADING_SCALE,
                    topColor, midColor, bottomColor, Palette.OUTLINE, Palette.LOGO_SHADOW, 4);
        } finally {
            copy.dispose();
        }
    }

    private void drawAnimatedRankStamp(Graphics2D g, int x, int y, Rank rank, double slamElapsed, double time) {
        if (slamElapsed < 0.0) {
            PixelUi.drawSubPanel(g, x, y, RANK_BADGE_SIZE, RANK_BADGE_SIZE,
                    Palette.UI_PANEL_SLOT, Palette.UI_BORDER_STEEL_DARK, Palette.UI_BORDER_STEEL_DARK);
            PixelFont.drawCentered(g, "RANK", x, RANK_BADGE_SIZE, y + 12, 1, Palette.HUD_DIM, null, 0);
            return;
        }
        double scale = 1.0;
        float alpha = 1.0f;
        if (slamElapsed < RESULT_RANK_SLAM_SECONDS) {
            double progress = slamElapsed / RESULT_RANK_SLAM_SECONDS;
            if (progress < 0.58) {
                double t = progress / 0.58;
                double eased = t * t;
                scale = 2.05 - (2.05 - 0.92) * eased;
                alpha = (float) Math.min(1.0, 0.35 + 0.65 * t);
            } else if (progress < 0.82) {
                double t = (progress - 0.58) / 0.24;
                scale = 0.92 + (1.05 - 0.92) * t;
            } else {
                double t = (progress - 0.82) / 0.18;
                scale = 1.05 - (1.05 - 1.0) * t;
            }
        }
        double centerX = x + RANK_BADGE_SIZE / 2.0;
        double centerY = y + RANK_BADGE_SIZE / 2.0;
        Graphics2D copy = (Graphics2D) g.create();
        try {
            if (alpha < 1.0f) {
                copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            }
            copy.translate(centerX, centerY);
            copy.scale(scale, scale);
            drawRankStamp(copy, -RANK_BADGE_SIZE / 2, -RANK_BADGE_SIZE / 2, rank, time);
        } finally {
            copy.dispose();
        }

        if ((rank == Rank.S || rank == Rank.A)
                && slamElapsed >= RESULT_RANK_SPARK_START_SECONDS
                && slamElapsed < RESULT_RANK_SPARK_SECONDS) {
            drawRankImpactSparkles(g, (int) Math.round(centerX), (int) Math.round(centerY), rank,
                    (slamElapsed - RESULT_RANK_SPARK_START_SECONDS)
                            / (RESULT_RANK_SPARK_SECONDS - RESULT_RANK_SPARK_START_SECONDS));
        }
    }

    private void drawRankImpactSparkles(Graphics2D g, int cx, int cy, Rank rank, double progress) {
        int sparkCount = 8;
        Color tipColor = (rank == Rank.S) ? Palette.RANK_S : Palette.RANK_A_LIGHT;
        double radius = RANK_BADGE_SIZE * 0.50 + progress * 14.0;
        int arm = (progress < 0.55) ? 3 : 2;
        for (int i = 0; i < sparkCount; i++) {
            double angle = (2.0 * Math.PI * i) / sparkCount + 0.35;
            double dist = radius + ((i % 2 == 0) ? 4.0 : -4.0);
            int sx = cx + (int) Math.round(Math.cos(angle) * dist);
            int sy = cy + (int) Math.round(Math.sin(angle) * dist);
            PixelUi.drawSparkle(g, sx, sy, arm, PixelUi.SMALL_UNIT, Palette.WHITE, tipColor);
        }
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
        g.drawString(fitText(text, g.getFontMetrics(), maxWidth), x, y);
    }

    private void drawWinCredits(Graphics2D g, int x, int y, int width, int height) {
        PixelUi.drawSubPanel(g, x, y, width, height,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);
        String[] members = EasterEggManager.getCreditMembers();
        String rowOne = members[0] + "  \u00B7  " + members[1];
        String rowTwo = members[2] + "  \u00B7  " + members[3];
        g.setColor(Palette.HUD_ACCENT);
        drawCenteredIn(g, "KREDIT TIM K2-N", TIP_FONT, x, width, y + 18);
        g.setColor(Palette.HUD_TEXT);
        drawCenteredIn(g, rowOne, MICRO_FONT, x, width, y + 36);
        drawCenteredIn(g, rowTwo, MICRO_FONT, x, width, y + 51);
        g.setColor(Palette.WATER_WAVE);
        drawCenteredIn(g, EasterEggManager.CREDITS_CLOSING, TIP_FONT, x, width, y + 69);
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
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus, int totalScore,
            double resultElapsed) {
        PixelUi.drawSubPanel(g, x, y, width, 118,
                Palette.UI_PANEL_SLOT, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK);
        int textX = x + 16;
        int textW = width - 32;
        String[] labels = {"Normal Enemy", "Leviathan Boss", "Bonus Nyawa", "Bonus Timer"};
        int[] targets = {enemyPoints, bossPoints, lifeBonus, timerBonus};
        int[] displayed = new int[targets.length];
        int activeRow = -1;
        double cursor = RESULT_TALLY_START_SECONDS;
        int displayedSum = 0;
        int targetSum = 0;
        for (int i = 0; i < targets.length; i++) {
            double dur = rowTallyDuration(targets[i]);
            displayed[i] = computeRowDisplayedValue(resultElapsed, cursor, dur, targets[i]);
            if (targets[i] > 0 && resultElapsed > cursor && resultElapsed < cursor + dur) {
                activeRow = i;
            }
            displayedSum += displayed[i];
            targetSum += Math.max(0, targets[i]);
            cursor += dur;
        }
        int displayedTotal;
        if (resultElapsed >= cursor) {
            displayedTotal = totalScore;
        } else if (targetSum > 0 && totalScore > 0 && totalScore != targetSum) {
            displayedTotal = (int) Math.round(displayedSum * (totalScore / (double) targetSum));
        } else if (targetSum == 0 && totalScore > 0) {
            double span = Math.max(0.01, cursor - RESULT_TALLY_START_SECONDS);
            double progress = Math.max(0.0, Math.min(1.0, (resultElapsed - RESULT_TALLY_START_SECONDS) / span));
            displayedTotal = (int) Math.round(totalScore * progress);
        } else {
            displayedTotal = displayedSum;
        }

        for (int i = 0; i < labels.length; i++) {
            Color rowColor = (i == activeRow) ? Palette.HUD_ACCENT : Palette.HUD_TEXT;
            drawScoreRow(g, textX, textW, y + 21 + i * 18, labels[i], "+" + displayed[i], rowColor);
        }
        PixelUi.drawDivider(g, textX, y + 83, textW);
        drawScoreRow(g, textX, textW, y + 106, "TOTAL SCORE", String.valueOf(displayedTotal), Palette.HUD_ACCENT);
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
        drawText(g, "ACHIEVEMENT RONDE INI", SMALL_FONT, x + 14, y + 20);
        if (roundAchievements == null || roundAchievements.isEmpty()) {
            sprites.drawAchievementIcon(g, null, false, x + 14, y + 34, UI_ICON_SCALE);
            g.setColor(Palette.HUD_MUTED_TEXT);
            drawText(g, "Tidak ada achievement baru di ronde ini", SMALL_FONT, x + 48, y + 51);
            return;
        }
        int colWidth = (width - 28) / 2;
        int leftCount = (roundAchievements.size() + 1) / 2;
        int socketSize = UI_ICON_PIXELS + 4;
        FontMetrics fm = g.getFontMetrics(SMALL_FONT);
        for (int i = 0; i < roundAchievements.size(); i++) {
            int col = (i < leftCount) ? 0 : 1;
            int row = (col == 0) ? i : i - leftCount;
            int itemX = x + 14 + col * colWidth;
            int itemY = y + 26 + row * 28;
            Achievement ach = roundAchievements.get(i);
            PixelUi.drawSubPanel(g, itemX, itemY, socketSize, socketSize,
                    Palette.HUD_BACKGROUND, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);
            sprites.drawAchievementIcon(g, ach, true, itemX + 2, itemY + 2, UI_ICON_SCALE);
            g.setColor(Palette.HUD_TEXT);
            int maxW = colWidth - socketSize - 14;
            drawText(g, fitText(ach.getTitle(), fm, maxW), SMALL_FONT,
                    itemX + socketSize + 8, baselineCenter(itemY, socketSize, fm));
        }
    }

    private void drawResultChoices(Graphics2D g, int x, int y, int width, int selectedIndex, double time) {
        int gap = 14;
        int btnW = (width - gap) / 2;
        int btnH = 38;
        FontMetrics fm = g.getFontMetrics(TEXT_FONT);

        boolean playAgainSelected = (selectedIndex == 0);
        drawSelectionSlot(g, x, y, btnW, btnH, playAgainSelected, false, time);
        PixelUi.drawKeycap(g, x + 22, y + (btnH - KEYCAP_HEIGHT) / 2,
                KEYCAP_WIDTH, KEYCAP_HEIGHT, "1", playAgainSelected);
        g.setColor(playAgainSelected ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
        drawText(g, "Main lagi", TEXT_FONT, x + 58, baselineCenter(y, btnH, fm));

        int rightX = x + btnW + gap;
        boolean menuSelected = (selectedIndex == 1);
        drawSelectionSlot(g, rightX, y, btnW, btnH, menuSelected, false, time);
        PixelUi.drawKeycap(g, rightX + 22, y + (btnH - KEYCAP_HEIGHT) / 2,
                KEYCAP_WIDTH, KEYCAP_HEIGHT, "2", menuSelected);
        g.setColor(menuSelected ? Palette.HUD_ACCENT : Palette.HUD_TEXT);
        drawText(g, "Kembali ke menu", TEXT_FONT, rightX + 58, baselineCenter(y, btnH, fm));
    }

    /**
     * HUD di atas map: nyawa & bom per player di kiri, score di tengah, timer di kanan,
     * serta bar nyawa Leviathan di bawah setelah arena boss dimasuki.
     */
    public void drawHud(Graphics2D g, FrameSnapshot snapshot, int width, AnimationState anim) {
        drawHud(g, snapshot, width, anim, false);
    }

    /**
     * HUD di atas map beserta indikator lencana MUTED kecil di kanan bawah HUD ketika audio dimatikan.
     */
    public void drawHud(Graphics2D g, FrameSnapshot snapshot, int width, AnimationState anim, boolean muted) {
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
        drawCentered(g, String.valueOf(anim.getDisplayedScore()), SCORE_FONT, width, 44);
        drawTimer(g, snapshot.getTimer(), width, anim.getTime());
        FrameSnapshot.BossInfo boss = snapshot.getBoss();
        if (boss != null && anim.isBossSeen()) {
            drawBossBar(g, boss, width);
        }
        if (muted) {
            drawMuteBadge(g, width - MUTE_BADGE_WIDTH - MARGIN / 2, 46);
        }
    }

    /**
     * Lencana status MUTED kecil bergaya 16-bit (ikon speaker tersilang + teks "MUTED") yang tampil
     * redup dan rapi hanya ketika suara sedang dimatikan.
     */
    private void drawMuteBadge(Graphics2D g, int x, int y) {
        int w = MUTE_BADGE_WIDTH;
        int h = MUTE_BADGE_HEIGHT;
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, w, h);
        g.setColor(Palette.UI_BORDER_STEEL);
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        g.setColor(Palette.UI_PANEL_SLOT);
        g.fillRect(x + 2, y + 2, w - 4, h - 4);

        // Ikon speaker pixel-art mini di sisi kiri lencana.
        int ix = x + 6;
        int iy = y + 5;
        g.setColor(Palette.HUD_MUTED_TEXT);
        g.fillRect(ix, iy + 3, 3, 4);
        g.fillRect(ix + 3, iy + 2, 2, 6);
        g.fillRect(ix + 5, iy + 1, 2, 8);
        // Tanda silang merah kecil di kanan speaker.
        g.setColor(Palette.ERROR_TEXT);
        g.fillRect(ix + 9, iy + 2, 2, 2);
        g.fillRect(ix + 11, iy + 4, 2, 2);
        g.fillRect(ix + 13, iy + 6, 2, 2);
        g.fillRect(ix + 13, iy + 2, 2, 2);
        g.fillRect(ix + 9, iy + 6, 2, 2);

        FontMetrics fm = g.getFontMetrics(MICRO_FONT);
        g.setColor(Palette.HUD_MUTED_TEXT);
        drawText(g, "MUTED", MICRO_FONT, ix + 19, baselineCenter(y, h, fm));
    }

    private void drawPlayerHud(Graphics2D g, FrameSnapshot.PlayerInfo player, int x, int y) {
        g.setColor(sprites.suitColor(player.getIndex()));
        drawText(g, "P" + (player.getIndex() + 1), HUD_FONT, x, y + ICON - 2);
        int iconX = x + 28;
        for (int i = 0; i < player.getLives(); i++) {
            sprites.drawHeartIcon(g, iconX, y);
            iconX += ICON;
        }
        iconX += 6;
        char selected = bombSymbol(player.getSelectedBomb());
        int freeBombs = player.getBombCapacity() - player.getActiveBombs();
        for (int i = 0; i < player.getBombCapacity(); i++) {
            sprites.drawBombIcon(g, selected, iconX, y, i >= freeBombs);
            iconX += ICON;
        }
        g.setColor(Palette.HUD_TEXT);
        drawText(g, String.valueOf(player.getSelectedBomb()), TIP_FONT, iconX + 6, y + ICON - 2);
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
        drawRightAligned(g, "LEVIATHAN", TIP_FONT, barX - 8, barY + BOSS_BAR_HEIGHT + 1);
        int segment = BOSS_BAR_WIDTH / Leviathan.MAX_HEALTH;
        Color fill = boss.getPhase() >= 2 ? Palette.ERROR_TEXT : Palette.BOSS_FIN;
        for (int i = 0; i < Leviathan.MAX_HEALTH; i++) {
            g.setColor(i < boss.getHealth() ? fill : Palette.HUD_PANEL);
            g.fillRect(barX + i * segment, barY, segment - 2, BOSS_BAR_HEIGHT);
        }
    }

    private void drawErrorBanner(Graphics2D g, String error, float alpha, int width, int topY) {
        if (error == null || error.isEmpty() || alpha <= 0.0f) {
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
        int lineStep = 18;
        int bannerH = lines.length * lineStep + 14;
        int bannerX = (width - bannerW) / 2;
        float clampedAlpha = Math.max(0.0f, Math.min(1.0f, alpha));
        Graphics2D copy = (Graphics2D) g.create();
        try {
            if (clampedAlpha < 1.0f) {
                copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, clampedAlpha));
            }
            PixelUi.drawSubPanel(copy, bannerX, topY, bannerW, bannerH,
                    Palette.UI_ERROR_BG, Palette.ERROR_TEXT, Palette.UI_ERROR_BORDER);
            copy.setColor(Palette.HUD_TEXT);
            int lineY = topY + 20;
            for (String line : lines) {
                drawCenteredIn(copy, fitText(line, metrics, bannerW - 18), SMALL_FONT, bannerX, bannerW, lineY);
                lineY += lineStep;
            }
        } finally {
            copy.dispose();
        }
    }

    private void drawFooter(Graphics2D g, int width, int height) {
        drawCrispShadowedCentered(g, FOOTER_TEXT, TIP_FONT, Palette.HUD_TEXT, width, height - 10);
    }

    /**
     * Teks rata tengah dengan bayangan 1 piksel halus agar terbaca tajam tanpa tampak dobel.
     */
    private void drawCrispShadowedCentered(Graphics2D g, String text, Font font, Color color, int width, int y) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        int x = (width - metrics.stringWidth(text)) / 2;
        g.setColor(Palette.withAlpha(Palette.OUTLINE, 200));
        g.drawString(text, x + 1, y + 1);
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

    private void drawRightAligned(Graphics2D g, String text, Font font, int rightX, int y) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, rightX - metrics.stringWidth(text), y);
    }

    private void drawText(Graphics2D g, String text, Font font, int x, int y) {
        g.setFont(font);
        g.drawString(text, x, y);
    }

    private static int baselineCenter(int boxY, int boxHeight, FontMetrics fm) {
        return boxY + (boxHeight + fm.getAscent() - fm.getDescent()) / 2;
    }
}
