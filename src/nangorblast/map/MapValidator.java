package nangorblast.map;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import nangorblast.core.Position;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.exception.InvalidMapException;

/**
 * Memeriksa apakah GameMap memenuhi aturan spek sebelum game dimulai.
 */
public class MapValidator {

    public static final int REQUIRED_PLAYER_SPAWNS = 1;
    public static final int REQUIRED_ENEMY_SPAWNS = 5;
    public static final int REQUIRED_BOSS_SPAWNS = 1;
    public static final int REQUIRED_EXITS = 1;

    /**
     * Menjalankan semua pemeriksaan map. Kalau ada yang gagal, game tidak dimulai.
     * Aturan (F00):
     * - Jalankan semua method check di class ini, lalu hasSolvablePath.
     * - Pesan exception ditampilkan ke pemain lewat GameView.showError, jadi tulis dalam bahasa Indonesia
     *   dan sebutkan apa yang salah.
     * Kondisi gagal:
     * - Melempar InvalidMapException pada pelanggaran pertama yang ditemukan.
     * - hasSolvablePath false: melempar InvalidMapException.
     * Contoh:
     * - blue_resort.txt: tidak melempar apa-apa.
     * - Map dengan 4 spawn E: InvalidMapException, misalnya "Jumlah spawn enemy harus 5, ditemukan 4."
     * Dipakai oleh: GameController.startGame, MapEditor.save.
     */
    public void validate(GameMap map) throws InvalidMapException {
        if (map == null) {
            throw new InvalidMapException("Map tidak boleh kosong.");
        }
        checkMapDimensions(map);
        checkPlayerSpawn(map);
        checkEnemySpawns(map);
        checkBossSpawn(map);
        checkExit(map);
        checkSpawnWalkability(map);
        checkSpawnOverlaps(map);
        if (!hasSolvablePath(map)) {
            // hasSolvablePath hanya menjawab ya/tidak, jadi pesan detailnya dibuat di sini.
            if (!canReachBossArena(map)) {
                throw new InvalidMapException(noBossArenaPathMessage(map));
            }
            throw new InvalidMapException(noExitPathMessage(map));
        }
    }

    /**
     * Menjalankan semua pemeriksaan map tanpa berhenti di pelanggaran pertama, lalu mengembalikan semua
     * pesan kesalahannya. Dipakai Map Maker supaya pemain melihat semua masalah sekaligus.
     * Aturan (B03):
     * - Urutan dan isi pesannya sama dengan validate: ukuran, spawn player, enemy, boss, exit, tile spawn,
     *   spawn bertumpuk, lalu jalur ke area boss dan ke exit (dua-duanya dilaporkan, tidak hanya yang pertama).
     * - Ukuran map salah: hanya itu yang dilaporkan, karena pemeriksaan lain tidak bermakna.
     * - Pemeriksaan yang butuh spawn player (jalur) atau exit dilewati kalau spawn itu tidak ada, supaya
     *   tidak muncul pesan lanjutan seperti "dari spawn player null". Kekurangan spawn itu sendiri sudah
     *   dilaporkan oleh pemeriksaan jumlah.
     * Kondisi gagal:
     * - Tidak melempar exception. map null menghasilkan satu pesan.
     * Contoh:
     * - blue_resort.txt: list kosong.
     * - Map tanpa P, tanpa B, dan 4 spawn E: tiga pesan (jumlah player, enemy, boss).
     * Dipakai oleh: MapEditor.save.
     */
    public List<String> collectErrors(GameMap map) {
        List<String> errors = new ArrayList<>();
        if (map == null) {
            errors.add("Map tidak boleh kosong.");
            return errors;
        }
        try {
            checkMapDimensions(map);
        } catch (InvalidMapException e) {
            errors.add(e.getMessage());
            return errors;
        }
        collect(errors, () -> checkPlayerSpawn(map));
        collect(errors, () -> checkEnemySpawns(map));
        collect(errors, () -> checkBossSpawn(map));
        collect(errors, () -> checkExit(map));
        collectSpawnTileErrors(errors, map);
        collect(errors, () -> checkSpawnOverlaps(map));
        collectPathErrors(errors, map);
        return errors;
    }

    // Satu pemeriksaan yang boleh melempar InvalidMapException.
    private interface Check {
        void run() throws InvalidMapException;
    }

    // Menjalankan check, lalu mencatat pesannya kalau gagal.
    private void collect(List<String> errors, Check check) {
        try {
            check.run();
        } catch (InvalidMapException e) {
            errors.add(e.getMessage());
        }
    }

    // Seperti checkSpawnWalkability, tapi tiap spawn diperiksa sendiri dan spawn yang tidak ada dilewati.
    private void collectSpawnTileErrors(List<String> errors, GameMap map) {
        if (map.getPlayerSpawn() != null) {
            collect(errors, () -> checkSpawnTile(map, map.getPlayerSpawn(), "Spawn player"));
        }
        for (Position p : map.getEnemySpawns()) {
            collect(errors, () -> checkSpawnTile(map, p, "Spawn enemy"));
        }
        if (map.getBossSpawn() != null) {
            collect(errors, () -> checkSpawnTile(map, map.getBossSpawn(), "Spawn boss"));
        }
        if (map.getExit() != null) {
            collect(errors, () -> checkSpawnTile(map, map.getExit(), "Exit"));
        }
    }

    // Jalur ke area boss dan ke exit dilaporkan terpisah. Keduanya butuh spawn player.
    private void collectPathErrors(List<String> errors, GameMap map) {
        if (map.getPlayerSpawn() == null) {
            return;
        }
        if (!canReachBossArena(map)) {
            errors.add(noBossArenaPathMessage(map));
        }
        if (map.getExit() != null && !canReachExit(map)) {
            errors.add(noExitPathMessage(map));
        }
    }

    private String noBossArenaPathMessage(GameMap map) {
        return "Tidak ada jalur dari spawn player " + map.getPlayerSpawn()
                + " ke area pertarungan boss " + Leviathan.ARENA_MIN + " sampai " + Leviathan.ARENA_MAX + ".";
    }

    private String noExitPathMessage(GameMap map) {
        return "Tidak ada jalur dari spawn player " + map.getPlayerSpawn() + " ke exit " + map.getExit() + ".";
    }

    /**
     * Memeriksa ukuran map.
     * Aturan:
     * - Ukuran harus 14 kolom × 10 baris (GameMap.WIDTH dan GameMap.HEIGHT).
     * Kondisi gagal:
     * - Lebar bukan 14 atau tinggi bukan 10: melempar InvalidMapException.
     * Contoh:
     * - Map 14×10: lolos.
     * - Map 13×10: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkMapDimensions(GameMap map) throws InvalidMapException {
        if (map.getWidth() != GameMap.WIDTH || map.getHeight() != GameMap.HEIGHT) {
            throw new InvalidMapException("Ukuran map harus " + GameMap.WIDTH + "x" + GameMap.HEIGHT
                    + ", ditemukan " + map.getWidth() + "x" + map.getHeight() + ".");
        }
    }

    /**
     * Memeriksa spawn player.
     * Aturan:
     * - Harus ada tepat 1 spawn player (REQUIRED_PLAYER_SPAWNS), simbol P.
     * - Jumlah simbol P dihitung MapLoader saat membaca layout (GameMap.getSpawnSymbolCount), karena GameMap
     *   hanya menyimpan satu playerSpawn. Lebih dari satu P berarti map tidak valid (kontrak no. 15).
     * Kondisi gagal:
     * - Tidak ada P atau lebih dari satu P: melempar InvalidMapException.
     * Contoh:
     * - Satu P di (1,1): lolos.
     * - Tidak ada P: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkPlayerSpawn(GameMap map) throws InvalidMapException {
        checkSymbolCount(map, MapLoader.PLAYER_SPAWN, REQUIRED_PLAYER_SPAWNS, "spawn player");
    }

    /**
     * Memeriksa jumlah spawn Normal Enemy.
     * Aturan:
     * - Harus ada tepat 5 spawn Normal Enemy (REQUIRED_ENEMY_SPAWNS), simbol E.
     * Kondisi gagal:
     * - Jumlah spawn E bukan 5: melempar InvalidMapException.
     * Contoh:
     * - 5 spawn E: lolos.
     * - 6 spawn E: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkEnemySpawns(GameMap map) throws InvalidMapException {
        checkSymbolCount(map, MapLoader.ENEMY_SPAWN, REQUIRED_ENEMY_SPAWNS, "spawn enemy");
    }

    /**
     * Memeriksa spawn boss.
     * Aturan:
     * - Harus ada tepat 1 spawn boss (REQUIRED_BOSS_SPAWNS), simbol B.
     * Kondisi gagal:
     * - Tidak ada B atau lebih dari satu B: melempar InvalidMapException.
     * Contoh:
     * - Satu B di (11,6): lolos.
     * - Tidak ada B: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkBossSpawn(GameMap map) throws InvalidMapException {
        checkSymbolCount(map, MapLoader.BOSS_SPAWN, REQUIRED_BOSS_SPAWNS, "spawn boss");
    }

    /**
     * Memeriksa pintu keluar.
     * Aturan:
     * - Harus ada tepat 1 exit (REQUIRED_EXITS), simbol X.
     * Kondisi gagal:
     * - Tidak ada X atau lebih dari satu X: melempar InvalidMapException.
     * Contoh:
     * - Satu X di (12,1): lolos.
     * - Tidak ada X: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkExit(GameMap map) throws InvalidMapException {
        checkSymbolCount(map, MapLoader.EXIT, REQUIRED_EXITS, "exit");
    }

    // Melempar InvalidMapException kalau simbol muncul tidak tepat sebanyak required kali di layout.
    private void checkSymbolCount(GameMap map, char symbol, int required, String name) throws InvalidMapException {
        int found = map.getSpawnSymbolCount(symbol);
        if (found != required) {
            throw new InvalidMapException("Jumlah " + name + " (" + symbol + ") harus " + required
                    + ", ditemukan " + found + ".");
        }
    }

    /**
     * Memeriksa bahwa semua spawn berada di tile yang bisa dilalui.
     * Aturan:
     * - Spawn player, semua spawn enemy, spawn boss, dan exit tidak boleh berada di block atau di luar map.
     * - Spawn boleh berada di Water Tile, tapi tidak boleh di Gate, Switch, atau block (kontrak no. 15).
     * Kondisi gagal:
     * - Ada spawn di tile yang tidak boleh: melempar InvalidMapException.
     * Contoh:
     * - Semua spawn di lantai: lolos.
     * Dipakai oleh: validate.
     */
    private void checkSpawnWalkability(GameMap map) throws InvalidMapException {
        checkSpawnTile(map, map.getPlayerSpawn(), "Spawn player");
        for (Position p : map.getEnemySpawns()) {
            checkSpawnTile(map, p, "Spawn enemy");
        }
        checkSpawnTile(map, map.getBossSpawn(), "Spawn boss");
        checkSpawnTile(map, map.getExit(), "Exit");
    }

    // Melempar InvalidMapException kalau p di luar map, di block, di Gate, atau di Switch.
    private void checkSpawnTile(GameMap map, Position p, String name) throws InvalidMapException {
        Tile tile = map.getTile(p);
        if (tile == null) {
            throw new InvalidMapException(name + " " + p + " berada di luar map.");
        }
        if (map.getBlockSpawns().containsKey(p)) {
            throw new InvalidMapException(name + " " + p + " tidak boleh berada di block.");
        }
        if (tile instanceof GateTile) {
            throw new InvalidMapException(name + " " + p + " tidak boleh berada di Gate.");
        }
        if (tile instanceof SwitchTile) {
            throw new InvalidMapException(name + " " + p + " tidak boleh berada di Switch.");
        }
    }

    /**
     * Memeriksa bahwa tidak ada spawn yang bertumpuk.
     * Aturan:
     * - Spawn player, spawn enemy, spawn boss, dan exit tidak boleh berada di posisi yang sama.
     * - Map dari file tidak mungkin bertumpuk (satu karakter per tile), tapi GameMap dari Map Maker bisa saja.
     * Kondisi gagal:
     * - Dua spawn di posisi yang sama: melempar InvalidMapException.
     * Contoh:
     * - Semua spawn di posisi berbeda: lolos.
     * - Spawn enemy dan spawn boss sama-sama di (11,6): InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkSpawnOverlaps(GameMap map) throws InvalidMapException {
        List<Position> spawns = new ArrayList<>();
        spawns.add(map.getPlayerSpawn());
        spawns.addAll(map.getEnemySpawns());
        spawns.add(map.getBossSpawn());
        spawns.add(map.getExit());

        // Set.add mengembalikan false kalau posisi itu sudah pernah dimasukkan, artinya bertumpuk.
        Set<Position> seen = new HashSet<>();
        for (Position p : spawns) {
            if (p != null && !seen.add(p)) {
                throw new InvalidMapException("Ada lebih dari satu spawn atau exit di posisi " + p + ".");
            }
        }
    }

    /**
     * Mengecek apakah map bisa diselesaikan.
     * Aturan (F00):
     * - Harus ada jalur dari spawn player ke area pertarungan boss dan ke exit.
     * - Area pertarungan boss adalah kotak Leviathan.ARENA_MIN (9,5) sampai Leviathan.ARENA_MAX (12,8)
     *   (kontrak no. 14). Cukup ada jalur ke salah satu tile di kotak itu.
     * - Aturan tile yang bisa dilewati ada di createPathPredicate.
     * - Pakai BFS dari GameMap (kontrak no. 7).
     * Kondisi gagal:
     * - Tidak ada jalur ke area boss atau ke exit: return false.
     * Contoh:
     * - blue_resort.txt: true.
     * - Exit dikelilingi Indestructible Block: false.
     * Dipakai oleh: validate.
     */
    private boolean hasSolvablePath(GameMap map) {
        return canReachBossArena(map) && canReachExit(map);
    }

    // true kalau ada jalur dari spawn player ke minimal satu tile di area pertarungan boss.
    private boolean canReachBossArena(GameMap map) {
        Position start = map.getPlayerSpawn();
        Predicate<Position> passable = createPathPredicate(map, canReachSwitch(map));
        for (int y = Leviathan.ARENA_MIN.getY(); y <= Leviathan.ARENA_MAX.getY(); y++) {
            for (int x = Leviathan.ARENA_MIN.getX(); x <= Leviathan.ARENA_MAX.getX(); x++) {
                Position target = new Position(x, y);
                // Player yang spawn di dalam arena sudah otomatis sampai.
                if (target.equals(start)) {
                    return true;
                }
                if (!map.findPath(start, target, passable).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    // true kalau ada jalur dari spawn player ke exit.
    private boolean canReachExit(GameMap map) {
        Predicate<Position> passable = createPathPredicate(map, canReachSwitch(map));
        List<Position> path = map.findPath(map.getPlayerSpawn(), map.getExit(), passable);
        return !path.isEmpty();
    }

    /**
     * Apakah ada Switch yang bisa dicapai dari spawn player tanpa melewati Gate CLOSED.
     * Kalau ada, player bisa menginjaknya untuk membuka semua Gate, jadi Gate boleh dianggap bisa dilewati.
     */
    private boolean canReachSwitch(GameMap map) {
        Position start = map.getPlayerSpawn();
        Predicate<Position> gatesClosed = createPathPredicate(map, false);
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position p = new Position(x, y);
                if (map.getTile(p) instanceof SwitchTile && !map.findPath(start, p, gatesClosed).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Predikat BFS untuk validasi: tile mana yang dianggap bisa dilewati pemain "pada akhirnya".
     * Aturan:
     * - Destructible dan Reinforced Block bisa dilewati, karena bisa dihancurkan (Reinforced oleh Pumped Bomb,
     *   yang bisa dipilih sejak awal).
     * - Indestructible Block menghalangi.
     * - gatesPassable true: semua Gate bisa dilewati (ada Switch yang bisa dicapai). gatesPassable false:
     *   Gate CLOSED menghalangi dan hanya Gate OPEN yang bisa dilewati.
     * - Tile lain mengikuti Tile.isWalkable (lantai, Water, Switch bisa dilewati).
     */
    private Predicate<Position> createPathPredicate(GameMap map, boolean gatesPassable) {
        return p -> {
            Tile tile = map.getTile(p);
            if (tile == null) {
                return false;
            }
            Character block = map.getBlockSpawns().get(p);
            if (block != null) {
                return block != MapLoader.INDESTRUCTIBLE;
            }
            if (tile instanceof GateTile) {
                return gatesPassable || tile.isWalkable();
            }
            return tile.isWalkable();
        };
    }
}