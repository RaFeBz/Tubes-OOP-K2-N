package nangorblast.controller;

import nangorblast.audio.AudioManager;
import nangorblast.core.Game;
import nangorblast.core.GameLogger;
import nangorblast.core.GameState;
import nangorblast.exception.InvalidMapException;
import nangorblast.input.InputCommand;
import nangorblast.input.InputHandler;
import nangorblast.input.PlayerAction;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
import nangorblast.map.MapValidator;
import nangorblast.view.GameView;
import nangorblast.view.MapMakerView;

/**
 * Controller di MVC: mengatur alur menu utama, How to Play, mulai game, menu pause, dan layar hasil (F09).
 * Berjalan di thread utama. Selama game berjalan, thread utama hanya mengawasi gameState, sedangkan
 * permainannya dijalankan keempat thread GameEngine.
 */
public class GameController {

    public static final String DEFAULT_MAP_PATH = "config/blue_resort.txt";
    // Jeda thread utama saat menunggu tombol atau mengawasi gameState (milidetik).
    public static final long POLL_INTERVAL_MILLIS = GameEngine.LOOP_INTERVAL_MILLIS;
    public static final String INVALID_CHOICE = "Pilihan tidak valid. Tekan salah satu nomor pilihan di layar.";
    public static final String FEATURE_NOT_AVAILABLE = "Fitur belum tersedia.";
    public static final String MAP_ERROR_PREFIX = "Map tidak bisa dimuat: ";
    public static final String PRESS_ANY_KEY = "Tekan tombol apa saja untuk kembali ke menu.";

    private final GameView view;
    private final InputHandler input;
    // Musik dan efek bunyi (B06). Semua pemanggilan dari class ini terjadi di thread utama.
    private final AudioManager audio;
    // Tampilan Map Maker (B03). null berarti Map Maker belum tersedia, lihat setMapMakerView.
    private MapMakerView mapMakerView;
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
        this.engine = null;
        this.mapMakerView = null;
    }

    /**
     * Mendaftarkan tampilan Map Maker (B03), misalnya CliView yang juga mengimplementasikan MapMakerView.
     * Selama belum didaftarkan (atau null), menu 3 menampilkan "Fitur belum tersedia".
     */
    public void setMapMakerView(MapMakerView mapMakerView) {
        this.mapMakerView = mapMakerView;
    }

    /**
     * Menampilkan menu utama dan menjalankan pilihan pemain sampai pemain memilih Exit.
     * Aturan (F09):
     * - 1 Start Game, 2 Start Co-op (B04), 3 Map Maker (B03), 4 How to Play, 0 Exit.
     * - Co-op belum ada: pesan "Fitur belum tersedia" tampil di bawah menu, lalu menunggu pilihan lagi.
     * - Map Maker (B03) membuka editor lewat MapMakerController. Kalau tampilan Map Maker belum didaftarkan,
     *   pesannya sama seperti Co-op. Setelah editor ditutup, menu utama tampil lagi.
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
            PlayerAction choice = waitForAction();
            switch (choice) {
                case MENU_1:
                    startGame(DEFAULT_MAP_PATH);
                    return false;
                case MENU_2:
                    view.showError(FEATURE_NOT_AVAILABLE);
                    break;
                case MENU_3:
                    if (mapMakerView == null) {
                        view.showError(FEATURE_NOT_AVAILABLE);
                        break;
                    }
                    runMapMaker();
                    return false;
                case MENU_4:
                    showHowToPlay();
                    return false;
                case MENU_0:
                    return true;
                default:
                    view.showError(INVALID_CHOICE);
                    break;
            }
        }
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
        view.showHowToPlay();
        waitForAction();
    }

    /**
     * Memuat dan memvalidasi map, membuat Game, lalu menjalankan sesi permainan sampai pemain kembali ke menu.
     * Aturan (F00, F09):
     * - Map dimuat MapLoader, divalidasi MapValidator, lalu Game dibuat dan di-initialize dengan gameState PLAYING.
     * - Kalau pemain memilih "main lagi" di layar hasil, Game baru dibuat dari map yang sama dan sesi diulang.
     * Kondisi gagal:
     * - MapLoader atau MapValidator melempar InvalidMapException: pesannya ditampilkan lewat view.showError,
     *   pemain menekan tombol apa saja, lalu kembali ke menu. Game tidak dimulai.
     * Contoh:
     * - startGame("config/blue_resort.txt"): game Blue Resort dimulai.
     * - startGame("config/tidak_ada.txt"): pesan error, lalu kembali ke menu.
     */
    public void startGame(String mapPath) throws InterruptedException {
        boolean playAgain = true;
        while (playAgain) {
            Game game;
            try {
                game = createGame(mapPath);
            } catch (InvalidMapException e) {
                GameLogger.getInstance().error("Map gagal dimuat: " + mapPath, e);
                view.showError(MAP_ERROR_PREFIX + e.getMessage() + "\n" + PRESS_ANY_KEY);
                waitForAction();
                return;
            }
            playAgain = runSession(game);
        }
    }

    private Game createGame(String mapPath) throws InvalidMapException {
        GameMap map = MapLoader.load(mapPath);
        new MapValidator().validate(map);
        Game game = new Game(map, Game.SINGLE_PLAYER_COUNT);
        game.initialize();
        game.setGameState(GameState.PLAYING);
        // AudioManager mendengar event Game baru ini (B06). Restart memakai Game dan eventBus yang sama,
        // jadi AudioManager tetap terdaftar setelah restart.
        game.getEventBus().subscribe(audio);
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
                GameState state = readStateAndObserveAudio();
                if (engine.takeMuteRequest()) {
                    audio.toggleMute();
                }
                audio.applyChanges();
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
     * Membaca gameState dan membiarkan AudioManager mencatat kondisi game, keduanya di dalam lock.
     * AudioManager.observe tidak menyentuh sequencer, jadi lock tidak tertahan lama.
     */
    private GameState readStateAndObserveAudio() {
        synchronized (engine.getLock()) {
            audio.observe(engine.getGame());
            return engine.getGame().getGameState();
        }
    }

    /**
     * Membaca satu pilihan menu pause yang valid lalu menjalankannya. Menu pause sendiri ditampilkan oleh
     * render-loop di GameEngine. Musik berhenti selama pause dan lanjut dari posisi yang sama saat resume.
     * Mengembalikan true kalau pemain kembali ke menu utama.
     */
    private boolean handlePauseChoice() throws InterruptedException {
        audio.pause();
        while (true) {
            PlayerAction choice = waitForAction();
            switch (choice) {
                case MENU_1:
                    engine.resume();
                    audio.resume();
                    return false;
                case MENU_2:
                    engine.restart();
                    audio.startSession();
                    return false;
                case MENU_3:
                    returnToMenu();
                    return true;
                default:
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
        view.showGameOver(engine.getGame());
        while (true) {
            PlayerAction choice = waitForAction();
            switch (choice) {
                case MENU_1:
                    return true;
                case MENU_2:
                    return false;
                default:
                    view.showError(INVALID_CHOICE);
                    break;
            }
        }
    }

    /**
     * Menunggu sampai ada tombol yang ditekan, lalu mengembalikan aksinya.
     * Tombol yang tidak dikenal menghasilkan PlayerAction.NONE. Tombol M langsung menyalakan atau mematikan
     * suara (B06) lalu tetap menunggu tombol berikutnya, jadi M bisa dipakai di semua menu.
     */
    private PlayerAction waitForAction() throws InterruptedException {
        while (true) {
            InputCommand cmd = input.nextAction();
            if (cmd == null) {
                Thread.sleep(POLL_INTERVAL_MILLIS);
            } else if (cmd.getAction() == PlayerAction.TOGGLE_MUTE) {
                audio.toggleMute();
            } else {
                return cmd.getAction();
            }
        }
    }
}