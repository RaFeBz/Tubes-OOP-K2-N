package nangorblast.view.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import nangorblast.block.Block;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombType;
import nangorblast.bomb.Explosion;
import nangorblast.core.Game;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.enemy.ChaseEnemy;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.EnemyState;
import nangorblast.enemy.boss.AttackPattern;
import nangorblast.enemy.boss.BossAttackState;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.enemy.boss.Bubble;
import nangorblast.enemy.boss.BubbleAttack;
import nangorblast.entity.Player;
import nangorblast.map.GameMap;
import nangorblast.map.GateTile;
import nangorblast.map.MapLoader;
import nangorblast.map.Tile;
import nangorblast.powerup.PowerUp;

/**
 * Salinan data satu frame game untuk GUI (B01). Dibuat di dalam synchronized (lock), lalu tidak berubah lagi,
 * sehingga thread Swing bisa menggambarnya tanpa menyentuh objek Game yang sedang diubah thread lain.
 */
public final class FrameSnapshot {

    // Simbol enemy dan bomb di snapshot. Dibaca SpriteRenderer untuk memilih gambar.
    public static final char PATROL_ENEMY = 'E';
    public static final char CHASE_ENEMY = 'C';
    public static final char CHASING_ENEMY = 'c';
    public static final char NORMAL_BOMB = 'o';
    public static final char PUMPED_BOMB = 'O';
    public static final char REMOTE_BOMB = '@';
    public static final char EMPTY_TILE = ' ';

    private final int width;
    private final int height;
    // Simbol tile per [y][x], sama dengan simbol di file map (., W, S, G, g).
    private final char[][] tiles;
    // true kalau Gate di [y][x] sedang menunggu tile kosong sebelum menutup.
    private final boolean[][] pendingClose;
    private final Position exit;
    private final List<Cell> blocks;
    private final List<Cell> powerUps;
    private final List<Cell> bombs;
    private final List<Cell> enemies;
    private final List<Position> explosionTiles;
    private final List<Position> warningTiles;
    private final List<Position> bubbleTiles;
    private final List<PlayerInfo> players;
    private final BossInfo boss;
    private final int score;
    private final double timer;
    private final GameState gameState;

    /**
     * Menyalin state game. Wajib dipanggil di dalam synchronized (lock) atau saat engine sudah berhenti.
     * Daftar entity yang null dilewati, sama seperti CliView. Melempar IllegalArgumentException kalau game null.
     */
    public FrameSnapshot(Game game) {
        if (game == null) {
            throw new IllegalArgumentException("Game tidak boleh null");
        }
        GameMap map = game.getCurrentMap();
        this.width = map == null ? 0 : map.getWidth();
        this.height = map == null ? 0 : map.getHeight();
        this.tiles = new char[height][width];
        this.pendingClose = new boolean[height][width];
        copyTiles(map);
        this.exit = map == null ? null : map.getExit();
        this.blocks = copyBlocks(game.getBlocks());
        this.powerUps = copyPowerUps(game.getPowerUps());
        this.bombs = copyBombs(game.getBombs());
        this.enemies = new ArrayList<>();
        this.explosionTiles = copyExplosions(game.getExplosions());
        this.warningTiles = new ArrayList<>();
        this.bubbleTiles = new ArrayList<>();
        this.boss = copyEnemies(game.getEnemies());
        this.players = copyPlayers(game.getPlayers());
        this.score = game.getScore();
        this.timer = Math.max(0.0, game.getTimer());
        this.gameState = game.getGameState();
    }

    private void copyTiles(GameMap map) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Tile tile = map.getTile(new Position(x, y));
                tiles[y][x] = tile == null ? EMPTY_TILE : tile.getSymbol();
                if (tile instanceof GateTile) {
                    pendingClose[y][x] = ((GateTile) tile).isPendingClose();
                }
            }
        }
    }

    /**
     * Jenis block ditentukan lewat isDestructible (polymorphism), bukan instanceof:
     * hancur oleh Normal berarti Destructible, hanya oleh Pumped berarti Reinforced, selain itu Indestructible.
     */
    private static List<Cell> copyBlocks(List<Block> source) {
        List<Cell> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (Block block : source) {
            if (block == null || !block.isActive()) {
                continue;
            }
            char symbol = MapLoader.INDESTRUCTIBLE;
            if (block.isDestructible(BombType.NORMAL)) {
                symbol = MapLoader.DESTRUCTIBLE;
            } else if (block.isDestructible(BombType.PUMPED)) {
                symbol = MapLoader.REINFORCED;
            }
            result.add(new Cell(block.getPosition(), symbol));
        }
        return result;
    }

    private static List<Cell> copyPowerUps(List<PowerUp> source) {
        List<Cell> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (PowerUp powerUp : source) {
            if (powerUp != null && powerUp.isActive() && powerUp.getType() != null) {
                result.add(new Cell(powerUp.getPosition(), powerUp.getType().getSymbol()));
            }
        }
        return result;
    }

    private static List<Cell> copyBombs(List<Bomb> source) {
        List<Cell> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (Bomb bomb : source) {
            if (bomb != null && bomb.isActive()) {
                result.add(new Cell(bomb.getPosition(), bombSymbol(bomb.getType())));
            }
        }
        return result;
    }

    private static char bombSymbol(BombType type) {
        if (type == null) {
            return NORMAL_BOMB;
        }
        switch (type) {
            case PUMPED:
                return PUMPED_BOMB;
            case REMOTE:
                return REMOTE_BOMB;
            default:
                return NORMAL_BOMB;
        }
    }

    private static List<Position> copyExplosions(List<Explosion> source) {
        List<Position> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (Explosion explosion : source) {
            if (explosion != null && explosion.isActive() && explosion.getAffectedTiles() != null) {
                result.addAll(explosion.getAffectedTiles());
            }
        }
        return result;
    }

    /**
     * Mengisi daftar enemy, tile warning, dan gelembung. Boss dipisah karena HUD butuh nyawa dan fasenya.
     * Mengembalikan data boss, atau null kalau boss sudah kalah.
     */
    private BossInfo copyEnemies(List<Enemy> source) {
        BossInfo bossInfo = null;
        if (source == null) {
            return null;
        }
        for (Enemy enemy : source) {
            if (enemy == null || !enemy.isActive()) {
                continue;
            }
            if (enemy instanceof BossEnemy) {
                BossEnemy bossEnemy = (BossEnemy) enemy;
                bossInfo = new BossInfo(bossEnemy);
                copyBossAttack(bossEnemy);
            } else {
                enemies.add(new Cell(enemy.getPosition(), enemySymbol(enemy)));
            }
        }
        return bossInfo;
    }

    private static char enemySymbol(Enemy enemy) {
        if (!(enemy instanceof ChaseEnemy)) {
            return PATROL_ENEMY;
        }
        if (((ChaseEnemy) enemy).getState() == EnemyState.CHASE) {
            return CHASING_ENEMY;
        }
        return CHASE_ENEMY;
    }

    /**
     * Saat WARNING, tile yang dikunci boss ditampilkan sebagai warning (kontrak no. 15).
     * Saat ACTIVE, posisi gelembung Bubble Attack ikut disalin supaya terlihat bergerak.
     */
    private void copyBossAttack(BossEnemy bossEnemy) {
        BossAttackState state = bossEnemy.getAttackState();
        if (state == BossAttackState.WARNING && bossEnemy.getLockedTiles() != null) {
            warningTiles.addAll(bossEnemy.getLockedTiles());
        }
        if (state != BossAttackState.ACTIVE || bossEnemy.getPatterns() == null) {
            return;
        }
        for (AttackPattern pattern : bossEnemy.getPatterns()) {
            if (pattern instanceof BubbleAttack) {
                for (Bubble bubble : ((BubbleAttack) pattern).getProjectiles()) {
                    if (bubble.isActive()) {
                        bubbleTiles.add(bubble.getPosition());
                    }
                }
            }
        }
    }

    private static List<PlayerInfo> copyPlayers(List<Player> source) {
        List<PlayerInfo> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (int i = 0; i < source.size(); i++) {
            Player player = source.get(i);
            if (player != null) {
                result.add(new PlayerInfo(i, player));
            }
        }
        return result;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /**
     * Simbol tile di (x, y). Mengembalikan EMPTY_TILE kalau di luar map.
     */
    public char getTile(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return EMPTY_TILE;
        }
        return tiles[y][x];
    }

    public boolean isPendingClose(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return false;
        }
        return pendingClose[y][x];
    }

    public Position getExit() {
        return exit;
    }

    public List<Cell> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public List<Cell> getPowerUps() {
        return Collections.unmodifiableList(powerUps);
    }

    public List<Cell> getBombs() {
        return Collections.unmodifiableList(bombs);
    }

    public List<Cell> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<Position> getExplosionTiles() {
        return Collections.unmodifiableList(explosionTiles);
    }

    public List<Position> getWarningTiles() {
        return Collections.unmodifiableList(warningTiles);
    }

    public List<Position> getBubbleTiles() {
        return Collections.unmodifiableList(bubbleTiles);
    }

    public List<PlayerInfo> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    /**
     * Data boss, atau null kalau boss sudah kalah.
     */
    public BossInfo getBoss() {
        return boss;
    }

    public int getScore() {
        return score;
    }

    public double getTimer() {
        return timer;
    }

    public GameState getGameState() {
        return gameState;
    }

    /**
     * Satu objek di satu tile: posisinya dan simbol jenisnya.
     */
    public static final class Cell {

        private final Position position;
        private final char symbol;

        public Cell(Position position, char symbol) {
            this.position = position;
            this.symbol = symbol;
        }

        public Position getPosition() {
            return position;
        }

        public char getSymbol() {
            return symbol;
        }
    }

    /**
     * Salinan data satu player untuk peta dan HUD.
     */
    public static final class PlayerInfo {

        private final int index;
        private final Position position;
        private final boolean alive;
        private final boolean invulnerable;
        private final int lives;
        private final int bombCapacity;
        private final int activeBombs;
        private final BombType selectedBomb;

        public PlayerInfo(int index, Player player) {
            this.index = index;
            this.position = player.getPosition();
            this.alive = player.isAlive();
            this.invulnerable = player.isInvulnerable();
            this.lives = player.getLives();
            this.bombCapacity = player.getBombCapacity();
            this.activeBombs = player.getActiveBombs();
            this.selectedBomb = player.getSelectedBomb();
        }

        public int getIndex() {
            return index;
        }

        public Position getPosition() {
            return position;
        }

        public boolean isAlive() {
            return alive;
        }

        public boolean isInvulnerable() {
            return invulnerable;
        }

        public int getLives() {
            return lives;
        }

        public int getBombCapacity() {
            return bombCapacity;
        }

        public int getActiveBombs() {
            return activeBombs;
        }

        public BombType getSelectedBomb() {
            return selectedBomb;
        }
    }

    /**
     * Salinan data boss: posisi, nyawa, fase, dan apakah sedang bisa dilukai.
     */
    public static final class BossInfo {

        private final Position position;
        private final int health;
        private final int phase;
        private final boolean vulnerable;

        public BossInfo(BossEnemy boss) {
            this.position = boss.getPosition();
            this.health = boss.getHealth();
            this.phase = boss.getCurrentPhase();
            this.vulnerable = boss.isVulnerable();
        }

        public Position getPosition() {
            return position;
        }

        public int getHealth() {
            return health;
        }

        public int getPhase() {
            return phase;
        }

        public boolean isVulnerable() {
            return vulnerable;
        }
    }
}
