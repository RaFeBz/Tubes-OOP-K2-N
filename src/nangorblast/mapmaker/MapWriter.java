package nangorblast.mapmaker;

import java.io.IOException;
import java.util.Map;

import nangorblast.core.Position;
import nangorblast.powerup.PowerUpType;

/**
 * Menulis layout map ke file dengan format yang sama seperti config/blue_resort.txt (B03).
 */
public class MapWriter {

    private MapWriter() {
        // Class utilitas, tidak perlu dibuat objeknya.
    }

    public static void write(char[][] layout, Map<Position, PowerUpType> hiddenPowerUps, String path)
            throws IOException {
        // TODO
    }
}
