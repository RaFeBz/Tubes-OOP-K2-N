package nangorblast.event;

/**
 * Jenis kejadian yang dikirim lewat GameEventBus.
 */
public enum GameEventType {
    ENEMY_KILLED,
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
    GAME_WON,
    GAME_LOST
}
