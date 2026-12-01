package nangorblast.map;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Position;

/**
 * Satu baris bagian [patrol]: spawn enemy, tipenya (PATROL atau CHASE), dan titik patrol yang dilalui bolak-balik.
 */
public class PatrolRoute {

    /**
     * Tipe Normal Enemy yang ditulis di file map (kontrak no. 15).
     */
    public enum Type {
        PATROL,
        CHASE
    }

    private final Position spawn;
    private final Type type;
    private final List<Position> waypoints;

    /**
     * Membuat jalur patrol. Melempar IllegalArgumentException kalau ada argumen null (kontrak no. 15).
     */
    public PatrolRoute(Position spawn, Type type, List<Position> waypoints) {
        if (spawn == null || type == null || waypoints == null) {
            throw new IllegalArgumentException("Spawn, tipe, dan titik patrol tidak boleh null");
        }
        this.spawn = spawn;
        this.type = type;
        this.waypoints = new ArrayList<>(waypoints);
    }

    public Position getSpawn() {
        return spawn;
    }

    public Type getType() {
        return type;
    }

    /**
     * Titik patrol sesudah spawn, sesuai urutan di file map. Spawn sendiri tidak termasuk.
     */
    public List<Position> getWaypoints() {
        return waypoints;
    }
}
