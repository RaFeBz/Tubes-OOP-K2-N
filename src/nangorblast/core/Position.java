package nangorblast.core;

/**
 * Koordinat tile. x = kolom, y = baris, keduanya 0-indexed.
 */
public class Position {

    private final int x;
    private final int y;

    public Position(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    /**
     * Mengembalikan posisi baru satu tile ke arah d. Posisi ini tidak berubah.
     */
    public Position move(Direction d) {
        // TODO
        return this;
    }

    /**
     * Jarak Manhattan ke posisi p (dalam tile).
     */
    public int distanceTo(Position p) {
        // TODO
        return 0;
    }

    // equals dan hashCode wajib ada supaya Position bisa dipakai sebagai key Map dan isi Set.
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Position)) {
            return false;
        }
        Position other = (Position) o;
        return x == other.x && y == other.y;
    }

    @Override
    public int hashCode() {
        return 31 * x + y;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + ")";
    }
}
