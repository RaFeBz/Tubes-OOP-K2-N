package nangorblast.event;

/**
 * Penerima event dari GameEventBus (Observer pattern).
 */
public interface GameEventListener {

    void onEvent(GameEvent event);
}
