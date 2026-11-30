package nangorblast.view;

import javax.swing.JFrame;

import nangorblast.core.Game;

/**
 * Tampilan GUI dengan Java Swing (B01).
 */
public class SwingView implements GameView {

    public static final String WINDOW_TITLE = "Nangor Blast";

    private JFrame frame;

    public SwingView() {
        // TODO: buat frame di sini saat B01 dikerjakan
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
}
