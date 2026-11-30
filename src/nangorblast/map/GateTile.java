package nangorblast.map;

import nangorblast.core.Position;

/**
 * Gerbang yang dibuka dan ditutup lewat Switch. Menutup hanya saat tile-nya kosong (pendingClose).
 */
public class GateTile extends Tile {

    private GateState state;
    private boolean pendingClose;

    public GateTile(Position pos) {
        super(pos);
        this.state = GateState.CLOSED;
        this.pendingClose = false;
    }

    public void open() {
        // TODO
    }

    /**
     * Meminta gate menutup. Gate baru benar-benar CLOSED saat tile-nya kosong.
     */
    public void requestClose() {
        // TODO
    }

    @Override
    public void update(double dt) {
        // TODO
    }

    /**
     * Menutup gate kalau ada pendingClose dan tile tidak sedang ditempati.
     */
    public void update(double dt, boolean occupied) {
        // TODO
    }

    @Override
    public boolean isWalkable() {
        // TODO
        return false;
    }

    @Override
    public boolean blocksExplosion() {
        // TODO
        return true;
    }

    public GateState getState() {
        return state;
    }

    public boolean isPendingClose() {
        return pendingClose;
    }
}
