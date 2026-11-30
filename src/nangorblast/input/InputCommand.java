package nangorblast.input;

/**
 * Satu input pemain: aksi yang diminta dan player yang melakukannya (0 untuk P1, 1 untuk P2).
 */
public class InputCommand {

    public static final int PLAYER_ONE = 0;
    public static final int PLAYER_TWO = 1;

    private final int playerIndex;
    private final PlayerAction action;

    public InputCommand(int playerIndex, PlayerAction action) {
        this.playerIndex = playerIndex;
        this.action = action;
    }

    public int getPlayerIndex() {
        return playerIndex;
    }

    public PlayerAction getAction() {
        return action;
    }
}
