package nangorblast.map;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import nangorblast.core.Position;
import nangorblast.powerup.PowerUpType;

/**
 * Grid tile map beserta titik spawn dan pencarian jalur BFS yang dipakai bersama.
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
    private final List<List<Position>> patrolPaths;

    public GameMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.tiles = new Tile[height][width];
        this.enemySpawns = new ArrayList<>();
        this.powerUpSpawns = new HashMap<>();
        this.blockSpawns = new HashMap<>();
        this.patrolPaths = new ArrayList<>();
    }

    public Tile getTile(Position p) {
        // TODO
        return null;
    }

    public void setTile(Position p, Tile t) {
        // TODO
    }

    public boolean isInside(Position p) {
        // TODO
        return false;
    }

    /**
     * Apakah tile di p bisa dilalui berdasarkan jenis tile saja (block dicek oleh Game).
     */
    public boolean isWalkable(Position p) {
        // TODO
        return false;
    }

    public boolean blocksExplosion(Position p) {
        // TODO
        return false;
    }

    /**
     * Mengubah semua Gate: OPEN menjadi CLOSED (lewat requestClose) dan sebaliknya.
     */
    public void toggleGates() {
        // TODO
    }

    public void update(double dt) {
        // TODO
    }

    /**
     * Update gate dengan daftar posisi yang sedang ditempati player, enemy, atau bomb.
     */
    public void updateGates(double dt, Set<Position> occupiedPositions) {
        // TODO
    }

    /**
     * Jalur terpendek (BFS) dari from ke to, tidak termasuk from. List kosong kalau tidak ada jalur.
     */
    public List<Position> findPath(Position from, Position to) {
        // TODO
        return new ArrayList<>();
    }

    /**
     * Tile walkable terdekat (BFS) dari pos, termasuk pos sendiri. null kalau tidak ada.
     */
    public Position nearestWalkable(Position pos) {
        // TODO
        return null;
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

    public void setPlayerSpawn(Position playerSpawn) {
        this.playerSpawn = playerSpawn;
    }

    public List<Position> getEnemySpawns() {
        return enemySpawns;
    }

    public void addEnemySpawn(Position p) {
        // TODO
    }

    public Position getBossSpawn() {
        return bossSpawn;
    }

    public void setBossSpawn(Position bossSpawn) {
        this.bossSpawn = bossSpawn;
    }

    public Position getExit() {
        return exit;
    }

    public void setExit(Position exit) {
        this.exit = exit;
    }

    public Map<Position, PowerUpType> getPowerUpSpawns() {
        return powerUpSpawns;
    }

    public void addPowerUpSpawn(Position p, PowerUpType type) {
        // TODO
    }

    public Map<Position, Character> getBlockSpawns() {
        return blockSpawns;
    }

    public void addBlockSpawn(Position p, char symbol) {
        // TODO
    }

    public List<List<Position>> getPatrolPaths() {
        return patrolPaths;
    }

    public void addPatrolPath(List<Position> path) {
        // TODO
    }
}
