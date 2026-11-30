package nangorblast.exception;

/**
 * Dilempar saat file map tidak bisa dibaca atau tidak lolos validasi.
 */
public class InvalidMapException extends Exception {

    public InvalidMapException(String message) {
        super(message);
    }

    public InvalidMapException(String message, Throwable cause) {
        super(message, cause);
    }
}
