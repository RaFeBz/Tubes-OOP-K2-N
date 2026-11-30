package nangorblast.view;

import nangorblast.core.Game;

/**
 * Tampilan game (View di MVC). Logic game hanya menampilkan sesuatu lewat interface ini.
 */
public interface GameView {

    void showMenu();

    void showHowToPlay();

    /**
     * Menggambar map dan HUD (nyawa, score, timer, jenis bomb) dari state game.
     */
    void render(Game game);

    void showPauseMenu();

    void showError(String message);

    /**
     * Menampilkan hasil WIN atau LOSE beserta score akhir.
     */
    void showGameOver(Game game);
}
