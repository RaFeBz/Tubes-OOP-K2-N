package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Map;

/**
 * Satu gambar pixel art kecil (misalnya 16 x 16) yang dibuat dari array String di kode, bukan dari file gambar.
 * Setiap karakter adalah satu piksel. Warnanya dicari di legend, dan '.' berarti transparan.
 * Gambar dibuat sekali ke BufferedImage, lalu digambar berkali-kali dengan skala (misalnya 3x).
 * Karena GamePanel memakai interpolasi nearest neighbor, setiap piksel tetap menjadi kotak tajam saat diperbesar.
 */
public final class PixelSprite {

    public static final char TRANSPARENT = '.';

    private final BufferedImage image;

    /**
     * Membuat sprite dari baris piksel dan legend warna.
     * Melempar IllegalArgumentException kalau rows kosong, panjang baris tidak sama, atau ada karakter yang
     * tidak ada di legend. Dengan begitu salah ketik di data sprite langsung ketahuan saat program mulai.
     */
    public PixelSprite(String[] rows, Map<Character, Color> legend) {
        if (rows == null || rows.length == 0 || legend == null) {
            throw new IllegalArgumentException("Data sprite tidak boleh kosong");
        }
        int width = rows[0].length();
        this.image = new BufferedImage(width, rows.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++) {
            if (rows[y].length() != width) {
                throw new IllegalArgumentException("Panjang baris sprite ke-" + y + " tidak sama: " + rows[y]);
            }
            for (int x = 0; x < width; x++) {
                char c = rows[y].charAt(x);
                if (c == TRANSPARENT) {
                    continue;
                }
                Color color = legend.get(c);
                if (color == null) {
                    throw new IllegalArgumentException("Karakter '" + c + "' tidak ada di legend sprite");
                }
                image.setRGB(x, y, color.getRGB());
            }
        }
    }

    private PixelSprite(BufferedImage image) {
        this.image = image;
    }

    public int getWidth() {
        return image.getWidth();
    }

    public int getHeight() {
        return image.getHeight();
    }

    /**
     * Menggambar sprite di (x, y) dengan setiap piksel menjadi kotak scale x scale.
     * Kalau flip true, gambar dicerminkan horizontal (dipakai untuk menghadap kiri).
     */
    public void draw(Graphics2D g, int x, int y, int scale, boolean flip) {
        int w = getWidth() * scale;
        int h = getHeight() * scale;
        if (flip) {
            // Lebar negatif membuat drawImage menggambar dari kanan ke kiri.
            g.drawImage(image, x + w, y, -w, h, null);
        } else {
            g.drawImage(image, x, y, w, h, null);
        }
    }

    /**
     * Menggambar sprite dengan geser horizontal yang membungkus (yang keluar kanan muncul lagi dari kiri).
     * offsetPixels dalam piksel sprite. Dipakai untuk ombak air yang bergerak terus.
     */
    public void drawWrapped(Graphics2D g, int x, int y, int scale, int offsetPixels) {
        int w = getWidth() * scale;
        int shift = Math.floorMod(offsetPixels, getWidth()) * scale;
        Graphics2D clipped = (Graphics2D) g.create();
        try {
            clipped.clipRect(x, y, w, getHeight() * scale);
            clipped.drawImage(image, x + shift, y, w, getHeight() * scale, null);
            clipped.drawImage(image, x + shift - w, y, w, getHeight() * scale, null);
        } finally {
            clipped.dispose();
        }
    }

    /**
     * Sprite baru dengan bentuk yang sama tapi semua piksel tidak transparan diganti satu warna.
     * Dipakai untuk kilatan putih saat boss kena damage.
     */
    public PixelSprite silhouette(Color color) {
        BufferedImage copy = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < getHeight(); y++) {
            for (int x = 0; x < getWidth(); x++) {
                int alpha = (image.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha > 0) {
                    copy.setRGB(x, y, color.getRGB());
                }
            }
        }
        return new PixelSprite(copy);
    }
}
