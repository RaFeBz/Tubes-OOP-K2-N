package nangorblast.input;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Input untuk mode GUI (B01): menampung tombol dari window Swing ke antrean aksi.
 */
public class SwingInputHandler implements InputHandler {

    private final Queue<InputCommand> pendingCommands;

    public SwingInputHandler() {
        this.pendingCommands = new LinkedList<>();
    }

    @Override
    public InputCommand nextAction() {
        // TODO
        return null;
    }
}
