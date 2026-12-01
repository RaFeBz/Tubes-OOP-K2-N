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
     * Mengembalikan posisi baru yang bergeser satu tile ke arah d, tanpa mengubah posisi ini.
     * Aturan:
     * - x = kolom dan y = baris, 0-indexed (kontrak no. 1).
     * - Pergeseran per arah diambil dari Direction.getDx() dan Direction.getDy().
     * - Method ini tidak memeriksa batas map. Pengecekan batas dilakukan pemanggil.
     * Kondisi gagal:
     * - Tidak ada. Hasilnya boleh berada di luar map.
     * Contoh:
     * - (3,4).move(UP) menghasilkan (3,3).
     * - (3,4).move(RIGHT) menghasilkan (4,4).
     * - (0,0).move(LEFT) menghasilkan (-1,0).
     * Dipakai oleh: Game.movePlayer, Explosion.spread, GameMap.findPath, pola serangan boss.
     */
    public Position move(Direction d) {
        return new Position(x + d.getDx(), y + d.getDy());
    }

    /**
     * Mengembalikan jarak dari posisi ini ke posisi p dalam satuan tile.
     * Aturan:
     * - Jarak dihitung dengan cara Manhattan (selisih kolom ditambah selisih baris).
     * - Chase Enemy memakai jarak ini sebagai jarak deteksi: CHASE kalau jaraknya ≤ 3 (kontrak no. 14).
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - (1,1).distanceTo(4,1) menghasilkan 3.
     * - (1,1).distanceTo(3,3) menghasilkan 4.
     * - (2,2).distanceTo(2,2) menghasilkan 0.
     * Dipakai oleh: ChaseEnemy, Game.getNearestAlivePlayer.
     */
    public int distanceTo(Position p) {
        return Math.abs(x - p.x) + Math.abs(y - p.y);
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
