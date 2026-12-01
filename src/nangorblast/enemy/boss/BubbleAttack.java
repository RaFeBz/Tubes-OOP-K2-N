package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Menembakkan gelembung ke posisi player saat warning. Fase 2: dua gelembung ke dua target.
 */
public class BubbleAttack implements AttackPattern {

    public static final int BUBBLES = 1;
    public static final int PHASE_2_BUBBLES = 2;
    // Jarak maksimal target kedua dari target pertama di mode 1 player, fase 2 (kontrak no. 14).
    public static final int SECOND_TARGET_RADIUS = 2;
    public static final double DURATION = 0.75;

    private final List<Bubble> projectiles;
    private final List<List<Position>> paths;
    private final Random random;
    private Object preparedActivation;

    public BubbleAttack() {
        this.projectiles = new ArrayList<>();
        this.paths = new ArrayList<>();
        this.random = new Random();
    }

    /**
     * Menentukan tile target gelembung.
     * Aturan (F05, kontrak no. 14):
     * - Fase 1: 1 gelembung (BUBBLES) ke posisi target saat warning.
     * - Fase 2: 2 gelembung (PHASE_2_BUBBLES). Gelembung pertama ke posisi target. Gelembung kedua ke player lain
     *   kalau mode co-op. Di mode 1 player, gelembung kedua ke tile acak yang bisa dilalui dalam jarak
     *   SECOND_TARGET_RADIUS (2) tile dari target, dan bukan tile yang sama.
     * - Dipanggil sekali saat WARNING dimulai. Hasilnya dikunci di boss.lockedTiles dan tampil '!'.
     * - Hasilnya adalah seluruh tile lintasan setiap gelembung, bukan hanya tile target (kontrak no. 15).
     * - Lintasan dari boss ke target bergerak horizontal dulu, lalu vertikal. Lintasan berhenti sebelum block
     *   atau Gate CLOSED. Tile boss sendiri tidak termasuk.
     * Kondisi gagal:
     * - target null: list kosong.
     * Contoh:
     * - Fase 1, boss di (11,6), P1 di (8,6): lintasan (10,6), (9,6), (8,6).
     * - Fase 1, boss di (11,6), P1 di (10,8): lintasan (10,6) lalu turun (10,7), (10,8).
     * - Fase 2 co-op, P1 di (8,6) dan P2 di (11,8): lintasan ke (8,6) dan lintasan ke (11,8) digabung.
     * Dipakai oleh: BossEnemy.lockTarget.
     */
    @Override
    public List<Position> getWarningTiles(BossEnemy boss, Player target, Game game) {
        List<Position> warningTiles = new ArrayList<>();
        paths.clear();
        projectiles.clear();
        preparedActivation = null;
        if (boss == null || target == null || game == null) {
            return warningTiles;
        }

        List<Position> targets = new ArrayList<>();
        targets.add(target.getPosition());
        if (boss.getCurrentPhase() >= 2) {
            Position secondTarget = null;
            for (Player player : game.getPlayers()) {
                if (player != target && player.isAlive()) {
                    secondTarget = player.getPosition();
                    break;
                }
            }
            if (secondTarget == null) {
                secondTarget = chooseNearbyTileTarget(target, game);
            }
            if (secondTarget != null) {
                targets.add(secondTarget);
            }
        }

        for (Position destination : targets) {
            List<Position> path = createPath(boss.getPosition(), destination, game);
            paths.add(path);
            for (Position tile : path) {
                if (!warningTiles.contains(tile)) {
                    warningTiles.add(tile);
                }
            }
        }
        return warningTiles;
    }

    /**
     * Menjalankan serangan gelembung. Dipanggil berulang selama ACTIVE. dt dalam detik.
     * Aturan (F05, kontrak no. 14):
     * - Gelembung dibuat saat ACTIVE dimulai (panggilan execute pertama untuk aktivasi ini), satu per lintasan
     *   (kontrak no. 15).
     * - Setiap panggilan menggerakkan gelembung aktif lewat Bubble.update(dt, game) sepanjang lintasannya.
     * - Player kena damage hanya kalau berada di tile yang sedang ditempati gelembung, lewat
     *   game.damagePlayer(p, boss.getCurrentActivation()), sekali per serangan.
     * - Serangan tidak merusak block.
     * Kondisi gagal:
     * - Tidak ada gelembung aktif: tidak ada efek.
     * Contoh:
     * - Gelembung dari (11,6) ke (8,6), tidak ada block: gelembung bergerak ke kiri sampai (8,6).
     * - P1 berdiri di lintasan saat gelembung lewat: nyawa P1 berkurang 1.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    public void execute(BossEnemy boss, Game game, double dt) {
        if (boss == null || game == null) {
            return;
        }
        Object activation = boss.getCurrentActivation();
        if (activation == null) {
            return;
        }
        if (preparedActivation != activation) {
            projectiles.clear();
            for (List<Position> path : paths) {
                if (!path.isEmpty()) {
                    projectiles.add(new Bubble(boss.getPosition(), path.get(path.size() - 1), path));
                }
            }
            preparedActivation = activation;
        }

        for (Bubble bubble : projectiles) {
            bubble.update(dt, game);
            List<Position> traversed = bubble.getTraversedTiles();
            for (Player player : game.getPlayers()) {
                if (player.isAlive() && traversed.contains(player.getPosition())) {
                    game.damagePlayer(player, activation);
                }
            }
        }
        Iterator<Bubble> iterator = projectiles.iterator();
        while (iterator.hasNext()) {
            if (!iterator.next().isActive()) {
                iterator.remove();
            }
        }
    }

    /**
     * Lama fase ACTIVE Bubble Attack dalam detik.
     * Aturan (F05):
     * - 0,75 detik (DURATION) di kedua fase.
     * - Kecepatan gelembung diatur supaya tiba tepat di akhir lintasan saat 0,75 detik berakhir (kontrak no. 15),
     *   jadi gelembung selalu sampai di ujung lintasannya, sejauh apa pun.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - getDuration(1): 0.75.
     * - getDuration(2): 0.75.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    public double getDuration(int phase) {
        return DURATION;
    }

    /**
     * Apakah boss menjadi vulnerable setelah pola ini.
     * Aturan (F05, kontrak no. 14):
     * - Leviathan hanya vulnerable setelah Tail Splash dan Tsunami, jadi Bubble Attack return false.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - grantsVulnerability(): false.
     * Dipakai oleh: BossEnemy.update saat masuk COOLDOWN.
     */
    @Override
    public boolean grantsVulnerability() {
        return false;
    }

    public List<Bubble> getProjectiles() {
        return new ArrayList<>(projectiles);
    }

    private Position chooseNearbyTileTarget(Player target, Game game) {
        List<Position> candidates = new ArrayList<>();
        Position origin = target.getPosition();
        for (int y = origin.getY() - SECOND_TARGET_RADIUS; y <= origin.getY() + SECOND_TARGET_RADIUS; y++) {
            for (int x = origin.getX() - SECOND_TARGET_RADIUS; x <= origin.getX() + SECOND_TARGET_RADIUS; x++) {
                Position candidate = new Position(x, y);
                if (!candidate.equals(origin)
                        && origin.distanceTo(candidate) <= SECOND_TARGET_RADIUS
                        && game.isWalkableForPlayer(candidate)) {
                    candidates.add(candidate);
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private List<Position> createPath(Position start, Position target, Game game) {
        List<Position> path = new ArrayList<>();
        int x = start.getX();
        int y = start.getY();
        while (x != target.getX()) {
            x += x < target.getX() ? 1 : -1;
            Position next = new Position(x, y);
            if (isBlocked(next, game)) {
                return path;
            }
            path.add(next);
        }
        while (y != target.getY()) {
            y += y < target.getY() ? 1 : -1;
            Position next = new Position(x, y);
            if (isBlocked(next, game)) {
                return path;
            }
            path.add(next);
        }
        return path;
    }

    private boolean isBlocked(Position position, Game game) {
        return !game.getCurrentMap().isInside(position)
                || !game.getCurrentMap().isWalkable(position)
                || game.getBlockAt(position) != null;
    }
}
