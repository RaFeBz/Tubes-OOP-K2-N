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
     * Tile yang diserang. Dipanggil sekali saat WARNING dimulai, lalu dikunci di boss.lockedTiles dan tampil '!'.
     */
    List<Position> getWarningTiles(BossEnemy boss, Player target, Game game);

    /**
     * Dipanggil berulang selama ACTIVE. Player di boss.getLockedTiles() dikenai
     * game.damagePlayer(p, boss.getCurrentActivation()).
     */
    void execute(BossEnemy boss, Game game, double dt);

    /**
     * Lama fase ACTIVE dalam detik, bergantung fase boss (1 atau 2).
     */
    double getDuration(int phase);

    /**
     * Apakah boss menjadi vulnerable di cooldown setelah pola ini.
     */
    boolean grantsVulnerability();
}
