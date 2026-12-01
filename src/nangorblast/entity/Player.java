package nangorblast.entity;

import java.util.HashSet;
import java.util.Set;

import nangorblast.bomb.BombType;
import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.Position;

/**
 * Karakter yang dikendalikan pemain (Deeper). Di mode co-op ada dua objek Player.
 */
public class Player extends GameEntity {

    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int START_BOMB_CAPACITY = 1;
    public static final int MAX_BOMB_CAPACITY = 3;
    public static final int START_BLAST_RANGE = 1;
    public static final int MAX_BLAST_RANGE = 5;
    public static final double INVULNERABLE_DURATION = 1.5;
    // Speed dalam tile per detik. Speed Up menambah 50% dari BASE_SPEED, maksimal +100%.
    public static final double BASE_SPEED = 4.0;
    public static final double SPEED_UP_STEP = 2.0;
    public static final double MAX_SPEED = 8.0;

    private final Position spawn;
    private Direction direction;
    private int lives;
    private int bombCapacity;
    private int activeBombs;
    private int blastRange;
    private double speed;
    private double moveCooldown;
    private boolean invulnerable;
    private double invulnerableTimer;
    private boolean remoteUnlocked;
    private BombType selectedBomb;
    private final Set<Object> damagedBy;

    public Player(Position spawn) {
        super(spawn);
        this.spawn = spawn;
        this.direction = Direction.DOWN;
        this.lives = START_LIVES;
        this.bombCapacity = START_BOMB_CAPACITY;
        this.activeBombs = 0;
        this.blastRange = START_BLAST_RANGE;
        this.speed = BASE_SPEED;
        this.moveCooldown = 0.0;
        this.invulnerable = false;
        this.invulnerableTimer = 0.0;
        this.remoteUnlocked = false;
        this.selectedBomb = BombType.NORMAL;
        this.damagedBy = new HashSet<>();
    }

    /**
     * Memindahkan player satu tile ke arah d dan mencatat arah hadapnya.
     * Aturan:
     * - direction selalu diperbarui ke d, walaupun langkahnya nanti ditolak.
     * - Method ini hanya mengubah posisi. Cek tile tujuan (block, enemy, bomb aktif, Gate CLOSED,
     *   batas map) dan cek moveCooldown dilakukan Game.movePlayer sebelum memanggil method ini.
     * - Setelah melangkah, Game.movePlayer mengisi moveCooldown = 1.0 / kecepatan efektif (kontrak no. 14).
     * Kondisi gagal:
     * - Player tidak hidup (isAlive() false): tidak melakukan apa-apa.
     * Contoh:
     * - Player di (1,1) memanggil move(RIGHT): posisi jadi (2,1), direction jadi RIGHT.
     * Dipakai oleh: Game.movePlayer.
     */
    public void move(Direction d) {
        if (!isAlive() || d == null) {
            return;
        }
        direction = d;
        position = position.move(d);
    }

    /**
     * Memperbarui timer player setiap siklus. dt dalam detik.
     * Aturan:
     * - moveCooldown berkurang sebesar dt. Player hanya boleh melangkah kalau moveCooldown <= 0 (kontrak no. 14).
     * - Selama invulnerable, invulnerableTimer berkurang sebesar dt.
     * - Saat invulnerableTimer mencapai 0 atau kurang, invulnerable kembali false.
     * Kondisi gagal:
     * - Tidak sedang invulnerable: invulnerableTimer tidak berubah.
     * Contoh:
     * - invulnerableTimer 1.5, update(0.5, game): sisa 1.0 dan masih invulnerable.
     * - invulnerableTimer 0.2, update(0.5, game): invulnerable menjadi false.
     * - moveCooldown 0.25, update(0.25, game): moveCooldown 0, player boleh melangkah lagi.
     * Dipakai oleh: GameEngine (lewat Game) di setiap siklus PLAYING.
     */
    @Override
    public void update(double dt, Game game) {
        // Jeda langkah tidak perlu turun di bawah 0.
        moveCooldown = Math.max(0.0, moveCooldown - dt);
        if (invulnerable) {
            invulnerableTimer -= dt;
            if (invulnerableTimer <= 0.0) {
                invulnerableTimer = 0.0;
                invulnerable = false;
            }
        }
    }

    /**
     * Mengurangi 1 nyawa player karena terkena sumber damage tertentu.
     * Aturan (F01, kontrak no. 14):
     * - Sumber damage: Explosion, serangan boss, kontak Normal Enemy, kontak boss, atau hazard.
     * - Damage dari satu aktivasi yang sama hanya dihitung sekali. source dicatat di damagedBy,
     *   dan source yang sudah tercatat tidak memberi damage lagi.
     * - Method ini hanya mengurangi nyawa dan mencatat damagedBy. Tidak mengirim event dan tidak respawn.
     *   Game.damagePlayer yang mengirim PLAYER_DAMAGED atau PLAYER_DIED lalu memanggil Game.respawnPlayer.
     * - Efek power-up tidak hilang saat mati (bombCapacity, blastRange, speed, remoteUnlocked tetap).
     * Kondisi gagal (return false, nyawa tidak berubah):
     * - Player sedang invulnerable.
     * - source sudah ada di damagedBy.
     * - Nyawa sudah 0.
     * - source null (kontrak no. 15).
     * Contoh:
     * - Nyawa 3, terkena Explosion A: return true, nyawa jadi 2, A masuk damagedBy.
     * - Di siklus berikutnya Explosion A yang sama masih mengenai player: return false, nyawa tetap 2.
     * - Nyawa 1, terkena aktivasi Tsunami: return true, nyawa jadi 0.
     * Dipakai oleh: Game.damagePlayer.
     */
    public boolean takeDamage(Object source) {
        if (source == null || invulnerable || lives <= 0) {
            return false;
        }
        // Set.add mengembalikan false kalau source sudah pernah dicatat, jadi damage ganda tertolak.
        if (!damagedBy.add(source)) {
            return false;
        }
        lives--;
        return true;
    }

    /**
     * Mengosongkan catatan sumber damage (damagedBy).
     * Aturan:
     * Aturan (kontrak no. 15):
     * - Dipanggil di Game.respawnPlayer setiap kali player respawn.
     * - Source kontak dengan enemy atau boss adalah objek enemy itu sendiri. Dengan mengosongkan damagedBy saat
     *   respawn, enemy yang sama bisa memberi damage lagi setelah invulnerable 1,5 detik habis.
     * Kondisi gagal:
     * - damagedBy sudah kosong: tidak melakukan apa-apa.
     * Contoh:
     * - damagedBy berisi Explosion A dan Chase Enemy E. Setelah method ini dipanggil, damagedBy kosong.
     * - P1 kena kontak E, respawn, lalu 2 detik kemudian kena E lagi: nyawa berkurang lagi.
     * Dipakai oleh: Game.respawnPlayer.
     */
    public void clearDamageSources() {
        damagedBy.clear();
    }

    /**
     * Memindahkan player ke tile respawn setelah kehilangan nyawa.
     * Aturan (F01, kontrak no. 14):
     * - Posisi menjadi pos yang diberikan. Game.respawnPlayer sudah mencari tile kosong lewat BFS.
     * - Player menjadi invulnerable selama INVULNERABLE_DURATION (1,5 detik).
     * - Nyawa, power-up, dan jenis bomb terpilih tidak berubah.
     * Kondisi gagal:
     * - spawn null: tidak melakukan apa-apa (kontrak no. 15). Game.findRespawnTile tidak pernah mengirim null
     *   untuk spawn yang valid, karena kalau tidak ada tile kosong, spawn asli yang dikirim.
     * Contoh:
     * - Player mati di (6,7), respawn((1,1)): posisi jadi (1,1), invulnerable 1,5 detik.
     * Dipakai oleh: Game.respawnPlayer.
     */
    public void respawn(Position spawn) {
        if (spawn == null) {
            return;
        }
        position = spawn;
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_DURATION;
        moveCooldown = 0.0;
    }

    /**
     * Mengecek apakah player masih boleh memasang bomb baru.
     * Aturan:
     * - Boleh kalau jumlah bomb aktif milik player lebih kecil dari bombCapacity (F02).
     * Kondisi gagal:
     * - activeBombs sama dengan bombCapacity: return false.
     * - Player tidak hidup: return false.
     * Contoh:
     * - bombCapacity 1, activeBombs 0: true.
     * - bombCapacity 1, activeBombs 1: false.
     * - bombCapacity 3, activeBombs 2: true.
     * Dipakai oleh: Game.placeBomb.
     */
    public boolean canPlaceBomb() {
        return isAlive() && activeBombs < bombCapacity;
    }

    /**
     * Mencatat bahwa player baru saja memasang satu bomb.
     * Aturan:
     * - activeBombs bertambah 1, karena tiap bomb aktif memakai 1 kapasitas (F02).
     * Kondisi gagal:
     * - Tidak ada. Pemanggil sudah mengecek canPlaceBomb().
     * Contoh:
     * - activeBombs 0, onBombPlaced(): activeBombs jadi 1.
     * Dipakai oleh: Game.placeBomb.
     */
    public void onBombPlaced() {
        activeBombs++;
    }

    /**
     * Mencatat bahwa salah satu bomb milik player sudah meledak.
     * Aturan:
     * - activeBombs berkurang 1, karena kapasitas kembali setelah bomb meledak (F02).
     * Kondisi gagal:
     * - activeBombs sudah 0: tidak melakukan apa-apa.
     * Contoh:
     * - activeBombs 2, onBombExploded(): activeBombs jadi 1.
     * Dipakai oleh: Game.explodeBomb.
     */
    public void onBombExploded() {
        if (activeBombs > 0) {
            activeBombs--;
        }
    }

    /**
     * Mengecek apakah player masih punya nyawa.
     * Aturan:
     * - Hidup kalau nyawa lebih dari 0.
     * Kondisi gagal:
     * - Nyawa 0: return false.
     * Contoh:
     * - Nyawa 3: true.
     * - Nyawa 0: false.
     * Dipakai oleh: Game.getNearestAlivePlayer, Game.isLose, Game.isWin.
     */
    public boolean isAlive() {
        return lives > 0;
    }

    /**
     * Mengubah jumlah nyawa, dengan batas atas MAX_LIVES.
     * Aturan (F06, kontrak no. 14):
     * - Nilai di atas MAX_LIVES (5) disimpan sebagai 5.
     * Kondisi gagal:
     * - Tidak ada. Nilai yang melewati batas dipotong.
     * Contoh:
     * - setLives(4): nyawa 4.
     * - setLives(6): nyawa 5.
     * Dipakai oleh: PowerUp.applyTo (HEART).
     */
    public void setLives(int lives) {
        this.lives = Math.min(lives, MAX_LIVES);
    }

    /**
     * Mengubah kapasitas bomb, dengan batas atas MAX_BOMB_CAPACITY.
     * Aturan (F06, kontrak no. 14):
     * - Nilai di atas MAX_BOMB_CAPACITY (3) disimpan sebagai 3.
     * Kondisi gagal:
     * - Tidak ada. Nilai yang melewati batas dipotong.
     * Contoh:
     * - setBombCapacity(2): kapasitas 2.
     * - setBombCapacity(4): kapasitas 3.
     * Dipakai oleh: PowerUp.applyTo (BOMB_UP).
     */
    public void setBombCapacity(int bombCapacity) {
        this.bombCapacity = Math.min(bombCapacity, MAX_BOMB_CAPACITY);
    }

    /**
     * Mengubah blast range, dengan batas atas MAX_BLAST_RANGE.
     * Aturan (F06, kontrak no. 14):
     * - Nilai di atas MAX_BLAST_RANGE (5) disimpan sebagai 5.
     * Kondisi gagal:
     * - Tidak ada. Nilai yang melewati batas dipotong.
     * Contoh:
     * - setBlastRange(2): blast range 2.
     * - setBlastRange(6): blast range 5.
     * Dipakai oleh: PowerUp.applyTo (FIRE_UP).
     */
    public void setBlastRange(int blastRange) {
        this.blastRange = Math.min(blastRange, MAX_BLAST_RANGE);
    }

    /**
     * Mengubah speed dasar player, dengan batas atas MAX_SPEED.
     * Aturan (F06, kontrak no. 12 dan 14):
     * - Nilai di atas MAX_SPEED (8.0) disimpan sebagai 8.0.
     * - Ini speed dasar. Efek Water Tile dihitung terpisah saat menentukan moveCooldown.
     * Kondisi gagal:
     * - Tidak ada. Nilai yang melewati batas dipotong.
     * Contoh:
     * - setSpeed(6.0): speed 6.0.
     * - setSpeed(10.0): speed 8.0.
     * Dipakai oleh: PowerUp.applyTo (SPEED_UP).
     */
    public void setSpeed(double speed) {
        this.speed = Math.min(speed, MAX_SPEED);
    }

    public void setRemoteUnlocked(boolean remoteUnlocked) {
        this.remoteUnlocked = remoteUnlocked;
    }

    public Position getSpawn() {
        return spawn;
    }

    public Direction getDirection() {
        return direction;
    }

    /**
     * Mengubah arah hadap tanpa melangkah. Dipakai Game.movePlayer saat langkahnya ditolak, karena arah hadap
     * tetap harus berubah. d null diabaikan.
     */
    public void setDirection(Direction d) {
        if (d != null) {
            this.direction = d;
        }
    }

    public int getLives() {
        return lives;
    }

    public int getBombCapacity() {
        return bombCapacity;
    }

    public int getActiveBombs() {
        return activeBombs;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getSpeed() {
        return speed;
    }

    public double getMoveCooldown() {
        return moveCooldown;
    }

    public void setMoveCooldown(double moveCooldown) {
        this.moveCooldown = moveCooldown;
    }

    public boolean isInvulnerable() {
        return invulnerable;
    }

    public double getInvulnerableTimer() {
        return invulnerableTimer;
    }

    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    public BombType getSelectedBomb() {
        return selectedBomb;
    }

    public void setSelectedBomb(BombType selectedBomb) {
        this.selectedBomb = selectedBomb;
    }

    public Set<Object> getDamagedBy() {
        return damagedBy;
    }
}
