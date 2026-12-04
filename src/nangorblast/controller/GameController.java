package nangorblast.controller;

import nangorblast.audio.AudioManager;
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
                view.setLeaderboard(leaderboard.getEntries());
                view.showMenu();
                exitChosen = handleMenuChoice();
            }
        } catch (InterruptedException e) {
            GameLogger.getInstance().error("Thread utama di-interrupt, program berhenti", e);
        }
    }

    /**
     * Membaca satu pilihan menu utama yang valid lalu menjalankannya. Mengembalikan true kalau pemain memilih Exit.
     */
    private boolean handleMenuChoice() throws InterruptedException {
        while (true) {
            InputCommand cmd = waitForCommand();
            PlayerAction choice = cmd.getAction();
            switch (choice) {
                case MENU_1:
                    easterEggs.resetMenuBuffer();
                    startChosenMap(Game.SINGLE_PLAYER_COUNT);
                    return false;
                case MENU_2:
                    // Co-op lokal 2 player di satu keyboard (B04): P1 WASD, P2 IJKL.
                    easterEggs.resetMenuBuffer();
                    startChosenMap(Game.CO_OP_PLAYER_COUNT);
                    return false;
                case MENU_3:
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
                    easterEggs.resetMenuBuffer();
                    audio.playMenuSelect();
                    showHowToPlay();
                    return false;
                case MENU_0:
                    easterEggs.resetMenuBuffer();
                    audio.playMenuSelect();
                    return true;
                default:
                    handleMenuSecretCode(cmd);
                    break;
            }
        }
    }

    /**
     * Memeriksa input non-menu terhadap kode rahasia B08 (Konami Code dan Mode EXPLOSION).
     * Selama tombol sedang membentuk awalan kode, pesan error tidak ditampilkan.
     */
    private void handleMenuSecretCode(InputCommand cmd) {
        EasterEggManager.CodeResult result = easterEggs.recordMenuCommand(cmd);
        if (result == EasterEggManager.CodeResult.RETRO_TOGGLED) {
            boolean retro = easterEggs.isRetroMode();
            view.setRetroMode(retro);
            audio.playCoinSfx();
            String banner = retro ? EasterEggManager.TEXT_RETRO_ON : EasterEggManager.TEXT_RETRO_OFF;
            view.showBannerText(banner, false);
        } else if (result == EasterEggManager.CodeResult.EXPLOSION_TOGGLED) {
            boolean active = easterEggs.isExplosionMode();
            audio.playExplosionModeSfx();
            String banner = active
                    ? EasterEggManager.TEXT_EXPLOSION_MODE_ON
                    : EasterEggManager.TEXT_EXPLOSION_MODE_OFF;
            view.showBannerText(banner, active);
        } else if (result == EasterEggManager.CodeResult.NONE) {
            audio.playMenuError();
            view.showError(INVALID_CHOICE);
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
     * Membuka editor Map Maker (B03) sampai pemain keluar dari editor.
     */
    private void runMapMaker() throws InterruptedException {
        new MapMakerController(mapMakerView).run();
    }

    /**
     * Menampilkan tujuan game dan daftar kontrol, lalu kembali ke menu setelah tombol apa saja ditekan.
     */
    private void showHowToPlay() throws InterruptedException {
        view.setUnlockedAchievements(achievements.getAllUnlockedAchievements());
        view.showHowToPlay();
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
        while (true) {
            PlayerAction choice = waitForAction();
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
            if (leaderboard.qualifies(game.getScore(), remainingSeconds)) {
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
        view.showGameOver(game);
        while (true) {
            PlayerAction choice = waitForAction();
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
                    letters[cursor] = shiftLetter(letters[cursor], 1);
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case MOVE_DOWN:
                    letters[cursor] = shiftLetter(letters[cursor], -1);
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case MOVE_LEFT:
                    cursor = (cursor + HighScoreEntry.NAME_LENGTH - 1) % HighScoreEntry.NAME_LENGTH;
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case MOVE_RIGHT:
                    cursor = (cursor + 1) % HighScoreEntry.NAME_LENGTH;
                    audio.playMenuSelect();
                    view.showNameInput(score, remainingSeconds, letters, cursor);
                    break;
                case PLACE_BOMB:
                    audio.playNameConfirm();
                    confirmed = true;
                    break;
                default:
                    break;
            }
        }

        try {
            leaderboard.addEntry(new HighScoreEntry(new String(letters), score, remainingSeconds));
            view.setLeaderboard(leaderboard.getEntries());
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

    /**
     * Menunggu sampai ada tombol yang ditekan, lalu mengembalikan InputCommand lengkap (termasuk indeks player).
     * Tombol yang tidak dikenal menghasilkan PlayerAction.NONE. Tombol M langsung menyalakan atau mematikan
     * suara (B06) lalu tetap menunggu tombol berikutnya, jadi M bisa dipakai di semua menu.
     */
    private InputCommand waitForCommand() throws InterruptedException {
        while (true) {
            InputCommand cmd = input.nextAction();
            if (cmd == null) {
                Thread.sleep(POLL_INTERVAL_MILLIS);
            } else if (cmd.getAction() == PlayerAction.TOGGLE_MUTE) {
                audio.toggleMute();
            } else {
                return cmd;
            }
        }
    }
}