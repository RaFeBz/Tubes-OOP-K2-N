package nangorblast.controller;

import nangorblast.input.InputHandler;
import nangorblast.view.GameView;

/**
 * Controller di MVC: mengatur alur menu, mulai game, pause, restart, dan keluar.
 */
public class GameController {

    public static final String DEFAULT_MAP_PATH = "config/blue_resort.txt";

    private GameEngine engine;
    private final GameView view;
    private final InputHandler input;

    public GameController(GameEngine engine, GameView view, InputHandler input) {
        this.engine = engine;
        this.view = view;
        this.input = input;
    }

    public void showMenu() {
        // TODO
    }

    /**
     * Memuat dan memvalidasi map, membuat Game, lalu menjalankan engine.
     */
    public void startGame(String mapPath) {
        // TODO
    }

    public void showHowToPlay() {
        // TODO
    }

    public void pause() {
        // TODO
    }

    public void resume() {
        // TODO
    }

    public void returnToMenu() {
        // TODO
    }

    public void restart() {
        // TODO
    }

    public void exit() {
        // TODO
    }
}
