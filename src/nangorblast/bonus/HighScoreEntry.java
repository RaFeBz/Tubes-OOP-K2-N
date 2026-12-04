package nangorblast.bonus;

/**
 * Satu entri skor tertinggi pada leaderboard (immutable).
 */
public final class HighScoreEntry {

    public static final int NAME_LENGTH = 3;

    private final String name;
    private final int score;
    private final int remainingSeconds;

    /**
     * Membuat entri leaderboard baru dengan nama 3 huruf kapital, skor, dan sisa timer dalam detik.
     */
    public HighScoreEntry(String name, int score, int remainingSeconds) {
        if (name == null) {
            throw new IllegalArgumentException("Nama leaderboard tidak boleh null");
        }
        String normalized = name.trim().toUpperCase();
        if (!isValidName(normalized)) {
            throw new IllegalArgumentException("Nama leaderboard harus tepat 3 huruf A-Z: " + name);
        }
        if (score < 0) {
            throw new IllegalArgumentException("Skor tidak boleh negatif: " + score);
        }
        if (remainingSeconds < 0) {
            throw new IllegalArgumentException("Sisa timer tidak boleh negatif: " + remainingSeconds);
        }
        this.name = normalized;
        this.score = score;
        this.remainingSeconds = remainingSeconds;
    }

    private static boolean isValidName(String text) {
        if (text.length() != NAME_LENGTH) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch < 'A' || ch > 'Z') {
                return false;
            }
        }
        return true;
    }

    public String getName() {
        return name;
    }

    public int getScore() {
        return score;
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    /**
     * Mengembalikan representasi satu baris CSV: NAMA,score,sisaTimer.
     */
    public String toCsvLine() {
        return name + "," + score + "," + remainingSeconds;
    }
}
