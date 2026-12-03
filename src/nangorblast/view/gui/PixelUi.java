package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Komponen antarmuka pixel-art 16-bit (panel berbingkai ganda, pita judul, keycap 3D, pemisah, dan kilau).
 * Semua bentuk memakai koordinat kotak piksel tegas agar menyatu dengan sprite 16 x 16.
 */
public final class PixelUi {

    // Satuan piksel UI yang selaras dengan skala sprite 3 x 3.
    public static final int UNIT = 3;
    public static final int SMALL_UNIT = 2;
    public static final int PANEL_SHADOW_OFFSET = 5;
    public static final int RIBBON_TAIL_WIDTH = 10;
    public static final int RIBBON_TAIL_DROP = 4;
    public static final int KEYCAP_LIP_HEIGHT = 4;

    private PixelUi() {
    }

    /**
     * Panel pixel-art standar dengan bingkai emas, sudut bertangga, paku sudut, dan drop shadow.
     */
    public static void drawPanel(Graphics2D g, int x, int y, int width, int height) {
        drawPanel(g, x, y, width, height,
                Palette.UI_BORDER_GOLD, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);
    }

    /**
     * Panel pixel-art dengan warna bingkai kustom (misalnya warna rank atau panel info).
     */
    public static void drawPanel(Graphics2D g, int x, int y, int width, int height,
            Color frameMid, Color frameLight, Color frameDark) {
        int u = UNIT;
        // Bayangan keras di belakang panel.
        fillSteppedRect(g, x + PANEL_SHADOW_OFFSET, y + PANEL_SHADOW_OFFSET, width, height, u, Palette.UI_DROP_SHADOW);
        // Outline luar gelap.
        fillSteppedRect(g, x, y, width, height, u, Palette.OUTLINE);
        // Bingkai bevel (highlight atas-kiri, bayangan bawah-kanan).
        int frameX = x + u;
        int frameY = y + u;
        int frameW = width - u * 2;
        int frameH = height - u * 2;
        g.setColor(frameMid);
        g.fillRect(frameX, frameY, frameW, frameH);
        g.setColor(frameLight);
        g.fillRect(frameX, frameY, frameW - u, u);
        g.fillRect(frameX, frameY, u, frameH - u);
        g.setColor(frameDark);
        g.fillRect(frameX + u, frameY + frameH - u, frameW - u, u);
        g.fillRect(frameX + frameW - u, frameY + u, u, frameH - u);
        // Garis pemisah gelap bagian dalam.
        int innerBorderX = x + u * 2;
        int innerBorderY = y + u * 2;
        int innerBorderW = width - u * 4;
        int innerBorderH = height - u * 4;
        g.setColor(Palette.OUTLINE);
        g.fillRect(innerBorderX, innerBorderY, innerBorderW, innerBorderH);
        // Isi panel gelap dengan bayangan tipis di tepi atas.
        int bodyX = innerBorderX + SMALL_UNIT;
        int bodyY = innerBorderY + SMALL_UNIT;
        int bodyW = innerBorderW - SMALL_UNIT * 2;
        int bodyH = innerBorderH - SMALL_UNIT * 2;
        g.setColor(Palette.UI_PANEL_BG);
        g.fillRect(bodyX, bodyY, bodyW, bodyH);
        g.setColor(Palette.UI_PANEL_SHADOW);
        g.fillRect(bodyX, bodyY, bodyW, u);
        g.setColor(Palette.UI_PANEL_INNER);
        g.fillRect(bodyX, bodyY + bodyH - SMALL_UNIT, bodyW, SMALL_UNIT);
        // Empat paku sudut pixel.
        drawCornerRivets(g, bodyX, bodyY, bodyW, bodyH, frameLight, frameDark);
    }

    /**
     * Kotak dalam berbingkai tipis untuk rincian skor, slot huruf, atau soket ikon.
     */
    public static void drawSubPanel(Graphics2D g, int x, int y, int width, int height,
            Color fill, Color borderLight, Color borderDark) {
        int u = SMALL_UNIT;
        fillSteppedRect(g, x, y, width, height, u, Palette.OUTLINE);
        g.setColor(borderDark);
        g.fillRect(x + u, y + u, width - u * 2, height - u * 2);
        g.setColor(borderLight);
        g.fillRect(x + u, y + u, width - u * 2, u);
        g.fillRect(x + u, y + u, u, height - u * 2);
        g.setColor(fill);
        g.fillRect(x + u * 2, y + u * 2, width - u * 4, height - u * 4);
    }

    /**
     * Pita (ribbon) judul bergaya 16-bit dengan ekor pita di sisi kiri dan kanan.
     */
    public static void drawRibbon(Graphics2D g, int centerX, int y, int width, int height, String title,
            Color bgColor, Color lightColor, Color darkColor, Color textColor) {
        int x = centerX - width / 2;
        int u = SMALL_UNIT;
        // Ekor pita kiri dan kanan.
        drawRibbonTail(g, x - RIBBON_TAIL_WIDTH + u, y + RIBBON_TAIL_DROP, RIBBON_TAIL_WIDTH, height - u * 2,
                darkColor, true);
        drawRibbonTail(g, x + width - u, y + RIBBON_TAIL_DROP, RIBBON_TAIL_WIDTH, height - u * 2,
                darkColor, false);
        // Bayangan badan pita.
        fillSteppedRect(g, x + u, y + u * 2, width, height, u, Palette.UI_DROP_SHADOW);
        // Badan pita utama.
        fillSteppedRect(g, x, y, width, height, u, Palette.OUTLINE);
        g.setColor(bgColor);
        g.fillRect(x + u, y + u, width - u * 2, height - u * 2);
        g.setColor(lightColor);
        g.fillRect(x + u, y + u, width - u * 2, u);
        g.setColor(darkColor);
        g.fillRect(x + u, y + height - u * 2, width - u * 2, u);
        int textScale = SMALL_UNIT;
        int textY = y + (height - PixelFont.measureHeight(textScale)) / 2;
        PixelFont.drawCentered(g, title, x, width, textY, textScale, textColor, null, u);
    }

    /**
     * Keycap tombol 3D arcade dengan sisi bawah lebih gelap agar tampak seperti tombol fisik.
     */
    public static void drawKeycap(Graphics2D g, int x, int y, int width, int height, String label, boolean primary) {
        int u = SMALL_UNIT;
        Color face = primary ? Palette.UI_BORDER_GOLD : Palette.KEYCAP_FACE;
        Color highlight = primary ? Palette.UI_BORDER_GOLD_LIGHT : Palette.KEYCAP_HIGHLIGHT;
        Color edge = primary ? Palette.UI_BORDER_GOLD_DARK : Palette.KEYCAP_EDGE;
        Color textColor = primary ? Palette.OUTLINE : Palette.HUD_TEXT;

        fillSteppedRect(g, x, y, width, height, u, Palette.OUTLINE);
        // Bagian lip 3D di sisi bawah.
        g.setColor(edge);
        g.fillRect(x + u, y + u, width - u * 2, height - u * 2);
        // Permukaan atas tombol.
        int faceH = Math.max(u * 3, height - u * 2 - KEYCAP_LIP_HEIGHT);
        g.setColor(face);
        g.fillRect(x + u, y + u, width - u * 2, faceH);
        g.setColor(highlight);
        g.fillRect(x + u, y + u, width - u * 2, u);
        g.fillRect(x + u, y + u, u, faceH - u);

        int textScale = SMALL_UNIT;
        int textY = y + u + (faceH - PixelFont.measureHeight(textScale)) / 2;
        int shadow = primary ? 0 : 1;
        PixelFont.drawCentered(g, label, x + u, width - u * 2, textY, textScale, textColor, null, shadow);
    }

    /**
     * Garis pemisah pixel dua nada (gelap di atas, sorot tipis di bawah).
     */
    public static void drawDivider(Graphics2D g, int x, int y, int width) {
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, width, SMALL_UNIT);
        g.setColor(Palette.UI_BORDER_STEEL);
        g.fillRect(x, y + SMALL_UNIT, width, SMALL_UNIT);
    }

    /**
     * Kilau bintang 4-ujung pixel untuk animasi logo judul dan stempel Rank S.
     */
    public static void drawSparkle(Graphics2D g, int cx, int cy, int armPixels, int pixelSize,
            Color coreColor, Color tipColor) {
        if (armPixels <= 0) {
            return;
        }
        g.setColor(tipColor);
        g.fillRect(cx - armPixels * pixelSize, cy, (armPixels * 2 + 1) * pixelSize, pixelSize);
        g.fillRect(cx, cy - armPixels * pixelSize, pixelSize, (armPixels * 2 + 1) * pixelSize);
        g.setColor(coreColor);
        g.fillRect(cx, cy, pixelSize, pixelSize);
    }

    /**
     * Panah pixel segitiga mengarah ke atas atau bawah (dipakai di layar isi nama arcade).
     */
    public static void drawPixelArrow(Graphics2D g, int centerX, int tipY, boolean pointUp, Color color) {
        int u = SMALL_UNIT;
        int levels = 4;
        for (int row = 0; row < levels; row++) {
            int halfCols = row;
            int ry = pointUp ? tipY + row * u : tipY - row * u;
            int rw = (halfCols * 2 + 1) * u;
            int rx = centerX - halfCols * u - u / 2;
            g.setColor(Palette.OUTLINE);
            g.fillRect(rx - u, ry, rw + u * 2, u);
            g.setColor(color);
            g.fillRect(rx, ry, rw, u);
        }
    }

    /**
     * Persegi panjang dengan sudut bertangga (notched corner) khas pixel art 16-bit.
     */
    public static void fillSteppedRect(Graphics2D g, int x, int y, int width, int height, int notch, Color color) {
        g.setColor(color);
        g.fillRect(x + notch, y, width - notch * 2, height);
        g.fillRect(x, y + notch, width, height - notch * 2);
    }

    private static void drawCornerRivets(Graphics2D g, int x, int y, int w, int h, Color light, Color dark) {
        int inset = UNIT + 1;
        drawRivet(g, x + inset, y + inset, light, dark);
        drawRivet(g, x + w - inset - UNIT, y + inset, light, dark);
        drawRivet(g, x + inset, y + h - inset - UNIT, light, dark);
        drawRivet(g, x + w - inset - UNIT, y + h - inset - UNIT, light, dark);
    }

    private static void drawRivet(Graphics2D g, int x, int y, Color light, Color dark) {
        g.setColor(dark);
        g.fillRect(x, y, UNIT, UNIT);
        g.setColor(light);
        g.fillRect(x, y, SMALL_UNIT, SMALL_UNIT);
    }

    private static void drawRibbonTail(Graphics2D g, int x, int y, int width, int height,
            Color color, boolean leftSide) {
        int u = SMALL_UNIT;
        int midY = y + height / 2;
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, width, height);
        g.setColor(color);
        g.fillRect(x + u, y + u, width - u * 2, height - u * 2);
        // Takik segitiga kecil pada ujung ekor pita.
        g.setColor(Palette.OUTLINE);
        int notchX = leftSide ? x : x + width - u * 2;
        g.fillRect(notchX, midY - u, u * 2, u * 2);
    }
}
