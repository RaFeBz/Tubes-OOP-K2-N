package nangorblast.core;

import nangorblast.event.GameEvent;
import nangorblast.event.GameEventListener;

/**
 * Menghitung score. Score hanya bertambah lewat event dari GameEventBus.
 */
public class ScoreManager implements GameEventListener {

    public static final int POINTS_PER_LIFE = 100;
    public static final int POINTS_PER_SECOND_LEFT = 10;

    private int score;

    public ScoreManager() {
        this.score = 0;
    }

    @Override
    public void onEvent(GameEvent event) {
        // TODO: tambah score saat ENEMY_KILLED dan BOSS_KILLED
    }

    public void addScore(int points) {
        // TODO
    }

    /**
     * Bonus saat WIN: 100 per nyawa tersisa dan 10 per detik timer tersisa.
     */
    public void addWinBonus(int lives, int timeLeft) {
        // TODO
    }

    public int getScore() {
        return score;
    }

    public void reset() {
        // TODO
    }
}
