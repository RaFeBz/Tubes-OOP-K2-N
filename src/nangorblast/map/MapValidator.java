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
            throw new InvalidMapException("Map tidak ada (null).");
        }
        checkMapDimensions(map);
        checkPlayerSpawn(map);
        checkEnemySpawns(map);
        checkBossSpawn(map);
        checkExit(map);
        checkSpawnWalkability(map);
        checkSpawnOverlaps(map);
        if (!hasSolvablePath(map)) {
            throw new InvalidMapException("Tidak ada jalur dari spawn player ke area boss dan ke exit.");
        }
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
     * - Jumlah simbol P dihitung. Lebih dari satu P berarti map tidak valid (kontrak no. 15).
     * - PIC memutuskan: karena GameMap hanya menyimpan satu playerSpawn, MapLoader mencatat jumlah setiap simbol
     *   spawn (P, E, B, X) saat membaca layout, lalu MapValidator membaca jumlah itu dari GameMap.
     *   Ini menyentuh MapLoader dan GameMap milik Rafa, jadi tambahkan ke AGENTS.md dulu.
     * Kondisi gagal:
     * - Tidak ada spawn player: melempar InvalidMapException.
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
     * - Tidak ada spawn boss: melempar InvalidMapException.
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
     * - Tidak ada exit: melempar InvalidMapException.
     * Contoh:
     * - Satu X di (12,1): lolos.
     * - Tidak ada X: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkExit(GameMap map) throws InvalidMapException {
        checkSymbolCount(map, MapLoader.EXIT, REQUIRED_EXITS, "exit");
    }

    /**
     * Melempar InvalidMapException kalau simbol muncul di layout tidak tepat sebanyak required kali.
     * Jumlahnya dihitung MapLoader saat membaca layout (GameMap.getSpawnSymbolCount).
     */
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
     * - Spawn player, semua spawn enemy, dan spawn boss tidak boleh berada di block atau di luar map.
     * - Spawn boleh berada di Water Tile, tapi tidak boleh di Gate, Switch, atau block (kontrak no. 15).
     * Kondisi gagal:
     * - Ada spawn di tile yang tidak bisa dilalui: melempar InvalidMapException.
     * Contoh:
     * - Semua spawn di lantai: lolos.
     * Dipakai oleh: validate.
     */
    private void checkSpawnWalkability(GameMap map) throws InvalidMapException {
        for (Position spawn : collectSpawns(map)) {
            Tile tile = map.getTile(spawn);
            if (tile == null) {
                throw new InvalidMapException("Spawn " + spawn + " berada di luar map.");
            }
            if (map.getBlockSpawns().containsKey(spawn)) {
                throw new InvalidMapException("Spawn " + spawn + " berada di atas block.");
            }
            if (tile instanceof GateTile || tile instanceof SwitchTile) {
                throw new InvalidMapException("Spawn " + spawn + " tidak boleh berada di Gate atau Switch.");
            }
            if (!tile.isWalkable()) {
                throw new InvalidMapException("Spawn " + spawn + " berada di tile yang tidak bisa dilalui.");
            }
        }
    }

    /**
     * Mengumpulkan spawn player, semua spawn enemy, dan spawn boss dalam satu list.
     */
    private List<Position> collectSpawns(GameMap map) {
        List<Position> spawns = new ArrayList<>();
        spawns.add(map.getPlayerSpawn());
        spawns.addAll(map.getEnemySpawns());
        spawns.add(map.getBossSpawn());
        return spawns;
    }

    /**
     * Memeriksa bahwa tidak ada spawn yang bertumpuk.
     * Aturan:
     * - Spawn player, spawn enemy, spawn boss, dan exit tidak boleh berada di posisi yang sama.
     * Kondisi gagal:
     * - Dua spawn di posisi yang sama: melempar InvalidMapException.
     * Contoh:
     * - Semua spawn di posisi berbeda: lolos.
     * - Spawn enemy dan spawn boss sama-sama di (11,6): InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkSpawnOverlaps(GameMap map) throws InvalidMapException {
        List<Position> all = collectSpawns(map);
        all.add(map.getExit());
        Set<Position> seen = new HashSet<>();
        for (Position p : all) {
            // Set.add mengembalikan false kalau posisi itu sudah pernah dimasukkan.
            if (!seen.add(p)) {
                throw new InvalidMapException("Ada dua spawn atau exit yang bertumpuk di " + p + ".");
            }
        }
    }

    /**
     * Mengecek apakah map bisa diselesaikan.
     * Aturan (F00):
     * - Harus ada jalur dari spawn player ke area pertarungan boss dan ke exit.
     * - Area pertarungan boss adalah kotak Leviathan.ARENA_MIN (9,5) sampai Leviathan.ARENA_MAX (12,8)
     *   (kontrak no. 14). Cukup ada jalur ke salah satu tile di kotak itu.
     * - Destructible Block dianggap bisa dilewati karena bisa dihancurkan.
     * - Gate dianggap bisa dilewati kalau Switch bisa dicapai, karena Gate bisa dibuka lewat Switch.
     * - Indestructible Block dan batas map tidak bisa dilewati.
     * - Pakai BFS dari GameMap (kontrak no. 7).
     * Kondisi gagal:
     * - Tidak ada jalur ke area boss atau ke exit: return false.
     * Contoh:
     * - blue_resort.txt: true.
     * - Exit dikelilingi Indestructible Block: false.
     * Dipakai oleh: validate.
     */
    private boolean hasSolvablePath(GameMap map) {
        Position start = map.getPlayerSpawn();
        // Tahap 1: anggap semua Gate tertutup, lalu cek apakah ada Switch yang bisa dicapai.
        boolean gatesCanOpen = canReachAnySwitch(map, start);
        // Tahap 2: kalau Switch bisa dicapai, Gate dianggap bisa dibuka.
        Predicate<Position> passable = p -> isPassable(map, p, gatesCanOpen);
        return canReach(map, start, map.getExit(), passable) && canReachBossArena(map, start, passable);
    }

    /**
     * Apakah tile p boleh dilewati saat mengecek jalur.
     * Indestructible Block tidak bisa dilewati. Destructible dan Reinforced dianggap bisa dilewati karena bisa
     * dihancurkan. Gate bisa dilewati kalau gatesCanOpen true.
     */
    private boolean isPassable(GameMap map, Position p, boolean gatesCanOpen) {
        Tile tile = map.getTile(p);
        if (tile == null) {
            return false;
        }
        Character block = map.getBlockSpawns().get(p);
        if (block != null && block == MapLoader.INDESTRUCTIBLE) {
            return false;
        }
        if (tile instanceof GateTile) {
            return gatesCanOpen || tile.isWalkable();
        }
        return tile.isWalkable();
    }

    private boolean canReachAnySwitch(GameMap map, Position start) {
        Predicate<Position> gatesClosed = p -> isPassable(map, p, false);
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Position p = new Position(x, y);
                if (map.getTile(p) instanceof SwitchTile && canReach(map, start, p, gatesClosed)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Cukup ada jalur ke salah satu tile di kotak arena Leviathan.ARENA_MIN sampai ARENA_MAX.
     */
    private boolean canReachBossArena(GameMap map, Position start, Predicate<Position> passable) {
        for (int y = Leviathan.ARENA_MIN.getY(); y <= Leviathan.ARENA_MAX.getY(); y++) {
            for (int x = Leviathan.ARENA_MIN.getX(); x <= Leviathan.ARENA_MAX.getX(); x++) {
                if (canReach(map, start, new Position(x, y), passable)) {
                    return true;
                }
            }
        }
        return false;
    }

    // findPath mengembalikan list kosong kalau from sama dengan to, jadi kasus itu dicek terpisah.
    private boolean canReach(GameMap map, Position from, Position to, Predicate<Position> passable) {
        if (from.equals(to)) {
            return true;
        }
        return !map.findPath(from, to, passable).isEmpty();
    }
}
