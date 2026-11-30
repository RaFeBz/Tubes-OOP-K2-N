package nangorblast.bomb;

import java.util.ArrayList;
import java.util.List;

import nangorblast.block.Block;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;
import nangorblast.map.GameMap;

/**
 * Area ledakan yang bertahan 0,5 detik dan menyebar ke 4 arah sejauh blastRange.
 */
public class Explosion extends GameEntity {

    public static final double DURATION = 0.5;

    private final int blastRange;
    private final BombType bombType;
    private double duration;
    private final Player owner;
    private final List<Position> affectedTiles;

    public Explosion(Position origin, int blastRange, BombType bombType, Player owner) {
        super(origin);
        this.blastRange = blastRange;
        this.bombType = bombType;
        this.duration = DURATION;
        this.owner = owner;
        this.affectedTiles = new ArrayList<>();
    }

    @Override
    public void update(double dt, Game game) {
        // TODO
    }

    /**
     * Mengisi affectedTiles. Penyebaran berhenti di block, Gate CLOSED, dan batas map.
     */
    public void spread(GameMap map, List<Block> blocks) {
        // TODO
    }

    public boolean covers(Position pos) {
        // TODO
        return false;
    }

    public List<Position> getAffectedTiles() {
        return affectedTiles;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public BombType getBombType() {
        return bombType;
    }

    public double getDuration() {
        return duration;
    }

    public Player getOwner() {
        return owner;
    }
}
