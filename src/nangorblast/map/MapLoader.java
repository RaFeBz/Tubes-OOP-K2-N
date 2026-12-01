package nangorblast.map;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import nangorblast.core.Position;
import nangorblast.exception.InvalidMapException;
import nangorblast.powerup.PowerUpType;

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
     * Membaca file map di path menjadi GameMap.
     * Aturan (format file map di AGENTS.md, kontrak no. 15):
     * - File dibagi per bagian [layout], [patrol], dan [hidden_powerup]. Di luar [layout], baris yang diawali '#'
     *   adalah komentar. Baris kosong diabaikan.
     * - [layout] wajib, tepat 10 baris dengan 14 karakter. [patrol] dan [hidden_powerup] boleh kosong.
     * - Method ini hanya membaca dan mencatat. Aturan jumlah spawn dan jalur diperiksa MapValidator.
     * Kondisi gagal:
     * - File tidak bisa dibaca atau formatnya rusak: melempar InvalidMapException. IOException dan
     *   NumberFormatException ikut disimpan sebagai cause (chained exception).
     * Contoh:
     * - load("config/blue_resort.txt"): GameMap dengan spawn player (1,1), exit (12,1), dan 5 spawn enemy.
     * Dipakai oleh: GameController.startGame.
     */
    public static GameMap load(String path) throws InvalidMapException {
        if (path == null) {
            throw new InvalidMapException("Path file map tidak boleh kosong.");
        }
        List<String> lines = readLines(path);
        Map<String, List<String>> sections = splitSections(lines);
        GameMap map = parseLayout(sections.get(LAYOUT_SECTION));
        parsePatrol(map, sections.get(PATROL_SECTION));
        parseHiddenPowerUps(map, sections.get(HIDDEN_POWERUP_SECTION));
        return map;
    }

    private static List<String> readLines(String path) throws InvalidMapException {
        try {
            return Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new InvalidMapException("File map tidak bisa dibaca: " + path, e);
        }
    }

    /**
     * Mengelompokkan baris berdasarkan bagian. Kunci map adalah nama bagian, misalnya "[layout]".
     */
    private static Map<String, List<String>> splitSections(List<String> lines) throws InvalidMapException {
        Map<String, List<String>> sections = new HashMap<>();
        String current = null;
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                current = startSection(sections, line);
                continue;
            }
            boolean inLayout = LAYOUT_SECTION.equals(current);
            if (!inLayout && line.startsWith(COMMENT_PREFIX)) {
                continue;
            }
            if (current == null) {
                throw new InvalidMapException("Baris \"" + line + "\" berada di luar bagian mana pun.");
            }
            sections.get(current).add(line);
        }
        return sections;
    }

    private static String startSection(Map<String, List<String>> sections, String name) throws InvalidMapException {
        boolean known = name.equals(LAYOUT_SECTION) || name.equals(PATROL_SECTION)
                || name.equals(HIDDEN_POWERUP_SECTION);
        if (!known) {
            throw new InvalidMapException("Bagian " + name + " tidak dikenal.");
        }
        if (sections.containsKey(name)) {
            throw new InvalidMapException("Bagian " + name + " ditulis lebih dari sekali.");
        }
        sections.put(name, new ArrayList<>());
        return name;
    }

    private static GameMap parseLayout(List<String> rows) throws InvalidMapException {
        if (rows == null) {
            throw new InvalidMapException("Bagian " + LAYOUT_SECTION + " tidak ada.");
        }
        if (rows.size() != GameMap.HEIGHT) {
            throw new InvalidMapException("Layout harus " + GameMap.HEIGHT + " baris, ditemukan " + rows.size() + ".");
        }
        GameMap map = new GameMap(GameMap.WIDTH, GameMap.HEIGHT);
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            String row = rows.get(y);
            if (row.length() != GameMap.WIDTH) {
                throw new InvalidMapException("Baris layout ke-" + (y + 1) + " harus " + GameMap.WIDTH
                        + " karakter, ditemukan " + row.length() + ".");
            }
            for (int x = 0; x < GameMap.WIDTH; x++) {
                readSymbol(map, row.charAt(x), new Position(x, y));
            }
        }
        return map;
    }

    /**
     * Membuat tile di posisi p sesuai simbol, lalu mencatat block atau spawn yang ada di atasnya.
     * Block, spawn, dan exit berdiri di atas FloorTile.
     */
    private static void readSymbol(GameMap map, char symbol, Position p) throws InvalidMapException {
        switch (symbol) {
            case FLOOR:
                map.setTile(p, new FloorTile(p));
                break;
            case INDESTRUCTIBLE:
            case DESTRUCTIBLE:
            case REINFORCED:
                map.setTile(p, new FloorTile(p));
                map.addBlockSpawn(p, symbol);
                break;
            case PLAYER_SPAWN:
                map.setTile(p, new FloorTile(p));
                map.countSpawnSymbol(symbol);
                // Kalau ada lebih dari satu P, yang pertama dipakai. MapValidator yang menolak map seperti itu.
                if (map.getPlayerSpawn() == null) {
                    map.setPlayerSpawn(p);
                }
                break;
            case ENEMY_SPAWN:
                map.setTile(p, new FloorTile(p));
                map.countSpawnSymbol(symbol);
                map.addEnemySpawn(p);
                break;
            case BOSS_SPAWN:
                map.setTile(p, new FloorTile(p));
                map.countSpawnSymbol(symbol);
                if (map.getBossSpawn() == null) {
                    map.setBossSpawn(p);
                }
                break;
            case EXIT:
                map.setTile(p, new FloorTile(p));
                map.countSpawnSymbol(symbol);
                if (map.getExit() == null) {
                    map.setExit(p);
                }
                break;
            case WATER:
                map.setTile(p, new WaterTile(p));
                break;
            case SWITCH:
                map.setTile(p, new SwitchTile(p));
                break;
            case GATE_CLOSED:
                map.setTile(p, new GateTile(p));
                break;
            case GATE_OPEN:
                GateTile gate = new GateTile(p);
                gate.open();
                map.setTile(p, gate);
                break;
            default:
                throw new InvalidMapException("Simbol '" + symbol + "' di " + p + " tidak dikenal.");
        }
    }

    /**
     * Membaca baris "x,y TYPE x1,y1 x2,y2 ...". Spawn harus spawn E, dan setiap enemy paling banyak punya satu jalur.
     */
    private static void parsePatrol(GameMap map, List<String> lines) throws InvalidMapException {
        if (lines == null) {
            return;
        }
        for (String line : lines) {
            String[] parts = line.split("\\s+");
            if (parts.length < 2) {
                throw new InvalidMapException("Baris patrol \"" + line + "\" harus berisi spawn dan TYPE.");
            }
            Position spawn = parsePosition(map, parts[0], line);
            if (!map.getEnemySpawns().contains(spawn)) {
                throw new InvalidMapException("Baris patrol \"" + line + "\": " + spawn + " bukan spawn enemy.");
            }
            if (map.getPatrolRoute(spawn) != null) {
                throw new InvalidMapException("Enemy di " + spawn + " punya lebih dari satu baris patrol.");
            }
            PatrolRoute.Type type = parsePatrolType(parts[1], line);
            List<Position> waypoints = new ArrayList<>();
            for (int i = 2; i < parts.length; i++) {
                waypoints.add(parsePosition(map, parts[i], line));
            }
            map.addPatrolRoute(new PatrolRoute(spawn, type, waypoints));
        }
    }

    private static PatrolRoute.Type parsePatrolType(String text, String line) throws InvalidMapException {
        try {
            return PatrolRoute.Type.valueOf(text);
        } catch (IllegalArgumentException e) {
            throw new InvalidMapException("Baris patrol \"" + line + "\": TYPE harus PATROL atau CHASE.", e);
        }
    }

    /**
     * Membaca baris "x,y JENIS". Posisinya harus Destructible Block, dan satu block hanya boleh menyimpan satu power-up.
     */
    private static void parseHiddenPowerUps(GameMap map, List<String> lines) throws InvalidMapException {
        if (lines == null) {
            return;
        }
        for (String line : lines) {
            String[] parts = line.split("\\s+");
            if (parts.length != 2) {
                throw new InvalidMapException("Baris hidden power-up \"" + line + "\" harus berformat \"x,y JENIS\".");
            }
            Position pos = parsePosition(map, parts[0], line);
            Character block = map.getBlockSpawns().get(pos);
            if (block == null || block != DESTRUCTIBLE) {
                throw new InvalidMapException("Hidden power-up di " + pos + " harus berada di Destructible Block.");
            }
            if (map.getPowerUpSpawns().containsKey(pos)) {
                throw new InvalidMapException("Block di " + pos + " punya lebih dari satu hidden power-up.");
            }
            map.addPowerUpSpawn(pos, parsePowerUpType(parts[1], line));
        }
    }

    private static PowerUpType parsePowerUpType(String text, String line) throws InvalidMapException {
        try {
            return PowerUpType.valueOf(text);
        } catch (IllegalArgumentException e) {
            throw new InvalidMapException("Baris hidden power-up \"" + line + "\": jenis " + text + " tidak dikenal.", e);
        }
    }

    /**
     * Membaca teks "x,y" menjadi Position yang berada di dalam map.
     */
    private static Position parsePosition(GameMap map, String text, String line) throws InvalidMapException {
        String[] numbers = text.split(",");
        if (numbers.length != 2) {
            throw new InvalidMapException("Koordinat \"" + text + "\" di baris \"" + line + "\" harus berformat x,y.");
        }
        Position pos;
        try {
            pos = new Position(Integer.parseInt(numbers[0].trim()), Integer.parseInt(numbers[1].trim()));
        } catch (NumberFormatException e) {
            throw new InvalidMapException("Koordinat \"" + text + "\" di baris \"" + line + "\" bukan angka.", e);
        }
        if (!map.isInside(pos)) {
            throw new InvalidMapException("Koordinat " + pos + " di baris \"" + line + "\" berada di luar map.");
        }
        return pos;
    }
}
