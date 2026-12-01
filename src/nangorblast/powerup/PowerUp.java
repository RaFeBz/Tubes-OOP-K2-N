package nangorblast.powerup;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;

/**
 * Item di map yang memberi efek ke player yang mengambilnya.
 */
public class PowerUp extends GameEntity {

    private static final int STAT_INCREASE = 1;

    private final PowerUpType type;

    public PowerUp(Position pos, PowerUpType type) {
        super(pos);
        if (pos == null || type == null) {
            throw new IllegalArgumentException("Posisi dan jenis power-up tidak boleh null.");
        }
        this.type = type;
    }

    public PowerUpType getType() {
        return type;
    }

    /**
     * Menerapkan efek power-up ini ke player p, lalu power-up hilang dari map.
     * Aturan (F06, kontrak no. 14):
     * - Ini satu-satunya tempat logika efek power-up. Batas maksimal ditahan oleh setter di Player.
     * - BOMB_UP: bombCapacity +1 lewat setBombCapacity, maksimal 3.
     * - FIRE_UP: blastRange +1 lewat setBlastRange, maksimal 5.
     * - SPEED_UP: speed +Player.SPEED_UP_STEP (2.0) lewat setSpeed, maksimal 8.0 (kontrak no. 12).
     * - REMOTE_DETONATOR: setRemoteUnlocked(true), membuka Remote Bomb.
     * - HEART: nyawa +1 lewat setLives, maksimal 5.
     * - Setelah diterapkan, power-up di-deactivate sehingga hilang dari map.
     * - Efek hanya untuk player yang mengambil (kontrak no. 8) dan berlaku sampai game selesai atau restart.
     * - Enemy tidak bisa mengambil power-up.
     * - Method ini tidak mengirim event. Game.movePlayer yang mengirim POWERUP_TAKEN.
     * Kondisi gagal:
     * - Power-up sudah tidak aktif (sudah diambil): tidak melakukan apa-apa.
     * - Nilai sudah maksimal: nilai tetap, tapi power-up tetap hilang.
     * Contoh:
     * - P1 blastRange 1 mengambil FIRE_UP: blastRange P1 jadi 2, P2 tidak berubah.
     * - P1 nyawa 5 mengambil HEART: nyawa tetap 5, power-up hilang.
     * Dipakai oleh: Game.movePlayer saat player masuk ke tile power-up.
     */
    public void applyTo(Player p) {
        if (p == null || !isActive()) {
            return;
        }

        switch (type) {
            case BOMB_UP:
                p.setBombCapacity(p.getBombCapacity() + STAT_INCREASE);
                break;
            case FIRE_UP:
                p.setBlastRange(p.getBlastRange() + STAT_INCREASE);
                break;
            case SPEED_UP:
                p.setSpeed(p.getSpeed() + Player.SPEED_UP_STEP);
                break;
            case REMOTE_DETONATOR:
                p.setRemoteUnlocked(true);
                break;
            case HEART:
                p.setLives(p.getLives() + STAT_INCREASE);
                break;
            default:
                throw new IllegalStateException("Jenis power-up tidak dikenal: " + type);
        }

        deactivate();
    }

    /**
     * Memperbarui power-up setiap siklus.
     * Aturan:
     * - Power-up tidak terkena explosion (F03).
     * - AGENTS.md tidak mengatur perilaku power-up yang bergantung waktu (misalnya hilang sendiri),
     *   jadi method ini dibiarkan kosong.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Power-up dibiarkan di map selama 60 detik: tetap ada.
     * Dipakai oleh: GameEngine (bomb-map-loop).
     */
    @Override
    public void update(double dt, Game game) {
    }
}
