package nangorblast.event;

/**
 * Jenis kejadian yang dikirim lewat GameEventBus.
 */
public enum GameEventType {
    /**
     * Normal Enemy kalah. Source event WAJIB objek Enemy yang mati, karena ScoreManager menambah score sebesar
     * getScoreValue() milik enemy itu (F05.1). Event dengan source lain diabaikan ScoreManager.
     */
    ENEMY_KILLED,
    /**
     * Boss kalah. Source event WAJIB objek boss (Enemy) yang mati, karena ScoreManager menambah score sebesar
     * getScoreValue() milik boss itu. Event dengan source lain diabaikan ScoreManager.
     */
    BOSS_KILLED,
    PLAYER_DAMAGED,
    PLAYER_DIED,
    PLAYER_RESPAWNED,
    BOMB_PLACED,
    BOMB_EXPLODED,
    BLOCK_DESTROYED,
    POWERUP_SPAWNED,
    POWERUP_TAKEN,
    GATE_TOGGLED,
    /**
     * Permainan dimenangkan. Source event WAJIB objek Game (new GameEvent(GAME_WON, this, ...) dari dalam Game),
     * karena ScoreManager membaca sisa nyawa dan sisa timer dari Game untuk bonus WIN.
     * Event GAME_WON dengan source lain diabaikan ScoreManager, sehingga bonusnya tidak masuk.
     */
    GAME_WON,
    GAME_LOST
}
