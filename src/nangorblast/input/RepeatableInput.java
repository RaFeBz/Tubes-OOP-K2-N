package nangorblast.input;

/**
 * Input yang bisa mengulang gerak tombol yang ditahan. Dipisah dari InputHandler (ISP) karena hanya input GUI
 * yang membutuhkannya. GameEngine menyalakannya hanya saat gameState PLAYING.
 */
public interface RepeatableInput {

    /**
     * Menyalakan atau mematikan pengulangan command gerak untuk tombol yang masih ditahan.
     */
    void setRepeatEnabled(boolean enabled);
}
