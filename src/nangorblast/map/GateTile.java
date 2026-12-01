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

    /**
     * Membuka gate sekarang juga, sekaligus membatalkan penutupan yang sedang menunggu.
     */
    public void open() {
        state = GateState.OPEN;
        pendingClose = false;
    }

    /**
     * Meminta gate menutup. Gate tetap OPEN sampai tile-nya kosong, lalu benar-benar CLOSED di update.
     * Gate yang sudah CLOSED tidak berubah.
     */
    public void requestClose() {
        if (state == GateState.OPEN) {
            pendingClose = true;
        }
    }

    /**
     * Membalik gate untuk Switch (F07).
     * Gate CLOSED, atau OPEN yang sedang menunggu menutup, menjadi OPEN. Gate OPEN biasa diminta menutup.
     */
    public void toggle() {
        if (state == GateState.CLOSED || pendingClose) {
            open();
        } else {
            requestClose();
        }
    }

    /**
     * Menutup gate kalau ada pendingClose dan tile tidak sedang ditempati player, enemy, atau bomb (F07).
     */
    public void update(double dt, boolean occupied) {
        if (pendingClose && !occupied) {
            state = GateState.CLOSED;
            pendingClose = false;
        }
    }

    /**
     * Gate OPEN bisa dilewati. Gate CLOSED menghalangi player dan enemy.
     */
    @Override
    public boolean isWalkable() {
        return state == GateState.OPEN;
    }

    /**
     * Gate CLOSED menghentikan ledakan. Gate OPEN dilewati ledakan.
     */
    @Override
    public boolean blocksExplosion() {
        return state == GateState.CLOSED;
    }

    /**
     * 'G' untuk Gate CLOSED dan 'g' untuk Gate OPEN, sama seperti legenda file map.
     */
    @Override
    public char getSymbol() {
        if (state == GateState.OPEN) {
            return MapLoader.GATE_OPEN;
        }
        return MapLoader.GATE_CLOSED;
    }

    public GateState getState() {
        return state;
    }

    public boolean isPendingClose() {
        return pendingClose;
    }
}
