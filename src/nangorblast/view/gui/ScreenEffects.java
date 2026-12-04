package nangorblast.view.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;

import nangorblast.bonus.Achievement;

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
    public static final double TOAST_SECONDS = 2.5;
    public static final double TOAST_SLIDE_SECONDS = 0.25;
    public static final double TOAST_FADE_PART = 0.2;
    public static final int TOAST_WIDTH = 304;
    public static final int TOAST_HEIGHT = 60;
    public static final int TOAST_MARGIN = 16;
    public static final int TOAST_ICON_SCALE = 3;
    public static final int TOAST_SOCKET_SIZE = SpriteLibrary.UI_ICON_SIZE * TOAST_ICON_SCALE + 6;
    public static final Font TOAST_LABEL_FONT = new Font(Font.MONOSPACED, Font.BOLD, 10);
    public static final Font TOAST_TITLE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 13);

    private final SpriteRenderer sprites;
    private final Random random;
    private final Queue<Achievement> toastQueue;
    private int shakePixels;
    private double shakeDuration;
    private double shakeLeft;
    private Color flashColor;
    private double flashLeft;
    private String bigText;
    private Color bigTextColor;
    private double bigTextLeft;
    private double fadeLeft;
    private Achievement activeToast;
    private double toastLeft;

    public ScreenEffects() {
        this(null);
    }

    public ScreenEffects(SpriteRenderer sprites) {
        this.sprites = sprites;
        this.random = new Random();
        this.toastQueue = new LinkedList<>();
        this.shakePixels = 0;
        this.shakeDuration = 0.0;
        this.shakeLeft = 0.0;
        this.flashColor = Palette.DAMAGE_FLASH;
        this.flashLeft = 0.0;
        this.bigText = null;
        this.bigTextColor = Palette.HUD_ACCENT;
        this.bigTextLeft = 0.0;
        this.fadeLeft = 0.0;
        this.activeToast = null;
        this.toastLeft = 0.0;
    }

    /**
     * Mengurangi sisa waktu semua efek sebesar dt (detik). Dipanggil timer animasi GamePanel.
     */
    public void update(double dt) {
        shakeLeft = Math.max(0.0, shakeLeft - dt);
        flashLeft = Math.max(0.0, flashLeft - dt);
        bigTextLeft = Math.max(0.0, bigTextLeft - dt);
        fadeLeft = Math.max(0.0, fadeLeft - dt);
        if (activeToast != null) {
            toastLeft = Math.max(0.0, toastLeft - dt);
            if (toastLeft <= 0.0) {
                activeToast = toastQueue.poll();
                toastLeft = (activeToast != null) ? TOAST_SECONDS : 0.0;
            }
        }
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
     * Menambahkan achievement ke antrean toast agar tampil bergantian di pojok kanan bawah.
     */
    public void enqueueToast(Achievement achievement) {
        if (achievement == null) {
            return;
        }
        if (activeToast == null) {
            activeToast = achievement;
            toastLeft = TOAST_SECONDS;
        } else {
            toastQueue.add(achievement);
        }
    }

    /**
     * Menggambar kilatan, teks besar, toast achievement, dan fade di atas layar.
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
        if (activeToast != null && toastLeft > 0.0) {
            drawToast(g, width, height);
        }
        if (fadeLeft > 0.0) {
            int alpha = (int) (255 * (fadeLeft / FADE_SECONDS));
            g.setColor(Palette.withAlpha(Color.BLACK, alpha));
            g.fillRect(0, 0, width, height);
        }
    }

    private void drawToast(Graphics2D g, int width, int height) {
        double elapsed = TOAST_SECONDS - toastLeft;
        int slideOffset = 0;
        if (elapsed < TOAST_SLIDE_SECONDS) {
            double progress = Math.max(0.0, elapsed / TOAST_SLIDE_SECONDS);
            double eased = 1.0 - (1.0 - progress) * (1.0 - progress);
            slideOffset = (int) Math.round((1.0 - eased) * (TOAST_WIDTH + TOAST_MARGIN));
        }
        float alpha = 1.0f;
        double fadeWindow = TOAST_SECONDS * TOAST_FADE_PART;
        if (toastLeft < fadeWindow) {
            alpha = (float) Math.max(0.0, toastLeft / fadeWindow);
        }
        int x = width - TOAST_WIDTH - TOAST_MARGIN + slideOffset;
        int y = height - TOAST_HEIGHT - TOAST_MARGIN;
        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            PixelUi.drawPanel(copy, x, y, TOAST_WIDTH, TOAST_HEIGHT);
            int socketX = x + 11;
            int socketY = y + (TOAST_HEIGHT - TOAST_SOCKET_SIZE) / 2;
            PixelUi.drawSubPanel(copy, socketX, socketY, TOAST_SOCKET_SIZE, TOAST_SOCKET_SIZE,
                    Palette.UI_PANEL_SLOT, Palette.UI_BORDER_GOLD_LIGHT, Palette.UI_BORDER_GOLD_DARK);
            if (sprites != null) {
                sprites.drawAchievementIcon(copy, activeToast, true, socketX + 3, socketY + 3, TOAST_ICON_SCALE);
            }
            int textX = socketX + TOAST_SOCKET_SIZE + 10;
            copy.setColor(Palette.HUD_ACCENT);
            copy.setFont(TOAST_LABEL_FONT);
            copy.drawString("ACHIEVEMENT UNLOCKED", textX, y + 23);
            copy.setColor(Palette.HUD_TEXT);
            copy.setFont(TOAST_TITLE_FONT);
            copy.drawString(activeToast.getTitle(), textX, y + 43);
        } finally {
            copy.dispose();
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
