package nangorblast.controller;

import java.util.concurrent.locks.ReentrantLock;

import nangorblast.core.Game;
import nangorblast.input.InputHandler;
import nangorblast.view.GameView;

/**
 * Menjalankan 4 thread game (input, enemy, bomb dan map, render) yang berbagi satu lock.
 */
public class GameEngine {

    public static final String INPUT_THREAD_NAME = "input-loop";
    public static final String ENEMY_THREAD_NAME = "enemy-loop";
    public static final String BOMB_MAP_THREAD_NAME = "bomb-map-loop";
    public static final String RENDER_THREAD_NAME = "render-loop";

    private final Game game;
    private final GameView view;
    private final InputHandler input;
    private volatile boolean running;
    private final ReentrantLock lock;
    private Thread inputLoop;
    private Thread enemyLoop;
    private Thread bombMapLoop;
    private Thread renderLoop;

    public GameEngine(Game game, GameView view, InputHandler input) {
        this.game = game;
        this.view = view;
        this.input = input;
        this.running = false;
        this.lock = new ReentrantLock();
    }

    /**
     * Membuat dan menjalankan keempat thread.
     */
    public void start() {
        // TODO
    }

    /**
     * Menghentikan keempat thread dan menunggu sampai selesai.
     */
    public void stop() {
        // TODO
    }

    public void pause() {
        // TODO
    }

    public void resume() {
        // TODO
    }

    public Game getGame() {
        return game;
    }

    public ReentrantLock getLock() {
        return lock;
    }

    public boolean isRunning() {
        return running;
    }

    private void updateEnemies(double dt) {
        // TODO
    }

    private void updateBombsAndMap(double dt) {
        // TODO
    }

    private void tickTimer(double dt) {
        // TODO
    }

    private void checkGameOver() {
        // TODO
    }
}
