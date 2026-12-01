package nangorblast.view.gui;

import java.awt.Color;

/**
 * Kumpulan warna tampilan GUI Blue Resort (BONUS_DESIGN.md bagian 2.2).
 * Class ini hanya berisi konstanta, jadi constructor dibuat private supaya tidak bisa dibuat objeknya.
 */
public final class Palette {

    // Tile
    public static final Color SAND = new Color(0xF2D9A0);
    public static final Color SAND_ALT = new Color(0xEBCF8E);
    public static final Color WATER = new Color(0x2E9CCA);
    public static final Color WATER_WAVE = new Color(0x7FD1F0);
    public static final Color SWITCH = new Color(0xF7A8B8);
    public static final Color SWITCH_LIGHT = new Color(0xFFD6E0);
    public static final Color GATE = new Color(0x8DB255);
    public static final Color GATE_LINE = new Color(0x5E7F31);
    public static final Color EXIT_RED = new Color(0xE84A3C);
    public static final Color EXIT_WHITE = Color.WHITE;

    // Block
    public static final Color CORAL = new Color(0x6B5B73);
    public static final Color CORAL_SHADOW = new Color(0x4A3F52);
    public static final Color CRATE = new Color(0xA8692E);
    public static final Color CRATE_LINE = new Color(0x6E4219);
    public static final Color IRON_PLATE = new Color(0x8A8F98);

    // Player
    public static final Color P1_SUIT = new Color(0xFFB703);
    public static final Color P2_SUIT = new Color(0x8338EC);
    public static final Color HELMET = new Color(0xD9E4EA);
    public static final Color VISOR = new Color(0x3A86FF);

    // Enemy dan boss
    public static final Color JELLY_PATROL = new Color(0xC7, 0x7D, 0xFF, 200);
    public static final Color JELLY_CHASE = new Color(0xFF, 0x5D, 0x8F, 200);
    public static final Color BOSS_SCALE = new Color(0x0B5563);
    public static final Color BOSS_FIN = new Color(0x1B998B);
    public static final Color BOSS_EYE = new Color(0xFFD23F);
    public static final Color BOSS_SCALE_PHASE_2 = new Color(0x073B44);
    public static final Color BOSS_EYE_PHASE_2 = new Color(0xFF2E2E);

    // Bomb, ledakan, dan serangan
    public static final Color NORMAL_BOMB = new Color(0x222222);
    public static final Color PUMPED_BOMB = new Color(0xD62828);
    public static final Color REMOTE_BOMB = new Color(0x1D4ED8);
    public static final Color FUSE_SPARK = new Color(0xFFD166);
    public static final Color EXPLOSION_CORE = new Color(0xE0F7FF);
    public static final Color EXPLOSION_EDGE = new Color(0x5BC0EB);
    public static final Color WARNING = new Color(0xFF, 0x3B, 0x3B, 140);
    public static final Color BUBBLE = new Color(0xBF, 0xEF, 0xFF, 220);

    // Power-up
    public static final Color POWER_UP = new Color(0xFFD166);
    public static final Color POWER_UP_ICON = Color.WHITE;

    // HUD dan layar
    public static final Color HUD_BACKGROUND = new Color(0x0B1D3A);
    public static final Color HUD_TEXT = new Color(0xF1FAEE);
    public static final Color HUD_ACCENT = new Color(0xFFD166);
    public static final Color ERROR_TEXT = new Color(0xFF6B6B);
    public static final Color OVERLAY = new Color(0, 0, 0, 170);

    private Palette() {
    }
}
