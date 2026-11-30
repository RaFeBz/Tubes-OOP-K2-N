package nangorblast.map;

import nangorblast.exception.InvalidMapException;

/**
 * Membaca file map (format config/blue_resort.txt) menjadi objek GameMap.
 */
public class MapLoader {

    public static final String LAYOUT_SECTION = "[layout]";
    public static final String PATROL_SECTION = "[patrol]";
    public static final String HIDDEN_POWERUP_SECTION = "[hidden_powerup]";
    public static final String COMMENT_PREFIX = "#";

    public static final char INDESTRUCTIBLE = '#';
    public static final char DESTRUCTIBLE = 'D';
    public static final char REINFORCED = 'R';
    public static final char FLOOR = '.';
    public static final char PLAYER_SPAWN = 'P';
    public static final char ENEMY_SPAWN = 'E';
    public static final char BOSS_SPAWN = 'B';
    public static final char EXIT = 'X';
    public static final char WATER = 'W';
    public static final char SWITCH = 'S';
    public static final char GATE_CLOSED = 'G';
    public static final char GATE_OPEN = 'g';

    private MapLoader() {
        // Class utilitas, tidak perlu dibuat objeknya.
    }

    /**
     * Membaca file di path. Melempar InvalidMapException kalau file tidak ada atau formatnya salah.
     */
    public static GameMap load(String path) throws InvalidMapException {
        // TODO
        return null;
    }
}
