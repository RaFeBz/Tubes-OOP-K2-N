package nangorblast.event;

import nangorblast.core.Position;

/**
 * Satu kejadian di game: jenisnya, objek penyebabnya, dan posisinya.
 */
public class GameEvent {

    private final GameEventType type;
    private final Object source;
    private final Position position;

    public GameEvent(GameEventType type, Object source, Position position) {
        this.type = type;
        this.source = source;
        this.position = position;
    }

    public GameEventType getType() {
        return type;
    }

    public Object getSource() {
        return source;
    }

    public Position getPosition() {
        return position;
    }
}
