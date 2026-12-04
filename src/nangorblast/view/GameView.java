package nangorblast.view;

import java.util.List;
import java.util.Set;

import nangorblast.bonus.Achievement;
import nangorblast.bonus.HighScoreEntry;
import nangorblast.bonus.Rank;
import nangorblast.core.Game;

/**
 * Tampilan game (View di MVC). Logic game hanya menampilkan sesuatu lewat interface ini.
 */
public interface GameView {

    void showMenu();

    void showHowToPlay();

    /**
     * Membaca state game dan membangun teks satu frame (map dan HUD) dengan StringBuilder, tanpa mencetak apa pun.
     * Dipanggil di dalam synchronized (lock) oleh render-loop (kontrak no. 3).
     */
    String buildFrame(Game game);

    /**
     * Menampilkan frame hasil buildFrame ke layar. Dipanggil di luar synchronized (lock) supaya thread lain
     * tidak menunggu proses cetak (kontrak no. 3).
     */
    void showFrame(String frame);

    void showPauseMenu();

    void showError(String message);

    /**
     * Menampilkan hasil WIN atau LOSE beserta score akhir.
     */
    void showGameOver(Game game);

    void setLeaderboard(List<HighScoreEntry> entries);

    void setUnlockedAchievements(Set<Achievement> unlocked);

    void showAchievementToast(Achievement achievement);

    void showNameInput(int score, int remainingSeconds, char[] letters, int cursorIndex);

    void setResultSummary(Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus);

    void setRetroMode(boolean enabled);

    void setMenuTip(String tip);

    void showBannerText(String text, boolean bigShake);

    void setResultMessage(String primaryMessage, String delayedMessage);
}
