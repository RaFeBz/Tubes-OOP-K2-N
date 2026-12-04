package nangorblast.bonus;

import nangorblast.core.GameState;

/**
 * Peringkat akhir satu sesi permainan berdasarkan status hasil dan skor (B07).
 */
public enum Rank {
    S,
    A,
    B,
    C;

    public static final int SCORE_S = 4000;
    public static final int SCORE_A = 3000;

    /**
     * Menentukan ranking dari hasil permainan dan skor akhir.
     * Menang dengan skor >= 4000 mendapat S, >= 3000 mendapat A, selain itu B; kalah mendapat C.
     */
    public static Rank fromResult(GameState state, int score) {
        if (state != GameState.WIN) {
            return C;
        }
        if (score >= SCORE_S) {
            return S;
        }
        if (score >= SCORE_A) {
            return A;
        }
        return B;
    }
}
