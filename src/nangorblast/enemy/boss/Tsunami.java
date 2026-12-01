package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import nangorblast.core.Game;
import nangorblast.core.Position;
import nangorblast.entity.Player;

/**
 * Menyerang seluruh baris atau kolom yang melewati player saat warning. Fase 2: dua garis.
 */
public class Tsunami implements AttackPattern {

    public static final int LINES = 1;
    public static final int PHASE_2_LINES = 2;
    public static final double DURATION = 1.5;

    private final Random random;

    public Tsunami() {
        this.random = new Random();
    }

    /**
     * Menentukan tile yang akan diserang Tsunami.
     * Aturan (F05, kontrak no. 14):
     * - Pilih baris atau kolom secara acak (peluang 50:50), yang melewati posisi target saat warning.
     * - Area mencakup seluruh baris atau seluruh kolom di dalam map (tabel Leviathan di F05).
     * - Fase 2: tambah satu baris atau kolom yang bersebelahan dengan garis pertama. Kalau garis pertama baris,
     *   pilih acak baris di atas atau di bawahnya. Kalau kolom, pilih acak kolom di kiri atau kanannya.
     *   Garis tambahan harus masih di dalam map.
     * - Dipanggil sekali saat WARNING dimulai. Hasilnya dikunci di boss.lockedTiles dan tampil '!'.
     * Kondisi gagal:
     * - target null: list kosong.
     * Contoh:
     * - Fase 1, P1 di (6,3), terpilih baris: semua tile di baris y = 3.
     * - Fase 1, P1 di (6,3), terpilih kolom: semua tile di kolom x = 6.
     * - Fase 2, P1 di (6,3), terpilih baris dan arah bawah: baris y = 3 dan y = 4.
     * - Fase 2, P1 di (6,3), terpilih kolom dan arah kiri: kolom x = 6 dan x = 5.
     * Dipakai oleh: BossEnemy.lockTarget.
     */
    @Override
    public List<Position> getWarningTiles(BossEnemy boss, Player target, Game game) {
        List<Position> tiles = new ArrayList<>();
        if (target == null || game == null) {
            return tiles;
        }
        int width = game.getCurrentMap().getWidth();
        int height = game.getCurrentMap().getHeight();
        boolean horizontalLine = random.nextBoolean();
        int line = horizontalLine ? target.getPosition().getY() : target.getPosition().getX();
        addLine(tiles, horizontalLine, line, width, height);

        if (boss != null && boss.getCurrentPhase() >= 2) {
            List<Integer> adjacentLines = new ArrayList<>();
            int limit = horizontalLine ? height : width;
            if (line > 0) {
                adjacentLines.add(line - 1);
            }
            if (line + 1 < limit) {
                adjacentLines.add(line + 1);
            }
            if (!adjacentLines.isEmpty()) {
                int secondLine = adjacentLines.get(random.nextInt(adjacentLines.size()));
                addLine(tiles, horizontalLine, secondLine, width, height);
            }
        }
        return tiles;
    }

    /**
     * Menjalankan serangan Tsunami. Dipanggil berulang selama ACTIVE. dt dalam detik.
     * Aturan (F05, kontrak no. 14):
     * - Player yang berada di boss.getLockedTiles() dikenai game.damagePlayer(p, boss.getCurrentActivation()).
     * - Satu serangan hanya memberi damage sekali per player.
     * - Serangan tidak merusak block.
     * Kondisi gagal:
     * - Tidak ada player di area: tidak ada efek.
     * Contoh:
     * - Baris y = 3 diserang dan P1 pindah ke (7,3) selama ACTIVE: nyawa P1 berkurang 1.
     * - P1 sempat pindah ke (8,4) sebelum ACTIVE: tidak terkena.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    public void execute(BossEnemy boss, Game game, double dt) {
        if (boss == null || game == null) {
            return;
        }
        List<Position> attackTiles = boss.getLockedTiles();
        for (Player player : game.getPlayers()) {
            if (player.isAlive() && attackTiles.contains(player.getPosition())) {
                game.damagePlayer(player, boss.getCurrentActivation());
            }
        }
    }

    /**
     * Lama fase ACTIVE Tsunami dalam detik.
     * Aturan (F05):
     * - 1,5 detik (DURATION) di kedua fase. Yang berubah di fase 2 hanya jumlah garis.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - getDuration(1): 1.5.
     * - getDuration(2): 1.5.
     * Dipakai oleh: BossEnemy.update.
     */
    @Override
    public double getDuration(int phase) {
        return DURATION;
    }

    /**
     * Apakah boss menjadi vulnerable setelah pola ini.
     * Aturan (F05, kontrak no. 14):
     * - Leviathan vulnerable setelah Tsunami, jadi return true.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - grantsVulnerability(): true.
     * Dipakai oleh: BossEnemy.update saat masuk COOLDOWN.
     */
    @Override
    public boolean grantsVulnerability() {
        return true;
    }

    private void addLine(List<Position> tiles, boolean horizontalLine, int line, int width, int height) {
        if (horizontalLine) {
            for (int x = 0; x < width; x++) {
                tiles.add(new Position(x, line));
            }
        } else {
            for (int y = 0; y < height; y++) {
                tiles.add(new Position(line, y));
            }
        }
    }
}
