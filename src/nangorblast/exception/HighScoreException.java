package nangorblast.exception;

/**
 * Dilempar saat file leaderboard gagal dibaca atau disimpan.
 */
public class HighScoreException extends Exception {

    public HighScoreException(String message) {
        super(message);
    }

    public HighScoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
