package nangorblast.core;

import java.util.ArrayList;
import java.util.List;

import nangorblast.block.Block;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombFactory;
import nangorblast.bomb.BombType;
import nangorblast.bomb.Explosion;
import nangorblast.enemy.Enemy;
import nangorblast.entity.Player;
import nangorblast.event.GameEventBus;
import nangorblast.map.GameMap;
import nangorblast.powerup.PowerUp;

/**
 * Model utama (MVC): menyimpan seluruh state satu sesi permainan.
 */
public class Game {

    public static final double START_TIMER = 300.0;
    public static final int NORMAL_ENEMY_COUNT = 5;
    public static final int SINGLE_PLAYER_COUNT = 1;
    public static final int CO_OP_PLAYER_COUNT = 2;

    private final GameMap currentMap;
    private final int playerCount;
    private final List<Player> players;
    private final EntityManager<Enemy> enemies;
    private final EntityManager<Bomb> bombs;
    private final EntityManager<Explosion> explosions;
    private final EntityManager<Block> blocks;
    private final EntityManager<PowerUp> powerUps;
    private final ScoreManager score;
    private final GameEventBus eventBus;
    private final BombFactory bombFactory;
    private double timer;
    private GameState gameState;

    public Game(GameMap map, int playerCount) {
        this.currentMap = map;
        this.playerCount = playerCount;
        this.players = new ArrayList<>();
        this.enemies = new EntityManager<>();
        this.bombs = new EntityManager<>();
        this.explosions = new EntityManager<>();
        this.blocks = new EntityManager<>();
        this.powerUps = new EntityManager<>();
        this.score = new ScoreManager();
        this.eventBus = new GameEventBus();
        this.bombFactory = new BombFactory();
        this.timer = START_TIMER;
        this.gameState = GameState.MENU;
    }

    /**
     * Membuat semua entity dari map, mengisi player sesuai playerCount, lalu masuk PLAYING.
     */
    public void initialize() {
        // TODO
    }

    /**
     * Mengembalikan semua entity, mekanisme map, score, dan timer ke kondisi awal.
     */
    public void restart() {
        // TODO
    }

    public void movePlayer(Player player, Direction d) {
        // TODO
    }

    public void placeBomb(Player player) {
        // TODO: pakai bombFactory.create(...)
    }

    public void selectBomb(Player player, BombType type) {
        // TODO
    }

    public void detonateRemote(Player player) {
        // TODO
    }

    public void update(double dt) {
        // TODO
    }

    /**
     * WIN kalau semua enemy dan boss kalah, lalu minimal satu player hidup ada di exit.
     */
    public boolean isWin() {
        // TODO
        return false;
    }

    /**
     * LOSE kalau timer habis atau semua player kehabisan nyawa.
     */
    public boolean isLose() {
        // TODO
        return false;
    }

    public boolean isWalkable(Position p) {
        // TODO
        return false;
    }

    public Block getBlockAt(Position p) {
        // TODO
        return null;
    }

    /**
     * Mencari tile kosong terdekat dari spawn (BFS lewat GameMap.nearestWalkable).
     */
    public Position findRespawnTile(Position spawn) {
        // TODO
        return spawn;
    }

    public void respawnPlayer(Player player) {
        // TODO
    }

    /**
     * Player hidup yang paling dekat ke pos. Dipakai Chase Enemy dan boss untuk memilih target.
     */
    public Player getNearestAlivePlayer(Position pos) {
        // TODO
        return null;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public int getPlayerCount() {
        return playerCount;
    }

    public GameMap getCurrentMap() {
        return currentMap;
    }

    public List<Enemy> getEnemies() {
        return enemies.getActive();
    }

    public List<Bomb> getBombs() {
        return bombs.getActive();
    }

    public List<Explosion> getExplosions() {
        return explosions.getActive();
    }

    public List<Block> getBlocks() {
        return blocks.getActive();
    }

    public List<PowerUp> getPowerUps() {
        return powerUps.getActive();
    }

    public int getScore() {
        return score.getScore();
    }

    public ScoreManager getScoreManager() {
        return score;
    }

    public GameEventBus getEventBus() {
        return eventBus;
    }

    public double getTimer() {
        return timer;
    }

    public GameState getGameState() {
        return gameState;
    }

    public void setGameState(GameState state) {
        this.gameState = state;
    }
}
