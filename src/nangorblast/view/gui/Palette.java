package nangorblast.view.gui;

import java.awt.Color;

/**
 * Kumpulan warna tampilan GUI Blue Resort (BONUS_DESIGN.md bagian 2.2).
 * Setiap material punya 3 nada (gelap, tengah, terang) untuk shading pixel art, ditambah satu warna outline.
 * Peran warna (hierarki visual):
 * - Lantai pasir dan air: nada lembut dengan kontras rendah, supaya jadi latar.
 * - Rintangan (karang, peti, bambu): lebih gelap dan ber-outline tegas.
 * - Entitas: warna jenuh (kuning/ungu untuk player, ungu/merah muda untuk enemy, teal untuk boss).
 * - Bahaya: merah dan putih terang (warning, ledakan). Hadiah: emas (power-up, exit terbuka).
 * Class ini hanya berisi konstanta, jadi constructor dibuat private.
 */
public final class Palette {

    public static final Color OUTLINE = new Color(0x1B1B2F);
    public static final Color WHITE = new Color(0xFFFFFF);
    public static final Color SHADOW = new Color(0, 0, 0, 60);

    // Lantai pasir
    public static final Color SAND_DARK = new Color(0xDDBE82);
    public static final Color SAND = new Color(0xF2D9A0);
    public static final Color SAND_ALT = new Color(0xEBCF8E);
    public static final Color SAND_LIGHT = new Color(0xFAEBC4);

    // Air
    public static final Color WATER_DARK = new Color(0x1F6F99);
    public static final Color WATER = new Color(0x2E9CCA);
    public static final Color WATER_WAVE = new Color(0x7FD1F0);

    // Tembok karang (Indestructible)
    public static final Color CORAL_SHADOW = new Color(0x4A3F52);
    public static final Color CORAL = new Color(0x6B5B73);
    public static final Color CORAL_LIGHT = new Color(0x8E7D97);

    // Peti kayu (Destructible) dan pelat besi (Reinforced)
    public static final Color CRATE_LINE = new Color(0x6E4219);
    public static final Color CRATE = new Color(0xA8692E);
    public static final Color CRATE_LIGHT = new Color(0xC98A4B);
    public static final Color IRON_PLATE = new Color(0x8A8F98);

    // Gerbang bambu
    public static final Color GATE_LINE = new Color(0x5E7F31);
    public static final Color GATE = new Color(0x8DB255);
    public static final Color GATE_LIGHT = new Color(0xB5D67A);

    // Switch kerang
    public static final Color SWITCH_DARK = new Color(0xD9788D);
    public static final Color SWITCH = new Color(0xF7A8B8);
    public static final Color SWITCH_LIGHT = new Color(0xFFD6E0);

    // Exit pelampung
    public static final Color EXIT_RED_DARK = new Color(0xA8322A);
    public static final Color EXIT_RED = new Color(0xE84A3C);
    public static final Color EXIT_WHITE = new Color(0xFFFFFF);

    // Deeper P1 dan P2
    public static final Color P1_SUIT_DARK = new Color(0xC98A00);
    public static final Color P1_SUIT = new Color(0xFFB703);
    public static final Color P1_SUIT_LIGHT = new Color(0xFFD25A);
    public static final Color P2_SUIT_DARK = new Color(0x5A23A8);
    public static final Color P2_SUIT = new Color(0x8338EC);
    public static final Color P2_SUIT_LIGHT = new Color(0xA66CFF);
    public static final Color HELMET_DARK = new Color(0x9AA8B0);
    public static final Color HELMET = new Color(0xD9E4EA);
    public static final Color HELMET_LIGHT = new Color(0xFFFFFF);
    public static final Color VISOR_DARK = new Color(0x1F4FA8);
    public static final Color VISOR = new Color(0x3A86FF);

    // Ubur-ubur (transparan)
    public static final Color JELLY_PATROL_DARK = new Color(0x9B, 0x4D, 0xD6, 220);
    public static final Color JELLY_PATROL = new Color(0xC7, 0x7D, 0xFF, 200);
    public static final Color JELLY_PATROL_LIGHT = new Color(0xE4, 0xC1, 0xFF, 200);
    public static final Color JELLY_CHASE_DARK = new Color(0xC9, 0x2E, 0x62, 220);
    public static final Color JELLY_CHASE = new Color(0xFF, 0x5D, 0x8F, 200);
    public static final Color JELLY_CHASE_LIGHT = new Color(0xFF, 0xB3, 0xC9, 200);
    public static final Color ANGRY_EYE = new Color(0xFF2E2E);

    // Leviathan
    public static final Color BOSS_SCALE_DARK = new Color(0x083F49);
    public static final Color BOSS_SCALE = new Color(0x0B5563);
    public static final Color BOSS_SCALE_LIGHT = new Color(0x2A8C99);
    public static final Color BOSS_FIN_DARK = new Color(0x127A6F);
    public static final Color BOSS_FIN = new Color(0x1B998B);
    public static final Color BOSS_EYE = new Color(0xFFD23F);
    public static final Color BOSS_SCALE_PHASE_2_DARK = new Color(0x041F24);
    public static final Color BOSS_SCALE_PHASE_2 = new Color(0x073B44);
    public static final Color BOSS_SCALE_PHASE_2_LIGHT = new Color(0x135A66);
    public static final Color BOSS_EYE_PHASE_2 = new Color(0xFF2E2E);

    // Bomb
    public static final Color NORMAL_BOMB_DARK = new Color(0x0E0E0E);
    public static final Color NORMAL_BOMB = new Color(0x222222);
    public static final Color NORMAL_BOMB_LIGHT = new Color(0x555555);
    public static final Color PUMPED_BOMB_DARK = new Color(0x8E1B1B);
    public static final Color PUMPED_BOMB = new Color(0xD62828);
    public static final Color PUMPED_BOMB_LIGHT = new Color(0xF26B6B);
    public static final Color REMOTE_BOMB_DARK = new Color(0x12318F);
    public static final Color REMOTE_BOMB = new Color(0x1D4ED8);
    public static final Color REMOTE_BOMB_LIGHT = new Color(0x5B8DEF);
    public static final Color FUSE = new Color(0x7A5230);
    public static final Color FUSE_SPARK = new Color(0xFFD166);
    public static final Color REMOTE_LIGHT_ON = new Color(0x3DFF7A);
    public static final Color REMOTE_LIGHT_OFF = new Color(0x1F7A3D);

    // Ledakan dan serangan boss
    public static final Color EXPLOSION_CORE = new Color(0xE0F7FF);
    public static final Color EXPLOSION_EDGE = new Color(0x5BC0EB);
    public static final Color WARNING = new Color(0xFF3B3B);
    public static final Color BUBBLE = new Color(0xBF, 0xEF, 0xFF, 220);
    public static final Color TSUNAMI_DEEP = new Color(0x0A4B78);
    public static final Color TSUNAMI_MID = new Color(0x00A8E8);
    public static final Color TSUNAMI_CYAN = new Color(0x38F2FF);
    public static final Color TSUNAMI_FOAM = new Color(0xF0FDFF);
    public static final Color TSUNAMI_FLASH = new Color(0x38F2FF);

    // Power-up (koin emas)
    public static final Color POWER_UP_DARK = new Color(0xC99A2E);
    public static final Color POWER_UP = new Color(0xFFD166);
    public static final Color POWER_UP_LIGHT = new Color(0xFFE9A8);
    public static final Color POWER_UP_ICON = new Color(0xFFFFFF);

    // HUD dan layar
    public static final Color HUD_BACKGROUND = new Color(0x0B1D3A);
    public static final Color HUD_PANEL = new Color(0x14305A);
    public static final Color HUD_TEXT = new Color(0xF1FAEE);
    public static final Color HUD_MUTED_TEXT = new Color(0xB4C9E4);
    public static final Color HUD_ACCENT = new Color(0xFFD166);
    public static final Color HUD_DIM = new Color(0x7085A3);
    public static final Color ERROR_TEXT = new Color(0xFF6B6B);
    public static final Color OVERLAY = new Color(0, 0, 0, 170);
    public static final Color DAMAGE_FLASH = new Color(0xFF3B3B);
    public static final Color UI_BADGE_CUSTOM_BG = new Color(0x164E63);
    public static final Color UI_BADGE_CUSTOM_BORDER = new Color(0x52C8F5);
    public static final Color UI_BADGE_UNLOCKED_BG = new Color(0x14452B);
    public static final Color UI_BADGE_UNLOCKED_BORDER = new Color(0x5CE08C);
    public static final Color UI_STATUS_OK_BG = new Color(0x14452B);
    public static final Color UI_STATUS_OK_BORDER = new Color(0x5CE08C);
    public static final Color UI_STATUS_OK_TEXT = new Color(0xB8FFD0);
    public static final Color UI_STATUS_PENDING_BG = new Color(0x0E2240);
    public static final Color UI_STATUS_PENDING_BORDER = new Color(0x3B6699);
    public static final Color UI_STATUS_PENDING_TEXT = new Color(0xB4C9E4);
    public static final Color UI_STATUS_OVER_BG = new Color(0x4A131C);
    public static final Color UI_STATUS_OVER_BORDER = new Color(0xFF6B6B);

    // Ranking (B07)
    public static final Color RANK_S = new Color(0xFFD166);
    public static final Color RANK_S_LIGHT = new Color(0xFFF3B0);
    public static final Color RANK_S_DARK = new Color(0xB87D14);
    public static final Color RANK_A = new Color(0x7FD1F0);
    public static final Color RANK_A_LIGHT = new Color(0xCCF0FF);
    public static final Color RANK_A_DARK = new Color(0x2F7FA3);
    public static final Color RANK_B = new Color(0x8DB255);
    public static final Color RANK_B_LIGHT = new Color(0xC5E58E);
    public static final Color RANK_B_DARK = new Color(0x4E6E24);
    public static final Color RANK_C = new Color(0xFF6B6B);
    public static final Color RANK_C_LIGHT = new Color(0xFFA8A8);
    public static final Color RANK_C_DARK = new Color(0xA62C2C);

    // Panel dan elemen UI arcade 16-bit
    public static final Color UI_PANEL_BG = new Color(0x0D2142);
    public static final Color UI_PANEL_INNER = new Color(0x132E59);
    public static final Color UI_PANEL_SLOT = new Color(0x091730);
    public static final Color UI_PANEL_SHADOW = new Color(0x061024);
    public static final Color UI_DROP_SHADOW = new Color(8, 12, 26, 175);
    public static final Color UI_BORDER_GOLD = new Color(0xE0A82E);
    public static final Color UI_BORDER_GOLD_LIGHT = new Color(0xFFE58F);
    public static final Color UI_BORDER_GOLD_DARK = new Color(0x8A5B10);
    public static final Color UI_BORDER_STEEL = new Color(0x3B6699);
    public static final Color UI_BORDER_STEEL_LIGHT = new Color(0x6FA3DB);
    public static final Color UI_BORDER_STEEL_DARK = new Color(0x1D395C);
    public static final Color UI_RIBBON_BG = new Color(0x1B4D89);
    public static final Color UI_RIBBON_LIGHT = new Color(0x52A5E0);
    public static final Color UI_RIBBON_DARK = new Color(0x0F2E54);
    public static final Color UI_ERROR_BG = new Color(0x4A131C);
    public static final Color UI_ERROR_BORDER = new Color(0xE84A3C);
    public static final Color UI_DANGER_BG = new Color(0x52151E);
    public static final Color UI_DANGER_BORDER = new Color(0xFF4D4D);
    public static final Color UI_DANGER_BORDER_DARK = new Color(0x9E1B24);
    public static final Color UI_SUCCESS_BG = new Color(0x133822);

    // Tombol keycap 3D
    public static final Color KEYCAP_FACE = new Color(0x1E4173);
    public static final Color KEYCAP_HIGHLIGHT = new Color(0x629CE0);
    public static final Color KEYCAP_EDGE = new Color(0x0D203D);

    // Gradasi logo judul matahari pantai
    public static final Color LOGO_TOP = new Color(0xFFF3B0);
    public static final Color LOGO_MID = new Color(0xFFB703);
    public static final Color LOGO_BOTTOM = new Color(0xFB5607);
    public static final Color LOGO_SHADOW = new Color(0x4A1809);

    // Medali leaderboard dan ikon achievement
    public static final Color MEDAL_GOLD_LIGHT = new Color(0xFFF3B0);
    public static final Color MEDAL_GOLD = new Color(0xFFD166);
    public static final Color MEDAL_GOLD_DARK = new Color(0xB87D14);
    public static final Color MEDAL_SILVER_LIGHT = new Color(0xF5F8FA);
    public static final Color MEDAL_SILVER = new Color(0xB8C7D4);
    public static final Color MEDAL_SILVER_DARK = new Color(0x667785);
    public static final Color MEDAL_BRONZE_LIGHT = new Color(0xF0B27A);
    public static final Color MEDAL_BRONZE = new Color(0xCD7F32);
    public static final Color MEDAL_BRONZE_DARK = new Color(0x7A4414);
    public static final Color LOCK_LIGHT = new Color(0x8D99AE);
    public static final Color LOCK_MID = new Color(0x5A677D);
    public static final Color LOCK_DARK = new Color(0x2F3847);
    public static final Color FIRE_ORANGE = new Color(0xFB5607);
    public static final Color ICE_CYAN = new Color(0x72EFDD);
    public static final Color ICE_DARK = new Color(0x2A9D8F);

    // Banner spesial 16-bit dan punchline NANI?! (B08)
    public static final Color EXPLOSION_BURST_OUTER = new Color(0x9E1414);
    public static final Color EXPLOSION_BURST_MID = new Color(0xF45B0A);
    public static final Color EXPLOSION_BURST_CORE = new Color(0xFFE047);
    public static final Color EXPLOSION_TEXT_TOP = new Color(0xFFF9C4);
    public static final Color EXPLOSION_TEXT_MID = new Color(0xFF9F1C);
    public static final Color EXPLOSION_TEXT_BOTTOM = new Color(0xD62828);
    public static final Color EXPLOSION_SPARK = new Color(0xFFF3B0);
    public static final Color EXPLOSION_FLASH = new Color(0xFF5A1F);
    public static final Color BANNER_BOSS_BG = new Color(0x072A35);
    public static final Color BANNER_PHASE2_BG = new Color(0x2A0B2E);
    public static final Color BANNER_PHASE2_BORDER = new Color(0xC71F66);
    public static final Color BANNER_PHASE2_LIGHT = new Color(0xFF5C8A);
    public static final Color BANNER_PHASE2_DARK = new Color(0x6B0F38);
    public static final Color BANNER_PHASE2_TEXT_TOP = new Color(0xFFE066);
    public static final Color BANNER_PHASE2_TEXT_MID = new Color(0xFF4D6D);
    public static final Color BANNER_PHASE2_TEXT_BOTTOM = new Color(0xC9184A);
    public static final Color NANI_TEXT_TOP = new Color(0xFFF9C4);
    public static final Color NANI_TEXT_MID = new Color(0xFFBE0B);
    public static final Color NANI_TEXT_BOTTOM = new Color(0xFF2E2E);

    // Palet retro Game Boy 4 warna (easter egg B08)
    public static final Color RETRO_DARKEST = new Color(0x0F380F);
    public static final Color RETRO_DARK = new Color(0x306230);
    public static final Color RETRO_LIGHT = new Color(0x8BAC0F);
    public static final Color RETRO_LIGHTEST = new Color(0x9BBC0F);
    public static final int RETRO_DARKEST_RGB = RETRO_DARKEST.getRGB();
    public static final int RETRO_DARK_RGB = RETRO_DARK.getRGB();
    public static final int RETRO_LIGHT_RGB = RETRO_LIGHT.getRGB();
    public static final int RETRO_LIGHTEST_RGB = RETRO_LIGHTEST.getRGB();
    // Batas kecerahan (0..255) agar kontras lantai, rintangan, entitas, dan teks tetap terbaca di mode retro.
    public static final int RETRO_THRESHOLD_DARK = 64;
    public static final int RETRO_THRESHOLD_MID = 135;
    public static final int RETRO_THRESHOLD_LIGHT = 205;

    private Palette() {
    }

    /**
     * Memetakan satu piksel RGB ke salah satu dari 4 warna retro Game Boy berdasarkan kecerahan (luminance).
     */
    public static int toRetroRgb(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        int luminance = (77 * red + 150 * green + 29 * blue) >> 8;
        if (luminance < RETRO_THRESHOLD_DARK) {
            return RETRO_DARKEST_RGB;
        }
        if (luminance < RETRO_THRESHOLD_MID) {
            return RETRO_DARK_RGB;
        }
        if (luminance < RETRO_THRESHOLD_LIGHT) {
            return RETRO_LIGHT_RGB;
        }
        return RETRO_LIGHTEST_RGB;
    }

    /**
     * Warna yang sama dengan alpha baru (0 sampai 255). Dipakai untuk efek berdenyut dan memudar.
     */
    public static Color withAlpha(Color color, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), clamped);
    }
}
