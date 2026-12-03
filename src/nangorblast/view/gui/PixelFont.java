package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;

/**
 * Renderer huruf pixel blok 5 x 7 langsung dengan Java2D, tanpa file font eksternal.
 * Dipakai untuk logo judul, judul layar, pita panel, keycap tombol, dan stempel ranking arcade.
 */
public final class PixelFont {

    public static final int GLYPH_WIDTH = 5;
    public static final int GLYPH_HEIGHT = 7;
    public static final int CHAR_SPACING = 1;
    private static final char FILLED = '#';
    private static final int GRADIENT_TOP_END = 1;
    private static final int GRADIENT_MID_END = 4;

    private static final Map<Character, String[]> GLYPHS = createGlyphs();

    private PixelFont() {
    }

    /**
     * Menghitung lebar teks dalam piksel layar untuk skala piksel tertentu.
     */
    public static int measureWidth(String text, int scale) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        int columns = text.length() * (GLYPH_WIDTH + CHAR_SPACING) - CHAR_SPACING;
        return columns * scale;
    }

    /**
     * Menghitung tinggi satu baris teks dalam piksel layar.
     */
    public static int measureHeight(int scale) {
        return GLYPH_HEIGHT * scale;
    }

    /**
     * Menggambar teks pixel solid dengan outline opsional dan bayangan keras (hard shadow).
     * Koordinat (x, y) adalah pojok kiri atas kotak teks.
     */
    public static void drawText(Graphics2D g, String text, int x, int y, int scale,
            Color fill, Color outline, int shadowOffset) {
        if (text == null || text.isEmpty() || scale <= 0) {
            return;
        }
        String upper = text.toUpperCase();
        if (shadowOffset > 0) {
            drawPlain(g, upper, x + shadowOffset, y + shadowOffset, scale, Palette.OUTLINE);
        }
        if (outline != null) {
            drawOutline(g, upper, x, y, scale, outline);
        }
        drawPlain(g, upper, x, y, scale, fill);
    }

    /**
     * Menggambar teks pixel rata tengah di dalam area horizontal [areaX, areaX + areaWidth].
     */
    public static void drawCentered(Graphics2D g, String text, int areaX, int areaWidth, int y,
            int scale, Color fill, Color outline, int shadowOffset) {
        int textWidth = measureWidth(text, scale);
        int startX = areaX + (areaWidth - textWidth) / 2;
        drawText(g, text, startX, y, scale, fill, outline, shadowOffset);
    }

    /**
     * Menggambar teks pixel bergaya logo arcade: bayangan 3D jatuh ke kanan bawah,
     * outline gelap tegas di sekeliling piksel, dan gradasi 3 lapis warna vertikal.
     */
    public static void drawGradientCentered(Graphics2D g, String text, int areaX, int areaWidth, int y,
            int scale, Color topColor, Color midColor, Color bottomColor,
            Color outlineColor, Color shadowColor, int shadowOffset) {
        if (text == null || text.isEmpty() || scale <= 0) {
            return;
        }
        String upper = text.toUpperCase();
        int startX = areaX + (areaWidth - measureWidth(upper, scale)) / 2;
        drawGradientText(g, upper, startX, y, scale, topColor, midColor, bottomColor,
                outlineColor, shadowColor, shadowOffset);
    }

    /**
     * Menggambar teks pixel dengan gradasi 3 lapis warna mulai dari pojok kiri atas (x, y).
     */
    public static void drawGradientText(Graphics2D g, String text, int x, int y, int scale,
            Color topColor, Color midColor, Color bottomColor,
            Color outlineColor, Color shadowColor, int shadowOffset) {
        if (text == null || text.isEmpty() || scale <= 0) {
            return;
        }
        String upper = text.toUpperCase();
        if (shadowColor != null && shadowOffset > 0) {
            drawOutline(g, upper, x + shadowOffset, y + shadowOffset, scale, shadowColor);
            drawPlain(g, upper, x + shadowOffset, y + shadowOffset, scale, shadowColor);
        }
        if (outlineColor != null) {
            drawOutline(g, upper, x, y, scale, outlineColor);
        }
        int step = (GLYPH_WIDTH + CHAR_SPACING) * scale;
        for (int i = 0; i < upper.length(); i++) {
            String[] pattern = GLYPHS.get(upper.charAt(i));
            if (pattern == null) {
                continue;
            }
            int glyphX = x + i * step;
            for (int row = 0; row < GLYPH_HEIGHT; row++) {
                g.setColor(rowColor(row, topColor, midColor, bottomColor));
                String line = pattern[row];
                for (int col = 0; col < GLYPH_WIDTH; col++) {
                    if (line.charAt(col) == FILLED) {
                        g.fillRect(glyphX + col * scale, y + row * scale, scale, scale);
                    }
                }
            }
        }
    }

    private static Color rowColor(int row, Color top, Color mid, Color bottom) {
        if (row <= GRADIENT_TOP_END) {
            return top;
        }
        if (row <= GRADIENT_MID_END) {
            return mid;
        }
        return bottom;
    }

    private static void drawOutline(Graphics2D g, String upper, int x, int y, int scale, Color color) {
        int thickness = Math.max(1, scale / 2);
        drawPlain(g, upper, x - thickness, y, scale, color);
        drawPlain(g, upper, x + thickness, y, scale, color);
        drawPlain(g, upper, x, y - thickness, scale, color);
        drawPlain(g, upper, x, y + thickness, scale, color);
        drawPlain(g, upper, x - thickness, y - thickness, scale, color);
        drawPlain(g, upper, x + thickness, y - thickness, scale, color);
        drawPlain(g, upper, x - thickness, y + thickness, scale, color);
        drawPlain(g, upper, x + thickness, y + thickness, scale, color);
    }

    private static void drawPlain(Graphics2D g, String upper, int x, int y, int scale, Color color) {
        g.setColor(color);
        int step = (GLYPH_WIDTH + CHAR_SPACING) * scale;
        for (int i = 0; i < upper.length(); i++) {
            String[] pattern = GLYPHS.get(upper.charAt(i));
            if (pattern == null) {
                continue;
            }
            int glyphX = x + i * step;
            for (int row = 0; row < GLYPH_HEIGHT; row++) {
                String line = pattern[row];
                for (int col = 0; col < GLYPH_WIDTH; col++) {
                    if (line.charAt(col) == FILLED) {
                        g.fillRect(glyphX + col * scale, y + row * scale, scale, scale);
                    }
                }
            }
        }
    }

    private static Map<Character, String[]> createGlyphs() {
        Map<Character, String[]> map = new HashMap<>();
        map.put('A', new String[] {".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"});
        map.put('B', new String[] {"####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."});
        map.put('C', new String[] {".####", "#....", "#....", "#....", "#....", "#....", ".####"});
        map.put('D', new String[] {"####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."});
        map.put('E', new String[] {"#####", "#....", "#....", "####.", "#....", "#....", "#####"});
        map.put('F', new String[] {"#####", "#....", "#....", "####.", "#....", "#....", "#...."});
        map.put('G', new String[] {".####", "#....", "#....", "#..##", "#...#", "#...#", ".###."});
        map.put('H', new String[] {"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"});
        map.put('I', new String[] {".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."});
        map.put('J', new String[] {"..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."});
        map.put('K', new String[] {"#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"});
        map.put('L', new String[] {"#....", "#....", "#....", "#....", "#....", "#....", "#####"});
        map.put('M', new String[] {"#...#", "##.##", "#.#.#", "#...#", "#...#", "#...#", "#...#"});
        map.put('N', new String[] {"#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#", "#...#"});
        map.put('O', new String[] {".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."});
        map.put('P', new String[] {"####.", "#...#", "#...#", "####.", "#....", "#....", "#...."});
        map.put('Q', new String[] {".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"});
        map.put('R', new String[] {"####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"});
        map.put('S', new String[] {".####", "#....", "#....", ".###.", "....#", "....#", "####."});
        map.put('T', new String[] {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."});
        map.put('U', new String[] {"#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."});
        map.put('V', new String[] {"#...#", "#...#", "#...#", "#...#", ".#.#.", ".#.#.", "..#.."});
        map.put('W', new String[] {"#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#"});
        map.put('X', new String[] {"#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"});
        map.put('Y', new String[] {"#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."});
        map.put('Z', new String[] {"#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"});

        map.put('0', new String[] {".###.", "#..##", "#.#.#", "#.#.#", "##..#", "#...#", ".###."});
        map.put('1', new String[] {"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."});
        map.put('2', new String[] {".###.", "#...#", "....#", "..##.", ".#...", "#....", "#####"});
        map.put('3', new String[] {"####.", "....#", "....#", ".###.", "....#", "....#", "####."});
        map.put('4', new String[] {"#...#", "#...#", "#...#", "#####", "....#", "....#", "....#"});
        map.put('5', new String[] {"#####", "#....", "####.", "....#", "....#", "#...#", ".###."});
        map.put('6', new String[] {".###.", "#....", "####.", "#...#", "#...#", "#...#", ".###."});
        map.put('7', new String[] {"#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."});
        map.put('8', new String[] {".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."});
        map.put('9', new String[] {".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."});

        map.put('!', new String[] {"..#..", "..#..", "..#..", "..#..", "..#..", ".....", "..#.."});
        map.put('?', new String[] {".###.", "#...#", "....#", "..##.", "..#..", ".....", "..#.."});
        map.put('-', new String[] {".....", ".....", ".....", "#####", ".....", ".....", "....."});
        map.put(':', new String[] {".....", "..#..", "..#..", ".....", "..#..", "..#..", "....."});
        map.put('/', new String[] {"....#", "...#.", "...#.", "..#..", ".#...", ".#...", "#...."});
        map.put('%', new String[] {"##..#", "##.#.", "..#..", "..#..", ".#.##", "#..##", "....."});
        map.put('.', new String[] {".....", ".....", ".....", ".....", ".....", ".##..", ".##.."});
        map.put('\'', new String[] {"..#..", "..#..", ".....", ".....", ".....", ".....", "....."});
        map.put('(', new String[] {"...#.", "..#..", ".#...", ".#...", ".#...", "..#..", "...#."});
        map.put(')', new String[] {".#...", "..#..", "...#.", "...#.", "...#.", "..#..", ".#..."});
        map.put('+', new String[] {".....", "..#..", "..#..", "#####", "..#..", "..#..", "....."});
        map.put('#', new String[] {".#.#.", "#####", ".#.#.", ".#.#.", "#####", ".#.#.", "....."});
        map.put(' ', new String[] {".....", ".....", ".....", ".....", ".....", ".....", "....."});
        return map;
    }
}
