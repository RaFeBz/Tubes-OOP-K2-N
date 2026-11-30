package nangorblast.mapmaker;

import java.util.HashMap;
import java.util.Map;

import nangorblast.core.Position;
import nangorblast.exception.InvalidMapException;
import nangorblast.map.GameMap;
import nangorblast.map.MapLoader;
import nangorblast.powerup.PowerUpType;

/**
 * Editor map (B03): menyusun layout, lalu menyimpannya kalau lolos MapValidator.
 */
public class MapEditor {

    public static final String CUSTOM_MAP_DIR = "config/custom";

    private final char[][] layout;
    private final Map<Position, PowerUpType> hiddenPowerUps;

    public MapEditor() {
        this.layout = new char[GameMap.HEIGHT][GameMap.WIDTH];
        this.hiddenPowerUps = new HashMap<>();
        // TODO: isi layout awal, misalnya tepi INDESTRUCTIBLE dan sisanya FLOOR
    }

    /**
     * Menaruh simbol legenda map (lihat konstanta di MapLoader) di posisi pos.
     */
    public void place(Position pos, char symbol) {
        // TODO
    }

    public void placeHiddenPowerUp(Position pos, PowerUpType type) {
        // TODO
    }

    /**
     * Memvalidasi map lalu menyimpannya ke CUSTOM_MAP_DIR/name.txt lewat MapWriter.
     */
    public void save(String name) throws InvalidMapException {
        // TODO
    }

    public char getSymbol(Position pos) {
        // TODO
        return MapLoader.FLOOR;
    }

    public char[][] getLayout() {
        return layout;
    }

    public Map<Position, PowerUpType> getHiddenPowerUps() {
        return hiddenPowerUps;
    }
}
