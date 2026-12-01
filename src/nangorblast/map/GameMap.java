package nangorblast.map;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

import nangorblast.core.Direction;
import nangorblast.core.Position;
import nangorblast.powerup.PowerUpType;

/**
 * Grid tile map beserta titik spawn dan pencarian jalur BFS yang dipakai bersama (kontrak no. 7).
 */
public class GameMap {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final int width;
    private final int height;
    private final Tile[][] tiles;
    private Position playerSpawn;
    private final List<Position> enemySpawns;
    private Position bossSpawn;
    private Position exit;
    private final Map<Position, PowerUpType> powerUpSpawns;
    // Posisi awal block dari layout beserta simbolnya ('#', 'D', atau 'R'). Entity block dibuat di Game.initialize().
    private final Map<Position, Character> blockSpawns;
    private final List<PatrolRoute> patrolRoutes;
    // Jumlah setiap simbol spawn (P, E, B, X) di layout, dibaca MapValidator (kontrak no. 15).
    private final Map<Character, Integer> spawnSymbolCounts;

    public GameMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.tiles = new Tile[height][width];
        this.enemySpawns = new ArrayList<>();
        this.powerUpSpawns = new HashMap<>();
        this.blockSpawns = new HashMap<>();
        this.patrolRoutes = new ArrayList<>();
        this.spawnSymbolCounts = new HashMap<>();
    }

    /**
     * Tile di posisi p, atau null kalau p di luar map.
     */
    public Tile getTile(Position p) {
        if (!isInside(p)) {
            return null;
        }
        return tiles[p.getY()][p.getX()];
    }

    /**
     * Mengganti tile di posisi p. Posisi di luar map diabaikan.
     * Method pengisi data seperti ini sengaja package-private, karena hanya MapLoader yang boleh mengisi GameMap.
     */
    void setTile(Position p, Tile t) {
        if (!isInside(p)) {
            return;
        }
        tiles[p.getY()][p.getX()] = t;
    }

    /**
     * Apakah p berada di dalam map (x 0 sampai width - 1, y 0 sampai height - 1). p null dianggap di luar.
     */
    public boolean isInside(Position p) {
        if (p == null) {
            return false;
        }
        return p.getX() >= 0 && p.getX() < width && p.getY() >= 0 && p.getY() < height;
    }

    /**
     * Apakah tile di p bisa dilalui berdasarkan jenis tile saja (block dicek oleh Game).
     */
    public boolean isWalkable(Position p) {
        Tile tile = getTile(p);
        return tile != null && tile.isWalkable();
    }

    /**
     * Apakah tile di p menghentikan ledakan. Di luar map juga dianggap menghentikan.
     */
    public boolean blocksExplosion(Position p) {
        Tile tile = getTile(p);
        return tile == null || tile.blocksExplosion();
    }

    /**
     * Membalik semua Gate sekaligus saat player masuk Switch (F07).
     * Gate CLOSED menjadi OPEN, dan Gate OPEN diminta menutup (pendingClose).
     */
    public void toggleGates() {
        for (GateTile gate : getGates()) {
            gate.toggle();
        }
    }

    /**
     * Memanggil update(dt) di setiap tile. Saat ini belum ada tile yang berubah karena waktu.
     * Gate yang menunggu menutup diproses di updateGates, karena butuh tahu tile mana yang sedang ditempati.
     */
    public void update(double dt) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (tiles[y][x] != null) {
                    tiles[y][x].update(dt);
                }
            }
        }
    }

    /**
     * Memproses Gate yang pendingClose: Gate baru CLOSED kalau tile-nya tidak ada di occupiedPositions
     * (posisi player, enemy, dan bomb). occupiedPositions null dianggap kosong.
     */
    public void updateGates(double dt, Set<Position> occupiedPositions) {
        for (GateTile gate : getGates()) {
            boolean occupied = occupiedPositions != null && occupiedPositions.contains(gate.getPosition());
            gate.update(dt, occupied);
        }
    }

    /**
     * Mencari jalur terpendek dari from ke to dengan BFS (kontrak no. 7).
     * Aturan:
     * - Bergerak 4 arah. Tile berikutnya hanya dipakai kalau di dalam map dan passable.test(tile) true.
     *   Pemanggil yang menentukan apa yang menghalangi (block, bomb, enemy, Gate CLOSED, dan lainnya).
     * - Hasilnya urutan langkah dari tile sesudah from sampai to. from tidak ikut.
     * Kondisi gagal (list kosong):
     * - Tidak ada jalur, from sama dengan to, atau argumen null.
     * Contoh:
     * - findPath((1,1), (3,1), semua lantai): [(2,1), (3,1)].
     * Dipakai oleh: ChaseEnemy, NormalEnemy.patrol, BossEnemy, MapValidator.
     */
    public List<Position> findPath(Position from, Position to, Predicate<Position> passable) {
        List<Position> path = new ArrayList<>();
        if (from == null || to == null || passable == null || from.equals(to)) {
            return path;
        }
        // cameFrom mencatat dari tile mana setiap tile pertama kali dicapai. Sekaligus jadi penanda "sudah dikunjungi".
        Map<Position, Position> cameFrom = new HashMap<>();
        Queue<Position> queue = new LinkedList<>();
        cameFrom.put(from, from);
        queue.add(from);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(to)) {
                return buildPath(cameFrom, from, to);
            }
            for (Direction d : Direction.values()) {
                Position next = neighbor(current, d);
                if (isInside(next) && !cameFrom.containsKey(next) && passable.test(next)) {
                    cameFrom.put(next, current);
                    queue.add(next);
                }
            }
        }
        return path;
    }

    /**
     * Mencari tile terdekat dari pos (termasuk pos sendiri) yang memenuhi passable, dengan BFS (kontrak no. 7).
     * Aturan:
     * - Pencarian menyebar dari pos hanya lewat tile yang passable, jadi hasilnya pasti bisa dicapai dari pos
     *   dan tidak melompati tembok. pos sendiri selalu boleh menjadi titik awal walaupun sedang terisi.
     * Kondisi gagal (null):
     * - Tidak ada tile yang memenuhi passable, atau argumen null.
     * Contoh:
     * - Spawn (1,1) kosong: (1,1).
     * - Spawn (1,1) ditempati enemy: tetangga kosong terdekat, misalnya (1,2).
     * Dipakai oleh: Game.findRespawnTile, Game.initialize (player 2 di co-op).
     */
    public Position nearestWalkable(Position pos, Predicate<Position> passable) {
        if (!isInside(pos) || passable == null) {
            return null;
        }
        if (passable.test(pos)) {
            return pos;
        }
        Set<Position> visited = new HashSet<>();
        Queue<Position> queue = new LinkedList<>();
        visited.add(pos);
        queue.add(pos);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction d : Direction.values()) {
                Position next = neighbor(current, d);
                if (isInside(next) && !visited.contains(next)) {
                    visited.add(next);
                    if (passable.test(next)) {
                        return next;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Menyusun jalur dengan berjalan mundur dari to ke from lewat cameFrom, lalu membalik urutannya.
     */
    private List<Position> buildPath(Map<Position, Position> cameFrom, Position from, Position to) {
        List<Position> path = new ArrayList<>();
        Position step = to;
        while (!step.equals(from)) {
            path.add(0, step);
            step = cameFrom.get(step);
        }
        return path;
    }

    // Tetangga satu tile ke arah d. Ditulis di sini karena Position.move milik F01 belum diimplementasikan.
    private Position neighbor(Position p, Direction d) {
        return new Position(p.getX() + d.getDx(), p.getY() + d.getDy());
    }

    private List<GateTile> getGates() {
        List<GateTile> gates = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (tiles[y][x] instanceof GateTile) {
                    gates.add((GateTile) tiles[y][x]);
                }
            }
        }
        return gates;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    void setPlayerSpawn(Position playerSpawn) {
        this.playerSpawn = playerSpawn;
    }

    public List<Position> getEnemySpawns() {
        return enemySpawns;
    }

    void addEnemySpawn(Position p) {
        if (p != null) {
            enemySpawns.add(p);
        }
    }

    public Position getBossSpawn() {
        return bossSpawn;
    }

    void setBossSpawn(Position bossSpawn) {
        this.bossSpawn = bossSpawn;
    }

    public Position getExit() {
        return exit;
    }

    void setExit(Position exit) {
        this.exit = exit;
    }

    public Map<Position, PowerUpType> getPowerUpSpawns() {
        return powerUpSpawns;
    }

    void addPowerUpSpawn(Position p, PowerUpType type) {
        if (p != null && type != null) {
            powerUpSpawns.put(p, type);
        }
    }

    public Map<Position, Character> getBlockSpawns() {
        return blockSpawns;
    }

    void addBlockSpawn(Position p, char symbol) {
        if (p != null) {
            blockSpawns.put(p, symbol);
        }
    }

    public List<PatrolRoute> getPatrolRoutes() {
        return patrolRoutes;
    }

    /**
     * Jalur patrol milik enemy yang spawn di posisi spawn, atau null kalau enemy itu tidak punya jalur
     * (enemy tanpa jalur diam di spawn-nya, kontrak no. 15).
     */
    public PatrolRoute getPatrolRoute(Position spawn) {
        for (PatrolRoute route : patrolRoutes) {
            if (route.getSpawn().equals(spawn)) {
                return route;
            }
        }
        return null;
    }

    void addPatrolRoute(PatrolRoute route) {
        if (route != null) {
            patrolRoutes.add(route);
        }
    }

    /**
     * Berapa kali simbol spawn (P, E, B, atau X) muncul di layout. 0 kalau tidak pernah.
     */
    public int getSpawnSymbolCount(char symbol) {
        Integer count = spawnSymbolCounts.get(symbol);
        if (count == null) {
            return 0;
        }
        return count;
    }

    /**
     * Menambah 1 hitungan simbol spawn. Dipanggil MapLoader setiap menemukan P, E, B, atau X.
     */
    void countSpawnSymbol(char symbol) {
        spawnSymbolCounts.put(symbol, getSpawnSymbolCount(symbol) + 1);
    }
}
