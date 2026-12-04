package nangorblast.view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jline.terminal.Terminal;

import nangorblast.block.DestructibleBlock;
import nangorblast.block.IndestructibleBlock;
import nangorblast.block.ReinforcedBlock;
import nangorblast.bomb.Explosion;
import nangorblast.bomb.NormalBomb;
import nangorblast.bomb.PumpedBomb;
import nangorblast.bomb.RemoteBomb;
import nangorblast.bonus.Achievement;
import nangorblast.bonus.EasterEggManager;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Rank;
import nangorblast.core.Game;
import nangorblast.core.GameState;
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
import nangorblast.mapmaker.MapEditor;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

/**
 * Tampilan berbasis teks di terminal.
 */
public class CliView implements GameView, MapMakerView, MapSelectionView {

    // Kode ANSI: pindahkan kursor ke pojok kiri atas, lalu hapus seluruh layar.
    public static final String CLEAR_SCREEN = "\u001b[H\u001b[2J";
    public static final String RETRO_ANSI_GREEN = "\u001b[32m";
    public static final String ANSI_RESET = "\u001b[0m";
    public static final long BANNER_DURATION_NANOS = 2_000_000_000L;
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
    // Pembaca input teks untuk Map Maker dan pemilihan map (B03).
    private final TerminalLineReader lineReader;
    // Simbol untuk tiap class entity. Dicari dari class entity ke atas (lihat symbolFor).
    private final Map<Class<?>, Character> symbols;
    private List<HighScoreEntry> leaderboard;
    private List<String> leaderboardMapNames;
    private int leaderboardMapIndex;
    private Set<Achievement> unlockedAchievements;
    private Rank lastRank;
    private List<Achievement> roundAchievements;
    private int enemyPoints;
    private int bossPoints;
    private int lifeBonus;
    private int timerBonus;
    private final Object bannerLock;
    private boolean retroMode;
    private boolean muted;
    private boolean onMainMenu;
    private String activeBanner;
    private long bannerExpiresAtNanos;
    private String resultPrimaryMessage;
    private String resultDelayedMessage;

    /**
     * Membuat tampilan CLI. Melempar IllegalArgumentException kalau terminal null (kontrak no. 15).
     */
    public CliView(Terminal terminal) {
        if (terminal == null) {
            throw new IllegalArgumentException("Terminal tidak boleh null");
        }
        this.terminal = terminal;
        this.lineReader = new TerminalLineReader(terminal);
        this.symbols = new HashMap<>();
        this.leaderboard = new ArrayList<>();
        this.leaderboardMapNames = new ArrayList<>();
        this.leaderboardMapIndex = 0;
        this.unlockedAchievements = new HashSet<>();
        this.lastRank = Rank.C;
        this.roundAchievements = new ArrayList<>();
        this.bannerLock = new Object();
        this.retroMode = false;
        this.muted = false;
        this.onMainMenu = false;
        this.activeBanner = null;
        this.bannerExpiresAtNanos = 0L;
        this.resultPrimaryMessage = null;
        this.resultDelayedMessage = null;
        symbols.put(IndestructibleBlock.class, MapLoader.INDESTRUCTIBLE);
        symbols.put(DestructibleBlock.class, MapLoader.DESTRUCTIBLE);
        symbols.put(ReinforcedBlock.class, MapLoader.REINFORCED);
        symbols.put(NormalBomb.class, NORMAL_BOMB_SYMBOL);
        symbols.put(PumpedBomb.class, PUMPED_BOMB_SYMBOL);
        symbols.put(RemoteBomb.class, REMOTE_BOMB_SYMBOL);
        symbols.put(NormalEnemy.class, NORMAL_ENEMY_SYMBOL);
        symbols.put(BossEnemy.class, BOSS_SYMBOL);
    }

    /**
     * Membersihkan layar lalu menampilkan menu utama (7 opsi, tanpa panel leaderboard di sebelahnya).
     */
    @Override
    public void showMenu() {
        onMainMenu = true;
        renderMainMenu(null);
    }

    /**
     * Menampilkan konfirmasi singkat sebelum menutup game (0 = Batal, 1 = Keluar).
     */
    @Override
    public void showExitConfirm(int selectedIndex) {
        onMainMenu = false;
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        sb.append("=== KELUAR GAME? ===\n\n");
        sb.append("Yakin ingin keluar dari Nangor Blast?\n\n");
        if (selectedIndex == 1) {
            sb.append("  [1] Batal   > [2] Keluar\n");
        } else {
            sb.append("> [1] Batal     [2] Keluar\n");
        }
        sb.append("\nPilih [1] Batal, [2] Keluar, atau Esc untuk batal: ");
        print(sb.toString());
    }

    private void renderMainMenu(String banner) {
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        sb.append("=== NANGOR BLAST: Blue Resort");
        if (retroMode) {
            sb.append(" [RETRO]");
        }
        if (muted) {
            sb.append(" [MUTED]");
        }
        sb.append(" ===\n\n");
        sb.append("1. Start Game\n");
        sb.append("2. Start Co-op\n");
        sb.append("3. Map Maker\n");
        sb.append("4. How to Play\n");
        sb.append("5. Leaderboard\n");
        sb.append("6. Achievements\n");
        sb.append("0. Exit\n");
        if (banner != null && !banner.isEmpty()) {
            sb.append("\n>>> ").append(banner).append(" <<<\n");
        }
        sb.append("\nPilih menu (0-6): ");
        print(sb.toString());
    }

    /**
     * Membersihkan layar lalu menampilkan tujuan game dan daftar kontrol (tanpa koleksi achievement).
     */
    @Override
    public void showHowToPlay() {
        onMainMenu = false;
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        sb.append("=== HOW TO PLAY ===\n\n");
        sb.append("Tujuan: kalahkan 5 Normal Enemy dan boss Leviathan, lalu capai pintu keluar (X)\n");
        sb.append("sebelum timer 300 detik habis.\n\n");
        sb.append("Kontrol P1: W A S D gerak, B pasang bomb, R pilih Normal, E pilih Pumped,\n");
        sb.append("            T pilih Remote, Q ledakkan Remote Bomb\n");
        sb.append("Kontrol P2: I J K L gerak, N pasang bomb, U pilih Normal, O pilih Pumped,\n");
        sb.append("            Y pilih Remote, P ledakkan Remote Bomb\n");
        sb.append("Menu utama: 1 Start Game, 2 Start Co-op, 3 Map Maker, 4 How to Play,\n");
        sb.append("            5 Leaderboard, 6 Achievements, 0 Exit\n");
        sb.append("Saat main : Esc atau X untuk pause\n");
        sb.append("Suara     : M untuk mute atau unmute (di menu maupun saat main)\n");
        sb.append("Saat pause: 1 lanjut, 2 restart, 3 kembali ke menu (Esc untuk lanjut)\n");
        sb.append("WIN/LOSE  : 1 main lagi, 2 kembali ke menu\n");
        sb.append("\nTekan tombol apa saja untuk kembali ke menu.");
        print(sb.toString());
    }

    /**
     * Membersihkan layar lalu menampilkan Top 5 Leaderboard per map pada layar tersendiri.
     */
    @Override
    public void showLeaderboard() {
        onMainMenu = false;
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        sb.append("=== LEADERBOARD ===\n\n");
        appendLeaderboard(sb);
        sb.append("\nA/D: ganti map  |  Esc: kembali ke menu.");
        print(sb.toString());
    }

    /**
     * Membersihkan layar lalu menampilkan koleksi Achievements beserta progres X/7 pada layar tersendiri.
     */
    @Override
    public void showAchievements() {
        onMainMenu = false;
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        Achievement[] all = Achievement.values();
        int count = (unlockedAchievements == null) ? 0 : unlockedAchievements.size();
        sb.append("=== ACHIEVEMENTS (").append(count).append('/').append(all.length).append(") ===\n\n");
        appendAchievementCollection(sb);
        sb.append("\nTekan tombol apa saja untuk kembali ke menu.");
        print(sb.toString());
    }

    @Override
    public void setMenuCursor(int index) {
        // Mode CLI memilih langsung dengan angka 0-6, jadi sorotan kursor grafis tidak dicetak ulang.
    }

    @Override
    public void setPauseCursor(int index) {
        // Mode CLI memilih langsung dengan angka 1-3 atau Esc.
    }

    @Override
    public void setResultCursor(int index) {
        // Mode CLI memilih langsung dengan angka 1-2.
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
        String banner = readActiveBanner();
        if (banner != null) {
            sb.append(">>> ").append(banner).append(" <<<\n");
        }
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
        onMainMenu = false;
        print(CLEAR_SCREEN + frame);
    }

    /**
     * Menampilkan pilihan pause di bawah frame terakhir, tanpa membersihkan layar.
     */
    @Override
    public void showPauseMenu() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n=== PAUSE ===\n");
        sb.append("1. Lanjut\n");
        sb.append("2. Restart\n");
        sb.append("3. Kembali ke menu\n");
        sb.append("Pilih (1-3): ");
        print(sb.toString());
    }

    /**
     * Mencetak pesan error di baris baru, tanpa membersihkan layar, supaya menu di atasnya tetap terlihat.
     */
    @Override
    public void showError(String message) {
        print("\n[!] " + message + "\n");
    }

    /**
     * Membersihkan layar, menampilkan map terakhir, hasil WIN atau LOSE, ranking, rincian skor, dan achievement.
     */
    @Override
    public void showGameOver(Game game) {
        if (game == null) {
            return;
        }
        onMainMenu = false;
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        sb.append(buildFrame(game));
        sb.append('\n');
        boolean win = game.getGameState() == GameState.WIN;
        if (win) {
            sb.append("=== MENANG! Deeper berhasil keluar dari Blue Resort. ===\n");
        } else {
            sb.append("=== KALAH! ===\n");
        }
        if (resultPrimaryMessage != null && !resultPrimaryMessage.isEmpty()) {
            sb.append(resultPrimaryMessage).append('\n');
        }
        if (resultDelayedMessage != null && !resultDelayedMessage.isEmpty()) {
            sb.append(resultDelayedMessage).append('\n');
        }
        sb.append("Ranking    : ").append(lastRank).append('\n');
        sb.append("Enemy      : +").append(enemyPoints).append('\n');
        sb.append("Boss       : +").append(bossPoints).append('\n');
        sb.append("Bonus Nyawa: +").append(lifeBonus).append('\n');
        sb.append("Bonus Timer: +").append(timerBonus).append('\n');
        sb.append("Total Score: ").append(game.getScore()).append('\n');
        if (!roundAchievements.isEmpty()) {
            sb.append("\nAchievement ronde ini:\n");
            for (Achievement achievement : roundAchievements) {
                sb.append("- ").append(achievement.getTitle()).append('\n');
            }
        }
        if (win) {
            appendCredits(sb);
        }
        sb.append("\n1. Main lagi\n");
        sb.append("2. Kembali ke menu\n");
        sb.append("Pilih (1-2): ");
        print(sb.toString());
    }

    @Override
    public void setLeaderboard(List<HighScoreEntry> entries) {
        if (entries == null) {
            this.leaderboard = new ArrayList<>();
        } else {
            this.leaderboard = new ArrayList<>(entries);
        }
    }

    @Override
    public void setLeaderboardView(List<String> mapNames, int selectedMapIndex, List<HighScoreEntry> entries) {
        if (mapNames == null) {
            this.leaderboardMapNames = new ArrayList<>();
            this.leaderboardMapIndex = 0;
        } else {
            this.leaderboardMapNames = new ArrayList<>(mapNames);
            int maxIndex = Math.max(0, this.leaderboardMapNames.size() - 1);
            this.leaderboardMapIndex = Math.max(0, Math.min(maxIndex, selectedMapIndex));
        }
        setLeaderboard(entries);
    }

    @Override
    public void setUnlockedAchievements(Set<Achievement> unlocked) {
        if (unlocked == null) {
            this.unlockedAchievements = new HashSet<>();
        } else {
            this.unlockedAchievements = new HashSet<>(unlocked);
        }
    }

    @Override
    public void showAchievementToast(Achievement achievement) {
        // Tidak mencetak toast di CLI agar tidak merusak tampilan map yang sedang berjalan.
    }

    @Override
    public void showNameInput(int score, int remainingSeconds, char[] letters, int cursorIndex) {
        onMainMenu = false;
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        sb.append("=== NEW HIGH SCORE! ===\n\n");
        sb.append("Score: ").append(score)
                .append("   Sisa Timer: ").append(remainingSeconds).append("s\n\n");
        sb.append("Nama: ");
        if (letters != null) {
            for (int i = 0; i < letters.length; i++) {
                if (i == cursorIndex) {
                    sb.append('[').append(letters[i]).append(']');
                } else {
                    sb.append(' ').append(letters[i]).append(' ');
                }
                if (i + 1 < letters.length) {
                    sb.append(' ');
                }
            }
        }
        sb.append("\n\nW/S ganti huruf, A/D pindah slot, B konfirmasi\n");
        print(sb.toString());
    }

    @Override
    public void setResultSummary(Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus) {
        this.lastRank = (rank != null) ? rank : Rank.C;
        if (roundAchievements == null) {
            this.roundAchievements = new ArrayList<>();
        } else {
            this.roundAchievements = new ArrayList<>(roundAchievements);
        }
        this.enemyPoints = enemyPoints;
        this.bossPoints = bossPoints;
        this.lifeBonus = lifeBonus;
        this.timerBonus = timerBonus;
    }

    @Override
    public void setRetroMode(boolean enabled) {
        this.retroMode = enabled;
    }

    @Override
    public void setMuted(boolean muted) {
        this.muted = muted;
        if (onMainMenu) {
            renderMainMenu(readActiveBanner());
        }
    }

    @Override
    public void showBannerText(String text, boolean bigShake) {
        if (text == null || text.isEmpty()) {
            return;
        }
        synchronized (bannerLock) {
            activeBanner = text;
            bannerExpiresAtNanos = System.nanoTime() + BANNER_DURATION_NANOS;
        }
        if (onMainMenu) {
            renderMainMenu(text);
        }
    }

    @Override
    public void setResultMessage(String primaryMessage, String delayedMessage) {
        this.resultPrimaryMessage = primaryMessage;
        this.resultDelayedMessage = delayedMessage;
    }

    private String readActiveBanner() {
        synchronized (bannerLock) {
            if (activeBanner == null) {
                return null;
            }
            if (System.nanoTime() >= bannerExpiresAtNanos) {
                activeBanner = null;
                return null;
            }
            return activeBanner;
        }
    }

    private void appendCredits(StringBuilder sb) {
        sb.append("\n--- KREDIT TIM K2-N ---\n");
        for (String member : EasterEggManager.getCreditMembers()) {
            sb.append(member).append('\n');
        }
        sb.append(EasterEggManager.CREDITS_CLOSING).append('\n');
    }

    private void appendLeaderboard(StringBuilder sb) {
        if (!leaderboardMapNames.isEmpty()) {
            String activeMap = leaderboardMapNames.get(leaderboardMapIndex);
            sb.append("< ").append(activeMap)
                    .append(" (").append(leaderboardMapIndex + 1)
                    .append('/').append(leaderboardMapNames.size()).append(") >\n\n");
        }
        if (leaderboard.isEmpty()) {
            sb.append("Belum ada skor untuk map ini\n");
            return;
        }
        for (int i = 0; i < leaderboard.size(); i++) {
            HighScoreEntry entry = leaderboard.get(i);
            sb.append(i + 1).append(". ")
                    .append(entry.getName()).append("   ")
                    .append(entry.getScore()).append("   (")
                    .append(entry.getRemainingSeconds()).append("s)\n");
        }
    }

    private void appendAchievementCollection(StringBuilder sb) {
        for (Achievement achievement : Achievement.values()) {
            boolean unlocked = unlockedAchievements.contains(achievement);
            sb.append(unlocked ? "[TERBUKA]  " : "[TERKUNCI] ")
                    .append(achievement.getTitle())
                    .append(" - ")
                    .append(achievement.getDescription())
                    .append('\n');
        }
    }

    /**
     * Membersihkan layar lalu menggambar editor Map Maker (B03): nomor kolom, layout, hidden power-up,
     * status, petunjuk perintah, dan message. editor null diabaikan.
     */
    @Override
    public void showEditor(MapEditor editor, String status, String message) {
        if (editor == null) {
            return;
        }
        onMainMenu = false;
        print(CLEAR_SCREEN + buildEditorScreen(editor, status, message));
    }

    /**
     * Membersihkan layar lalu menampilkan daftar map bernomor untuk Start Game dan Co-op (B03),
     * pilihan 0 untuk kembali, dan message (boleh kosong). mapNames null diabaikan.
     */
    @Override
    public void showMapSelection(List<String> mapNames, String message) {
        if (mapNames == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(CLEAR_SCREEN);
        sb.append("=== PILIH MAP ===\n\n");
        for (int i = 0; i < mapNames.size(); i++) {
            sb.append(i + 1).append(". ").append(mapNames.get(i)).append('\n');
        }
        sb.append("0. Kembali ke menu\n\n");
        if (message != null && !message.isEmpty()) {
            sb.append(message).append("\n\n");
        }
        print(sb.toString());
    }

    /**
     * Membaca satu baris teks untuk Map Maker dan pemilihan map. Mengembalikan null kalau input ditutup.
     */
    @Override
    public String readLine(String prompt) throws InterruptedException {
        return lineReader.readLine(prompt);
    }

    /**
     * Membangun teks layar editor. Hanya membaca editor, tidak mencetak apa pun.
     */
    String buildEditorScreen(MapEditor editor, String status, String message) {
        char[][] layout = editor.getLayout();
        StringBuilder sb = new StringBuilder();
        sb.append("=== MAP MAKER ===\n\n");
        appendColumnHeader(sb, layout[0].length);
        for (int y = 0; y < layout.length; y++) {
            sb.append(y).append("  ").append(layout[y]).append('\n');
        }
        sb.append('\n');
        appendHiddenPowerUps(sb, editor, layout);
        sb.append(status == null ? "" : status).append("\n\n");
        sb.append("Perintah:\n");
        sb.append("  x y simbol     pasang simbol di kolom x, baris y. Contoh: 3 3 S\n");
        sb.append("  h x y JENIS    sembunyikan power-up di block D. Contoh: h 9 1 REMOTE_DETONATOR\n");
        sb.append("  s nama         simpan ke config/custom/nama.txt\n");
        sb.append("  q              kembali ke menu\n");
        sb.append("Pinggir map (baris dan kolom paling luar) tidak bisa diubah.\n");
        sb.append("Simbol: # Indestructible, D Destructible, R Reinforced, . lantai, P player, E enemy,\n");
        sb.append("        B boss, X exit, W Water, S Switch, G Gate CLOSED, g Gate OPEN\n");
        if (message != null && !message.isEmpty()) {
            sb.append('\n').append(message).append('\n');
        }
        sb.append('\n');
        return sb.toString();
    }

    // Dua baris nomor kolom: puluhan lalu satuan, sejajar dengan isi layout (diawali tiga spasi).
    private void appendColumnHeader(StringBuilder sb, int width) {
        sb.append("   ");
        for (int x = 0; x < width; x++) {
            sb.append(x >= 10 ? (char) ('0' + x / 10) : EMPTY_SYMBOL);
        }
        sb.append("\n   ");
        for (int x = 0; x < width; x++) {
            sb.append((char) ('0' + x % 10));
        }
        sb.append('\n');
    }

    // Satu baris per hidden power-up, urut per baris lalu kolom.
    private void appendHiddenPowerUps(StringBuilder sb, MapEditor editor, char[][] layout) {
        boolean any = false;
        for (int y = 0; y < layout.length; y++) {
            for (int x = 0; x < layout[y].length; x++) {
                Position p = new Position(x, y);
                PowerUpType type = editor.getHiddenPowerUps().get(p);
                if (type != null) {
                    sb.append("Hidden power-up: ").append(p).append(' ').append(type.name()).append('\n');
                    any = true;
                }
            }
        }
        if (!any) {
            sb.append("Hidden power-up: belum ada\n");
        }
    }

    /**
     * Mencetak teks ke terminal lalu flush supaya langsung terlihat.
     */
    private void print(String text) {
        if (retroMode) {
            terminal.writer().print(RETRO_ANSI_GREEN + text + ANSI_RESET);
        } else {
            terminal.writer().print(text);
        }
        terminal.flush();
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
                .append("   Status: ").append(game.getGameState());
        if (muted) {
            sb.append("   [MUTED]");
        }
        sb.append('\n');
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