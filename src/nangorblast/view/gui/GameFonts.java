package nangorblast.view.gui;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.awt.HeadlessException;
import java.io.File;
import java.io.IOException;

import nangorblast.core.GameLogger;

/**
 * Loader tipografi Chakra Petch (lisensi SIL OFL) untuk seluruh tampilan GUI (B01).
 * Jika file TTF tidak ditemukan atau gagal dibaca, otomatis jatuh ke Segoe UI atau SansSerif
 * agar game tetap berjalan tanpa error.
 */
public final class GameFonts {

    public static final String MEDIUM_FONT_PATH = "config/fonts/ChakraPetch-SemiBold.ttf";
    public static final String BOLD_FONT_PATH = "config/fonts/ChakraPetch-Bold.ttf";
    public static final String PREFERRED_FALLBACK_FAMILY = "Segoe UI";
    public static final float DEFAULT_BASE_SIZE = 14f;

    private static final Font BASE_MEDIUM = loadFont(MEDIUM_FONT_PATH, Font.PLAIN);
    private static final Font BASE_BOLD = loadFont(BOLD_FONT_PATH, Font.BOLD);

    // Skala tipografi standar Chakra Petch yang tajam, lega, dan terbaca jelas di resolusi 672x552.
    public static final Font SCORE = bold(24f);
    public static final Font HEADING = bold(19f);
    public static final Font SUBTITLE = bold(16f);
    public static final Font HUD = bold(15f);
    public static final Font BODY = bold(14.5f);
    public static final Font BODY_MEDIUM = medium(14.5f);
    public static final Font LABEL = bold(13f);
    public static final Font LABEL_MEDIUM = medium(13f);
    public static final Font SMALL = bold(12f);
    public static final Font SMALL_MEDIUM = medium(12f);
    public static final Font MICRO = bold(11f);
    public static final Font INPUT = bold(14.5f);
    public static final Font INPUT_HINT = medium(12.5f);
    public static final Font TOAST_LABEL = bold(11f);
    public static final Font TOAST_TITLE = bold(14.5f);

    private GameFonts() {
        // Class utilitas, tidak perlu dibuat objeknya.
    }

    /**
     * Mengembalikan turunan Chakra Petch SemiBold (atau fallback) dengan ukuran tertentu.
     */
    public static Font medium(float size) {
        return BASE_MEDIUM.deriveFont(size);
    }

    /**
     * Mengembalikan turunan Chakra Petch Bold (atau fallback) dengan ukuran tertentu.
     */
    public static Font bold(float size) {
        return BASE_BOLD.deriveFont(size);
    }

    private static Font loadFont(String path, int fallbackStyle) {
        File file = new File(path);
        if (file.isFile()) {
            try {
                Font loaded = Font.createFont(Font.TRUETYPE_FONT, file);
                registerInEnvironment(loaded);
                return loaded.deriveFont(DEFAULT_BASE_SIZE);
            } catch (FontFormatException | IOException e) {
                GameLogger.getInstance().error("Gagal memuat font " + path + ", memakai fallback", e);
            }
        }
        return createFallbackFont(fallbackStyle);
    }

    private static void registerInEnvironment(Font font) {
        try {
            GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
            if (env != null) {
                env.registerFont(font);
            }
        } catch (HeadlessException e) {
            // Di lingkungan headless, deriveFont tetap bisa dipakai tanpa registerFont.
            GameLogger.getInstance().info("Lingkungan headless: skip registerFont");
        }
    }

    private static Font createFallbackFont(int style) {
        String family = hasInstalledFamily(PREFERRED_FALLBACK_FAMILY)
                ? PREFERRED_FALLBACK_FAMILY
                : Font.SANS_SERIF;
        return new Font(family, style, Math.round(DEFAULT_BASE_SIZE));
    }

    private static boolean hasInstalledFamily(String targetFamily) {
        try {
            GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
            if (env == null) {
                return false;
            }
            String[] families = env.getAvailableFontFamilyNames();
            for (String family : families) {
                if (targetFamily.equalsIgnoreCase(family)) {
                    return true;
                }
            }
        } catch (HeadlessException e) {
            return false;
        }
        return false;
    }
}
