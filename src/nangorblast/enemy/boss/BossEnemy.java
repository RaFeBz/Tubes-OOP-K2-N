package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.enemy.Enemy;
import nangorblast.entity.Player;

/**
 * Induk boss: siklus WARNING, ACTIVE, COOLDOWN dan dua fase berdasarkan health.
 */
public abstract class BossEnemy extends Enemy {

    public static final int PHASE_2_HEALTH = 4;
    public static final double WARNING_DURATION = 1.0;
    public static final double COOLDOWN_DURATION = 5.0;
    public static final double VULNERABLE_DURATION = 4.0;
    public static final int SCORE_VALUE = 500;
    // Tile per detik.
    public static final double SPEED = 1.0;

    protected int maxHealth;
    protected int currentPhase;
    protected Direction direction;
    protected AttackPattern currentPattern;
    protected AttackPattern lastPattern;
    protected BossAttackState attackState;
    protected Position lockedTarget;
    protected List<Position> lockedTiles;
    // Objek baru setiap kali ACTIVE dimulai, dipakai sebagai source damage (kontrak no. 14).
    protected Object currentActivation;
    protected double warningTimer;
    protected double attackTimer;
    protected double cooldownTimer;
    protected double vulnerableTimer;
    protected boolean vulnerable;

    public BossEnemy(Position pos, int maxHealth) {
        super(pos, maxHealth, SPEED, SCORE_VALUE);
        if (maxHealth <= 0) {
            throw new IllegalArgumentException("Health maksimum boss harus positif");
        }
        this.maxHealth = maxHealth;
        this.currentPhase = 1;
        this.direction = Direction.DOWN;
        this.attackState = BossAttackState.COOLDOWN;
        this.lockedTiles = new ArrayList<>();
        this.cooldownTimer = COOLDOWN_DURATION;
        this.vulnerable = false;
    }

    /**
     * Menjalankan siklus serangan dan gerak boss setiap siklus game. dt dalam detik.
     * Aturan (F05, kontrak no. 14):
     * - Siklus: pilih pola, WARNING, ACTIVE, COOLDOWN, lalu kembali memilih pola.
     * - Pilih pola: chooseAttack(), lalu lockTarget ke player hidup terdekat (Game.getNearestAlivePlayer).
     * - WARNING selama 1 detik (WARNING_DURATION). lockedTiles ditampilkan '!'.
     *   Arah dan target dikunci saat warning dimulai, jadi tidak berubah walaupun player bergerak.
     * - Saat ACTIVE dimulai, buat objek currentActivation yang baru. Selama ACTIVE
     *   (currentPattern.getDuration(currentPhase)), panggil currentPattern.execute(this, game, dt) setiap siklus.
     * - COOLDOWN selama 5 detik (COOLDOWN_DURATION). Kalau currentPattern.grantsVulnerability() true,
     *   boss vulnerable hanya selama 4 detik pertama cooldown (VULNERABLE_DURATION).
     * - Gerak: boss hanya bergerak saat COOLDOWN, 1 langkah menuju player hidup terdekat lewat BFS,
     *   dengan moveCooldown = 1.0 / SPEED. Boss tidak boleh keluar dari area pertarungan
     *   (Leviathan.ARENA_MIN sampai ARENA_MAX) dan tidak bisa melewati Indestructible Block.
     *   Saat WARNING dan ACTIVE, boss diam.
     * - Serangan boss tidak merusak block. Boss menempati 1 tile.
     * - Kontak dengan boss dicek di Game.updateEnemies, dengan source objek boss ini (kontrak no. 15).
     * - Siklus pertama dimulai dari COOLDOWN 5 detik yang tidak vulnerable, supaya pemain punya jeda di awal
     *   (kontrak no. 15). Ini sesuai nilai awal attackState di constructor.
     * - Kalau tidak ada player hidup, boss tetap di COOLDOWN dan tidak menyerang.
     * - View menampilkan '!' dengan membaca getLockedTiles() saat getAttackState() WARNING.
     * Kondisi gagal:
     * - Boss sudah kalah (tidak aktif): tidak melakukan apa-apa.
     * - game null: tidak melakukan apa-apa.
     * Contoh:
     * - Boss memilih Tail Splash: 1 detik WARNING ('!' di 8 tile sekeliling), 1 detik ACTIVE,
     *   lalu 5 detik COOLDOWN dengan 4 detik pertama vulnerable.
     * - Boss memilih Angler Smash: setelah ACTIVE, COOLDOWN 5 detik tanpa vulnerable.
     * - Saat COOLDOWN, boss di (11,6) dan player di (8,6): boss melangkah ke (10,6) lalu berhenti di (9,6),
     *   batas kiri area pertarungan.
     * Dipakai oleh: GameEngine (enemy-loop).
     */
    @Override
    public void update(double dt, Game game) {
        if (!active || game == null || dt < 0.0) {
            return;
        }
        Player target = game.getNearestAlivePlayer(position);
        if (attackState == BossAttackState.COOLDOWN) {
            if (target != null) {
                moveCooldown = Math.max(0.0, moveCooldown - dt);
                moveTowardTarget(game, target);
            }

            if (cooldownTimer > 0.0) {
                cooldownTimer = Math.max(0.0, cooldownTimer - dt);
                if (vulnerable) {
                    vulnerableTimer = Math.max(0.0, vulnerableTimer - dt);
                    if (vulnerableTimer <= 0.0) {
                        vulnerable = false;
                    }
                }
            }
            if (cooldownTimer <= 0.0 && target != null) {
                beginWarning(target, game);
            }
            return;
        }

        if (target == null) {
            attackState = BossAttackState.COOLDOWN;
            cooldownTimer = COOLDOWN_DURATION;
            vulnerable = false;
            vulnerableTimer = 0.0;
            currentActivation = null;
            lockedTarget = null;
            lockedTiles.clear();
            return;
        }

        if (attackState == BossAttackState.WARNING) {
            warningTimer = Math.max(0.0, warningTimer - dt);
            if (warningTimer <= 0.0) {
                attackState = BossAttackState.ACTIVE;
                attackTimer = currentPattern.getDuration(currentPhase);
                currentActivation = new Object();
            }
            return;
        }

        if (attackState == BossAttackState.ACTIVE) {
            currentPattern.execute(this, game, dt);
            attackTimer = Math.max(0.0, attackTimer - dt);
            if (attackTimer <= 0.0) {
                attackState = BossAttackState.COOLDOWN;
                cooldownTimer = COOLDOWN_DURATION;
                vulnerable = currentPattern.grantsVulnerability();
                vulnerableTimer = vulnerable ? VULNERABLE_DURATION : 0.0;
                currentActivation = null;
                lockedTarget = null;
                lockedTiles.clear();
            }
        }
    }

    /**
     * Mengunci target dan tile serangan saat warning dimulai.
     * Aturan (F05, kontrak no. 8 dan 14):
     * - Target adalah player hidup terdekat. Posisinya disimpan di lockedTarget.
     * - lockedTiles diisi dari currentPattern.getWarningTiles(this, target, game).
     * - Arah hadap boss (direction) ditentukan di sini: menghadap target pada sumbu yang selisihnya paling besar.
     *   Kalau selisih horizontal dan vertikal sama, pakai sumbu horizontal (kontrak no. 15).
     * - Setelah dikunci, target dan tile tidak berubah selama WARNING dan ACTIVE walaupun player bergerak.
     * Kondisi gagal:
     * - target null (tidak ada player hidup): tidak melakukan apa-apa. Boss tetap di COOLDOWN dan tidak menyerang
     *   (kontrak no. 15).
     * Contoh:
     * - P1 di (8,6) saat warning Tsunami dimulai, lalu P1 pindah ke (8,7): serangan tetap mengenai baris atau kolom
     *   yang melewati (8,6).
     * - Boss di (11,6), P1 di (8,7): selisih x = 3, selisih y = 1, jadi boss menghadap LEFT.
     * - Boss di (11,6), P1 di (9,8): selisih x = 2, selisih y = 2, sama besar, jadi boss menghadap LEFT.
     * Dipakai oleh: update.
     */
    protected void lockTarget(Player target, Game game) {
        if (target == null || game == null || currentPattern == null) {
            return;
        }
        lockedTarget = target.getPosition();
        int dx = lockedTarget.getX() - position.getX();
        int dy = lockedTarget.getY() - position.getY();
        if (Math.abs(dx) >= Math.abs(dy)) {
            direction = dx < 0 ? Direction.LEFT : Direction.RIGHT;
        } else {
            direction = dy < 0 ? Direction.UP : Direction.DOWN;
        }
        lockedTiles.clear();
        List<Position> warningTiles = currentPattern.getWarningTiles(this, target, game);
        if (warningTiles != null) {
            for (Position tile : warningTiles) {
                if (tile != null && game.getCurrentMap().isInside(tile) && !lockedTiles.contains(tile)) {
                    lockedTiles.add(tile);
                }
            }
        }
    }

    /**
     * Mengurangi health boss karena terkena ledakan.
     * Aturan (F02, F03, F05, kontrak no. 14):
     * - Boss hanya menerima damage kalau sedang vulnerable.
     * - amount berasal dari source.getBossDamage() bomb yang meledak: Normal 1, Pumped 2, Remote 1.
     * - Saat health menjadi 4 atau kurang (PHASE_2_HEALTH), boss masuk fase 2 (enterPhase2).
     * - Saat health menjadi 0 atau kurang, boss kalah dan di-deactivate.
     * - Method ini tidak mengirim event. Game.damageEnemy yang mengirim BOSS_KILLED (score +500).
     * Kondisi gagal:
     * - Boss tidak vulnerable: tidak melakukan apa-apa.
     * - Boss sudah kalah: tidak melakukan apa-apa.
     * Contoh:
     * - Health 8, vulnerable, takeDamage(2): health 6, masih fase 1.
     * - Health 5, vulnerable, takeDamage(1): health 4, masuk fase 2.
     * - Health 8, tidak vulnerable, takeDamage(2): health tetap 8.
     * Dipakai oleh: Game.damageEnemy.
     */
    @Override
    public void takeDamage(int amount) {
        if (!active || !vulnerable || amount <= 0) {
            return;
        }
        health = Math.max(0, health - amount);
        if (health <= PHASE_2_HEALTH && currentPhase == 1) {
            enterPhase2();
        }
        if (health == 0) {
            deactivate();
        }
    }

    /**
     * Memindahkan boss ke fase 2.
     * Aturan (F05):
     * - Fase 2 dimulai saat health 4 atau kurang. currentPhase menjadi 2.
     * - Di fase 2, pola serangan memakai nilai fase 2 lewat getDuration(phase) dan getWarningTiles.
     * Kondisi gagal:
     * - Sudah di fase 2: tidak melakukan apa-apa.
     * Contoh:
     * - Health turun dari 5 ke 4: currentPhase jadi 2, Tail Splash berikutnya hanya 0,5 detik.
     * Dipakai oleh: takeDamage.
     */
    private void enterPhase2() {
        currentPhase = 2;
    }

    /**
     * Memilih pola berikutnya secara acak, tidak sama dengan pola sebelumnya kalau ada pilihan lain.
     */
    protected abstract AttackPattern chooseAttack();

    protected abstract boolean isWithinArena(Position pos);

    public abstract List<AttackPattern> getPatterns();

    /**
     * Objek penanda aktivasi serangan saat ini. Dibuat baru setiap kali ACTIVE dimulai, dan dipakai sebagai
     * source di game.damagePlayer supaya satu serangan hanya memberi damage sekali per player.
     */
    public Object getCurrentActivation() {
        return currentActivation;
    }

    public boolean isVulnerable() {
        return vulnerable;
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public Direction getDirection() {
        return direction;
    }

    public BossAttackState getAttackState() {
        return attackState;
    }

    public List<Position> getLockedTiles() {
        return new ArrayList<>(lockedTiles);
    }

    private void beginWarning(Player target, Game game) {
        currentPattern = chooseAttack();
        if (currentPattern == null) {
            cooldownTimer = COOLDOWN_DURATION;
            return;
        }
        lastPattern = currentPattern;
        lockTarget(target, game);
        warningTimer = WARNING_DURATION;
        attackState = BossAttackState.WARNING;
        vulnerable = false;
        vulnerableTimer = 0.0;
    }

    private void moveTowardTarget(Game game, Player target) {
        if (moveCooldown > 0.0 || target == null) {
            return;
        }
        List<Position> path = findPathInsideArena(game, target.getPosition());
        if (path == null || path.isEmpty()) {
            return;
        }
        Position next = path.get(0);
        int dx = next.getX() - position.getX();
        int dy = next.getY() - position.getY();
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

    private List<Position> findPathInsideArena(Game game, Position target) {
        List<Position> bestPath = null;
        int bestTargetDistance = Integer.MAX_VALUE;
        int bestPathLength = Integer.MAX_VALUE;
        for (int y = 0; y < game.getCurrentMap().getHeight(); y++) {
            for (int x = 0; x < game.getCurrentMap().getWidth(); x++) {
                Position candidate = new Position(x, y);
                if (!isWithinArena(candidate) || !game.getCurrentMap().isWalkable(candidate)) {
                    continue;
                }
                List<Position> path = game.getCurrentMap().findPath(position, candidate);
                if (position.equals(candidate)) {
                    path = new ArrayList<>();
                } else if (path.isEmpty()) {
                    continue;
                }
                boolean staysInArena = true;
                for (Position step : path) {
                    if (!isWithinArena(step)) {
                        staysInArena = false;
                        break;
                    }
                }
                if (!staysInArena) {
                    continue;
                }
                int targetDistance = candidate.distanceTo(target);
                if (targetDistance < bestTargetDistance
                        || (targetDistance == bestTargetDistance && path.size() < bestPathLength)) {
                    bestPath = path;
                    bestTargetDistance = targetDistance;
                    bestPathLength = path.size();
                }
            }
        }
        return bestPath;
    }
}
