package nangorblast.controller;

import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.GameLogger;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.entity.Player;
import nangorblast.input.InputCommand;
import nangorblast.input.InputHandler;
import nangorblast.input.PlayerAction;
import nangorblast.input.RepeatableInput;
import nangorblast.input.SwingInputHandler;
import nangorblast.view.GameView;

/**
 * Menjalankan 4 thread game (input, enemy, bomb dan map, render) yang berbagi satu objek lock (kontrak no. 3).
 * GameEngine tidak berisi aturan game. Setiap loop hanya memanggil method Game di dalam synchronized (lock).
 */
public class GameEngine {

    public static final String INPUT_THREAD_NAME = "input-loop";
    public static final String ENEMY_THREAD_NAME = "enemy-loop";
    public static final String BOMB_MAP_THREAD_NAME = "bomb-map-loop";
    public static final String RENDER_THREAD_NAME = "render-loop";
    // Jeda tidur setiap loop dalam milidetik (sekitar 20 siklus per detik).
    public static final long LOOP_INTERVAL_MILLIS = 50;
    // Jeda render-loop sekitar 40 FPS agar perpindahan posisi player segera terlihat di layar.
    public static final long RENDER_INTERVAL_MILLIS = 25;
    // Jeda khusus input-loop, lebih pendek supaya tombol terasa responsif.
    public static final long INPUT_INTERVAL_MILLIS = 10;
    public static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final Game game;
    private final GameView view;
    private final InputHandler input;
    // Satu-satunya objek lock bersama untuk semua perubahan state game (pola MsLunch, materi 13-3).
    private final Object lock = new Object();
    private boolean running;
    // Menu pause cukup ditampilkan sekali per pause. Direset saat permainan berjalan lagi. Diakses di dalam lock.
    private boolean pauseMenuShown;
    // Tombol M ditekan saat main dan belum diambil GameController (B06). Diakses di dalam lock.
    private boolean muteRequested;
    private Thread inputLoop;
    private Thread enemyLoop;
    private Thread bombMapLoop;
    private Thread renderLoop;

    public GameEngine(Game game, GameView view, InputHandler input) {
        this.game = game;
        this.view = view;
        this.input = input;
        this.running = false;
        this.pauseMenuShown = false;
        this.muteRequested = false;
    }

    /**
     * Membuat dan menjalankan keempat thread.
     * Aturan (kontrak no. 3):
     * - Setiap thread dibuat dengan new Thread(new XxxLoop(), NAMA_THREAD), lalu start().
     * - Nama thread memakai konstanta INPUT_THREAD_NAME, ENEMY_THREAD_NAME, BOMB_MAP_THREAD_NAME, RENDER_THREAD_NAME.
     * Kondisi gagal:
     * - Engine sudah berjalan: tidak melakukan apa-apa.
     * Contoh:
     * - Setelah start(), ada 4 thread hidup bernama input-loop, enemy-loop, bomb-map-loop, dan render-loop.
     */
    public void start() {
        if (running) {
            return;
        }
        inputLoop = new Thread(new InputLoop(), INPUT_THREAD_NAME);
        enemyLoop = new Thread(new EnemyLoop(), ENEMY_THREAD_NAME);
        bombMapLoop = new Thread(new BombMapLoop(), BOMB_MAP_THREAD_NAME);
        renderLoop = new Thread(new RenderLoop(), RENDER_THREAD_NAME);
        inputLoop.start();
        enemyLoop.start();
        bombMapLoop.start();
        renderLoop.start();
        running = true;
        GameLogger.getInstance().info("Engine mulai: 4 thread berjalan");
    }

    /**
     * Menghentikan keempat thread dan menunggu sampai semuanya selesai.
     * Aturan (kontrak no. 3, materi 13-2):
     * - Panggil interrupt() ke setiap thread, lalu join() ke setiap thread. Jangan memakai Thread.stop().
     * - join() tidak boleh dipanggil di dalam synchronized (lock), supaya tidak deadlock.
     * - join() bisa melempar InterruptedException. Tangkap, panggil Thread.currentThread().interrupt() supaya status
     *   interrupt tidak hilang, lalu keluar dari method. Jangan dibiarkan dengan catch kosong.
     * Kondisi gagal:
     * - Engine belum berjalan: tidak melakukan apa-apa.
     * Contoh:
     * - Kembali ke menu: stop() dipanggil, keempat thread berakhir, lalu menu ditampilkan.
     */
    public void stop() {
        if (!running) {
            return;
        }
        inputLoop.interrupt();
        enemyLoop.interrupt();
        bombMapLoop.interrupt();
        renderLoop.interrupt();
        running = false;
        try {
            inputLoop.join();
            enemyLoop.join();
            bombMapLoop.join();
            renderLoop.join();
            GameLogger.getInstance().info("Engine berhenti: 4 thread selesai");
        } catch (InterruptedException e) {
            // Thread pemanggil diminta berhenti saat menunggu. Status interrupt dikembalikan supaya tidak hilang.
            Thread.currentThread().interrupt();
            GameLogger.getInstance().error("Menunggu thread engine terhenti oleh interrupt", e);
        }
    }

    /**
     * Menghentikan sementara permainan tanpa mematikan thread.
     * Aturan (F09, kontrak no. 3):
     * - Di dalam synchronized (lock), ubah gameState menjadi PAUSED. Semua loop tetap hidup tapi melewati update,
     *   sehingga timer, fuse, enemy, dan mekanisme map ikut berhenti.
     * Kondisi gagal:
     * - gameState bukan PLAYING: tidak melakukan apa-apa.
     * Contoh:
     * - Timer 120.0 saat pause, 10 detik kemudian resume: timer masih 120.0.
     */
    public void pause() {
        synchronized (lock) {
            if (game.getGameState() == GameState.PLAYING) {
                game.setGameState(GameState.PAUSED);
            }
        }
    }

    /**
     * Melanjutkan permainan dari PAUSED.
     * Aturan (F09):
     * - Di dalam synchronized (lock), ubah gameState kembali menjadi PLAYING. Kondisi sama persis seperti sebelum pause.
     * Kondisi gagal:
     * - gameState bukan PAUSED: tidak melakukan apa-apa.
     * Contoh:
     * - Bomb dengan sisa fuse 1.0 saat pause: setelah resume, sisa fuse tetap 1.0.
     */
    public void resume() {
        synchronized (lock) {
            if (game.getGameState() == GameState.PAUSED) {
                game.setGameState(GameState.PLAYING);
                pauseMenuShown = false;
            }
        }
    }

    /**
     * Mengulang permainan dari awal tanpa mematikan thread (pilihan restart di menu pause).
     * Aturan (F09):
     * - Di dalam synchronized (lock), panggil game.restart() lalu ubah gameState menjadi PLAYING.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Restart saat timer 120.0: setelah Game.restart selesai diisi, timer kembali 300.0 dan game berjalan lagi.
     */
    public void restart() {
        synchronized (lock) {
            game.restart();
            game.setGameState(GameState.PLAYING);
            pauseMenuShown = false;
        }
    }

    public Game getGame() {
        return game;
    }

    /**
     * Objek lock bersama. Class lain yang mengubah state game di luar keempat loop (misalnya GameController saat
     * pause atau restart) wajib memakai synchronized (getLock()).
     */
    public Object getLock() {
        return lock;
    }

    public boolean isRunning() {
        return running;
    }

    /**
     * Mengembalikan true kalau tombol M ditekan sejak pemanggilan sebelumnya, lalu mereset permintaannya.
     * Engine tidak mengenal audio. GameController yang mengambil permintaan ini dan mematikan suara (B06).
     */
    public boolean takeMuteRequest() {
        synchronized (lock) {
            boolean requested = muteRequested;
            muteRequested = false;
            return requested;
        }
    }

    /**
     * Tidur satu siklus di luar lock. Mengembalikan false kalau thread di-interrupt, yang artinya loop harus berakhir.
     */
    private boolean sleepOneTick(long intervalMillis) {
        try {
            Thread.sleep(intervalMillis);
            return true;
        } catch (InterruptedException e) {
            // Interrupt dari stop() adalah sinyal berhenti (materi 13-2), jadi loop diakhiri.
            return false;
        }
    }

    /**
     * Selisih waktu dalam detik antara dua hasil System.nanoTime().
     */
    private double secondsBetween(long startNanos, long endNanos) {
        return (endNanos - startNanos) / NANOS_PER_SECOND;
    }

    /**
     * Loop input: membaca tombol, lalu menjalankan perintahnya di dalam lock.
     * Aturan (kontrak no. 3 dan 15):
     * - Ulangi selama thread belum di-interrupt.
     * - Tombol hanya dibaca saat gameState PLAYING. Saat PAUSED, WIN, atau LOSE, tombol dibaca GameController
     *   (menu pause dan layar hasil), jadi dua thread tidak berebut tombol yang sama.
     * - Baca input.nextAction() di luar lock, karena membaca tombol bisa menunggu.
     * - PAUSE memanggil pause() milik engine (F09). NONE tidak diteruskan. Aksi lain dijalankan lewat
     *   game.handleCommand(cmd) di dalam synchronized (lock).
     * - Thread.sleep(INPUT_INTERVAL_MILLIS) di luar lock. InterruptedException berarti loop berakhir.
     * Kondisi gagal:
     * - nextAction() mengembalikan null: tidak ada yang dijalankan di siklus itu.
     * - Semua tombol yang sudah tersedia diproses dalam satu siklus, supaya tombol yang ditahan tidak menumpuk.
     *   Pembacaan berhenti begitu gameState bukan PLAYING lagi (misalnya setelah PAUSE).
     * Contoh:
     * - Pemain menekan D: InputCommand(0, MOVE_RIGHT) diteruskan ke game.handleCommand.
     */
    private class InputLoop implements Runnable {

        @Override
        public void run() {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    boolean playing = isPlaying();
                    setRepeat(playing);
                    if (playing) {
                        processPendingInput();
                    }
                    if (!sleepOneTick(INPUT_INTERVAL_MILLIS)) {
                        return;
                    }
                }
            } finally {
                setRepeat(false);
            }
        }

        /**
         * Menyalakan pengulangan tombol yang ditahan hanya saat PLAYING, dan hanya kalau input mendukungnya (GUI).
         */
        private void setRepeat(boolean enabled) {
            if (input instanceof RepeatableInput) {
                ((RepeatableInput) input).setRepeatEnabled(enabled);
            }
        }

        /**
         * Menjalankan semua tombol yang sudah tersedia, sampai habis atau sampai gameState bukan PLAYING.
         */
        private void processPendingInput() {
            InputCommand cmd = input.nextAction();
            while (cmd != null) {
                if (!executeCommand(cmd)) {
                    return;
                }
                cmd = input.nextAction();
            }
        }

        /**
         * Menjalankan satu perintah. Mengembalikan true kalau gameState masih PLAYING sesudahnya.
         * PAUSE adalah bagian alur game (F09), jadi ditangani engine sendiri. TOGGLE_MUTE hanya dicatat
         * untuk GameController (B06). NONE (tombol tidak dikenal) diabaikan. Aksi lain diteruskan ke game.handleCommand.
         */
        private boolean executeCommand(InputCommand cmd) {
            PlayerAction action = cmd.getAction();
            if (action == PlayerAction.PAUSE) {
                pause();
                return false;
            }
            if (action == PlayerAction.NONE) {
                return true;
            }
            boolean moveAction = isMoveAction(action);
            boolean moved = false;
            boolean stillPlaying;
            synchronized (lock) {
                if (action == PlayerAction.TOGGLE_MUTE) {
                    muteRequested = !muteRequested;
                    return game.getGameState() == GameState.PLAYING;
                }
                Position before = moveAction ? getPlayerPosition(cmd.getPlayerIndex()) : null;
                game.handleCommand(cmd);
                if (before != null) {
                    Position after = getPlayerPosition(cmd.getPlayerIndex());
                    moved = after != null && !before.equals(after);
                }
                stillPlaying = game.getGameState() == GameState.PLAYING;
            }
            if (moveAction && moved && input instanceof SwingInputHandler) {
                ((SwingInputHandler) input).notifyMoveExecuted(cmd.getPlayerIndex(), action, true);
            }
            return stillPlaying;
        }

        private boolean isMoveAction(PlayerAction action) {
            return action == PlayerAction.MOVE_UP || action == PlayerAction.MOVE_DOWN
                    || action == PlayerAction.MOVE_LEFT || action == PlayerAction.MOVE_RIGHT;
        }

        private Position getPlayerPosition(int playerIndex) {
            List<Player> players = game.getPlayers();
            if (players == null || playerIndex < 0 || playerIndex >= players.size()) {
                return null;
            }
            Player player = players.get(playerIndex);
            return player != null ? player.getPosition() : null;
        }
    }

    private boolean isPlaying() {
        synchronized (lock) {
            return game.getGameState() == GameState.PLAYING;
        }
    }

    /**
     * Loop enemy: menggerakkan Normal Enemy dan menjalankan pola boss.
     * Aturan (kontrak no. 3 dan 15):
     * - Ulangi selama thread belum di-interrupt.
     * - Hitung dt (detik) dari selisih waktu sejak siklus sebelumnya.
     * - Di dalam synchronized (lock), panggil game.updateEnemies(dt), tapi hanya kalau gameState PLAYING.
     *   Waktu tetap dihitung saat PAUSED, supaya setelah resume dt tidak melonjak.
     * - Thread.sleep(LOOP_INTERVAL_MILLIS) di luar lock. InterruptedException berarti loop berakhir.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Saat PLAYING, Normal Enemy melangkah setiap 0,5 detik sesuai NormalEnemy.SPEED.
     */
    private class EnemyLoop implements Runnable {

        @Override
        public void run() {
            long last = System.nanoTime();
            while (!Thread.currentThread().isInterrupted()) {
                if (!sleepOneTick(LOOP_INTERVAL_MILLIS)) {
                    return;
                }
                long now = System.nanoTime();
                double dt = secondsBetween(last, now);
                last = now;
                synchronized (lock) {
                    if (game.getGameState() == GameState.PLAYING) {
                        game.updateEnemies(dt);
                    }
                }
            }
        }
    }

    /**
     * Loop bomb dan map: fuse, explosion, Gate, timer, dan pengecekan WIN/LOSE.
     * Aturan (kontrak no. 3 dan 15):
     * - Ulangi selama thread belum di-interrupt.
     * - Hitung dt (detik) dari selisih waktu sejak siklus sebelumnya.
     * - Di dalam synchronized (lock), panggil game.updateBombsAndMap(dt), tapi hanya kalau gameState PLAYING.
     * - Thread.sleep(LOOP_INTERVAL_MILLIS) di luar lock. InterruptedException berarti loop berakhir.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - NormalBomb meledak sekitar 3 detik setelah dipasang.
     */
    private class BombMapLoop implements Runnable {

        @Override
        public void run() {
            long last = System.nanoTime();
            while (!Thread.currentThread().isInterrupted()) {
                if (!sleepOneTick(LOOP_INTERVAL_MILLIS)) {
                    return;
                }
                long now = System.nanoTime();
                double dt = secondsBetween(last, now);
                last = now;
                synchronized (lock) {
                    if (game.getGameState() == GameState.PLAYING) {
                        game.updateBombsAndMap(dt);
                    }
                }
            }
        }
    }

    /**
     * Loop render: menampilkan map dan HUD, serta menu pause.
     * Aturan (kontrak no. 3, F09):
     * - Ulangi selama thread belum di-interrupt.
     * - Di dalam synchronized (lock): baca gameState dan frame = view.buildFrame(game).
     * - Di luar lock: view.showFrame(frame). Mencetak bisa lambat, jadi tidak boleh menahan lock.
     * - Saat PLAYING, frame ditampilkan setiap siklus.
     * - Saat PAUSED, frame terakhir dan view.showPauseMenu() ditampilkan sekali saja, supaya menu pause tidak
     *   tertimpa frame berikutnya. Menu pause dicetak thread ini (bukan GameController) karena selama engine
     *   hidup hanya thread ini yang mencetak, jadi urutan cetaknya pasti.
     * - Saat WIN atau LOSE, tidak mencetak apa pun. GameController menghentikan engine lalu menampilkan hasil.
     * - Thread.sleep(LOOP_INTERVAL_MILLIS) di luar lock. InterruptedException berarti loop berakhir.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Sekitar 20 kali per detik, map dan HUD (nyawa, score, timer, jenis bomb) digambar ulang.
     */
    private class RenderLoop implements Runnable {

        @Override
        public void run() {
            while (!Thread.currentThread().isInterrupted()) {
                String frame;
                boolean playing;
                boolean showPauseMenu = false;
                synchronized (lock) {
                    frame = view.buildFrame(game);
                    playing = game.getGameState() == GameState.PLAYING;
                    if (game.getGameState() == GameState.PAUSED && !pauseMenuShown) {
                        pauseMenuShown = true;
                        showPauseMenu = true;
                    }
                }
                if (playing || showPauseMenu) {
                    view.showFrame(frame);
                }
                if (showPauseMenu) {
                    view.showPauseMenu();
                }
                if (!sleepOneTick(RENDER_INTERVAL_MILLIS)) {
                    return;
                }
            }
        }
    }
}
