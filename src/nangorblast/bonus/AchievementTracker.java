package nangorblast.bonus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import nangorblast.bomb.Explosion;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.core.ScoreManager;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.BossAttackState;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.entity.Player;
import nangorblast.event.GameEvent;
import nangorblast.event.GameEventListener;

/**
 * Mendengarkan event game untuk mencatat achievement dan rincian poin satu ronde (B07).
 */
public class AchievementTracker implements GameEventListener {

    public static final long EXPLOSION_WINDOW_NANOS = 100_000_000L;
    public static final int EXPLOSION_MIN_BOMBS = 3;
    public static final int NORMAL_ENEMY_TARGET = Game.NORMAL_ENEMY_COUNT;
    public static final int PLUS_ULTRA_LIVES = 1;
    public static final double SPEEDRUN_MIN_TIMER = 150.0;

    private final Object lock;
    private final List<Achievement> roundAchievements;
    private final Set<Achievement> allUnlocked;
    private final Queue<Achievement> toastQueue;
    private final List<Long> explosionTimestamps;

    private Game game;
    private int normalEnemiesKilled;
    private boolean anyPlayerDamaged;
    private boolean winProcessed;
    private int enemyPoints;
    private int bossPoints;
    private int lifeBonus;
    private int timerBonus;

    public AchievementTracker() {
        this.lock = new Object();
        this.roundAchievements = new ArrayList<>();
        this.allUnlocked = new HashSet<>();
        this.toastQueue = new LinkedList<>();
        this.explosionTimestamps = new ArrayList<>();
    }

    /**
     * Mereset data ronde saat mulai permainan baru atau restart, tanpa menghapus koleksi lintas ronde.
     */
    public void resetRound(Game game) {
        synchronized (lock) {
            this.game = game;
            this.roundAchievements.clear();
            this.toastQueue.clear();
            this.explosionTimestamps.clear();
            this.normalEnemiesKilled = 0;
            this.anyPlayerDamaged = false;
            this.winProcessed = false;
            this.enemyPoints = 0;
            this.bossPoints = 0;
            this.lifeBonus = 0;
            this.timerBonus = 0;
        }
    }

    /**
     * Memproses event permainan untuk mengecek syarat achievement dan memperbarui rincian skor.
     */
    @Override
    public void onEvent(GameEvent event) {
        if (event == null || event.getType() == null) {
            return;
        }
        switch (event.getType()) {
            case BOMB_EXPLODED:
                handleBombExploded();
                break;
            case ENEMY_KILLED:
                handleEnemyKilled(event.getSource());
                break;
            case BOSS_KILLED:
                handleBossKilled(event.getSource());
                break;
            case PLAYER_DAMAGED:
                handlePlayerDamaged(event);
                break;
            case GAME_WON:
                handleGameWon(event.getSource());
                break;
            default:
                break;
        }
    }

    /**
     * Mengecek achievement Za Warudo saat permainan dijeda. Dipanggil dari dalam lock engine.
     */
    public void checkPauseAchievement(Game currentGame) {
        if (currentGame == null) {
            return;
        }
        for (Enemy enemy : currentGame.getEnemies()) {
            if (enemy instanceof BossEnemy) {
                BossEnemy boss = (BossEnemy) enemy;
                if (boss.isActive() && boss.getAttackState() == BossAttackState.WARNING) {
                    unlock(Achievement.ZA_WARUDO);
                    return;
                }
            }
        }
    }

    private void handleBombExploded() {
        long now = System.nanoTime();
        boolean achieved;
        synchronized (lock) {
            explosionTimestamps.add(now);
            Iterator<Long> it = explosionTimestamps.iterator();
            while (it.hasNext()) {
                if (now - it.next() > EXPLOSION_WINDOW_NANOS) {
                    it.remove();
                }
            }
            achieved = explosionTimestamps.size() >= EXPLOSION_MIN_BOMBS;
        }
        if (achieved) {
            unlock(Achievement.EXPLOSION);
        }
    }

    private void handleEnemyKilled(Object source) {
        boolean achieved;
        synchronized (lock) {
            normalEnemiesKilled++;
            if (source instanceof Enemy) {
                enemyPoints += ((Enemy) source).getScoreValue();
            }
            achieved = normalEnemiesKilled >= NORMAL_ENEMY_TARGET;
        }
        if (achieved) {
            unlock(Achievement.GOTTA_BOMB_EM_ALL);
        }
    }

    private void handleBossKilled(Object source) {
        if (source instanceof Enemy) {
            synchronized (lock) {
                bossPoints += ((Enemy) source).getScoreValue();
            }
        }
    }

    private void handlePlayerDamaged(GameEvent event) {
        Game activeGame;
        synchronized (lock) {
            anyPlayerDamaged = true;
            activeGame = this.game;
        }
        if (activeGame == null || !(event.getSource() instanceof Player)) {
            return;
        }
        Position hitPos = event.getPosition();
        if (hitPos == null) {
            return;
        }
        Player damagedPlayer = (Player) event.getSource();
        for (Explosion explosion : activeGame.getExplosions()) {
            if (explosion.isActive() && explosion.covers(hitPos) && explosion.getOwner() == damagedPlayer) {
                unlock(Achievement.OMAE_WA_MOU_SHINDEIRU);
                return;
            }
        }
    }

    private void handleGameWon(Object source) {
        Game activeGame;
        boolean damaged;
        synchronized (lock) {
            if (winProcessed) {
                return;
            }
            winProcessed = true;
            activeGame = (source instanceof Game) ? (Game) source : this.game;
            damaged = this.anyPlayerDamaged;
        }
        if (activeGame == null) {
            return;
        }

        int totalLives = 0;
        for (Player player : activeGame.getPlayers()) {
            totalLives += player.getLives();
        }
        int secondsLeft = (int) Math.floor(Math.max(0.0, activeGame.getTimer()));

        synchronized (lock) {
            lifeBonus = totalLives * ScoreManager.POINTS_PER_LIFE;
            timerBonus = secondsLeft * ScoreManager.POINTS_PER_SECOND;
        }

        if (totalLives == PLUS_ULTRA_LIVES) {
            unlock(Achievement.PLUS_ULTRA);
        }
        if (!damaged) {
            unlock(Achievement.ULTRA_INSTINCT);
        }
        if (activeGame.getTimer() > SPEEDRUN_MIN_TIMER) {
            unlock(Achievement.SPEEDRUN_ANY_PERCENT);
        }
    }

    // Setiap achievement hanya dibuka sekali per ronde agar toast tidak muncul berulang.
    private void unlock(Achievement achievement) {
        synchronized (lock) {
            if (!roundAchievements.contains(achievement)) {
                roundAchievements.add(achievement);
                allUnlocked.add(achievement);
                toastQueue.add(achievement);
            }
        }
    }

    public List<Achievement> getRoundAchievements() {
        synchronized (lock) {
            return new ArrayList<>(roundAchievements);
        }
    }

    public Set<Achievement> getAllUnlockedAchievements() {
        synchronized (lock) {
            return new HashSet<>(allUnlocked);
        }
    }

    /**
     * Mengambil dan menghapus satu achievement dari antrean toast, atau null jika kosong.
     */
    public Achievement pollToast() {
        synchronized (lock) {
            return toastQueue.poll();
        }
    }

    public int getEnemyPoints() {
        synchronized (lock) {
            return enemyPoints;
        }
    }

    public int getBossPoints() {
        synchronized (lock) {
            return bossPoints;
        }
    }

    public int getLifeBonus() {
        synchronized (lock) {
            return lifeBonus;
        }
    }

    public int getTimerBonus() {
        synchronized (lock) {
            return timerBonus;
        }
    }
}
