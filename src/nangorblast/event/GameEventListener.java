package nangorblast.event;

/**
 * Penerima event dari GameEventBus (Event Notification, kontrak no. 10).
 */
public interface GameEventListener {

    void onEvent(GameEvent event);
}
