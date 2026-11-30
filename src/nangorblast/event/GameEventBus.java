package nangorblast.event;

import java.util.ArrayList;
import java.util.List;

/**
 * Meneruskan setiap event ke semua listener yang terdaftar (Observer pattern).
 */
public class GameEventBus {

    private final List<GameEventListener> listeners;

    public GameEventBus() {
        this.listeners = new ArrayList<>();
    }

    public void subscribe(GameEventListener listener) {
        // TODO
    }

    public void unsubscribe(GameEventListener listener) {
        // TODO
    }

    /**
     * Mengirim event ke semua listener.
     */
    public void publish(GameEvent event) {
        // TODO
    }
}
