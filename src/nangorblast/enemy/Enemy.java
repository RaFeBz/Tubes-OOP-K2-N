package nangorblast.enemy;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.GameEntity;

/**
 * Induk semua musuh, baik Normal Enemy maupun boss.
 */
public abstract class Enemy extends GameEntity {

    protected int health;
    protected double speed;
    protected int scoreValue;
    // Sisa jeda sebelum boleh melangkah lagi (detik). Dipakai NormalEnemy dan BossEnemy (kontrak no. 14).
    protected double moveCooldown;

    public Enemy(Position pos, int health, double speed, int scoreValue) {
        super(pos);
        if (pos == null || health <= 0 || speed <= 0.0 || scoreValue < 0) {
            throw new IllegalArgumentException("Data enemy tidak valid");
        }
        this.health = health;
        this.speed = speed;
        this.scoreValue = scoreValue;
        this.moveCooldown = 0.0;
    }

    /**
     * Mengurangi health enemy sebesar d.
     * Aturan (F05, kontrak no. 14):
     * - Normal Enemy punya 1 health, jadi satu kali kena explosion langsung kalah.
     * - Kalau health menjadi 0 atau kurang, enemy kalah dan di-deactivate.
     * - Method ini tidak mengirim event. Game.damageEnemy yang mengirim ENEMY_KILLED, lalu ScoreManager
     *   menambah score sebesar getScoreValue().
     * Kondisi gagal:
     * - Enemy sudah tidak aktif: tidak melakukan apa-apa.
     * Contoh:
     * - Normal Enemy health 1, takeDamage(1): health 0, enemy tidak aktif.
     * Dipakai oleh: Game.damageEnemy.
     */
    public void takeDamage(int d) {
        if (!active || d <= 0) {
            return;
        }
        health = Math.max(0, health - d);
        if (health == 0) {
            deactivate();
        }
    }

    /**
     * Helper untuk subclass: menggerakkan enemy satu tile ke arah d kalau boleh.
     * Aturan (F04, F07, kontrak no. 14 dan 15):
     * - Subclass yang menentukan arah (patrol, chase, atau gerak boss). Method ini hanya melakukan langkahnya.
     * - Enemy hanya boleh melangkah kalau moveCooldown <= 0. Setelah melangkah, moveCooldown = 1.0 / speed.
     * - Tile tujuan dicek dengan game.isWalkableForEnemy. Block aktif, bomb aktif, enemy lain, boss,
     *   dan Gate CLOSED menghalangi. Player tidak menghalangi.
     * Kondisi gagal:
     * - moveCooldown masih di atas 0: enemy tidak bergerak.
     * - Tile tujuan terhalang: enemy tidak bergerak, moveCooldown tidak diisi ulang.
     * - d atau game null: tidak melakukan apa-apa.
     * Contoh:
     * - Enemy di (2,5), move(RIGHT, game) ke (3,5) lantai kosong: posisi jadi (3,5), moveCooldown 0.5.
     * - Enemy di (2,5), move(UP, game) ke (2,4) Indestructible: posisi tetap.
     * Dipakai oleh: NormalEnemy.patrol, ChaseEnemy, BossEnemy.update (gerak saat COOLDOWN).
     */
    public void move(Direction d, Game game) {
        if (d == null || game == null || !active || moveCooldown > 0.0) {
            return;
        }
        Position destination = position.move(d);
        if (game.isWalkableForEnemy(destination)) {
            position = destination;
            moveCooldown = 1.0 / speed;
        }
    }

    protected void moveToward(Position destination, Game game) {
        if (destination == null || game == null || position.equals(destination)) {
            return;
        }
        int dx = destination.getX() - position.getX();
        int dy = destination.getY() - position.getY();
        if (dx == 1) {
            move(Direction.RIGHT, game);
        } else if (dx == -1) {
            move(Direction.LEFT, game);
        } else if (dy == 1) {
            move(Direction.DOWN, game);
        } else if (dy == -1) {
            move(Direction.UP, game);
        }
    }

    public int getHealth() {
        return health;
    }

    public double getMoveCooldown() {
        return moveCooldown;
    }

    /**
     * Poin yang didapat saat enemy ini dikalahkan.
     */
    public int getScoreValue() {
        return scoreValue;
    }

    @Override
    public abstract void update(double dt, Game game);
}
