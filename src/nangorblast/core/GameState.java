package nangorblast.core;

/**
 * Status permainan yang menentukan loop mana yang berjalan (State pattern).
 */
public enum GameState {
    MENU,
    PLAYING,
    PAUSED,
    WIN,
    LOSE
}
