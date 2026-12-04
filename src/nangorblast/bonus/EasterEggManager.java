package nangorblast.bonus;

import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;

import nangorblast.bomb.Explosion;
import nangorblast.bomb.PumpedBomb;
import nangorblast.core.Game;
import nangorblast.core.GameLogger;
import nangorblast.core.GameState;
import nangorblast.core.Position;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.entity.Player;
import nangorblast.event.GameEvent;
import nangorblast.event.GameEventListener;
import nangorblast.input.InputCommand;
import nangorblast.input.PlayerAction;

/**
 * Mengelola seluruh fitur Easter Egg (B08, BONUS_DESIGN bagian 6):
 * deteksi kode rahasia di menu utama (Konami Code untuk mode retro, dan mode EXPLOSION),
 * 10 tips acak, teks spesial momen permainan, kalimat penutup layar hasil, serta daftar kredit tim.
 */
public class EasterEggManager implements GameEventListener {

    public static final String TEXT_RETRO_ON = "RETRO MODE";
    public static final String TEXT_RETRO_OFF = "RETRO MODE OFF";
    public static final String TEXT_EXPLOSION_MODE_ON = "EXPLOSION MODE!";
    public static final String TEXT_EXPLOSION_MODE_OFF = "EXPLOSION MODE OFF";
    public static final String TEXT_EXPLOSION = "EXPLOSION!";
    public static final String TEXT_BOSS_ENTER = "A wild LEVIATHAN appeared!";
    public static final String TEXT_BOSS_PHASE_TWO = "Kekuatannya... OVER 4?!";
    public static final String TEXT_BOSS_DEFEATED = "LEVIATHAN fainted!";
    public static final String TEXT_LOSE_SELF_BOMB = "Omae wa mou shindeiru.";
    public static final String TEXT_LOSE_SELF_BOMB_DELAYED = "NANI?!";
    public static final String TEXT_LOSE_TIMEOUT = "Waktu habis. Za Warudo nggak berlaku di sini.";
    public static final String TEXT_LOSE_DEFAULT = "Coba lagi, Deeper!";
    public static final String TEXT_WIN_ONE_LIFE = "PLUS ULTRA!";
    public static final String TEXT_WIN_DEFAULT = "Mission complete, Deeper!";
    public static final String CREDITS_CLOSING = "Terima kasih sudah main!";

    public static final int PLUS_ULTRA_LIVES = 1;
    public static final int BOSS_PHASE_TWO = 2;

    private static final String[] CREDIT_MEMBERS = {
        "Murtaza Ahsan (18225004)",
        "Rafi Febrian (18225034)",
        "Rashid May (18222014)",
        "Rafa Muhammad Nazfi (18225044)"
    };

    private static final String[] TIPS = {
        "Leviathan cuma bisa dilukai habis Tail Splash atau Tsunami. Sabar, kayak nunggu One Piece tamat.",
        "Air bikin jalan setengah kecepatan. Bukan salah koneksi.",
        "Ada mantra rahasia di menu. Petunjuk: penyihir yang cuma bisa satu jurus.",
        "Remote Detonator ada di salah satu peti dekat pintu keluar.",
        "Injak kerang buat buka gerbang bambu. Injak lagi buat nutup.",
        "Kerja keras ngalahin bakat. Tapi bom yang tepat waktu ngalahin dua-duanya.",
        "Jangan diam di atas bom sendiri. Itu bukan strategi, itu takdir.",
        "Gotta bomb 'em all!",
        "Kode lama dari era konsol 8-bit masih berlaku di sini. Atas, atas, bawah, bawah...",
        "Nangor lagi hujan? Leviathan sih seneng."
    };

    // Konami Code versi WASD: W W S S A D A D B E (10 command P1).
    private static final InputCommand[] KONAMI_CODE = {
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_UP),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_UP),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_DOWN),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_DOWN),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_LEFT),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_RIGHT),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_LEFT),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_RIGHT),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.PLACE_BOMB),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.SELECT_PUMPED)
    };

    // Mantra EXPLOSION: E X P L O S I O N (9 command sesuai pemetaan tombol P1/P2).
    private static final InputCommand[] EXPLOSION_CODE = {
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.SELECT_PUMPED),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.PAUSE),
        new InputCommand(InputCommand.PLAYER_TWO, PlayerAction.DETONATE),
        new InputCommand(InputCommand.PLAYER_TWO, PlayerAction.MOVE_RIGHT),
        new InputCommand(InputCommand.PLAYER_TWO, PlayerAction.SELECT_PUMPED),
        new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MOVE_DOWN),
        new InputCommand(InputCommand.PLAYER_TWO, PlayerAction.MOVE_UP),
        new InputCommand(InputCommand.PLAYER_TWO, PlayerAction.SELECT_PUMPED),
        new InputCommand(InputCommand.PLAYER_TWO, PlayerAction.PLACE_BOMB)
    };

    private static final int MAX_HISTORY_SIZE = Math.max(KONAMI_CODE.length, EXPLOSION_CODE.length);

    /**
     * Hasil pencocokan satu input tombol di menu utama terhadap kode rahasia.
     */
    public enum CodeResult {
        NONE,
        PREFIX,
        RETRO_TOGGLED,
        EXPLOSION_TOGGLED
    }

    /**
     * Permintaan teks besar untuk ditampilkan oleh view di luar lock engine.
     */
    public static final class BannerRequest {
        private final String text;
        private final boolean bigShake;

        public BannerRequest(String text, boolean bigShake) {
            this.text = text;
            this.bigShake = bigShake;
        }

        public String getText() {
            return text;
        }

        public boolean isBigShake() {
            return bigShake;
        }
    }

    private final Object lock;
    private final Random random;
    private final LinkedList<InputCommand> menuHistory;
    private final Queue<BannerRequest> bannerQueue;

    private boolean retroMode;
    private boolean explosionMode;
    private int lastTipIndex;

    private Game game;
    private boolean bossArenaEntered;
    private boolean bossPhaseTwoShown;
    private boolean lastDamageFromSelfBomb;

    public EasterEggManager() {
        this.lock = new Object();
        this.random = new Random();
        this.menuHistory = new LinkedList<>();
        this.bannerQueue = new LinkedList<>();
        this.retroMode = false;
        this.explosionMode = false;
        this.lastTipIndex = -1;
        this.game = null;
        this.bossArenaEntered = false;
        this.bossPhaseTwoShown = false;
        this.lastDamageFromSelfBomb = false;
    }

    /**
     * Mengembalikan salinan daftar nama dan NIM anggota tim K2-N untuk kredit layar WIN.
     */
    public static String[] getCreditMembers() {
        return CREDIT_MEMBERS.clone();
    }

    /**
     * Memilih satu tips acak dari 10 daftar tips (bagian 6.4), menghindari pengulangan langsung.
     */
    public String pickRandomTip() {
        int index = random.nextInt(TIPS.length);
        if (index == lastTipIndex && TIPS.length > 1) {
            index = (index + 1 + random.nextInt(TIPS.length - 1)) % TIPS.length;
        }
        lastTipIndex = index;
        return TIPS[index];
    }

    /**
     * Mengosongkan riwayat tombol kode rahasia saat menu baru dibuka atau opsi menu dipilih.
     */
    public void resetMenuBuffer() {
        synchronized (lock) {
            menuHistory.clear();
        }
    }

    /**
     * Mencatat satu tombol di menu utama untuk mendeteksi Konami Code dan Mode EXPLOSION.
     * Mengembalikan PREFIX bila tombol sedang membentuk awalan salah satu kode rahasia, sehingga
     * controller tidak menampilkan pesan error selama pemain mengetik kode.
     */
    public CodeResult recordMenuCommand(InputCommand cmd) {
        if (cmd == null || cmd.getAction() == null) {
            return CodeResult.NONE;
        }
        synchronized (lock) {
            menuHistory.addLast(cmd);
            while (menuHistory.size() > MAX_HISTORY_SIZE) {
                menuHistory.removeFirst();
            }
            if (matchesSuffix(KONAMI_CODE)) {
                retroMode = !retroMode;
                menuHistory.clear();
                GameLogger.getInstance().info("Easter egg Konami Code: retroMode = " + retroMode);
                return CodeResult.RETRO_TOGGLED;
            }
            if (matchesSuffix(EXPLOSION_CODE)) {
                explosionMode = !explosionMode;
                menuHistory.clear();
                GameLogger.getInstance().info("Easter egg EXPLOSION: explosionMode = " + explosionMode);
                return CodeResult.EXPLOSION_TOGGLED;
            }
            if (isPrefixOfAnyCode()) {
                return CodeResult.PREFIX;
            }
            return CodeResult.NONE;
        }
    }

    /**
     * Mereset pelacak momen permainan untuk ronde baru, tanpa mengubah status mode retro dan EXPLOSION.
     */
    public void resetRound(Game game) {
        synchronized (lock) {
            this.game = game;
            this.bossArenaEntered = false;
            this.bossPhaseTwoShown = false;
            this.lastDamageFromSelfBomb = false;
            this.bannerQueue.clear();
        }
    }

    /**
     * Mendengarkan event dari GameEventBus di dalam lock engine.
     */
    @Override
    public void onEvent(GameEvent event) {
        if (event == null || event.getType() == null) {
            return;
        }
        switch (event.getType()) {
            case BOSS_KILLED:
                enqueueBanner(TEXT_BOSS_DEFEATED, false);
                break;
            case BOMB_EXPLODED:
                handleBombExploded(event.getSource());
                break;
            case PLAYER_DAMAGED:
                handlePlayerDamaged(event);
                break;
            default:
                break;
        }
    }

    /**
     * Mengamati kondisi arena boss dan fase boss di dalam lock engine (seperti AudioManager.observe).
     */
    public void observe(Game currentGame) {
        if (currentGame == null) {
            return;
        }
        boolean enteredNow = false;
        boolean phaseTwoNow = false;
        synchronized (lock) {
            if (!bossArenaEntered && isAnyPlayerInArena(currentGame)) {
                bossArenaEntered = true;
                enteredNow = true;
            }
            if (!bossPhaseTwoShown && isBossInPhaseTwo(currentGame)) {
                bossPhaseTwoShown = true;
                phaseTwoNow = true;
            }
        }
        if (enteredNow) {
            enqueueBanner(TEXT_BOSS_ENTER, false);
        }
        if (phaseTwoNow) {
            enqueueBanner(TEXT_BOSS_PHASE_TWO, false);
        }
    }

    /**
     * Mengambil satu permintaan banner teks spesial dari antrean, atau null jika kosong.
     */
    public BannerRequest pollBanner() {
        synchronized (lock) {
            return bannerQueue.poll();
        }
    }

    /**
     * Menentukan kalimat penutup utama untuk layar hasil WIN/LOSE (bagian 6.3).
     */
    public String getResultPrimaryMessage(Game currentGame) {
        if (currentGame == null) {
            return TEXT_LOSE_DEFAULT;
        }
        if (currentGame.getGameState() == GameState.WIN) {
            return countTotalLives(currentGame) == PLUS_ULTRA_LIVES ? TEXT_WIN_ONE_LIFE : TEXT_WIN_DEFAULT;
        }
        if (currentGame.getTimer() <= 0.0) {
            return TEXT_LOSE_TIMEOUT;
        }
        boolean selfBomb;
        synchronized (lock) {
            selfBomb = lastDamageFromSelfBomb;
        }
        return selfBomb ? TEXT_LOSE_SELF_BOMB : TEXT_LOSE_DEFAULT;
    }

    /**
     * Mengembalikan kalimat lanjutan tertunda (1 detik kemudian) untuk layar hasil, atau null jika tidak ada.
     */
    public String getResultDelayedMessage(Game currentGame) {
        if (currentGame == null || currentGame.getGameState() == GameState.WIN || currentGame.getTimer() <= 0.0) {
            return null;
        }
        synchronized (lock) {
            return lastDamageFromSelfBomb ? TEXT_LOSE_SELF_BOMB_DELAYED : null;
        }
    }

    public boolean isRetroMode() {
        synchronized (lock) {
            return retroMode;
        }
    }

    public boolean isExplosionMode() {
        synchronized (lock) {
            return explosionMode;
        }
    }

    private void handleBombExploded(Object source) {
        boolean active;
        synchronized (lock) {
            active = explosionMode;
        }
        if (active && source instanceof PumpedBomb) {
            enqueueBanner(TEXT_EXPLOSION, true);
        }
    }

    private void handlePlayerDamaged(GameEvent event) {
        Game activeGame;
        synchronized (lock) {
            activeGame = this.game;
        }
        boolean selfBomb = isSelfBombDamage(event, activeGame);
        synchronized (lock) {
            lastDamageFromSelfBomb = selfBomb;
        }
    }

    private boolean isSelfBombDamage(GameEvent event, Game activeGame) {
        if (activeGame == null || !(event.getSource() instanceof Player)) {
            return false;
        }
        Position hitPos = event.getPosition();
        if (hitPos == null) {
            return false;
        }
        Player damagedPlayer = (Player) event.getSource();
        for (Explosion explosion : activeGame.getExplosions()) {
            if (explosion.isActive() && explosion.covers(hitPos) && explosion.getOwner() == damagedPlayer) {
                return true;
            }
        }
        return false;
    }

    private void enqueueBanner(String text, boolean bigShake) {
        synchronized (lock) {
            bannerQueue.add(new BannerRequest(text, bigShake));
        }
    }

    private boolean matchesSuffix(InputCommand[] pattern) {
        int historySize = menuHistory.size();
        if (historySize < pattern.length) {
            return false;
        }
        int offset = historySize - pattern.length;
        for (int i = 0; i < pattern.length; i++) {
            if (!sameCommand(menuHistory.get(offset + i), pattern[i])) {
                return false;
            }
        }
        return true;
    }

    private boolean isPrefixOfAnyCode() {
        return hasMatchingSuffixPrefix(KONAMI_CODE) || hasMatchingSuffixPrefix(EXPLOSION_CODE);
    }

    // Cek apakah ekor riwayat tombol cocok dengan awalan pattern (panjang 1 sampai pattern.length - 1).
    private boolean hasMatchingSuffixPrefix(InputCommand[] pattern) {
        int historySize = menuHistory.size();
        int maxLen = Math.min(historySize, pattern.length - 1);
        for (int len = maxLen; len >= 1; len--) {
            int offset = historySize - len;
            boolean allMatch = true;
            for (int i = 0; i < len; i++) {
                if (!sameCommand(menuHistory.get(offset + i), pattern[i])) {
                    allMatch = false;
                    break;
                }
            }
            if (allMatch) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameCommand(InputCommand a, InputCommand b) {
        return a != null && b != null
                && a.getPlayerIndex() == b.getPlayerIndex()
                && a.getAction() == b.getAction();
    }

    private static boolean isAnyPlayerInArena(Game currentGame) {
        for (Player player : currentGame.getPlayers()) {
            if (player.isAlive() && isInArena(player.getPosition())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInArena(Position pos) {
        return pos != null
                && pos.getX() >= Leviathan.ARENA_MIN.getX()
                && pos.getX() <= Leviathan.ARENA_MAX.getX()
                && pos.getY() >= Leviathan.ARENA_MIN.getY()
                && pos.getY() <= Leviathan.ARENA_MAX.getY();
    }

    private static boolean isBossInPhaseTwo(Game currentGame) {
        for (Enemy enemy : currentGame.getEnemies()) {
            if (enemy instanceof BossEnemy) {
                BossEnemy boss = (BossEnemy) enemy;
                if (boss.isActive()
                        && (boss.getHealth() <= BossEnemy.PHASE_2_HEALTH
                                || boss.getCurrentPhase() >= BOSS_PHASE_TWO)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int countTotalLives(Game currentGame) {
        int total = 0;
        List<Player> players = currentGame.getPlayers();
        if (players == null) {
            return 0;
        }
        for (Player player : players) {
            if (player != null) {
                total += player.getLives();
            }
        }
        return total;
    }
}
