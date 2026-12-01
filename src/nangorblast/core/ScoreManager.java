package nangorblast.core;

import nangorblast.enemy.Enemy;
import nangorblast.entity.Player;
import nangorblast.event.GameEvent;
import nangorblast.event.GameEventListener;

/**
 * Menghitung score (F08). Score hanya bertambah lewat event dari GameEventBus (kontrak no. 10).
 */
public class ScoreManager implements GameEventListener {

    public static final int POINTS_PER_LIFE = 100;
    public static final int POINTS_PER_SECOND = 10;

    private int score;
    // Mencegah bonus WIN diberikan lebih dari sekali dalam satu permainan.
    private boolean winBonusGiven;

    public ScoreManager() {
        this.score = 0;
        this.winBonusGiven = false;
    }

    /**
     * Menambah score sesuai jenis event.
     * Aturan (F08):
     * - ENEMY_KILLED dan BOSS_KILLED: + getScoreValue() milik enemy yang menjadi source event (F05.1).
     *   Normal Enemy bernilai 100 dan Leviathan 500, sesuai nilai yang diisi di class enemy masing-masing.
     * - GAME_WON: bonus 100 per sisa nyawa semua player dan 10 per detik sisa timer (dibulatkan ke bawah).
     *   Data dibaca dari Game yang dikirim sebagai source event.
     * - Event lain diabaikan.
     * Kondisi gagal:
     * - event null: diabaikan.
     * - ENEMY_KILLED atau BOSS_KILLED dengan source yang bukan Enemy: diabaikan.
     * - GAME_WON dengan source yang bukan Game: diabaikan.
     * Contoh:
     * - 5 enemy dan boss kalah: 1000. Menang dengan 3 nyawa dan sisa timer 120.7: bonus 300 + 1200.
     */
    @Override
    public void onEvent(GameEvent event) {
        if (event == null) {
            return;
        }
        switch (event.getType()) {
            case ENEMY_KILLED:
            case BOSS_KILLED:
                if (event.getSource() instanceof Enemy) {
                    addScore(((Enemy) event.getSource()).getScoreValue());
                }
                break;
            case GAME_WON:
                if (event.getSource() instanceof Game) {
                    addWinBonus((Game) event.getSource());
                }
                break;
            default:
                break;
        }
    }

    public void addScore(int points) {
        score += points;
    }

    /**
     * Menambah bonus WIN dari state Game: 100 per sisa nyawa semua player dan 10 per detik sisa timer.
     * Player yang sudah mati punya 0 nyawa, jadi otomatis tidak menambah bonus.
     * Bonus hanya diberikan sekali sampai reset() dipanggil.
     */
    private void addWinBonus(Game game) {
        if (winBonusGiven) {
            return;
        }
        int totalLives = 0;
        for (Player player : game.getPlayers()) {
            totalLives += player.getLives();
        }
        // Detik dibulatkan ke bawah. Timer yang sudah lewat 0 dihitung 0.
        int secondsLeft = (int) Math.floor(Math.max(0.0, game.getTimer()));
        addScore(totalLives * POINTS_PER_LIFE + secondsLeft * POINTS_PER_SECOND);
        winBonusGiven = true;
    }

    public int getScore() {
        return score;
    }

    /**
     * Mengembalikan score ke 0 dan mengizinkan bonus WIN lagi. Dipakai saat restart.
     */
    public void reset() {
        score = 0;
        winBonusGiven = false;
    }
}
