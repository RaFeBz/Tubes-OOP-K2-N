package nangorblast.view.gui;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.enemy.boss.BossAttackState;
import nangorblast.enemy.boss.Leviathan;

/**
 * Ingatan animasi GUI antar frame. FrameSnapshot hanya berisi keadaan satu saat, jadi class ini membandingkan
 * snapshot baru dengan snapshot sebelumnya untuk mendeteksi kejadian (player bergerak atau kena damage, boss kena
 * hit, Gate berubah, ledakan baru), lalu memicu efek di ScreenEffects.
 * Semua ini hanya tampilan. Tidak ada state game yang diubah. Hanya dipakai di thread Swing (EDT).
 */
public class AnimationState {

    // Lama player dianggap "sedang berjalan" setelah posisinya berubah, supaya animasi kaki terlihat.
    public static final double WALK_SECONDS = 0.3;
    public static final double BOSS_FLASH_SECONDS = 0.15;
    public static final double SWITCH_GLOW_SECONDS = 0.6;
    // Kecepatan angka score mengejar score asli (bagian per detik).
    public static final double SCORE_CATCH_UP_RATE = 8.0;
    // Timer yang naik lebih dari ini antar frame berarti game di-restart.
    public static final double RESTART_TIMER_JUMP = 1.0;
    public static final int MAX_PLAYERS = Game.CO_OP_PLAYER_COUNT;

    private double time;
    private FrameSnapshot previous;
    private final double[] walkLeft;
    private final boolean[] facingLeft;
    private boolean bossFacingLeft;
    private double bossFlashLeft;
    private double switchGlowLeft;
    private double displayedScore;
    private boolean bossSeen;

    public AnimationState() {
        this.time = 0.0;
        this.previous = null;
        this.walkLeft = new double[MAX_PLAYERS];
        this.facingLeft = new boolean[MAX_PLAYERS];
        this.bossFacingLeft = true;
        this.bossFlashLeft = 0.0;
        this.switchGlowLeft = 0.0;
        this.displayedScore = 0.0;
        this.bossSeen = false;
    }

    /**
     * Melupakan ronde sebelumnya. Dipanggil saat ronde baru dimulai (dari menu, main lagi, atau restart).
     */
    public void reset() {
        previous = null;
        for (int i = 0; i < MAX_PLAYERS; i++) {
            walkLeft[i] = 0.0;
            facingLeft[i] = false;
        }
        bossFacingLeft = true;
        bossFlashLeft = 0.0;
        switchGlowLeft = 0.0;
        displayedScore = 0.0;
        bossSeen = false;
    }

    /**
     * Memajukan jam animasi dan mengurangi sisa waktu efek lokal. Dipanggil timer animasi GamePanel.
     */
    public void update(double dt, FrameSnapshot current) {
        time += dt;
        for (int i = 0; i < MAX_PLAYERS; i++) {
            walkLeft[i] = Math.max(0.0, walkLeft[i] - dt);
        }
        bossFlashLeft = Math.max(0.0, bossFlashLeft - dt);
        switchGlowLeft = Math.max(0.0, switchGlowLeft - dt);
        if (current != null) {
            // Angka score bergerak naik mendekati score asli (easing), bukan langsung melompat.
            double gap = current.getScore() - displayedScore;
            displayedScore += gap * Math.min(1.0, SCORE_CATCH_UP_RATE * dt);
            if (Math.abs(gap) < 1.0) {
                displayedScore = current.getScore();
            }
        }
    }

    /**
     * Membandingkan snapshot baru dengan sebelumnya, lalu memicu efek untuk setiap kejadian yang terdeteksi.
     */
    public void observe(FrameSnapshot next, ScreenEffects effects) {
        if (next == null) {
            return;
        }
        if (previous != null && next.getTimer() > previous.getTimer() + RESTART_TIMER_JUMP) {
            reset();
        }
        if (previous != null) {
            detectPlayerChanges(next, effects);
            detectBossChanges(next, effects);
            detectMapChanges(next, effects);
        }
        updateFacing(next);
        updateBossSeen(next);
        previous = next;
    }

    private void detectPlayerChanges(FrameSnapshot next, ScreenEffects effects) {
        for (FrameSnapshot.PlayerInfo player : next.getPlayers()) {
            FrameSnapshot.PlayerInfo before = findPlayer(previous, player.getIndex());
            if (before == null || player.getIndex() >= MAX_PLAYERS) {
                continue;
            }
            if (!before.getPosition().equals(player.getPosition())) {
                walkLeft[player.getIndex()] = WALK_SECONDS;
            }
            if (player.getLives() < before.getLives()) {
                // Kena damage: kilatan merah dan goyangan kecil (bahaya).
                effects.flash(Palette.DAMAGE_FLASH);
                effects.shake(ScreenEffects.SMALL_SHAKE_PIXELS, ScreenEffects.SMALL_SHAKE_SECONDS);
            }
        }
    }

    private void detectBossChanges(FrameSnapshot next, ScreenEffects effects) {
        FrameSnapshot.BossInfo boss = next.getBoss();
        FrameSnapshot.BossInfo before = previous.getBoss();
        if (before != null && boss == null) {
            effects.showBigText("LEVIATHAN KALAH!", Palette.HUD_ACCENT);
            effects.shake(ScreenEffects.BIG_SHAKE_PIXELS, ScreenEffects.BIG_SHAKE_SECONDS);
            return;
        }
        if (boss == null || before == null) {
            return;
        }
        if (boss.getHealth() < before.getHealth()) {
            bossFlashLeft = BOSS_FLASH_SECONDS;
        }
        if (boss.getPhase() > before.getPhase()) {
            effects.showBigText("FASE 2!", Palette.ERROR_TEXT);
        }
        boolean attackStarted = boss.getAttackState() == BossAttackState.ACTIVE
                && before.getAttackState() != BossAttackState.ACTIVE;
        if (attackStarted) {
            if (next.getAttackStyle() == FrameSnapshot.ATTACK_WAVE) {
                effects.shake(ScreenEffects.BIG_SHAKE_PIXELS, ScreenEffects.BIG_SHAKE_SECONDS);
            } else {
                effects.shake(ScreenEffects.SMALL_SHAKE_PIXELS, ScreenEffects.SMALL_SHAKE_SECONDS);
            }
        }
    }

    private void detectMapChanges(FrameSnapshot next, ScreenEffects effects) {
        if (next.getExplosionCount() > previous.getExplosionCount()) {
            effects.shake(ScreenEffects.SMALL_SHAKE_PIXELS, ScreenEffects.SMALL_SHAKE_SECONDS);
        }
        if (gatesChanged(next)) {
            switchGlowLeft = SWITCH_GLOW_SECONDS;
        }
    }

    // Gate dianggap berubah kalau ada simbol tile yang berbeda dari frame sebelumnya (G menjadi g atau sebaliknya).
    private boolean gatesChanged(FrameSnapshot next) {
        for (int y = 0; y < next.getHeight(); y++) {
            for (int x = 0; x < next.getWidth(); x++) {
                if (next.getTile(x, y) != previous.getTile(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Arah hadap kiri atau kanan. Saat bergerak naik atau turun, arah hadap terakhir dipertahankan.
     */
    private void updateFacing(FrameSnapshot next) {
        for (FrameSnapshot.PlayerInfo player : next.getPlayers()) {
            int index = player.getIndex();
            if (index >= MAX_PLAYERS) {
                continue;
            }
            if (player.getDirection() == Direction.LEFT) {
                facingLeft[index] = true;
            } else if (player.getDirection() == Direction.RIGHT) {
                facingLeft[index] = false;
            }
        }
        FrameSnapshot.BossInfo boss = next.getBoss();
        if (boss != null) {
            if (boss.getDirection() == Direction.LEFT) {
                bossFacingLeft = true;
            } else if (boss.getDirection() == Direction.RIGHT) {
                bossFacingLeft = false;
            }
        }
    }

    /**
     * Bar nyawa boss baru muncul setelah ada player yang pernah masuk area pertarungan (BONUS_DESIGN.md 2.4).
     */
    private void updateBossSeen(FrameSnapshot next) {
        for (FrameSnapshot.PlayerInfo player : next.getPlayers()) {
            if (player.isAlive() && insideArena(player.getPosition())) {
                bossSeen = true;
            }
        }
    }

    private static boolean insideArena(Position p) {
        return p != null
                && p.getX() >= Leviathan.ARENA_MIN.getX() && p.getX() <= Leviathan.ARENA_MAX.getX()
                && p.getY() >= Leviathan.ARENA_MIN.getY() && p.getY() <= Leviathan.ARENA_MAX.getY();
    }

    private static FrameSnapshot.PlayerInfo findPlayer(FrameSnapshot snapshot, int index) {
        for (FrameSnapshot.PlayerInfo player : snapshot.getPlayers()) {
            if (player.getIndex() == index) {
                return player;
            }
        }
        return null;
    }

    /**
     * Jam animasi dalam detik. Dipakai untuk ombak, denyut, kedipan, dan pergantian frame.
     */
    public double getTime() {
        return time;
    }

    public boolean isWalking(int playerIndex) {
        return playerIndex < MAX_PLAYERS && walkLeft[playerIndex] > 0.0;
    }

    public boolean isFacingLeft(int playerIndex) {
        return playerIndex < MAX_PLAYERS && facingLeft[playerIndex];
    }

    public boolean isBossFacingLeft() {
        return bossFacingLeft;
    }

    public boolean isBossFlashing() {
        return bossFlashLeft > 0.0;
    }

    public boolean isSwitchGlowing() {
        return switchGlowLeft > 0.0;
    }

    public int getDisplayedScore() {
        return (int) Math.round(displayedScore);
    }

    public boolean isBossSeen() {
        return bossSeen;
    }
}
