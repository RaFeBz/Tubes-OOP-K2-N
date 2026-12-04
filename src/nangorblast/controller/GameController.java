package nangorblast.controller;

import java.util.ArrayList;
import java.util.List;

import nangorblast.audio.AudioManager;
import nangorblast.audio.Song;
import nangorblast.bonus.Achievement;
import nangorblast.bonus.AchievementTracker;
import nangorblast.bonus.EasterEggManager;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Leaderboard;
import nangorblast.bonus.Rank;
import nangorblast.core.Game;
import nangorblast.core.GameLogger;
import nangorblast.core.GameState;
import nangorblast.exception.HighScoreException;
import nangorblast.exception.InvalidMapException;
import nangorblast.input.InputCommand;
import nangorblast.input.InputHandler;
import nangorblast.input.PlayerAction;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
import nangorblast.map.MapValidator;
import nangorblast.mapmaker.MapCatalog;
import nangorblast.view.GameView;
import nangorblast.view.MapMakerView;
import nangorblast.view.MapSelectionView;

/**
 * Controller di MVC: mengatur alur menu utama, How to Play, mulai game, menu pause, dan layar hasil (F09).
 * Berjalan di thread utama. Selama game berjalan, thread utama hanya mengawasi gameState, sedangkan
 * permainannya dijalankan keempat thread GameEngine.
 */
public class GameController {

    public static final String DEFAULT_MAP_PATH = "config/blue_resort.txt";
    // Jeda thread utama saat menunggu tombol atau mengawasi gameState dan audio SFX (milidetik).
    public static final long POLL_INTERVAL_MILLIS = 16;
    public static final String INVALID_CHOICE = "Pilihan tidak valid. Tekan salah satu nomor pilihan di layar.";
    public static final String FEATURE_NOT_AVAILABLE = "Fitur belum tersedia.";
    public static final String MAP_ERROR_PREFIX = "Map tidak bisa dimuat: ";
    public static final String PRESS_ANY_KEY = "Tekan tombol apa saja untuk kembali ke menu.";
    private static final char FIRST_LETTER = 'A';
    private static final int ALPHABET_SIZE = 26;
    private static final PlayerAction[] MAIN_MENU_ACTIONS = {
        PlayerAction.MENU_1,
        PlayerAction.MENU_2,
        PlayerAction.MENU_3,
        PlayerAction.MENU_4,
        PlayerAction.MENU_5,
        PlayerAction.MENU_6,
        PlayerAction.MENU_0
    };
    private static final PlayerAction[] PAUSE_MENU_ACTIONS = {
        PlayerAction.MENU_1,
        PlayerAction.MENU_2,
        PlayerAction.MENU_3
    };
    private static final PlayerAction[] RESULT_MENU_ACTIONS = {
        PlayerAction.MENU_1,
        PlayerAction.MENU_2
    };
    private static final int EXIT_CONFIRM_CANCEL = 0;
    private static final int EXIT_CONFIRM_QUIT = 1;

    private final GameView view;
    private final InputHandler input;
    // Musik dan efek bunyi (B06). Semua pemanggilan dari class ini terjadi di thread utama.
    private final AudioManager audio;
    // Tampilan Map Maker (B03). null berarti Map Maker belum tersedia, lihat setMapMakerView.
    private MapMakerView mapMakerView;
    // Tampilan pemilihan map (B03). null berarti selalu memakai DEFAULT_MAP_PATH, lihat setMapSelectionView.
    private MapSelectionView mapSelectionView;
    private final AchievementTracker achievements;
    private final Leaderboard leaderboard;
    private final EasterEggManager easterEggs;
    // Indeks sorotan kursor menu utama (0..6 sesuai MAIN_MENU_ACTIONS).
    private int menuCursor;
    // Kunci map yang sedang dimainkan untuk penyimpanan leaderboard per map.
    private String currentMapKey;
    // Engine sesi yang sedang berjalan, atau null kalau sedang di menu.
    private GameEngine engine;

    /**
     * Melempar IllegalArgumentException kalau view, input, atau audio null (kontrak no. 15).
     */
    public GameController(GameView view, InputHandler input, AudioManager audio) {
        if (view == null || input == null || audio == null) {
            throw new IllegalArgumentException("View, input, dan audio tidak boleh null");
        }
        this.view = view;
        this.input = input;
        this.audio = audio;
        this.achievements = new AchievementTracker();
        this.leaderboard = new Leaderboard();
        this.easterEggs = new EasterEggManager();
        try {
            this.leaderboard.load();
        } catch (HighScoreException e) {
            GameLogger.getInstance().error("Leaderboard gagal dimuat", e);
        }
        this.menuCursor = 0;
        this.currentMapKey = Leaderboard.DEFAULT_MAP_KEY;
        this.engine = null;
        this.mapMakerView = null;
        this.mapSelectionView = null;
    }

    /**
     * Mendaftarkan tampilan Map Maker (B03), misalnya CliView yang juga mengimplementasikan MapMakerView.
     * Selama belum didaftarkan (atau null), menu 3 menampilkan "Fitur belum tersedia".
     */
    public void setMapMakerView(MapMakerView mapMakerView) {
        this.mapMakerView = mapMakerView;
    }

    /**
     * Mendaftarkan tampilan pemilihan map (B03), misalnya CliView yang juga mengimplementasikan MapSelectionView.
     * Selama belum didaftarkan (atau null), Start Game dan Co-op selalu memakai DEFAULT_MAP_PATH.
     */
    public void setMapSelectionView(MapSelectionView mapSelectionView) {
        this.mapSelectionView = mapSelectionView;
    }

    /**
     * Menampilkan menu utama dan menjalankan pilihan pemain sampai pemain memilih Exit.
     * Aturan (F09):
     * - 1 Start Game, 2 Start Co-op (B04), 3 Map Maker (B03), 4 How to Play, 0 Exit.
     * - Map Maker (B03) membuka editor lewat MapMakerController. Kalau tampilan Map Maker belum didaftarkan,
     *   pesan "Fitur belum tersedia" tampil di bawah menu, lalu menunggu pilihan lagi.
     * - Setelah editor ditutup, menu utama tampil lagi.
     * - Tombol lain memunculkan pesan error lalu menunggu input ulang.
     * - Setelah How to Play atau satu sesi permainan selesai, menu utama tampil lagi.
     * Kondisi gagal:
     * - Thread utama di-interrupt (misalnya karena Ctrl+C, lihat Main): dicatat ke log, engine dihentikan,
     *   lalu method selesai seperti memilih Exit (materi 13-2).
     */
    public void showMenu() {
        try {
            boolean exitChosen = false;
            while (!exitChosen) {
                audio.playMenuMusic();
                easterEggs.resetMenuBuffer();
                view.setMuted(audio.isMuted());
                view.setLeaderboard(leaderboard.getEntries());
                view.setMenuCursor(menuCursor);
                view.showMenu();
                exitChosen = handleMenuChoice();
            }
        } catch (InterruptedException e) {
            GameLogger.getInstance().error("Thread utama di-interrupt, program berhenti", e);
        }
    }

    /**
     * Membaca satu pilihan menu utama yang valid lalu menjalankannya. Mengembalikan true kalau pemain memilih Exit.
     * Mendukung tombol angka 0-6, navigasi kursor W/S atau Panah + Enter/Space, serta kode rahasia B08
     * (Konami Code dan Mode EXPLOSION) tanpa pernah memunculkan pesan error untuk tombol navigasi.
     */
    private boolean handleMenuChoice() throws InterruptedException {
        while (true) {
            InputCommand cmd = waitForCommand();
            PlayerAction choice = cmd.getAction();
            if (choice == PlayerAction.MENU_UP) {
                moveMenuCursor(-1);
                audio.playMenuSelect();
                continue;
            }
            if (choice == PlayerAction.MENU_DOWN) {
                moveMenuCursor(1);
                audio.playMenuSelect();
                continue;
            }
            if (choice == PlayerAction.MENU_LEFT || choice == PlayerAction.MENU_RIGHT) {
                continue;
            }
            if (choice == PlayerAction.MOVE_UP && cmd.getPlayerIndex() == InputCommand.PLAYER_ONE) {
                handleMenuDirectionalKey(cmd, -1);
                continue;
            }
            if (choice == PlayerAction.MOVE_DOWN && cmd.getPlayerIndex() == InputCommand.PLAYER_ONE) {
                handleMenuDirectionalKey(cmd, 1);
                continue;
            }
            if (choice == PlayerAction.MENU_CONFIRM) {
                choice = MAIN_MENU_ACTIONS[menuCursor];
            }
            switch (choice) {
                case MENU_1:
                    menuCursor = 0;
                    easterEggs.resetMenuBuffer();
                    startChosenMap(Game.SINGLE_PLAYER_COUNT);
                    return false;
                case MENU_2:
                    // Co-op lokal 2 player di satu keyboard (B04): P1 WASD, P2 IJKL.
                    menuCursor = 1;
                    easterEggs.resetMenuBuffer();
                    startChosenMap(Game.CO_OP_PLAYER_COUNT);
                    return false;
                case MENU_3:
                    menuCursor = 2;
                    easterEggs.resetMenuBuffer();
                    if (mapMakerView == null) {
                        audio.playMenuError();
                        view.showError(FEATURE_NOT_AVAILABLE);
                        break;
                    }
                    audio.playMenuSelect();
                    runMapMaker();
                    return false;
                case MENU_4:
                    menuCursor = 3;
                    easterEggs.resetMenuBuffer();
                    audio.playMenuSelect();
                    showHowToPlay();
                    return false;
                case MENU_5:
                    menuCursor = 4;
                    easterEggs.resetMenuBuffer();
                    audio.playMenuSelect();
                    showLeaderboardScreen();
                    return false;
                case MENU_6:
                    menuCursor = 5;
                    easterEggs.resetMenuBuffer();
                    audio.playMenuSelect();
                    showAchievementsScreen();
                    return false;
                case MENU_0:
                    menuCursor = 6;
                    view.setMenuCursor(menuCursor);
                    easterEggs.resetMenuBuffer();
                    audio.playMenuSelect();
                    return confirmExit();
                default:
                    handleMenuSecretCode(cmd);
                    break;
            }
        }
    }

    /**
     * Menampilkan modal konfirmasi keluar dengan fokus default di Batal (0) agar salah tekan Enter/Space
     * tidak langsung menutup game. Esc, 0, dan 1 selalu membatalkan; 2 atau konfirmasi di Keluar (1) keluar.
     */
    private boolean confirmExit() throws InterruptedException {
        int selectedIndex = EXIT_CONFIRM_CANCEL;
        view.showExitConfirm(selectedIndex);
        while (true) {
            InputCommand cmd = waitForCommand();
            PlayerAction action = cmd.getAction();
            boolean toggleOption = action == PlayerAction.MENU_LEFT
                    || action == PlayerAction.MENU_RIGHT
                    || action == PlayerAction.MENU_UP
                    || action == PlayerAction.MENU_DOWN
                    || (cmd.getPlayerIndex() == InputCommand.PLAYER_ONE
                            && (action == PlayerAction.MOVE_LEFT
                                    || action == PlayerAction.MOVE_RIGHT
                                    || action == PlayerAction.MOVE_UP
                                    || action == PlayerAction.MOVE_DOWN));
            if (toggleOption) {
                selectedIndex = (selectedIndex == EXIT_CONFIRM_CANCEL)
                        ? EXIT_CONFIRM_QUIT
                        : EXIT_CONFIRM_CANCEL;
                audio.playMenuSelect();
                view.showExitConfirm(selectedIndex);
                continue;
            }
            if (action == PlayerAction.MENU_CONFIRM) {
                audio.playMenuSelect();
                return selectedIndex == EXIT_CONFIRM_QUIT;
            }
            if (action == PlayerAction.PAUSE || action == PlayerAction.MENU_0 || action == PlayerAction.MENU_1) {
                audio.playMenuSelect();
                return false;
            }
            if (action == PlayerAction.MENU_2) {
                audio.playMenuSelect();
                return true;
            }
        }
    }

    /**
     * Menangani tombol W/S di menu utama: tetap diteruskan ke EasterEggManager agar Konami Code dan
     * EXPLOSION tetap terdeteksi 100%, sekaligus menggeser kursor menu tanpa memunculkan pesan error.
     */
    private void handleMenuDirectionalKey(InputCommand cmd, int delta) {
        EasterEggManager.CodeResult result = easterEggs.recordMenuCommand(cmd);
        moveMenuCursor(delta);
        if (result == EasterEggManager.CodeResult.RETRO_TOGGLED
                || result == EasterEggManager.CodeResult.EXPLOSION_TOGGLED) {
            applyEasterEggToggle(result);
        } else {
            audio.playMenuSelect();
        }
    }

    private void moveMenuCursor(int delta) {
        menuCursor = wrapIndex(menuCursor + delta, MAIN_MENU_ACTIONS.length);
        view.setMenuCursor(menuCursor);
    }

    /**
     * Memeriksa input non-menu terhadap kode rahasia B08 (Konami Code dan Mode EXPLOSION).
     * Selama tombol sedang membentuk awalan kode, pesan error tidak ditampilkan.
     */
    private void handleMenuSecretCode(InputCommand cmd) {
        EasterEggManager.CodeResult result = easterEggs.recordMenuCommand(cmd);
        if (result == EasterEggManager.CodeResult.RETRO_TOGGLED
                || result == EasterEggManager.CodeResult.EXPLOSION_TOGGLED) {
            applyEasterEggToggle(result);
        } else if (result == EasterEggManager.CodeResult.NONE) {
            audio.playMenuError();
            view.showError(INVALID_CHOICE);
        }
    }

    /**
     * Menerapkan perubahan visual, SFX stinger, dan transisi remix BGM saat mode Retro atau Explosion berubah.
     * Prioritas mode BGM: mode terakhir yang baru diaktifkan; jika dimatikan, mundur ke mode lain yang masih aktif.
     */
    private void applyEasterEggToggle(EasterEggManager.CodeResult result) {
        if (result == EasterEggManager.CodeResult.RETRO_TOGGLED) {
            boolean retro = easterEggs.isRetroMode();
            view.setRetroMode(retro);
            audio.playCoinSfx();
            Song.MusicMode nextMusicMode = retro
                    ? Song.MusicMode.RETRO
                    : (easterEggs.isExplosionMode() ? Song.MusicMode.EXPLOSION : Song.MusicMode.NORMAL);
            audio.setMusicMode(nextMusicMode);
            String banner = retro ? EasterEggManager.TEXT_RETRO_ON : EasterEggManager.TEXT_RETRO_OFF;
            view.showBannerText(banner, false);
        } else if (result == EasterEggManager.CodeResult.EXPLOSION_TOGGLED) {
            boolean active = easterEggs.isExplosionMode();
            audio.playExplosionModeSfx();
            Song.MusicMode nextMusicMode = active
                    ? Song.MusicMode.EXPLOSION
                    : (easterEggs.isRetroMode() ? Song.MusicMode.RETRO : Song.MusicMode.NORMAL);
            audio.setMusicMode(nextMusicMode);
            String banner = active
                    ? EasterEggManager.TEXT_EXPLOSION_MODE_ON
                    : EasterEggManager.TEXT_EXPLOSION_MODE_OFF;
            view.showBannerText(banner, active);
        }
    }

    /**
     * Memilih map (B03), lalu menjalankan game dengan playerCount player. Kalau pemain membatalkan pilihan,
     * tidak ada game yang dimulai dan menu utama tampil lagi.
     */
    private void startChosenMap(int playerCount) throws InterruptedException {
        String mapPath = chooseMapPath();
        if (mapPath != null) {
            audio.playGameStart();
            startGame(mapPath, playerCount);
        }
    }

    /**
     * Path map yang akan dimainkan. Tanpa tampilan pemilihan map, atau tanpa map custom, hasilnya
     * DEFAULT_MAP_PATH. Mengembalikan null kalau pemain memilih kembali ke menu.
     */
    private String chooseMapPath() throws InterruptedException {
        if (mapSelectionView == null) {
            return DEFAULT_MAP_PATH;
        }
        return new MapSelector(mapSelectionView, DEFAULT_MAP_PATH).select();
    }

    /**
     * Membuka editor Map Maker (B03) dengan BGM santai khusus editor sampai pemain keluar.
     */
    private void runMapMaker() throws InterruptedException {
        audio.playMapMakerMusic();
        new MapMakerController(mapMakerView).run();
    }

    /**
     * Menampilkan tujuan game, daftar kontrol, dan legenda objek, lalu kembali ke menu setelah tombol ditekan.
     */
    private void showHowToPlay() throws InterruptedException {
        view.showHowToPlay();
        waitForAction();
        audio.playMenuSelect();
    }

    /**
     * Menampilkan layar khusus Top 5 Leaderboard per map dengan navigasi kiri/kanan (A/D atau Panah)
     * untuk berpindah antara map default dan seluruh map custom, lalu Esc / Enter / Space untuk kembali.
     */
    private void showLeaderboardScreen() throws InterruptedException {
        List<String> mapKeys = new ArrayList<>();
        List<String> mapLabels = new ArrayList<>();
        mapKeys.add(Leaderboard.DEFAULT_MAP_KEY);
        mapLabels.add(MapSelector.DEFAULT_MAP_LABEL);
        List<String> customMaps = MapCatalog.listCustomMaps();
        for (String customName : customMaps) {
            mapKeys.add(customName);
            mapLabels.add(customName);
        }

        int selectedIndex = 0;
        view.setLeaderboardView(mapLabels, selectedIndex, leaderboard.getEntries(mapKeys.get(selectedIndex)));
        view.showLeaderboard();

        while (true) {
            InputCommand cmd = waitForCommand();
            PlayerAction action = cmd.getAction();
            boolean moveLeft = action == PlayerAction.MENU_LEFT
                    || (action == PlayerAction.MOVE_LEFT && cmd.getPlayerIndex() == InputCommand.PLAYER_ONE);
            boolean moveRight = action == PlayerAction.MENU_RIGHT
                    || (action == PlayerAction.MOVE_RIGHT && cmd.getPlayerIndex() == InputCommand.PLAYER_ONE);
            if (moveLeft) {
                if (mapKeys.size() > 1) {
                    selectedIndex = wrapIndex(selectedIndex - 1, mapKeys.size());
                    audio.playMenuSelect();
                    view.setLeaderboardView(mapLabels, selectedIndex,
                            leaderboard.getEntries(mapKeys.get(selectedIndex)));
                    view.showLeaderboard();
                }
            } else if (moveRight) {
                if (mapKeys.size() > 1) {
                    selectedIndex = wrapIndex(selectedIndex + 1, mapKeys.size());
                    audio.playMenuSelect();
                    view.setLeaderboardView(mapLabels, selectedIndex,
                            leaderboard.getEntries(mapKeys.get(selectedIndex)));
                    view.showLeaderboard();
                }
            } else if (action == PlayerAction.PAUSE || action == PlayerAction.MENU_CONFIRM) {
                audio.playMenuSelect();
                return;
            }
        }
    }

    /**
     * Menampilkan layar khusus koleksi Achievements beserta progres X/7, lalu kembali ke menu setelah tombol ditekan.
     */
    private void showAchievementsScreen() throws InterruptedException {
        view.setUnlockedAchievements(achievements.getAllUnlockedAchievements());
        view.showAchievements();
        waitForAction();
        audio.playMenuSelect();
    }

    /**
     * Memuat dan memvalidasi map, membuat Game, lalu menjalankan sesi permainan sampai pemain kembali ke menu.
     * Aturan (F00, F09):
     * - Map dimuat MapLoader, divalidasi MapValidator, lalu Game dibuat dan di-initialize dengan gameState PLAYING.
     * - Kalau pemain memilih "main lagi" di layar hasil, Game baru dibuat dari map yang sama dan sesi diulang.
     * Kondisi gagal:
     * - MapLoader atau MapValidator melempar InvalidMapException: pesannya ditampilkan lewat view.showError,
     *   pemain menekan tombol apa saja, lalu kembali ke menu. Game tidak dimulai.
     * - playerCount 1 untuk mode normal, 2 untuk co-op (B04). "Main lagi" memakai jumlah player yang sama.
     * Contoh:
     * - startGame("config/blue_resort.txt", 1): game Blue Resort dimulai dengan 1 player.
     * - startGame("config/blue_resort.txt", 2): co-op, P2 muncul di tile kosong terdekat dari P.
     * - startGame("config/tidak_ada.txt", 1): pesan error, lalu kembali ke menu.
     */
    public void startGame(String mapPath, int playerCount) throws InterruptedException {
        this.currentMapKey = Leaderboard.mapKeyFromPath(mapPath);
        boolean playAgain = true;
        while (playAgain) {
            Game game;
            try {
                game = createGame(mapPath, playerCount);
            } catch (InvalidMapException e) {
                GameLogger.getInstance().error("Map gagal dimuat: " + mapPath, e);
                view.showError(MAP_ERROR_PREFIX + e.getMessage() + "\n" + PRESS_ANY_KEY);
                waitForAction();
                return;
            }
            playAgain = runSession(game);
        }
    }

    private Game createGame(String mapPath, int playerCount) throws InvalidMapException {
        GameMap map = MapLoader.load(mapPath);
        new MapValidator().validate(map);
        Game game = new Game(map, playerCount);
        game.initialize();
        game.setGameState(GameState.PLAYING);
        // AudioManager, AchievementTracker, dan EasterEggManager mendengar event Game baru ini.
        // Restart memakai Game dan eventBus yang sama, jadi ketiganya tetap terdaftar setelah restart.
        game.getEventBus().subscribe(audio);
        achievements.resetRound(game);
        game.getEventBus().subscribe(achievements);
        easterEggs.resetRound(game);
        game.getEventBus().subscribe(easterEggs);
        return game;
    }

    /**
     * Menjalankan engine untuk game, lalu mengawasi gameState sampai sesi selesai.
     * Aturan (F09, kontrak no. 3):
     * - PAUSED: baca pilihan menu pause (lanjut, restart, atau kembali ke menu).
     * - WIN atau LOSE: engine dihentikan, layar hasil dengan score akhir ditampilkan, lalu pemain memilih
     *   1 main lagi atau 2 kembali ke menu.
     * - Engine selalu dihentikan (interrupt lalu join) saat method ini selesai, termasuk kalau terjadi exception.
     * - Audio (B06): setiap siklus, kondisi game dibaca AudioManager.observe di dalam lock, lalu perubahan
     *   musik dan efek bunyi dijalankan AudioManager.applyChanges di luar lock.
     * Mengembalikan true kalau pemain memilih main lagi, false kalau kembali ke menu utama.
     */
    boolean runSession(Game game) throws InterruptedException {
        engine = new GameEngine(game, view, input);
        audio.startSession();
        engine.start();
        try {
            while (true) {
                Thread.sleep(POLL_INTERVAL_MILLIS);
                GameState state = readStateAndObserve();
                if (engine.takeMuteRequest()) {
                    audio.toggleMute();
                    view.setMuted(audio.isMuted());
                }
                audio.applyChanges();
                drainAchievementToasts();
                drainEasterEggBanners();
                if (state == GameState.PAUSED && handlePauseChoice()) {
                    return false;
                }
                if (state == GameState.WIN || state == GameState.LOSE) {
                    return showResult();
                }
            }
        } finally {
            engine.stop();
            engine = null;
        }
    }

    /**
     * Membaca gameState lalu membiarkan AudioManager dan EasterEggManager mencatat kondisi game di dalam lock.
     * Keduanya tidak menyentuh sequencer atau view, jadi lock tidak tertahan lama.
     */
    private GameState readStateAndObserve() {
        synchronized (engine.getLock()) {
            Game current = engine.getGame();
            audio.observe(current);
            easterEggs.observe(current);
            return current.getGameState();
        }
    }

    /**
     * Membaca satu pilihan menu pause yang valid lalu menjalankannya. Menu pause sendiri ditampilkan oleh
     * render-loop di GameEngine. Musik berhenti selama pause dan lanjut dari posisi yang sama saat resume.
     * Mengembalikan true kalau pemain kembali ke menu utama.
     */
    private boolean handlePauseChoice() throws InterruptedException {
        synchronized (engine.getLock()) {
            achievements.checkPauseAchievement(engine.getGame());
        }
        drainAchievementToasts();
        audio.pause();
        audio.playPauseToggle(true);
        int pauseCursor = 0;
        view.setPauseCursor(pauseCursor);
        while (true) {
            PlayerAction choice = waitForAction();
            if (choice == PlayerAction.MENU_UP || choice == PlayerAction.MOVE_UP) {
                pauseCursor = wrapIndex(pauseCursor - 1, PAUSE_MENU_ACTIONS.length);
                view.setPauseCursor(pauseCursor);
                audio.playMenuSelect();
                continue;
            }
            if (choice == PlayerAction.MENU_DOWN || choice == PlayerAction.MOVE_DOWN) {
                pauseCursor = wrapIndex(pauseCursor + 1, PAUSE_MENU_ACTIONS.length);
                view.setPauseCursor(pauseCursor);
                audio.playMenuSelect();
                continue;
            }
            if (choice == PlayerAction.MENU_LEFT || choice == PlayerAction.MENU_RIGHT) {
                continue;
            }
            if (choice == PlayerAction.PAUSE) {
                choice = PlayerAction.MENU_1;
            } else if (choice == PlayerAction.MENU_CONFIRM) {
                choice = PAUSE_MENU_ACTIONS[pauseCursor];
            }
            switch (choice) {
                case MENU_1:
                    audio.playPauseToggle(false);
                    engine.resume();
                    audio.resume();
                    return false;
                case MENU_2:
                    audio.playGameStart();
                    engine.restart();
                    achievements.resetRound(engine.getGame());
                    easterEggs.resetRound(engine.getGame());
                    audio.startSession();
                    return false;
                case MENU_3:
                    audio.playMenuSelect();
                    returnToMenu();
                    return true;
                default:
                    audio.playMenuError();
                    view.showError(INVALID_CHOICE);
                    break;
            }
        }
    }

    /**
     * Mengakhiri sesi dari menu pause. Engine dihentikan oleh runSession.
     */
    private void returnToMenu() {
        synchronized (engine.getLock()) {
            engine.getGame().setGameState(GameState.MENU);
        }
    }

    /**
     * Menghentikan engine lebih dulu supaya tidak ada thread lain yang mencetak, lalu menampilkan hasil WIN
     * atau LOSE beserta score akhir. Mengembalikan true untuk 1 (main lagi) dan false untuk 2 (kembali ke menu).
     * Tombol lain memunculkan pesan error lalu menunggu input ulang.
     */
    private boolean showResult() throws InterruptedException {
        engine.stop();
        drainAchievementToasts();
        Game game = engine.getGame();
        if (game.getGameState() == GameState.WIN) {
            int remainingSeconds = (int) Math.floor(Math.max(0.0, game.getTimer()));
            if (leaderboard.qualifies(currentMapKey, game.getScore(), remainingSeconds)) {
                handleHighScoreInput(game.getScore(), remainingSeconds);
            }
        }
        Rank rank = Rank.fromResult(game.getGameState(), game.getScore());
        view.setResultSummary(
                rank,
                achievements.getRoundAchievements(),
                achievements.getEnemyPoints(),
                achievements.getBossPoints(),
                achievements.getLifeBonus(),
                achievements.getTimerBonus());
        view.setResultMessage(
                easterEggs.getResultPrimaryMessage(game),
                easterEggs.getResultDelayedMessage(game));
        int resultCursor = 0;
        view.setResultCursor(resultCursor);
        view.showGameOver(game);
        while (true) {
            PlayerAction choice = waitForAction();
            if (choice == PlayerAction.MENU_UP || choice == PlayerAction.MENU_DOWN
                    || choice == PlayerAction.MENU_LEFT || choice == PlayerAction.MENU_RIGHT
                    || choice == PlayerAction.MOVE_UP || choice == PlayerAction.MOVE_DOWN
                    || choice == PlayerAction.MOVE_LEFT || choice == PlayerAction.MOVE_RIGHT) {
                resultCursor = wrapIndex(resultCursor + 1, RESULT_MENU_ACTIONS.length);
                view.setResultCursor(resultCursor);
                audio.playMenuSelect();
                continue;
            }
            if (choice == PlayerAction.PAUSE) {
                choice = PlayerAction.MENU_2;
            } else if (choice == PlayerAction.MENU_CONFIRM) {
                choice = RESULT_MENU_ACTIONS[resultCursor];
            }
            switch (choice) {
                case MENU_1:
                    audio.playGameStart();
                    return true;
                case MENU_2:
                    audio.playMenuSelect();
                    return false;
                default:
                    audio.playMenuError();
                    view.showError(INVALID_CHOICE);
                    break;
            }
        }
    }

    /**
     * Mengosongkan antrean toast achievement dan mengirimkannya ke view (dipanggil di luar lock engine).
     */
    private void drainAchievementToasts() {
        Achievement unlocked = achievements.pollToast();
        while (unlocked != null) {
            audio.playAchievementUnlock();
            view.showAchievementToast(unlocked);
            unlocked = achievements.pollToast();
        }
    }

    /**
     * Mengosongkan antrean teks spesial Easter Egg dan mengirimkannya ke view (di luar lock engine).
     */
    private void drainEasterEggBanners() {
        EasterEggManager.BannerRequest request = easterEggs.pollBanner();
        while (request != null) {
            view.showBannerText(request.getText(), request.isBigShake());
            request = easterEggs.pollBanner();
        }
    }

    /**
     * Alur isi nama 3 huruf gaya arcade setelah WIN yang masuk Top 5 leaderboard.
     */
    private void handleHighScoreInput(int score, int remainingSeconds) throws InterruptedException {
        char[] letters = new char[HighScoreEntry.NAME_LENGTH];
        for (int i = 0; i < letters.length; i++) {
            letters[i] = FIRST_LETTER;
        }
        int cursor = 0;
        view.showNameInput(score, remainingSeconds, letters, cursor);

        boolean confirmed = false;
        while (!confirmed) {
            PlayerAction action = waitForAction();
            switch (action) {
                case MOVE_UP:
                case MENU_UP:
                    letters[cursor] = shiftLetter(letters[cursor], 1);
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case MOVE_DOWN:
                case MENU_DOWN:
                    letters[cursor] = shiftLetter(letters[cursor], -1);
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case MOVE_LEFT:
                case MENU_LEFT:
                    cursor = (cursor + HighScoreEntry.NAME_LENGTH - 1) % HighScoreEntry.NAME_LENGTH;
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case MOVE_RIGHT:
                case MENU_RIGHT:
                    cursor = (cursor + 1) % HighScoreEntry.NAME_LENGTH;
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case PLACE_BOMB:
                case MENU_CONFIRM:
                    audio.playNameConfirm();
                    confirmed = true;
                    break;
                default:
                    break;
            }
        }

        try {
            leaderboard.addEntry(currentMapKey, new HighScoreEntry(new String(letters), score, remainingSeconds));
            view.setLeaderboard(leaderboard.getEntries(currentMapKey));
        } catch (HighScoreException e) {
            GameLogger.getInstance().error("Leaderboard gagal disimpan", e);
        }
    }

    private char shiftLetter(char current, int delta) {
        int offset = (current - FIRST_LETTER + delta + ALPHABET_SIZE) % ALPHABET_SIZE;
        return (char) (FIRST_LETTER + offset);
    }

    /**
     * Menunggu sampai ada tombol yang ditekan, lalu mengembalikan aksinya.
     */
    private PlayerAction waitForAction() throws InterruptedException {
        return waitForCommand().getAction();
    }

    private static int wrapIndex(int index, int count) {
        return ((index % count) + count) % count;
    }

    /**
     * Menunggu sampai ada tombol yang ditekan, lalu mengembalikan InputCommand lengkap (termasuk indeks player).
     * Tombol yang tidak dikenal menghasilkan PlayerAction.NONE. Tombol M langsung menyalakan atau mematikan
     * suara (B06) lalu tetap menunggu tombol berikutnya, jadi M bisa dipakai di semua menu.
     * Memanggil audio.applyChanges() di tiap siklus agar transisi fade BGM tetap berjalan mulus di menu.
     */
    private InputCommand waitForCommand() throws InterruptedException {
        while (true) {
            audio.applyChanges();
            InputCommand cmd = input.nextAction();
            if (cmd == null) {
                Thread.sleep(POLL_INTERVAL_MILLIS);
            } else if (cmd.getAction() == PlayerAction.TOGGLE_MUTE) {
                audio.toggleMute();
                view.setMuted(audio.isMuted());
            } else {
                return cmd;
            }
        }
    }
}