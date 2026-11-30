package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import nangorblast.core.Position;

/**
 * Boss Blue Resort. Vulnerable setelah Tail Splash dan Tsunami.
 */
public class Leviathan extends BossEnemy {

    public static final int MAX_HEALTH = 8;
    // Area pertarungan sementara (kontrak no. 14), sampai dijawab asisten. Kotak x 9..12, y 5..8, 0-indexed.
    public static final Position ARENA_MIN = new Position(9, 5);
    public static final Position ARENA_MAX = new Position(12, 8);

    private final List<AttackPattern> patterns;
    private final Random random;

    /**
     * Membuat Leviathan di spawn boss dengan 8 health dan empat pola serangan.
     * Aturan (F05):
     * - Health awal MAX_HEALTH (8).
     * - patterns berisi TailSplash, AnglerSmash, BubbleAttack, dan Tsunami.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - new Leviathan((11,6)): health 8, fase 1, getPatterns() berisi 4 pola.
     * Dipakai oleh: Game.initialize.
     */
    public Leviathan(Position pos) {
        super(pos, MAX_HEALTH);
        this.patterns = new ArrayList<>();
        this.patterns.add(new TailSplash());
        this.patterns.add(new AnglerSmash());
        this.patterns.add(new BubbleAttack());
        this.patterns.add(new Tsunami());
        this.random = new Random();
    }

    /**
     * Memilih pola serangan berikutnya secara acak.
     * Aturan (F05):
     * - Pilih satu pola acak dari patterns.
     * - Pola tidak boleh sama dengan lastPattern kalau masih ada pilihan lain.
     * - "Pola yang bisa dipakai" adalah keempat pola Leviathan, kecuali pola yang sama dengan lastPattern
     *   (kontrak no. 15). Jadi setiap pemilihan ada 3 kandidat, kecuali serangan pertama yang punya 4.
     * Kondisi gagal:
     * - patterns kosong: return null.
     * Contoh:
     * - lastPattern Tsunami: hasilnya Tail Splash, Angler Smash, atau Bubble Attack, tidak pernah Tsunami.
     * - lastPattern null (serangan pertama): salah satu dari 4 pola.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    protected AttackPattern chooseAttack() {
        if (patterns.isEmpty()) {
            return null;
        }
        List<AttackPattern> choices = new ArrayList<>();
        for (AttackPattern pattern : patterns) {
            if (pattern != lastPattern || patterns.size() == 1) {
                choices.add(pattern);
            }
        }
        if (choices.isEmpty()) {
            return null;
        }
        return choices.get(random.nextInt(choices.size()));
    }

    @Override
    public List<AttackPattern> getPatterns() {
        return new ArrayList<>(patterns);
    }

    @Override
    protected boolean isWithinArena(Position pos) {
        return pos != null
                && pos.getX() >= ARENA_MIN.getX()
                && pos.getX() <= ARENA_MAX.getX()
                && pos.getY() >= ARENA_MIN.getY()
                && pos.getY() <= ARENA_MAX.getY();
    }
}
