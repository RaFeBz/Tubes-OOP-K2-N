package nangorblast.view;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jline.terminal.Terminal;

import nangorblast.block.DestructibleBlock;
import nangorblast.block.IndestructibleBlock;
import nangorblast.block.ReinforcedBlock;
import nangorblast.bomb.Explosion;
import nangorblast.bomb.NormalBomb;
import nangorblast.bomb.PumpedBomb;
import nangorblast.bomb.RemoteBomb;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.NormalEnemy;
import nangorblast.enemy.boss.BossAttackState;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
import nangorblast.map.Tile;
import nangorblast.powerup.PowerUp;

/**
 * Tampilan berbasis teks di terminal.
 */
public class CliView implements GameView {

    // Kode ANSI: pindahkan kursor ke pojok kiri atas, lalu hapus seluruh layar.
    public static final String CLEAR_SCREEN = "\u001b[H\u001b[2J";
    public static final char EXPLOSION_SYMBOL = '*';
    public static final char WARNING_SYMBOL = '!';
    public static final char NORMAL_BOMB_SYMBOL = 'o';
    public static final char PUMPED_BOMB_SYMBOL = 'O';
    public static final char REMOTE_BOMB_SYMBOL = '@';
    public static final char NORMAL_ENEMY_SYMBOL = 'E';
    public static final char BOSS_SYMBOL = 'B';
    public static final char PLAYER_ONE_SYMBOL = 'P';
    public static final char PLAYER_TWO_SYMBOL = 'Q';
    public static final char UNKNOWN_SYMBOL = '?';
    public static final char EMPTY_SYMBOL = ' ';

    private final Terminal terminal;
    // Simbol untuk tiap class entity. Dicari dari class entity ke atas (lihat symbolFor).
    private final Map<Class<?>, Character> symbols;

    /**
     * Membuat tampilan CLI. Melempar IllegalArgumentException kalau terminal null (kontrak no. 15).
     */
    public CliView(Terminal terminal) {
        if (terminal == null) {
            throw new IllegalArgumentException("Terminal tidak boleh null");
        }
        this.terminal = terminal;
        this.symbols = new HashMap<>();
        symbols.put(IndestructibleBlock.class, MapLoader.INDESTRUCTIBLE);
        symbols.put(DestructibleBlock.class, MapLoader.DESTRUCTIBLE);
        symbols.put(ReinforcedBlock.class, MapLoader.REINFORCED);
        symbols.put(NormalBomb.class, NORMAL_BOMB_SYMBOL);
        symbols.put(PumpedBomb.class, PUMPED_BOMB_SYMBOL);
        symbols.put(RemoteBomb.class, REMOTE_BOMB_SYMBOL);
        symbols.put(NormalEnemy.class, NORMAL_ENEMY_SYMBOL);
        symbols.put(BossEnemy.class, BOSS_SYMBOL);
    }

    @Override
    public void showMenu() {
        // TODO
    }

    @Override
    public void showHowToPlay() {
        // TODO
    }

    /**
     * Membangun teks satu frame: 10 baris map lalu HUD. Hanya membaca state game, tidak mencetak apa pun.
     * Daftar entity yang null (method PIC lain yang belum jadi) dilewati supaya tidak crash.
     * Dipakai oleh GameEngine.RenderLoop, di dalam synchronized (lock).
     */
    @Override
    public String buildFrame(Game game) {
        if (game == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        appendMap(sb, game);
        appendHud(sb, game);
        return sb.toString();
    }

    /**
     * Membersihkan layar dengan kode ANSI, lalu mencetak frame dalam satu kali tulis supaya tidak berkedip.
     * frame null diabaikan. Dipakai oleh GameEngine.RenderLoop, di luar synchronized (lock).
     */
    @Override
    public void showFrame(String frame) {
        if (frame == null) {
            return;
        }
        terminal.writer().print(CLEAR_SCREEN + frame);
        terminal.flush();
    }

    @Override
    public void showPauseMenu() {
        // TODO
    }

    @Override
    public void showError(String message) {
        // TODO
    }

    @Override
    public void showGameOver(Game game) {
        // TODO
    }

    /**
     * Menambahkan baris map ke sb. Urutan menggambar (yang belakang menimpa yang depan): tile, exit, power-up,
     * block, bomb, explosion, warning boss, enemy, lalu player.
     */
    private void appendMap(StringBuilder sb, Game game) {
        GameMap map = game.getCurrentMap();
        if (map == null) {
            return;
        }
        char[][] grid = new char[map.getHeight()][map.getWidth()];
        drawTiles(grid, map);
        place(grid, map, map.getExit(), MapLoader.EXIT);
        drawPowerUps(grid, map, game.getPowerUps());
        drawEntities(grid, map, game.getBlocks());
        drawEntities(grid, map, game.getBombs());
        drawExplosions(grid, map, game.getExplosions());
        drawBossWarnings(grid, map, game.getEnemies());
        drawEntities(grid, map, game.getEnemies());
        drawPlayers(grid, map, game.getPlayers());
        for (int y = 0; y < map.getHeight(); y++) {
            sb.append(grid[y]).append('\n');
        }
    }

    private void drawTiles(char[][] grid, GameMap map) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                Tile tile = map.getTile(new Position(x, y));
                if (tile == null) {
                    grid[y][x] = EMPTY_SYMBOL;
                } else {
                    grid[y][x] = tile.getSymbol();
                }
            }
        }
    }

    private void drawPowerUps(char[][] grid, GameMap map, List<PowerUp> powerUps) {
        if (powerUps == null) {
            return;
        }
        for (PowerUp powerUp : powerUps) {
            if (powerUp != null && powerUp.getType() != null) {
                place(grid, map, powerUp.getPosition(), powerUp.getType().getSymbol());
            }
        }
    }

    /**
     * Menggambar block, bomb, atau enemy. Simbolnya diambil dari tabel symbols berdasarkan class entity.
     * Parameter memakai wildcard supaya satu method bisa menerima List<Block>, List<Bomb>, dan List<Enemy>.
     */
    private void drawEntities(char[][] grid, GameMap map, List<? extends GameEntity> entities) {
        if (entities == null) {
            return;
        }
        for (GameEntity entity : entities) {
            if (entity != null) {
                place(grid, map, entity.getPosition(), symbolFor(entity));
            }
        }
    }

    private void drawExplosions(char[][] grid, GameMap map, List<Explosion> explosions) {
        if (explosions == null) {
            return;
        }
        for (Explosion explosion : explosions) {
            if (explosion == null || explosion.getAffectedTiles() == null) {
                continue;
            }
            for (Position p : explosion.getAffectedTiles()) {
                place(grid, map, p, EXPLOSION_SYMBOL);
            }
        }
    }

    /**
     * Tile serangan boss tampil '!' selama WARNING (kontrak no. 15).
     */
    private void drawBossWarnings(char[][] grid, GameMap map, List<Enemy> enemies) {
        if (enemies == null) {
            return;
        }
        for (Enemy enemy : enemies) {
            if (!(enemy instanceof BossEnemy)) {
                continue;
            }
            BossEnemy boss = (BossEnemy) enemy;
            if (boss.getAttackState() != BossAttackState.WARNING || boss.getLockedTiles() == null) {
                continue;
            }
            for (Position p : boss.getLockedTiles()) {
                place(grid, map, p, WARNING_SYMBOL);
            }
        }
    }

    /**
     * Player yang nyawanya sudah habis tidak digambar.
     */
    private void drawPlayers(char[][] grid, GameMap map, List<Player> players) {
        if (players == null) {
            return;
        }
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            if (player != null && player.getLives() > 0) {
                place(grid, map, player.getPosition(), playerSymbol(i));
            }
        }
    }

    /**
     * Menambahkan HUD ke sb: score, sisa timer, status, lalu nyawa dan jenis bomb terpilih tiap player.
     */
    private void appendHud(StringBuilder sb, Game game) {
        int secondsLeft = (int) Math.max(0.0, game.getTimer());
        sb.append("Score: ").append(game.getScore())
                .append("   Timer: ").append(secondsLeft)
                .append("   Status: ").append(game.getGameState())
                .append('\n');
        List<Player> players = game.getPlayers();
        if (players == null) {
            return;
        }
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            if (player == null) {
                continue;
            }
            sb.append('P').append(i + 1)
                    .append(" (").append(playerSymbol(i)).append(")")
                    .append("  Nyawa: ").append(player.getLives())
                    .append("  Bomb: ").append(player.getSelectedBomb())
                    .append('\n');
        }
    }

    private char playerSymbol(int index) {
        if (index == 0) {
            return PLAYER_ONE_SYMBOL;
        }
        if (index == 1) {
            return PLAYER_TWO_SYMBOL;
        }
        return UNKNOWN_SYMBOL;
    }

    /**
     * Mencari simbol dari class entity, lalu naik ke parent class kalau belum ada.
     * Contoh: ChaseEnemy tidak terdaftar, tapi parent-nya NormalEnemy terdaftar sebagai 'E'.
     */
    private char symbolFor(GameEntity entity) {
        Class<?> type = entity.getClass();
        while (type != null) {
            Character symbol = symbols.get(type);
            if (symbol != null) {
                return symbol;
            }
            type = type.getSuperclass();
        }
        return UNKNOWN_SYMBOL;
    }

    /**
     * Menaruh simbol di grid kalau posisinya ada di dalam map. Posisi null atau di luar map diabaikan.
     */
    private void place(char[][] grid, GameMap map, Position p, char symbol) {
        if (map.isInside(p)) {
            grid[p.getY()][p.getX()] = symbol;
        }
    }
}
