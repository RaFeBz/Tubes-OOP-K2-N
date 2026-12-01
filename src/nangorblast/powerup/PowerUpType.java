package nangorblast.powerup;

/**
 * Jenis power-up yang bisa muncul dari Destructible Block, beserta simbolnya di tampilan map.
 */
public enum PowerUpType {
    BOMB_UP('+'),
    FIRE_UP('f'),
    SPEED_UP('s'),
    REMOTE_DETONATOR('r'),
    HEART('h');

    private final char symbol;

    PowerUpType(char symbol) {
        this.symbol = symbol;
    }

    public char getSymbol() {
        return symbol;
    }
}
