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

    /**
     * Menampilkan dialog konfirmasi keluar game di atas menu utama (0 = Batal, 1 = Keluar).
     */
    void showExitConfirm(int selectedIndex);

    void showHowToPlay();

    void showLeaderboard();

    void showAchievements();

    void setMenuCursor(int index);

    void setPauseCursor(int index);

    void setResultCursor(int index);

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

    /**
     * Memperbarui daftar map, indeks map aktif, dan entri Top 5 untuk layar Leaderboard per map.
     */
    void setLeaderboardView(List<String> mapNames, int selectedMapIndex, List<HighScoreEntry> entries);

    void setUnlockedAchievements(Set<Achievement> unlocked);

    void showAchievementToast(Achievement achievement);

    void showNameInput(int score, int remainingSeconds, char[] letters, int cursorIndex);

    void setResultSummary(Rank rank, List<Achievement> roundAchievements,
            int enemyPoints, int bossPoints, int lifeBonus, int timerBonus);

    void setRetroMode(boolean enabled);

    /**
     * Memperbarui indikator status suara (mute/unmute) di tampilan.
     */
    void setMuted(boolean muted);

    void showBannerText(String text, boolean bigShake);

    void setResultMessage(String primaryMessage, String delayedMessage);
}
