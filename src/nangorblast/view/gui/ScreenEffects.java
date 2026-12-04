package nangorblast.view.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;

import nangorblast.bonus.Achievement;
import nangorblast.bonus.EasterEggManager;

/**
 * Efek seluruh layar (BONUS_DESIGN.md bagian 2.5): layar goyang, kilatan warna, teks besar bergaya
 * pixel-art 16-bit, dan fade antar layar. Setiap efek punya sisa waktu yang dikurangi update(dt).
 * Setelah sisa waktunya 0, efek hilang sendiri, jadi tidak ada efek yang menumpuk. Hanya dipakai di thread Swing (EDT).
 */
public class ScreenEffects {

    // Layar goyang biasa (bomb meledak), goyang besar (Tsunami/EXPLOSION), dan goyang ringan (NANI?!).
    public static final int SMALL_SHAKE_PIXELS = 4;
    public static final double SMALL_SHAKE_SECONDS = 0.2;
    public static final int BIG_SHAKE_PIXELS = 10;
    public static final double BIG_SHAKE_SECONDS = 0.4;
    public static final int NANI_SHAKE_PIXELS = 5;
    public static final double NANI_SHAKE_SECONDS = 0.28;
    public static final int RANK_STAMP_SHAKE_PIXELS = 5;
    public static final double RANK_STAMP_SHAKE_SECONDS = 0.22;

    // Kilatan layar (damage, banner EXPLOSION, Tsunami, dan punchline NANI?!).
    public static final double FLASH_SECONDS = 0.25;
    public static final int FLASH_MAX_ALPHA = 110;
    public static final double EXPLOSION_FLASH_SECONDS = 0.30;
    public static final int EXPLOSION_FLASH_ALPHA = 78;
    public static final double TSUNAMI_FLASH_SECONDS = 0.28;
    public static final int TSUNAMI_FLASH_ALPHA = 82;
    public static final double NANI_FLASH_SECONDS = 0.24;
    public static final int NANI_FLASH_ALPHA = 125;
    public static final double MODE_TRANSITION_FLASH_SECONDS = 0.34;
    public static final int MODE_TRANSITION_FLASH_ALPHA = 92;

    // Timing dan kurva animasi pop/overshoot banner 16-bit.
    public static final double BIG_TEXT_SECONDS = 1.5;
    public static final double BANNER_POP_START_SCALE = 0.78;
    public static final double BANNER_POP_PEAK_SCALE = 1.08;
    public static final double BANNER_POP_RISE_END = 0.14;
    public static final double BANNER_POP_SETTLE_END = 0.24;
    public static final double EXPLOSION_POP_START_SCALE = 0.55;
    public static final double EXPLOSION_POP_PEAK_SCALE = 1.18;
    public static final double EXPLOSION_POP_RISE_END = 0.14;
    public static final double EXPLOSION_POP_SETTLE_END = 0.26;
    public static final double EXPLOSION_JITTER_END = 0.22;
    public static final double EXPLOSION_JITTER_PIXELS = 3.0;
    public static final double BIG_TEXT_FADE_PART = 0.35;

    // Tata letak dan ukuran banner PixelFont 16-bit.
    public static final int BANNER_SIDE_MARGIN = 128;
    public static final int EXPLOSION_HORIZONTAL_MARGIN = 192;
    public static final int EXPLOSION_MAX_SCALE = 6;
    public static final int EXPLOSION_MIN_SCALE = 3;
    public static final int BOSS_MAX_SCALE = 3;
    public static final int BOSS_MIN_SINGLE_SCALE = 2;
    public static final int RETRO_MAX_SCALE = 4;
    public static final int RETRO_MIN_SINGLE_SCALE = 2;
    public static final int BANNER_LINE_GAP_FACTOR = 3;
    public static final int BANNER_PADDING_X = 34;
    public static final int BANNER_PADDING_Y = 18;
    public static final int BANNER_TAIL_WIDTH = 14;
    public static final int BANNER_TAIL_DROP = 6;
    public static final int BANNER_SCANLINE_STEP = 4;
    public static final int BANNER_SCANLINE_HEIGHT = 2;
    public static final int BANNER_SHADOW_OFFSET = 6;
    public static final int MAX_BANNER_QUEUE = 2;

    // Geometri starburst ledakan multi-lapis, garis kecepatan, dan kilau banner.
    private static final int STARBURST_SPIKES = 16;
    private static final int STARBURST_EDGE_MARGIN = 20;
    private static final int STARBURST_PAD_X = 92;
    private static final int STARBURST_PAD_Y = 74;
    private static final int STARBURST_OUTLINE_EXTRA = 5;
    private static final int STARBURST_SHADOW_SHIFT = 6;
    private static final double STARBURST_MID_SCALE_X = 0.84;
    private static final double STARBURST_MID_SCALE_Y = 0.80;
    private static final double STARBURST_CORE_SCALE_X = 0.64;
    private static final double STARBURST_CORE_SCALE_Y = 0.58;
    private static final double STARBURST_VALLEY_RATIO = 0.62;
    private static final double EXPLOSION_JITTER_FREQ_X = 110.0;
    private static final double EXPLOSION_JITTER_FREQ_Y = 135.0;
    private static final int SPEED_LINE_COUNT = 16;
    private static final int SPEED_LINE_ALPHA = 115;
    private static final double SPEED_LINE_EXTRA_RADIUS = 24.0;
    private static final double SPEED_LINE_START_BASE = 0.85;
    private static final double SPEED_LINE_START_GROW = 0.25;
    private static final double SPEED_LINE_ANGLE_OFFSET = 0.12;
    private static final double SPEED_LINE_WIDE_SPREAD = 0.055;
    private static final double SPEED_LINE_NARROW_SPREAD = 0.032;
    private static final int EXPLOSION_SPARK_COUNT = 12;
    private static final double SPARK_TRAVEL_BASE = 0.88;
    private static final double SPARK_TRAVEL_GROW = 0.36;
    private static final double SPARK_ANGLE_OFFSET = 0.25;
    private static final double SPARK_RING_STEP = 0.08;
    private static final int SPARK_LARGE_SIZE = 6;
    private static final int SPARK_SMALL_SIZE = 4;
    private static final int BANNER_MAX_MARGIN = 48;
    private static final int BANNER_TEXT_SHADOW = 3;
    private static final int EXPLOSION_MIN_SHADOW = 4;
    private static final double BOSS_SPARKLE_FREQ = 14.0;
    private static final double RETRO_SPARKLE_FREQ = 16.0;
    private static final int SPARKLE_ARM_LARGE = 3;
    private static final int SPARKLE_ARM_SMALL = 2;
    private static final double[] SPIKE_FACTORS = {1.06, 0.90, 1.12, 0.94, 1.04, 0.88, 1.10, 0.96};

    public static final double FADE_SECONDS = 0.3;
    public static final double TOAST_SECONDS = 2.5;
    public static final double TOAST_SLIDE_SECONDS = 0.25;
    public static final double TOAST_FADE_PART = 0.2;
    public static final int TOAST_WIDTH = 332;
    public static final int TOAST_HEIGHT = 64;
    public static final int TOAST_MARGIN = 16;
    public static final int TOAST_ICON_SCALE = 3;
    public static final int TOAST_SOCKET_SIZE = SpriteLibrary.UI_ICON_SIZE * TOAST_ICON_SCALE + 6;
    public static final Font TOAST_LABEL_FONT = GameFonts.TOAST_LABEL;
    public static final Font TOAST_TITLE_FONT = GameFonts.TOAST_TITLE;

    /**
     * Gaya visual banner 16-bit yang dipilih berdasarkan isi teks momen permainan.
     */
    private enum BannerStyle {
        EXPLOSION,
        BOSS_ENCOUNTER,
        BOSS_PHASE_TWO,
        RETRO_MODE,
        DEFAULT
    }

    private static final class BannerEntry {
        private final String text;
        private final Color color;

        private BannerEntry(String text, Color color) {
            this.text = text;
            this.color = color;
        }
    }

    /**
     * Hasil pengukuran teks banner 1 atau 2 baris untuk PixelFont.
     */
    private static final class BannerLayout {
        private final String[] lines;
        private final int scale;
        private final int maxLineWidth;
        private final int lineHeight;
        private final int lineGap;
        private final int totalHeight;

        private BannerLayout(String[] lines, int scale, int maxLineWidth, int lineHeight, int lineGap) {
            this.lines = lines;
            this.scale = scale;
            this.maxLineWidth = maxLineWidth;
            this.lineHeight = lineHeight;
            this.lineGap = lineGap;
            this.totalHeight = lines.length * lineHeight + Math.max(0, lines.length - 1) * lineGap;
        }
    }

    private final SpriteRenderer sprites;
    private final Random random;
    private final Queue<Achievement> toastQueue;
    private final Queue<BannerEntry> bannerQueue;
    private int shakePixels;
    private double shakeDuration;
    private double shakeLeft;
    private Color flashColor;
    private double flashDuration;
    private double flashLeft;
    private int flashMaxAlpha;
    private String bigText;
    private Color bigTextColor;
    private BannerStyle bigTextStyle;
    private double bigTextLeft;
    private boolean bigTextProtected;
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
        this.bannerQueue = new LinkedList<>();
        this.shakePixels = 0;
        this.shakeDuration = 0.0;
        this.shakeLeft = 0.0;
        this.flashColor = Palette.DAMAGE_FLASH;
        this.flashDuration = FLASH_SECONDS;
        this.flashLeft = 0.0;
        this.flashMaxAlpha = FLASH_MAX_ALPHA;
        this.bigText = null;
        this.bigTextColor = Palette.HUD_ACCENT;
        this.bigTextStyle = BannerStyle.DEFAULT;
        this.bigTextLeft = 0.0;
        this.bigTextProtected = false;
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
        if (bigTextLeft > 0.0) {
            bigTextLeft = Math.max(0.0, bigTextLeft - dt);
            if (bigTextLeft <= 0.0) {
                BannerEntry next = bannerQueue.poll();
                if (next != null) {
                    activateBanner(next.text, next.color, true);
                } else {
                    bigText = null;
                    bigTextStyle = BannerStyle.DEFAULT;
                    bigTextProtected = false;
                }
            }
        }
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
     * Kilatan warna transparan di seluruh layar dengan intensitas dan durasi standar.
     */
    public void flash(Color color) {
        flash(color, FLASH_MAX_ALPHA, FLASH_SECONDS);
    }

    /**
     * Kilatan warna transparan di seluruh layar dengan alpha puncak dan durasi tertentu.
     */
    public void flash(Color color, int maxAlpha, double seconds) {
        if (color == null || maxAlpha <= 0 || seconds <= 0.0) {
            return;
        }
        flashColor = color;
        flashMaxAlpha = maxAlpha;
        flashDuration = seconds;
        flashLeft = seconds;
    }

    /**
     * Kilatan cyan tipis dan goyangan layar kuat saat ombak Tsunami Leviathan mulai menerjang.
     */
    public void triggerTsunamiImpact() {
        flash(Palette.TSUNAMI_FLASH, TSUNAMI_FLASH_ALPHA, TSUNAMI_FLASH_SECONDS);
        shake(BIG_SHAKE_PIXELS, BIG_SHAKE_SECONDS);
    }

    /**
     * Teks besar di tengah layar yang muncul dengan efek pop, lalu memudar dalam BIG_TEXT_SECONDS.
     * Tidak menimpa banner spesial Easter Egg yang sedang aktif.
     */
    public void showBigText(String text, Color color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (bigTextLeft > 0.0 && bigTextProtected) {
            return;
        }
        Color targetColor = (color != null) ? color : Palette.HUD_ACCENT;
        activateBanner(text, targetColor, false);
    }

    /**
     * Menampilkan banner teks spesial bergaya arcade 16-bit (B08). Banner yang berbeda diantrekan singkat
     * agar momen penting tidak saling menimpa, sedangkan teks yang sama langsung menyegarkan durasinya.
     */
    public void showBannerText(String text, Color color) {
        if (text == null || text.isEmpty()) {
            return;
        }
        Color targetColor = (color != null) ? color : Palette.HUD_ACCENT;
        if (bigTextLeft > 0.0 && bigTextProtected) {
            if (text.equals(bigText)) {
                activateBanner(text, targetColor, true);
            } else if (bannerQueue.size() < MAX_BANNER_QUEUE) {
                bannerQueue.add(new BannerEntry(text, targetColor));
            }
            return;
        }
        activateBanner(text, targetColor, true);
    }

    /**
     * Menghapus teks besar yang sedang tampil beserta antreannya (misalnya saat berpindah ke layar hasil).
     */
    public void clearBigText() {
        bigText = null;
        bigTextStyle = BannerStyle.DEFAULT;
        bigTextLeft = 0.0;
        bigTextProtected = false;
        bannerQueue.clear();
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
     * Menggambar kilatan, banner 16-bit, toast achievement, dan fade di atas layar.
     */
    public void drawOverlay(Graphics2D g, int width, int height) {
        if (flashLeft > 0.0 && flashDuration > 0.0) {
            int alpha = (int) (flashMaxAlpha * (flashLeft / flashDuration));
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

    private void activateBanner(String text, Color color, boolean protectedBanner) {
        this.bigText = text;
        this.bigTextColor = color;
        this.bigTextStyle = resolveBannerStyle(text);
        this.bigTextLeft = BIG_TEXT_SECONDS;
        this.bigTextProtected = protectedBanner;
        if (this.bigTextStyle == BannerStyle.EXPLOSION) {
            flash(Palette.EXPLOSION_FLASH, EXPLOSION_FLASH_ALPHA, EXPLOSION_FLASH_SECONDS);
        } else if (this.bigTextStyle == BannerStyle.RETRO_MODE) {
            boolean retroOn = EasterEggManager.TEXT_RETRO_ON.equalsIgnoreCase(text);
            Color tint = retroOn ? Palette.RETRO_LIGHTEST : Palette.WATER_WAVE;
            flash(tint, MODE_TRANSITION_FLASH_ALPHA, MODE_TRANSITION_FLASH_SECONDS);
        } else if (EasterEggManager.TEXT_EXPLOSION_MODE_OFF.equalsIgnoreCase(text)) {
            flash(Palette.WATER_WAVE, MODE_TRANSITION_FLASH_ALPHA, MODE_TRANSITION_FLASH_SECONDS);
        }
    }

    private static BannerStyle resolveBannerStyle(String text) {
        if (text == null) {
            return BannerStyle.DEFAULT;
        }
        if (EasterEggManager.TEXT_EXPLOSION.equals(text)
                || EasterEggManager.TEXT_EXPLOSION_MODE_ON.equals(text)) {
            return BannerStyle.EXPLOSION;
        }
        String upper = text.toUpperCase();
        if (upper.contains("OVER 4") || upper.contains("FASE 2")) {
            return BannerStyle.BOSS_PHASE_TWO;
        }
        if (upper.contains("LEVIATHAN")) {
            return BannerStyle.BOSS_ENCOUNTER;
        }
        if (upper.contains("RETRO") || upper.contains("NORMAL MODE")) {
            return BannerStyle.RETRO_MODE;
        }
        return BannerStyle.DEFAULT;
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
            copy.drawString("ACHIEVEMENT UNLOCKED", textX, y + 25);
            copy.setColor(Palette.HUD_TEXT);
            copy.setFont(TOAST_TITLE_FONT);
            copy.drawString(activeToast.getTitle(), textX, y + 47);
        } finally {
            copy.dispose();
        }
    }

    private void drawBigText(Graphics2D g, int width, int height) {
        double progress = Math.max(0.0, Math.min(1.0, 1.0 - bigTextLeft / BIG_TEXT_SECONDS));
        float alpha = computeBannerAlpha(progress);
        double scale = computeBannerScale(progress, bigTextStyle == BannerStyle.EXPLOSION);
        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            Composite composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha);
            copy.setComposite(composite);
            switch (bigTextStyle) {
                case EXPLOSION:
                    drawExplosionBanner(copy, width, height, progress, scale);
                    break;
                case BOSS_PHASE_TWO:
                    drawBossBanner(copy, width, height, progress, scale, true);
                    break;
                case BOSS_ENCOUNTER:
                    drawBossBanner(copy, width, height, progress, scale, false);
                    break;
                case RETRO_MODE:
                    drawRetroBanner(copy, width, height, progress, scale);
                    break;
                default:
                    drawDefaultArcadeBanner(copy, width, height, scale);
                    break;
            }
        } finally {
            copy.dispose();
        }
    }

    private static float computeBannerAlpha(double progress) {
        double fadeStart = 1.0 - BIG_TEXT_FADE_PART;
        if (progress <= fadeStart) {
            return 1.0f;
        }
        double remaining = 1.0 - (progress - fadeStart) / BIG_TEXT_FADE_PART;
        return (float) Math.max(0.0, Math.min(1.0, remaining));
    }

    private static double computeBannerScale(double progress, boolean explosive) {
        double start = explosive ? EXPLOSION_POP_START_SCALE : BANNER_POP_START_SCALE;
        double peak = explosive ? EXPLOSION_POP_PEAK_SCALE : BANNER_POP_PEAK_SCALE;
        double riseEnd = explosive ? EXPLOSION_POP_RISE_END : BANNER_POP_RISE_END;
        double settleEnd = explosive ? EXPLOSION_POP_SETTLE_END : BANNER_POP_SETTLE_END;
        if (progress < riseEnd) {
            double t = progress / riseEnd;
            double eased = 1.0 - (1.0 - t) * (1.0 - t);
            return start + (peak - start) * eased;
        }
        if (progress < settleEnd) {
            double t = (progress - riseEnd) / (settleEnd - riseEnd);
            return peak - (peak - 1.0) * t;
        }
        return 1.0;
    }

    /**
     * Banner EXPLOSION bergaya 16-bit: garis kecepatan radial, starburst bergerigi 3 lapis
     * (merah tua, oranye terang, inti kuning), percikan api, dan PixelFont gradasi api ber-outline tebal.
     */
    private void drawExplosionBanner(Graphics2D g, int width, int height, double progress, double scale) {
        BannerLayout layout = layoutBannerText(
                bigText, width - EXPLOSION_HORIZONTAL_MARGIN, EXPLOSION_MAX_SCALE, EXPLOSION_MIN_SCALE);
        int outerRx = Math.min(width / 2 - STARBURST_EDGE_MARGIN, layout.maxLineWidth / 2 + STARBURST_PAD_X);
        int outerRy = layout.totalHeight / 2 + STARBURST_PAD_Y;

        // Garis kecepatan di pinggir layar agar pusat teks tetap tajam dan terbaca.
        drawExplosionSpeedLines(g, width, height, outerRx, outerRy, progress);

        Graphics2D burst = (Graphics2D) g.create();
        try {
            int jitterX = 0;
            int jitterY = 0;
            if (progress < EXPLOSION_JITTER_END) {
                double decay = 1.0 - progress / EXPLOSION_JITTER_END;
                jitterX = (int) Math.round(
                        Math.sin(progress * EXPLOSION_JITTER_FREQ_X) * EXPLOSION_JITTER_PIXELS * decay);
                jitterY = (int) Math.round(
                        Math.cos(progress * EXPLOSION_JITTER_FREQ_Y) * EXPLOSION_JITTER_PIXELS * decay);
            }
            burst.translate(width / 2.0 + jitterX, height / 2.0 + jitterY);
            burst.scale(scale, scale);

            double halfStep = Math.PI / STARBURST_SPIKES;
            // Bayangan keras dan outline luar hitam starburst.
            drawStarburstLayer(burst, STARBURST_SHADOW_SHIFT, STARBURST_SHADOW_SHIFT,
                    outerRx + STARBURST_OUTLINE_EXTRA, outerRy + STARBURST_OUTLINE_EXTRA, 0.0, Palette.OUTLINE);
            drawStarburstLayer(burst, 0, 0,
                    outerRx + STARBURST_OUTLINE_EXTRA, outerRy + STARBURST_OUTLINE_EXTRA, 0.0, Palette.OUTLINE);
            // Tiga lapis api: merah tua di luar, oranye terang berselang-seling di tengah, inti kuning terang.
            drawStarburstLayer(burst, 0, 0, outerRx, outerRy, 0.0, Palette.EXPLOSION_BURST_OUTER);
            drawStarburstLayer(burst, 0, 0,
                    (int) (outerRx * STARBURST_MID_SCALE_X), (int) (outerRy * STARBURST_MID_SCALE_Y),
                    halfStep, Palette.EXPLOSION_BURST_MID);
            drawStarburstLayer(burst, 0, 0,
                    (int) (outerRx * STARBURST_CORE_SCALE_X), (int) (outerRy * STARBURST_CORE_SCALE_Y),
                    0.0, Palette.EXPLOSION_BURST_CORE);

            drawExplosionSparks(burst, outerRx, outerRy, progress);

            int shadowOffset = Math.max(EXPLOSION_MIN_SHADOW, layout.scale);
            drawLayoutGradientLines(burst, layout,
                    Palette.EXPLOSION_TEXT_TOP, Palette.EXPLOSION_TEXT_MID, Palette.EXPLOSION_TEXT_BOTTOM,
                    Palette.OUTLINE, Palette.OUTLINE, shadowOffset);
        } finally {
            burst.dispose();
        }
    }

    private void drawExplosionSpeedLines(Graphics2D g, int width, int height,
            int innerRx, int innerRy, double progress) {
        int cx = width / 2;
        int cy = height / 2;
        double maxRadius = Math.hypot(cx, cy) + SPEED_LINE_EXTRA_RADIUS;
        double startShift = SPEED_LINE_START_BASE + progress * SPEED_LINE_START_GROW;
        for (int i = 0; i < SPEED_LINE_COUNT; i++) {
            double angle = (2.0 * Math.PI * i) / SPEED_LINE_COUNT + SPEED_LINE_ANGLE_OFFSET;
            double spread = (i % 2 == 0) ? SPEED_LINE_WIDE_SPREAD : SPEED_LINE_NARROW_SPREAD;
            double startX = cx + Math.cos(angle) * (innerRx * startShift);
            double startY = cy + Math.sin(angle) * (innerRy * startShift);
            double endX1 = cx + Math.cos(angle - spread) * maxRadius;
            double endY1 = cy + Math.sin(angle - spread) * maxRadius;
            double endX2 = cx + Math.cos(angle + spread) * maxRadius;
            double endY2 = cy + Math.sin(angle + spread) * maxRadius;
            Polygon beam = new Polygon();
            beam.addPoint((int) Math.round(startX), (int) Math.round(startY));
            beam.addPoint((int) Math.round(endX1), (int) Math.round(endY1));
            beam.addPoint((int) Math.round(endX2), (int) Math.round(endY2));
            Color base = (i % 2 == 0) ? Palette.EXPLOSION_BURST_MID : Palette.EXPLOSION_SPARK;
            g.setColor(Palette.withAlpha(base, SPEED_LINE_ALPHA));
            g.fillPolygon(beam);
        }
    }

    private void drawStarburstLayer(Graphics2D g, int offsetX, int offsetY,
            int rx, int ry, double rotation, Color color) {
        Polygon poly = new Polygon();
        int totalVertices = STARBURST_SPIKES * 2;
        for (int i = 0; i < totalVertices; i++) {
            double angle = rotation + (2.0 * Math.PI * i) / totalVertices;
            double factor;
            if (i % 2 == 0) {
                factor = SPIKE_FACTORS[(i / 2) % SPIKE_FACTORS.length];
            } else {
                factor = STARBURST_VALLEY_RATIO;
            }
            int px = offsetX + (int) Math.round(Math.cos(angle) * rx * factor);
            int py = offsetY + (int) Math.round(Math.sin(angle) * ry * factor);
            poly.addPoint(px, py);
        }
        g.setColor(color);
        g.fillPolygon(poly);
    }

    private void drawExplosionSparks(Graphics2D g, int outerRx, int outerRy, double progress) {
        double travel = SPARK_TRAVEL_BASE + progress * SPARK_TRAVEL_GROW;
        for (int i = 0; i < EXPLOSION_SPARK_COUNT; i++) {
            double angle = (2.0 * Math.PI * i) / EXPLOSION_SPARK_COUNT + SPARK_ANGLE_OFFSET;
            double distFactor = travel + ((i % 3) * SPARK_RING_STEP);
            int sx = (int) Math.round(Math.cos(angle) * outerRx * distFactor);
            int sy = (int) Math.round(Math.sin(angle) * outerRy * distFactor);
            if (i % 3 == 0) {
                int arm = (progress < 0.5) ? SPARKLE_ARM_LARGE : SPARKLE_ARM_SMALL;
                PixelUi.drawSparkle(g, sx, sy, arm, PixelUi.SMALL_UNIT, Palette.WHITE, Palette.EXPLOSION_SPARK);
            } else {
                int size = (i % 2 == 0) ? SPARK_LARGE_SIZE : SPARK_SMALL_SIZE;
                g.setColor(Palette.OUTLINE);
                g.fillRect(sx - size / 2 - PixelUi.SMALL_UNIT, sy - size / 2 - PixelUi.SMALL_UNIT,
                        size + PixelUi.SMALL_UNIT * 2, size + PixelUi.SMALL_UNIT * 2);
                g.setColor((i % 2 == 0) ? Palette.EXPLOSION_SPARK : Palette.EXPLOSION_BURST_MID);
                g.fillRect(sx - size / 2, sy - size / 2, size, size);
            }
        }
    }

    /**
     * Pita arcade 16-bit untuk momen boss (encounter, fase 2 OVER 4?!, dan Leviathan tumbang).
     */
    private void drawBossBanner(Graphics2D g, int width, int height, double progress, double scale, boolean phaseTwo) {
        BannerLayout layout = layoutBannerText(
                bigText, width - BANNER_SIDE_MARGIN, BOSS_MAX_SCALE, BOSS_MIN_SINGLE_SCALE);
        int boxW = Math.min(width - BANNER_MAX_MARGIN, layout.maxLineWidth + BANNER_PADDING_X * 2);
        int boxH = layout.totalHeight + BANNER_PADDING_Y * 2;

        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.translate(width / 2.0, height / 2.0);
            copy.scale(scale, scale);

            Color bodyBg = phaseTwo ? Palette.BANNER_PHASE2_BG : Palette.BANNER_BOSS_BG;
            Color outerMid = phaseTwo ? Palette.BANNER_PHASE2_BORDER : Palette.UI_BORDER_GOLD;
            Color outerLight = phaseTwo ? Palette.BANNER_PHASE2_LIGHT : Palette.UI_BORDER_GOLD_LIGHT;
            Color outerDark = phaseTwo ? Palette.BANNER_PHASE2_DARK : Palette.UI_BORDER_GOLD_DARK;
            Color innerAccent = phaseTwo ? Palette.WARNING : Palette.BOSS_FIN;
            Color innerHighlight = phaseTwo ? Palette.BANNER_PHASE2_LIGHT : Palette.ICE_CYAN;

            drawSteppedDoubleRibbon(copy, boxW, boxH, bodyBg, outerMid, outerLight, outerDark,
                    innerAccent, innerHighlight, true);

            // Aksen kilau samping agar pita boss terasa hidup dan dramatis.
            int arm = (Math.sin(progress * BOSS_SPARKLE_FREQ) >= 0.0) ? SPARKLE_ARM_LARGE : SPARKLE_ARM_SMALL;
            Color sparkTip = phaseTwo ? Palette.BANNER_PHASE2_LIGHT : Palette.ICE_CYAN;
            PixelUi.drawSparkle(copy, -boxW / 2 + 16, 0, arm, PixelUi.SMALL_UNIT, Palette.WHITE, sparkTip);
            PixelUi.drawSparkle(copy, boxW / 2 - 18, 0, arm, PixelUi.SMALL_UNIT, Palette.WHITE, sparkTip);

            Color top = phaseTwo ? Palette.BANNER_PHASE2_TEXT_TOP : Palette.LOGO_TOP;
            Color mid = phaseTwo ? Palette.BANNER_PHASE2_TEXT_MID : Palette.HUD_ACCENT;
            Color bottom = phaseTwo ? Palette.BANNER_PHASE2_TEXT_BOTTOM : Palette.UI_BORDER_GOLD;
            drawLayoutGradientLines(copy, layout, top, mid, bottom,
                    Palette.OUTLINE, Palette.OUTLINE, BANNER_TEXT_SHADOW);
        } finally {
            copy.dispose();
        }
    }

    /**
     * Pita retro 16-bit untuk RETRO MODE / NORMAL MODE dengan scanline halus dan kilau bintang.
     */
    private void drawRetroBanner(Graphics2D g, int width, int height, double progress, double scale) {
        BannerLayout layout = layoutBannerText(
                bigText, width - BANNER_SIDE_MARGIN, RETRO_MAX_SCALE, RETRO_MIN_SINGLE_SCALE);
        int boxW = Math.min(width - BANNER_MAX_MARGIN, layout.maxLineWidth + BANNER_PADDING_X * 2 + 16);
        int boxH = layout.totalHeight + BANNER_PADDING_Y * 2 + 4;
        boolean retroOn = EasterEggManager.TEXT_RETRO_ON.equalsIgnoreCase(bigText);

        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.translate(width / 2.0, height / 2.0);
            copy.scale(scale, scale);

            Color bodyBg = retroOn ? Palette.RETRO_DARKEST : Palette.UI_PANEL_BG;
            Color scanColor = retroOn ? Palette.RETRO_DARK : Palette.UI_PANEL_INNER;
            Color outerMid = retroOn ? Palette.RETRO_LIGHT : Palette.UI_BORDER_STEEL;
            Color outerLight = retroOn ? Palette.RETRO_LIGHTEST : Palette.WATER_WAVE;
            Color outerDark = retroOn ? Palette.RETRO_DARK : Palette.UI_BORDER_STEEL_DARK;
            Color innerAccent = retroOn ? Palette.RETRO_DARK : Palette.UI_BORDER_GOLD;
            Color innerHighlight = retroOn ? Palette.RETRO_LIGHT : Palette.UI_BORDER_GOLD_LIGHT;

            drawSteppedDoubleRibbon(copy, boxW, boxH, bodyBg, outerMid, outerLight, outerDark,
                    innerAccent, innerHighlight, false);

            // Garis scanline halus di dalam badan pita retro.
            int inset = PixelUi.UNIT * 2 + PixelUi.SMALL_UNIT * 3;
            int innerX = -boxW / 2 + inset;
            int innerY = -boxH / 2 + inset;
            int innerW = boxW - inset * 2;
            int innerH = boxH - inset * 2;
            copy.setColor(scanColor);
            for (int sy = innerY; sy + BANNER_SCANLINE_HEIGHT <= innerY + innerH; sy += BANNER_SCANLINE_STEP) {
                copy.fillRect(innerX, sy, innerW, BANNER_SCANLINE_HEIGHT);
            }

            // Kilau bintang bergantian di sudut dan sisi pita retro.
            int armA = (Math.sin(progress * RETRO_SPARKLE_FREQ) >= 0.0) ? SPARKLE_ARM_LARGE : SPARKLE_ARM_SMALL;
            int armB = (Math.sin(progress * RETRO_SPARKLE_FREQ + Math.PI) >= 0.0)
                    ? SPARKLE_ARM_LARGE : SPARKLE_ARM_SMALL;
            Color sparkCore = retroOn ? Palette.RETRO_LIGHTEST : Palette.WHITE;
            Color sparkTip = retroOn ? Palette.RETRO_LIGHT : Palette.LOGO_TOP;
            PixelUi.drawSparkle(copy, -boxW / 2 - 4, -boxH / 2 + 8, armA, PixelUi.SMALL_UNIT, sparkCore, sparkTip);
            PixelUi.drawSparkle(copy, boxW / 2 + 2, boxH / 2 - 10, armA, PixelUi.SMALL_UNIT, sparkCore, sparkTip);
            PixelUi.drawSparkle(copy, -boxW / 2 + 18, 0, armB, PixelUi.SMALL_UNIT, sparkCore, sparkTip);
            PixelUi.drawSparkle(copy, boxW / 2 - 20, 0, armB, PixelUi.SMALL_UNIT, sparkCore, sparkTip);

            if (retroOn) {
                drawLayoutGradientLines(copy, layout,
                        Palette.RETRO_LIGHTEST, Palette.RETRO_LIGHTEST, Palette.RETRO_LIGHT,
                        Palette.RETRO_DARKEST, Palette.RETRO_DARKEST, BANNER_TEXT_SHADOW);
            } else {
                drawLayoutGradientLines(copy, layout,
                        Palette.WHITE, Palette.WATER_WAVE, Palette.UI_BORDER_STEEL_LIGHT,
                        Palette.OUTLINE, Palette.OUTLINE, BANNER_TEXT_SHADOW);
            }
        } finally {
            copy.dispose();
        }
    }

    /**
     * Pita arcade 16-bit standar untuk teks besar lainnya (tanpa font Arial polos).
     */
    private void drawDefaultArcadeBanner(Graphics2D g, int width, int height, double scale) {
        BannerLayout layout = layoutBannerText(
                bigText, width - BANNER_SIDE_MARGIN, BOSS_MAX_SCALE, BOSS_MIN_SINGLE_SCALE);
        int boxW = Math.min(width - BANNER_MAX_MARGIN, layout.maxLineWidth + BANNER_PADDING_X * 2);
        int boxH = layout.totalHeight + BANNER_PADDING_Y * 2;

        Graphics2D copy = (Graphics2D) g.create();
        try {
            copy.translate(width / 2.0, height / 2.0);
            copy.scale(scale, scale);
            drawSteppedDoubleRibbon(copy, boxW, boxH, Palette.UI_PANEL_BG,
                    Palette.UI_BORDER_STEEL, Palette.UI_BORDER_STEEL_LIGHT, Palette.UI_BORDER_STEEL_DARK,
                    Palette.UI_BORDER_GOLD_DARK, bigTextColor, false);
            drawLayoutGradientLines(copy, layout,
                    Palette.WHITE, bigTextColor, bigTextColor,
                    Palette.OUTLINE, Palette.OUTLINE, BANNER_TEXT_SHADOW);
        } finally {
            copy.dispose();
        }
    }

    /**
     * Menggambar pita arcade 16-bit berbingkai ganda dengan sudut bertangga (PixelUi) di pusat (0, 0).
     */
    private void drawSteppedDoubleRibbon(Graphics2D g, int width, int height,
            Color bodyBg, Color outerMid, Color outerLight, Color outerDark,
            Color innerAccent, Color innerHighlight, boolean withTails) {
        int x = -width / 2;
        int y = -height / 2;
        int u = PixelUi.UNIT;
        int s = PixelUi.SMALL_UNIT;

        if (withTails) {
            drawBannerTail(g, x - BANNER_TAIL_WIDTH + s, y + BANNER_TAIL_DROP,
                    BANNER_TAIL_WIDTH, height - BANNER_TAIL_DROP * 2, outerDark, innerAccent, true);
            drawBannerTail(g, x + width - s, y + BANNER_TAIL_DROP,
                    BANNER_TAIL_WIDTH, height - BANNER_TAIL_DROP * 2, outerDark, innerAccent, false);
        }

        // Bayangan keras dan outline luar bertangga.
        PixelUi.fillSteppedRect(g, x + BANNER_SHADOW_OFFSET, y + BANNER_SHADOW_OFFSET,
                width, height, u, Palette.UI_DROP_SHADOW);
        PixelUi.fillSteppedRect(g, x, y, width, height, u, Palette.OUTLINE);

        // Bingkai luar bevel 3D.
        int frameX = x + u;
        int frameY = y + u;
        int frameW = width - u * 2;
        int frameH = height - u * 2;
        g.setColor(outerMid);
        g.fillRect(frameX, frameY, frameW, frameH);
        g.setColor(outerLight);
        g.fillRect(frameX, frameY, frameW - u, u);
        g.fillRect(frameX, frameY, u, frameH - u);
        g.setColor(outerDark);
        g.fillRect(frameX + u, frameY + frameH - u, frameW - u, u);
        g.fillRect(frameX + frameW - u, frameY + u, u, frameH - u);

        // Pemisah gelap lalu bingkai dalam beraksen warna.
        int sepX = x + u * 2;
        int sepY = y + u * 2;
        int sepW = width - u * 4;
        int sepH = height - u * 4;
        g.setColor(Palette.OUTLINE);
        g.fillRect(sepX, sepY, sepW, sepH);

        int innerX = sepX + s;
        int innerY = sepY + s;
        int innerW = sepW - s * 2;
        int innerH = sepH - s * 2;
        g.setColor(innerAccent);
        g.fillRect(innerX, innerY, innerW, innerH);
        g.setColor(innerHighlight);
        g.fillRect(innerX, innerY, innerW, s);

        // Isi pita gelap di bagian dalam.
        int bodyX = innerX + s;
        int bodyY = innerY + s;
        int bodyW = innerW - s * 2;
        int bodyH = innerH - s * 2;
        g.setColor(Palette.OUTLINE);
        g.fillRect(bodyX, bodyY, bodyW, bodyH);
        g.setColor(bodyBg);
        g.fillRect(bodyX + s, bodyY + s, bodyW - s * 2, bodyH - s * 2);

        // Empat paku sudut pixel.
        int rivetInset = s + 2;
        drawBannerRivet(g, bodyX + rivetInset, bodyY + rivetInset, outerLight, outerDark);
        drawBannerRivet(g, bodyX + bodyW - rivetInset - u, bodyY + rivetInset, outerLight, outerDark);
        drawBannerRivet(g, bodyX + rivetInset, bodyY + bodyH - rivetInset - u, outerLight, outerDark);
        drawBannerRivet(g, bodyX + bodyW - rivetInset - u, bodyY + bodyH - rivetInset - u, outerLight, outerDark);
    }

    private void drawBannerTail(Graphics2D g, int x, int y, int width, int height,
            Color baseColor, Color trimColor, boolean leftSide) {
        int s = PixelUi.SMALL_UNIT;
        int midY = y + height / 2;
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, width, height);
        g.setColor(baseColor);
        g.fillRect(x + s, y + s, width - s * 2, height - s * 2);
        g.setColor(trimColor);
        g.fillRect(x + s, y + s, width - s * 2, s);
        g.setColor(Palette.OUTLINE);
        int notchX = leftSide ? x : x + width - s * 3;
        g.fillRect(notchX, midY - s, s * 3, s * 2);
    }

    private void drawBannerRivet(Graphics2D g, int x, int y, Color light, Color dark) {
        g.setColor(dark);
        g.fillRect(x, y, PixelUi.UNIT, PixelUi.UNIT);
        g.setColor(light);
        g.fillRect(x, y, PixelUi.SMALL_UNIT, PixelUi.SMALL_UNIT);
    }

    private void drawLayoutGradientLines(Graphics2D g, BannerLayout layout,
            Color topColor, Color midColor, Color bottomColor,
            Color outlineColor, Color shadowColor, int shadowOffset) {
        int currentY = -layout.totalHeight / 2;
        for (int i = 0; i < layout.lines.length; i++) {
            String line = layout.lines[i];
            int lineWidth = PixelFont.measureWidth(line, layout.scale);
            int lineX = -lineWidth / 2;
            PixelFont.drawGradientText(g, line, lineX, currentY, layout.scale,
                    topColor, midColor, bottomColor, outlineColor, shadowColor, shadowOffset);
            currentY += layout.lineHeight + layout.lineGap;
        }
    }

    /**
     * Memilih skala PixelFont terbesar yang muat di maxWidth. Jika satu baris masih terlalu lebar
     * pada minSingleLineScale, teks otomatis dibungkus menjadi 2 baris seimbang.
     */
    private static BannerLayout layoutBannerText(String text, int maxWidth, int maxScale, int minSingleLineScale) {
        String trimmed = text.trim();
        for (int scale = maxScale; scale >= minSingleLineScale; scale--) {
            int width = PixelFont.measureWidth(trimmed, scale);
            if (width <= maxWidth) {
                return new BannerLayout(
                        new String[] {trimmed}, scale, width,
                        PixelFont.measureHeight(scale), scale * BANNER_LINE_GAP_FACTOR);
            }
        }
        String[] wrapped = splitIntoBalancedLines(trimmed);
        if (wrapped.length == 2) {
            for (int scale = maxScale; scale >= 1; scale--) {
                int w0 = PixelFont.measureWidth(wrapped[0], scale);
                int w1 = PixelFont.measureWidth(wrapped[1], scale);
                int widest = Math.max(w0, w1);
                if (widest <= maxWidth) {
                    return new BannerLayout(
                            wrapped, scale, widest,
                            PixelFont.measureHeight(scale), scale * BANNER_LINE_GAP_FACTOR);
                }
            }
        }
        int fallbackWidth = PixelFont.measureWidth(trimmed, 1);
        return new BannerLayout(
                new String[] {trimmed}, 1, fallbackWidth,
                PixelFont.measureHeight(1), BANNER_LINE_GAP_FACTOR);
    }

    private static String[] splitIntoBalancedLines(String text) {
        int length = text.length();
        int bestSplit = -1;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 1; i < length - 1; i++) {
            if (text.charAt(i) == ' ') {
                int leftLen = i;
                int rightLen = length - i - 1;
                int diff = Math.abs(leftLen - rightLen);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    bestSplit = i;
                }
            }
        }
        if (bestSplit < 0) {
            return new String[] {text};
        }
        return new String[] {
            text.substring(0, bestSplit).trim(),
            text.substring(bestSplit + 1).trim()
        };
    }
}
