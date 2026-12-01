package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;

/**
 * Induk semua block. Block aktif menghalangi gerak dan penyebaran ledakan.
 */
public abstract class Block extends GameEntity {

    public Block(Position pos) {
        super(pos);
    }

    /**
     * Apakah block ini hancur kalau terkena ledakan dari bomb jenis tersebut.
     */
    public abstract boolean isDestructible(BombType bomb);

    /**
     * Menghancurkan block ini.
     * Aturan (F03, F04, kontrak no. 14):
     * - Setelah hancur, block tidak aktif lagi, sehingga tile-nya bisa dilalui player dan enemy.
     * - Method ini tidak mengirim event. Game.destroyBlock yang mengirim BLOCK_DESTROYED.
     * - Method ini tidak mengecek isDestructible. Pemanggil hanya menghancurkan block dari
     *   Explosion.getHitBlocks(), yang sudah dipastikan bisa hancur oleh bomb itu.
     * Kondisi gagal:
     * - Block sudah hancur: tidak melakukan apa-apa.
     * Contoh:
     * - DestructibleBlock di (9,1) terkena ledakan: block hancur, (9,1) bisa dilalui.
     * Dipakai oleh: Game.destroyBlock.
     */
    public void destroy() {
        // Jika block sudah tidak aktif (sudah hancur), tidak perlu diproses ulang.
        if (!isActive()) {
            return;
        }
        setActive(false);
    }

    /**
     * Memperbarui block setiap siklus.
     * Aturan:
     * - AGENTS.md tidak mengatur perilaku block yang bergantung waktu, jadi method ini dibiarkan kosong.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Tidak ada perubahan pada block setelah update.
     * Dipakai oleh: GameEngine (bomb-map-loop).
     */
    @Override
    public void update(double dt, Game game) {
        // Block tidak memiliki logika pembaruan berbasis waktu.
    }
}