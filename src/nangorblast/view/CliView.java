package nangorblast.view;

import java.util.HashMap;
import java.util.Map;

import org.jline.terminal.Terminal;

import nangorblast.core.Game;
import nangorblast.map.GameMap;

/**
 * Tampilan berbasis teks di terminal.
 */
public class CliView implements GameView {

    private final Terminal terminal;
    // Simbol untuk tiap class entity, misalnya Player ke 'P'.
    private final Map<Class<?>, Character> symbols;

    public CliView(Terminal terminal) {
        this.terminal = terminal;
        this.symbols = new HashMap<>();
    }

    @Override
    public void showMenu() {
        // TODO
    }

    @Override
    public void showHowToPlay() {
        // TODO
    }

    @Override
    public void render(Game game) {
        // TODO
    }

    @Override
    public void showPauseMenu() {
        // TODO
    }

    @Override
    public void showError(String message) {
        // TODO
    }

    @Override
    public void showGameOver(Game game) {
        // TODO
    }

    private void drawMap(GameMap map) {
        // TODO
    }

    private void drawHud(Game game) {
        // TODO
    }
}
