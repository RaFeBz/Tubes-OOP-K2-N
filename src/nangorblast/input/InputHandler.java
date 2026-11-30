package nangorblast.input;

/**
 * Sumber input pemain. Implementasinya CLI (KeyboardInputHandler) atau GUI (SwingInputHandler).
 */
public interface InputHandler {

    /**
     * Input berikutnya beserta player pelakunya, atau null kalau belum ada tombol yang ditekan.
     */
    InputCommand nextAction();
}
