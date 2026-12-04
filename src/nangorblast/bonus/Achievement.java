package nangorblast.bonus;

/**
 * Daftar achievement yang bisa dibuka selama permainan (B07).
 */
public enum Achievement {
    EXPLOSION("Explosion!", "3 bomb atau lebih meledak dalam 0,1 detik"),
    GOTTA_BOMB_EM_ALL("Gotta Bomb 'Em All", "Kalahkan kelima Normal Enemy"),
    PLUS_ULTRA("Plus Ultra", "Menang dengan sisa tepat 1 nyawa"),
    ULTRA_INSTINCT("Ultra Instinct", "Menang tanpa pernah terkena damage"),
    SPEEDRUN_ANY_PERCENT("Speedrun any%", "Menang dengan sisa timer lebih dari 150 detik"),
    ZA_WARUDO("Za Warudo", "Pause saat Leviathan sedang WARNING"),
    OMAE_WA_MOU_SHINDEIRU("Omae wa mou shindeiru", "Terkena damage dari bom sendiri");

    private final String title;
    private final String description;

    Achievement(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}
