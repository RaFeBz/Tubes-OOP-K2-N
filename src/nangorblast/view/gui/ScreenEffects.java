package nangorblast.view.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * Efek seluruh layar (BONUS_DESIGN.md bagian 2.5): layar goyang, kilatan warna, teks besar, dan fade antar layar.
 * Setiap efek punya sisa waktu yang dikurangi update(dt). Setelah sisa waktunya 0, efek hilang sendiri,
 * jadi tidak ada efek yang menumpuk. Hanya dipakai di thread Swing (EDT).
 */
public class ScreenEffects {

    // Layar goyang biasa (bomb meledak) dan yang besar (serangan Tsunami).
    public static final int SMALL_SHAKE_PIXELS = 4;
    public static final double SMALL_SHAKE_SECONDS = 0.2;
    public static final int BIG_SHAKE_PIXELS = 10;
    public static final double BIG_SHAKE_SECONDS = 0.4;
    public static final double FLASH_SECONDS = 0.25;
    public static final int FLASH_MAX_ALPHA = 110;
    public static final double BIG_TEXT_SECONDS = 1.5;
    // Teks besar membesar dari 80% ke 100% di 20% waktu pertama, lalu memudar di 40% waktu terakhir.
    public static final double BIG_TEXT_START_SCALE = 0.8;
    public static final double BIG_TEXT_GROW_PART = 0.2;
    public static final double BIG_TEXT_FADE_PART = 0.4;
    public static final Font BIG_TEXT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 40);
    public static final double FADE_SECONDS = 0.3;

    private final Random random;
    private int shakePixels;
    private double shakeDuration;
    private double shakeLeft;
    private Color flashColor;
    private double flashLeft;
    private String bigText;
    private Color bigTextColor;
    private double bigTextLeft;
    private double fadeLeft;

    public ScreenEffects() {
        this.random = new Random();
        this.shakePixels = 0;
        this.shakeDuration = 0.0;
        this.shakeLeft = 0.0;
        this.flashColor = Palette.DAMAGE_FLASH;
        this.flashLeft = 0.0;
        this.bigText = null;
        this.bigTextColor = Palette.HUD_ACCENT;
        this.bigTextLeft = 0.0;
        this.fadeLeft = 0.0;
    }

    /**
     * Mengurangi sisa waktu semua efek sebesar dt (detik). Dipanggil timer animasi GamePanel.
     */
    public void update(double dt) {
        shakeLeft = Math.max(0.0, shakeLeft - dt);
        flashLeft = Math.max(0.0, flashLeft - dt);
        bigTextLeft = Math.max(0.0, bigTextLeft - dt);
        fadeLeft = Math.max(0.0, fadeLeft - dt);
    }

    /**
     * Memulai layar goyang. Kalau goyangan yang lebih kuat sedang berjalan, goyangan lemah diabaikan
     * supaya efek paling penting tidak tertimpa.
     */
    public void shake(int pixels, double seconds) {
        if (shakeLeft > 0.0 && pixels < shakePixels) {
            return;
        }
        shakePixels = pixels;
        shakeDuration = seconds;
        shakeLeft = seconds;
    }

    /**
     * Geseran layar sumbu x saat ini. Besarnya mengecil seiring sisa waktu, lalu kembali ke 0 (posisi diam).
     */
    public int getShakeX() {
        return randomShakeOffset();
    }

    public int getShakeY() {
        return randomShakeOffset();
    }

    private int randomShakeOffset() {
        if (shakeLeft <= 0.0 || shakeDuration <= 0.0) {
            return 0;
        }
        int amplitude = (int) Math.round(shakePixels * (shakeLeft / shakeDuration));
        if (amplitude <= 0) {
            return 0;
        }
        return random.nextInt(amplitude * 2 + 1) - amplitude;
    }

    /**
     * Kilatan warna transparan di seluruh layar, misalnya merah saat player kena damage.
     */
    public void flash(Color color) {
        flashColor = color;
        flashLeft = FLASH_SECONDS;
    }

    /**
     * Teks besar di tengah layar yang muncul, membesar sedikit, lalu memudar dalam BIG_TEXT_SECONDS.
     */
    public void showBigText(String text, Color color) {
        bigText = text;
        bigTextColor = color;
        bigTextLeft = BIG_TEXT_SECONDS;
    }

    /**
     * Memulai fade dari hitam saat layar berganti.
     */
    public void startFade() {
        fadeLeft = FADE_SECONDS;
    }

    /**
     * Menggambar kilatan, teks besar, dan fade di atas layar (setelah semua gambar lain).
     */
    public void drawOverlay(Graphics2D g, int width, int height) {
        if (flashLeft > 0.0) {
            int alpha = (int) (FLASH_MAX_ALPHA * (flashLeft / FLASH_SECONDS));
            g.setColor(Palette.withAlpha(flashColor, alpha));
            g.fillRect(0, 0, width, height);
        }
        if (bigTextLeft > 0.0 && bigText != null) {
            drawBigText(g, width, height);
        }
        if (fadeLeft > 0.0) {
            int alpha = (int) (255 * (fadeLeft / FADE_SECONDS));
            g.setColor(Palette.withAlpha(Color.BLACK, alpha));
            g.fillRect(0, 0, width, height);
        }
    }

    private void drawBigText(Graphics2D g, int width, int height) {
        double progress = 1.0 - bigTextLeft / BIG_TEXT_SECONDS;
        double scale = 1.0;
        if (progress < BIG_TEXT_GROW_PART) {
            scale = BIG_TEXT_START_SCALE + (1.0 - BIG_TEXT_START_SCALE) * (progress / BIG_TEXT_GROW_PART);
        }
        float alpha = 1.0f;
        double fadeStart = 1.0 - BIG_TEXT_FADE_PART;
        if (progress > fadeStart) {
            alpha = (float) (1.0 - (progress - fadeStart) / BIG_TEXT_FADE_PART);
        }
        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.translate(width / 2.0, height / 2.0);
            copy.scale(scale, scale);
            Composite composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha));
            copy.setComposite(composite);
            copy.setFont(BIG_TEXT_FONT);
            FontMetrics metrics = copy.getFontMetrics();
            int textX = -metrics.stringWidth(bigText) / 2;
            int textY = metrics.getAscent() / 2;
            // Bayangan gelap di belakang teks supaya terbaca di atas map yang ramai.
            copy.setColor(Palette.OUTLINE);
            copy.drawString(bigText, textX + 3, textY + 3);
            copy.setColor(bigTextColor);
            copy.drawString(bigText, textX, textY);
        } finally {
            copy.dispose();
        }
    }
}
