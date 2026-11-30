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
     * Menjalankan semua pemeriksaan map. Kalau ada yang gagal, game tidak dimulai.
     * Aturan (F00):
     * - Jalankan semua method check di class ini, lalu hasSolvablePath.
     * - Pesan exception ditampilkan ke pemain lewat GameView.showError, jadi tulis dalam bahasa Indonesia
     *   dan sebutkan apa yang salah.
     * Kondisi gagal:
     * - Melempar InvalidMapException pada pelanggaran pertama yang ditemukan.
     * - hasSolvablePath false: melempar InvalidMapException.
     * Contoh:
     * - blue_resort.txt: tidak melempar apa-apa.
     * - Map dengan 4 spawn E: InvalidMapException, misalnya "Jumlah spawn enemy harus 5, ditemukan 4."
     * Dipakai oleh: GameController.startGame, MapEditor.save.
     */
    public void validate(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Memeriksa ukuran map.
     * Aturan:
     * - Ukuran harus 14 kolom × 10 baris (GameMap.WIDTH dan GameMap.HEIGHT).
     * Kondisi gagal:
     * - Lebar bukan 14 atau tinggi bukan 10: melempar InvalidMapException.
     * Contoh:
     * - Map 14×10: lolos.
     * - Map 13×10: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkMapDimensions(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Memeriksa spawn player.
     * Aturan:
     * - Harus ada tepat 1 spawn player (REQUIRED_PLAYER_SPAWNS), simbol P.
     * - Jumlah simbol P dihitung. Lebih dari satu P berarti map tidak valid (kontrak no. 15).
     * - PIC memutuskan: karena GameMap hanya menyimpan satu playerSpawn, MapLoader mencatat jumlah setiap simbol
     *   spawn (P, E, B, X) saat membaca layout, lalu MapValidator membaca jumlah itu dari GameMap.
     *   Ini menyentuh MapLoader dan GameMap milik Rafa, jadi tambahkan ke AGENTS.md dulu.
     * Kondisi gagal:
     * - Tidak ada spawn player: melempar InvalidMapException.
     * Contoh:
     * - Satu P di (1,1): lolos.
     * - Tidak ada P: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkPlayerSpawn(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Memeriksa jumlah spawn Normal Enemy.
     * Aturan:
     * - Harus ada tepat 5 spawn Normal Enemy (REQUIRED_ENEMY_SPAWNS), simbol E.
     * Kondisi gagal:
     * - Jumlah spawn E bukan 5: melempar InvalidMapException.
     * Contoh:
     * - 5 spawn E: lolos.
     * - 6 spawn E: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkEnemySpawns(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Memeriksa spawn boss.
     * Aturan:
     * - Harus ada tepat 1 spawn boss (REQUIRED_BOSS_SPAWNS), simbol B.
     * Kondisi gagal:
     * - Tidak ada spawn boss: melempar InvalidMapException.
     * Contoh:
     * - Satu B di (11,6): lolos.
     * - Tidak ada B: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkBossSpawn(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Memeriksa pintu keluar.
     * Aturan:
     * - Harus ada tepat 1 exit (REQUIRED_EXITS), simbol X.
     * Kondisi gagal:
     * - Tidak ada exit: melempar InvalidMapException.
     * Contoh:
     * - Satu X di (12,1): lolos.
     * - Tidak ada X: InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkExit(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Memeriksa bahwa semua spawn berada di tile yang bisa dilalui.
     * Aturan:
     * - Spawn player, semua spawn enemy, dan spawn boss tidak boleh berada di block atau di luar map.
     * - Spawn boleh berada di Water Tile, tapi tidak boleh di Gate, Switch, atau block (kontrak no. 15).
     * Kondisi gagal:
     * - Ada spawn di tile yang tidak bisa dilalui: melempar InvalidMapException.
     * Contoh:
     * - Semua spawn di lantai: lolos.
     * Dipakai oleh: validate.
     */
    private void checkSpawnWalkability(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Memeriksa bahwa tidak ada spawn yang bertumpuk.
     * Aturan:
     * - Spawn player, spawn enemy, spawn boss, dan exit tidak boleh berada di posisi yang sama.
     * Kondisi gagal:
     * - Dua spawn di posisi yang sama: melempar InvalidMapException.
     * Contoh:
     * - Semua spawn di posisi berbeda: lolos.
     * - Spawn enemy dan spawn boss sama-sama di (11,6): InvalidMapException.
     * Dipakai oleh: validate.
     */
    private void checkSpawnOverlaps(GameMap map) throws InvalidMapException {
        // TODO
    }

    /**
     * Mengecek apakah map bisa diselesaikan.
     * Aturan (F00):
     * - Harus ada jalur dari spawn player ke area pertarungan boss dan ke exit.
     * - Area pertarungan boss adalah kotak Leviathan.ARENA_MIN (9,5) sampai Leviathan.ARENA_MAX (12,8)
     *   (kontrak no. 14). Cukup ada jalur ke salah satu tile di kotak itu.
     * - Destructible Block dianggap bisa dilewati karena bisa dihancurkan.
     * - Gate dianggap bisa dilewati kalau Switch bisa dicapai, karena Gate bisa dibuka lewat Switch.
     * - Indestructible Block dan batas map tidak bisa dilewati.
     * - Pakai BFS dari GameMap (kontrak no. 7).
     * Kondisi gagal:
     * - Tidak ada jalur ke area boss atau ke exit: return false.
     * Contoh:
     * - blue_resort.txt: true.
     * - Exit dikelilingi Indestructible Block: false.
     * Dipakai oleh: validate.
     */
    private boolean hasSolvablePath(GameMap map) {
        // TODO
        return false;
    }
}
