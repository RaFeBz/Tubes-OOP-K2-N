package nangorblast.input;

import org.jline.terminal.Terminal;

/**
 * Membaca tombol dari terminal secara real-time (tanpa Enter) lewat JLine.
 */
public class KeyboardInputHandler implements InputHandler {

    private final Terminal terminal;

    public KeyboardInputHandler(Terminal terminal) {
        this.terminal = terminal;
    }

    @Override
    public InputCommand nextAction() {
        // TODO
        return null;
    }
}
