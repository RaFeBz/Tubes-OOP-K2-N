package nangorblast.block;

import java.util.concurrent.ThreadLocalRandom;
import nangorblast.bomb.BombType;
import nangorblast.core.Position;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

/**
 * Block yang hancur oleh semua jenis bomb dan bisa memunculkan power-up.
 */
public class DestructibleBlock extends Block {

    public static final double POWERUP_DROP_CHANCE = 0.3;

    // null kalau tidak di-set lewat [hidden_powerup]; saat itu pakai peluang POWERUP_DROP_CHANCE.
    private final PowerUp hiddenPowerUp;

    public DestructibleBlock(Position pos, PowerUp hidden) {
        super(pos);
        this.hiddenPowerUp = hidden;
    }

    /**
     * Menentukan apakah block ini hancur oleh bomb jenis tertentu.
     * Aturan (F03):
     * - Destructible Block hancur oleh semua jenis bomb (Normal, Pumped, Remote).
     * Kondisi gagal:
     * - Tidak ada. Selalu return true.
     * Contoh:
     * - isDestructible(NORMAL): true.
     * - isDestructible(REMOTE): true.
     * Dipakai oleh: Explosion.spread.
     */
    @Override
    public boolean isDestructible(BombType bomb) {
        return true;
    }

    /**
     * Menentukan power-up yang muncul saat block ini hancur.
     * Aturan (F04):
     * - Kalau block di-set lewat [hidden_powerup], selalu memunculkan power-up yang ditentukan itu.
     * - Kalau tidak, ada peluang POWERUP_DROP_CHANCE (30%) memunculkan satu power-up acak dari 5 jenis
     *   PowerUpType, dengan peluang tiap jenis sama.
     * - Power-up muncul di posisi block ini.
     * - Method ini tidak mengirim event. Game.destroyBlock yang mengirim POWERUP_SPAWNED (kontrak no. 14).
     * Kondisi gagal:
     * - Tidak ada hidden power-up dan undian 30% gagal: return null.
     * Contoh:
     * - Block (9,1) dengan hidden REMOTE_DETONATOR: selalu menghasilkan power-up REMOTE_DETONATOR di (9,1).
     * - Block tanpa hidden power-up: sekitar 3 dari 10 kali menghasilkan power-up acak, sisanya null.
     * Dipakai oleh: Game.destroyBlock.
     */
    public PowerUp spawnPowerUp() {
        Position currentPos = getPosition();

        // Jika ada hidden power-up dari konfigurasi map, kembalikan power-up tersebut di posisi block.
        if (hiddenPowerUp != null) {
            PowerUpType hiddenType = hiddenPowerUp.getType();
            return new PowerUp(currentPos, hiddenType);
        }

        // Undian peluang 30% untuk memunculkan power-up acak.
        double roll = ThreadLocalRandom.current().nextDouble();
        if (roll >= POWERUP_DROP_CHANCE) {
            return null;
        }

        PowerUpType[] types = PowerUpType.values();
        int randomIndex = ThreadLocalRandom.current().nextInt(types.length);
        return new PowerUp(currentPos, types[randomIndex]);
    }

    public PowerUp getHiddenPowerUp() {
        return hiddenPowerUp;
    }
}