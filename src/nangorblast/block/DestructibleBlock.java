package nangorblast.block;

import nangorblast.bomb.BombType;
import nangorblast.core.Position;
import nangorblast.powerup.PowerUp;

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

    @Override
    public boolean isDestructible(BombType bomb) {
        // TODO
        return false;
    }

    /**
     * Power-up yang muncul saat block hancur, atau null kalau tidak ada.
     */
    public PowerUp spawnPowerUp() {
        // TODO
        return null;
    }

    public PowerUp getHiddenPowerUp() {
        return hiddenPowerUp;
    }
}
