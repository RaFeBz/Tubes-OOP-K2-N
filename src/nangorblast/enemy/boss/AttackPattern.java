package nangorblast.enemy.boss;

import java.util.List;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Satu pola serangan boss (Strategy pattern). Pola baru cukup menambah class baru.
 */
public interface AttackPattern {

    /**
     * Tile yang ditandai '!' saat WARNING. Dihitung sekali saat warning dimulai.
     */
    List<Position> getWarningTiles(BossEnemy boss, Player target);

    /**
     * Menjalankan serangan selama fase ACTIVE.
     */
    void execute(Game game);

    /**
     * Lama fase ACTIVE dalam detik, bergantung fase boss (1 atau 2).
     */
    double getDuration(int phase);

    /**
     * Apakah boss menjadi vulnerable di cooldown setelah pola ini.
     */
    boolean grantsVulnerability();
}
