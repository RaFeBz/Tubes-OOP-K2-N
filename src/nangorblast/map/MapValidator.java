package nangorblast.map;

import nangorblast.exception.InvalidMapException;

/**
 * Memeriksa apakah GameMap memenuhi aturan spek sebelum game dimulai.
 */
public class MapValidator {

    public static final int REQUIRED_PLAYER_SPAWNS = 1;
    public static final int REQUIRED_ENEMY_SPAWNS = 5;
    public static final int REQUIRED_BOSS_SPAWNS = 1;
    public static final int REQUIRED_EXITS = 1;

    /**
     * Menjalankan semua pemeriksaan. Melempar InvalidMapException pada pelanggaran pertama.
     */
    public void validate(GameMap map) throws InvalidMapException {
        // TODO
    }

    private void checkMapDimensions(GameMap map) throws InvalidMapException {
        // TODO
    }

    private void checkPlayerSpawn(GameMap map) throws InvalidMapException {
        // TODO
    }

    private void checkEnemySpawns(GameMap map) throws InvalidMapException {
        // TODO
    }

    private void checkBossSpawn(GameMap map) throws InvalidMapException {
        // TODO
    }

    private void checkExit(GameMap map) throws InvalidMapException {
        // TODO
    }

    private void checkSpawnWalkability(GameMap map) throws InvalidMapException {
        // TODO
    }

    private void checkSpawnOverlaps(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Ada jalur dari player ke boss dan exit, dengan Gate bisa dibuka dan Destructible bisa dihancurkan.
     */
    private boolean hasSolvablePath(GameMap map) {
        // TODO
        return false;
    }
}
