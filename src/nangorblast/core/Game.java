package nangorblast.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import nangorblast.block.Block;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombFactory;
import nangorblast.bomb.BombType;
import nangorblast.bomb.Explosion;
import nangorblast.enemy.Enemy;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;
import nangorblast.event.GameEvent;
import nangorblast.event.GameEventBus;
import nangorblast.event.GameEventType;
import nangorblast.input.InputCommand;
import nangorblast.map.GameMap;
import nangorblast.powerup.PowerUp;

/**
 * Model utama (MVC): menyimpan seluruh state satu sesi permainan.
 */
public class Game {

    public static final double START_TIMER = 300.0;
    public static final int NORMAL_ENEMY_COUNT = 5;
    public static final int SINGLE_PLAYER_COUNT = 1;
    public static final int CO_OP_PLAYER_COUNT = 2;

    private final GameMap currentMap;
    private final int playerCount;
    private final List<Player> players;
    private final EntityManager<Enemy> enemies;
    private final EntityManager<Bomb> bombs;
    private final EntityManager<Explosion> explosions;
    private final EntityManager<Block> blocks;
    private final EntityManager<PowerUp> powerUps;
    private final ScoreManager score;
    private final GameEventBus eventBus;
    private final BombFactory bombFactory;
    private double timer;
    private GameState gameState;

    public Game(GameMap map, int playerCount) {
        this.currentMap = map;
        this.playerCount = playerCount;
        this.players = new ArrayList<>();
        this.enemies = new EntityManager<>();
        this.bombs = new EntityManager<>();
        this.explosions = new EntityManager<>();
        this.blocks = new EntityManager<>();
        this.powerUps = new EntityManager<>();
        this.score = new ScoreManager();
        this.eventBus = new GameEventBus();
        this.bombFactory = new BombFactory();
        this.timer = START_TIMER;
        this.gameState = GameState.MENU;
    }

    /**
     * Menyiapkan satu sesi permainan dari map yang sudah dimuat dan divalidasi.
     * Aturan (F00):
     * - Buat entity dari isi map: block, 5 Normal Enemy (NORMAL_ENEMY_COUNT) di spawn masing-masing,
     *   dan boss (Leviathan) di spawn boss.
     * - Buat player sebanyak playerCount. Player 1 muncul di spawn P. Di co-op, player 2 muncul di tile
     *   kosong terdekat dari P (pakai GameMap.nearestWalkable, kontrak no. 8).
     * - Daftar bomb dan explosion dimulai kosong. Score 0, timer START_TIMER (300 detik).
     * - Mekanisme map mulai dari kondisi awal: semua Gate CLOSED.
     * - Block dari [hidden_powerup] menyimpan power-up yang ditentukan (misalnya (9,1) REMOTE_DETONATOR).
     * - ScoreManager didaftarkan ke eventBus supaya score bertambah lewat event (kontrak no. 10).
     * - Di akhir, gameState menjadi PLAYING.
     * - Tipe tiap Normal Enemy diambil dari bagian [patrol] file map, format "x,y TYPE x1,y1 x2,y2 ...":
     *   TYPE PATROL menjadi PatrolEnemy, CHASE menjadi ChaseEnemy, dengan titik patrol sesudahnya.
     *   Enemy yang tidak punya baris patrol diam di spawn-nya (dibuat dengan jalur patrol kosong) (kontrak no. 15).
     * Kondisi gagal:
     * - Map sudah divalidasi sebelumnya oleh MapValidator, jadi method ini tidak memvalidasi ulang.
     * Contoh:
     * - Mode normal dengan blue_resort.txt: 1 player di (1,1), 5 enemy, boss di (11,6), timer 300.0, state PLAYING.
     * - Mode co-op: player 2 muncul di tile kosong terdekat dari (1,1), misalnya (2,1).
     * Dipakai oleh: GameController.startGame, Game.restart.
     */
    public void initialize() {
        // TODO
    }

    /**
     * Mengembalikan permainan ke kondisi awal tanpa memuat ulang file map.
     * Aturan (F00):
     * - Semua entity, mekanisme map (Gate kembali CLOSED), nyawa, kapasitas bomb, blast range,
     *   jenis bomb terpilih, score, dan timer kembali ke nilai awal.
     * - Efek power-up juga hilang karena restart adalah awal permainan baru (F06).
     * - Setelah restart, gameState menjadi PLAYING.
     * Kondisi gagal:
     * - Tidak ada.
     * Contoh:
     * - Restart saat score 600 dan timer 120.0: score jadi 0, timer 300.0, nyawa 3, bombCapacity 1.
     * - Restart setelah Gate dibuka: semua Gate CLOSED lagi.
     * Dipakai oleh: GameController.restart (menu pause dan setelah WIN atau LOSE).
     */
    public void restart() {
        // TODO
    }

    /**
     * Menggerakkan player satu tile ke arah d kalau tile tujuannya boleh dimasuki.
     * Aturan (F01, F07, kontrak no. 14):
     * - Player hanya boleh melangkah kalau player.getMoveCooldown() <= 0.
     * - Player tidak bisa menembus block, enemy, bomb aktif, Gate CLOSED, atau batas map.
     *   Tile tujuan dicek dengan isWalkableForPlayer.
     * - Player boleh keluar dari tile bomb yang baru dipasangnya, tapi tidak boleh masuk lagi ke tile bomb aktif.
     * - Arah hadap player tetap berubah ke d walaupun langkahnya ditolak.
     * - Setelah melangkah, moveCooldown = 1.0 / kecepatan efektif. Kecepatan efektif = speed player,
     *   dikali WaterTile.SPEED_FACTOR (0.5) kalau player berada di Water Tile.
     * - Saat masuk ke tile baru, panggil onEnter tile itu (Switch men-toggle semua Gate).
     *   Toggle hanya terjadi saat masuk, bukan saat diam di atas Switch.
     * - Kalau tile tujuan berisi power-up, panggil PowerUp.applyTo(player), power-up hilang dari map,
     *   lalu kirim event POWERUP_TAKEN.
     * Kondisi gagal:
     * - Player tidak hidup: tidak melakukan apa-apa.
     * - moveCooldown masih di atas 0: posisi tidak berubah.
     * - Tile tujuan terhalang: posisi tidak berubah.
     * - gameState bukan PLAYING: tidak melakukan apa-apa.
     * Contoh:
     * - Player speed 4.0 di (1,1), movePlayer(p, RIGHT) ke (2,1) lantai kosong: pindah ke (2,1), moveCooldown 0.25.
     * - Player di (1,1), movePlayer(p, UP) ke (1,0) Indestructible: player tetap di (1,1).
     * - Player speed 4.0 di Water Tile (5,1): setelah melangkah, moveCooldown 0.5.
     * Dipakai oleh: handleCommand (MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT).
     */
    public void movePlayer(Player player, Direction d) {
        // TODO
    }

    /**
     * Memasang bomb jenis selectedBomb milik player di posisi player.
     * Aturan (F02):
     * - Bomb dibuat lewat bombFactory.create(...) dan terikat ke player pemiliknya.
     * - Tiap bomb aktif memakai 1 kapasitas.
     * - Bomb hanya bisa dipasang di tile yang bisa dilalui dan belum ada bomb aktif.
     * - Remote Bomb perlu Remote Detonator (player.isRemoteUnlocked()).
     * - Kirim event BOMB_PLACED.
     * Kondisi gagal (tidak memasang apa-apa):
     * - player.canPlaceBomb() false (kapasitas habis).
     * - Sudah ada bomb aktif di tile itu.
     * - Jenis terpilih REMOTE tapi Remote Detonator belum didapat.
     * - Player tidak hidup atau gameState bukan PLAYING.
     * Contoh:
     * - bombCapacity 1, belum ada bomb: NormalBomb terpasang di posisi player, activeBombs jadi 1.
     * - bombCapacity 1, sudah ada 1 bomb aktif: tidak ada bomb baru.
     * Dipakai oleh: handleCommand (PLACE_BOMB).
     */
    public void placeBomb(Player player) {
        // TODO: pakai bombFactory.create(...)
    }

    /**
     * Mengganti jenis bomb terpilih milik player untuk pemasangan berikutnya.
     * Aturan (F02):
     * - Jenis bomb terpilih berlaku untuk pemasangan berikutnya, bomb yang sudah terpasang tidak berubah.
     * - Jenis bomb terpilih ditampilkan di HUD.
     * - Memilih REMOTE sebelum player punya Remote Detonator ditolak di sini (kontrak no. 15).
     * Kondisi gagal (pilihan tidak berubah):
     * - type REMOTE dan player.isRemoteUnlocked() false.
     * - Player atau type null, atau player tidak hidup.
     * Contoh:
     * - selectBomb(p, PUMPED): player.getSelectedBomb() jadi PUMPED, bomb berikutnya PumpedBomb.
     * - selectBomb(p, REMOTE) sebelum mengambil Remote Detonator: pilihan tetap seperti sebelumnya.
     * Dipakai oleh: handleCommand (SELECT_NORMAL, SELECT_PUMPED, SELECT_REMOTE).
     */
    public void selectBomb(Player player, BombType type) {
        // TODO
    }

    /**
     * Meledakkan Remote Bomb milik player.
     * Aturan (F02):
     * - Remote Bomb tidak punya fuse dan diledakkan dengan aksi DETONATE.
     * - Hanya bomb milik player ini yang diledakkan. Bomb di-trigger, lalu diledakkan lewat explodeBomb.
     * - DETONATE meledakkan semua Remote Bomb aktif milik player itu sekaligus (kontrak no. 15).
     * Kondisi gagal:
     * - Player tidak punya Remote Bomb aktif: tidak melakukan apa-apa.
     * - player null: tidak melakukan apa-apa.
     * Contoh:
     * - P1 punya 1 Remote Bomb di (4,5): bomb itu meledak.
     * - P1 punya 2 Remote Bomb: keduanya meledak.
     * - P1 menekan Q saat hanya P2 yang punya Remote Bomb: tidak ada yang meledak.
     * Dipakai oleh: handleCommand (DETONATE).
     */
    public void detonateRemote(Player player) {
        // TODO
    }

    /**
     * Menjalankan satu input pemain.
     * Aturan (F01, F02, F09, kontrak no. 13 dan 15):
     * - Player diambil dari getPlayers() berdasarkan cmd.getPlayerIndex() (0 untuk P1, 1 untuk P2).
     * - MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT memanggil movePlayer dengan Direction yang sesuai.
     * - PLACE_BOMB memanggil placeBomb. SELECT_NORMAL, SELECT_PUMPED, SELECT_REMOTE memanggil selectBomb.
     *   DETONATE memanggil detonateRemote.
     * - PAUSE mengubah gameState dari PLAYING ke PAUSED. Pilihan di menu pause diurus GameController.
     * - Aksi player hanya dijalankan saat gameState PLAYING.
     * Kondisi gagal (tidak melakukan apa-apa):
     * - cmd null atau aksinya NONE.
     * - playerIndex tidak ada di daftar player (misalnya P2 di mode 1 player).
     * - gameState bukan PLAYING (kecuali PAUSE yang memang mengubah state).
     * Contoh:
     * - InputCommand(0, MOVE_RIGHT): P1 melangkah ke kanan kalau boleh.
     * - InputCommand(1, PLACE_BOMB) di mode 1 player: diabaikan.
     * - InputCommand(0, PAUSE) saat PLAYING: gameState jadi PAUSED.
     * Dipakai oleh: GameEngine (input-loop), di dalam synchronized (lock).
     */
    public void handleCommand(InputCommand cmd) {
        // TODO
    }

    /**
     * Memperbarui semua Normal Enemy dan boss sebanyak dt detik.
     * Aturan (F05, kontrak no. 3 dan 15):
     * - Panggil update(dt, this) untuk setiap enemy aktif, termasuk boss.
     * - Cek kontak: enemy atau boss yang berada di tile yang sama dengan player memberi damage lewat
     *   damagePlayer(player, enemy). Source-nya objek enemy itu sendiri.
     * - Hanya berjalan saat gameState PLAYING, supaya enemy berhenti saat PAUSED.
     * Kondisi gagal:
     * - gameState bukan PLAYING: tidak melakukan apa-apa.
     * Contoh:
     * - Saat PAUSED, updateEnemies(0.1) tidak menggerakkan enemy mana pun.
     * - Chase Enemy masuk ke tile P1: P1 kehilangan 1 nyawa lalu respawn.
     * Dipakai oleh: GameEngine (enemy-loop), di dalam synchronized (lock).
     */
    public void updateEnemies(double dt) {
        // TODO
    }

    /**
     * Memperbarui bomb, explosion, mekanisme map, timer, dan kondisi akhir game sebanyak dt detik.
     * Aturan (F02, F03, F07, F09, kontrak no. 15):
     * - Kurangi timer sebesar dt. Timer tidak boleh di bawah 0.
     * - Update player (moveCooldown dan invulnerable), bomb (fuse), dan explosion (durasi dan damage 0,5 detik).
     * - Bomb yang triggered diledakkan lewat explodeBomb. Chain diproses sampai tidak ada bomb triggered tersisa,
     *   dan bomb yang sudah meledak tidak diproses ulang.
     * - Update Gate lewat GameMap.updateGates dengan posisi yang sedang ditempati player, enemy, dan bomb,
     *   supaya Gate yang pendingClose baru menutup saat tile-nya kosong.
     * - Buang entity yang tidak aktif (EntityManager.removeInactive).
     * - Cek isWin dan isLose. Kalau WIN, set gameState WIN lalu kirim GAME_WON dengan source this:
     *   eventBus.publish(new GameEvent(GameEventType.GAME_WON, this, posisi player di exit)).
     *   ScoreManager yang menambah bonus (100 per sisa nyawa, 10 per detik sisa timer) dengan membaca Game ini.
     *   Jangan menambah bonus sendiri di sini, supaya tidak dihitung dua kali (F08).
     *   Kalau LOSE, set gameState LOSE lalu kirim GAME_LOST.
     * - Hanya berjalan saat gameState PLAYING.
     * Kondisi gagal:
     * - gameState bukan PLAYING: tidak melakukan apa-apa, jadi timer dan fuse berhenti saat PAUSED.
     * Contoh:
     * - Timer 300.0, updateBombsAndMap(0.1): timer 299.9.
     * - Timer 0.05, updateBombsAndMap(0.1): timer 0.0, gameState LOSE.
     * - NormalBomb dengan sisa fuse 0.05, updateBombsAndMap(0.1): bomb meledak.
     * Dipakai oleh: GameEngine (bomb-map-loop), di dalam synchronized (lock).
     */
    public void updateBombsAndMap(double dt) {
        if (gameState != GameState.PLAYING) {
            return;
        }
        updateTimer(dt);
        // TODO (PIC F01, F02, F03): update player, fuse bomb, chain explosion, dan removeInactive.
        currentMap.updateGates(dt, collectOccupiedPositions());
        checkGameOver();
    }

    /**
     * Mengumpulkan posisi player hidup, enemy, dan bomb. Gate yang pendingClose baru menutup kalau tile-nya
     * tidak ada di kumpulan ini (F07).
     */
    private Set<Position> collectOccupiedPositions() {
        Set<Position> occupied = new HashSet<>();
        for (Player p : players) {
            if (p.isAlive()) {
                addPosition(occupied, p);
            }
        }
        addPositions(occupied, getEnemies());
        addPositions(occupied, getBombs());
        return occupied;
    }

    /**
     * Daftar null dilewati, karena EntityManager.getActive bisa mengembalikan null selama belum diisi PIC-nya.
     */
    private void addPositions(Set<Position> occupied, List<? extends GameEntity> entities) {
        if (entities == null) {
            return;
        }
        for (GameEntity entity : entities) {
            addPosition(occupied, entity);
        }
    }

    private void addPosition(Set<Position> occupied, GameEntity entity) {
        if (entity != null && entity.getPosition() != null) {
            occupied.add(entity.getPosition());
        }
    }

    /**
     * Mengurangi timer sebesar dt detik, tanpa turun di bawah 0 (F09).
     */
    private void updateTimer(double dt) {
        timer = Math.max(0.0, timer - dt);
    }

    /**
     * Mengubah gameState menjadi WIN atau LOSE kalau kondisinya terpenuhi, lalu mengirim event-nya (F09).
     * WIN dicek lebih dulu, jadi player yang mencapai exit tepat saat timer habis tetap menang.
     * Bonus score WIN dihitung ScoreManager dari event GAME_WON, bukan di sini (F08).
     */
    private void checkGameOver() {
        if (isWin()) {
            gameState = GameState.WIN;
            eventBus.publish(new GameEvent(GameEventType.GAME_WON, this, currentMap.getExit()));
        } else if (isLose()) {
            gameState = GameState.LOSE;
            eventBus.publish(new GameEvent(GameEventType.GAME_LOST, this, null));
        }
    }

    /**
     * Memberi damage ke player dan menangani akibatnya (satu-satunya jalur damage ke player).
     * Aturan (F01, kontrak no. 14):
     * - Panggil p.takeDamage(source). Kalau hasilnya false, berhenti di situ.
     * - Kalau damage masuk, kirim event PLAYER_DAMAGED.
     * - Kalau nyawa p menjadi 0, kirim event PLAYER_DIED lalu cek LOSE (isLose).
     * - Kalau p masih punya nyawa, panggil respawnPlayer(p).
     * - source dipakai untuk mencegah damage ganda dari aktivasi yang sama: objek Explosion untuk ledakan,
     *   boss.getCurrentActivation() untuk serangan boss, dan objek enemy itu sendiri untuk kontak dengan
     *   enemy atau boss (kontrak no. 15).
     * Kondisi gagal:
     * - p.takeDamage(source) mengembalikan false (invulnerable, source sudah tercatat, atau nyawa sudah 0):
     *   tidak ada event dan tidak ada respawn.
     * Contoh:
     * - P1 nyawa 3 terkena Explosion A: nyawa 2, event PLAYER_DAMAGED, P1 respawn di (1,1) dan invulnerable 1,5 detik.
     * - P1 nyawa 1 terkena Tail Splash: nyawa 0, event PLAYER_DAMAGED dan PLAYER_DIED. Mode normal: LOSE.
     * - P1 sedang invulnerable terkena Explosion B: tidak terjadi apa-apa.
     * Dipakai oleh: explodeBomb, Explosion.update, AttackPattern.execute, Bubble.update, updateEnemies (kontak).
     */
    public void damagePlayer(Player p, Object source) {
        // TODO
    }

    /**
     * Memberi damage ke enemy atau boss dan menangani akibatnya (satu-satunya jalur damage ke enemy).
     * Aturan (F05, kontrak no. 14):
     * - Panggil e.takeDamage(amount). Untuk boss, damage hanya masuk kalau boss sedang vulnerable.
     * - Kalau enemy mati, kirim event ENEMY_KILLED (Normal Enemy) atau BOSS_KILLED (boss) dengan source = enemy
     *   yang mati: eventBus.publish(new GameEvent(GameEventType.ENEMY_KILLED, e, e.getPosition())).
     * - ScoreManager menambah score sebesar e.getScoreValue() dari source event itu (100 untuk Normal Enemy,
     *   500 untuk Leviathan). Event dengan source selain Enemy tidak menambah score.
     * Kondisi gagal:
     * - Enemy sudah tidak aktif: tidak melakukan apa-apa.
     * - Boss tidak vulnerable: health tidak berubah dan tidak ada event.
     * Contoh:
     * - Normal Enemy health 1, damageEnemy(e, 1): enemy mati, event ENEMY_KILLED, score +100.
     * - Leviathan health 2 dan vulnerable, damageEnemy(boss, 2): boss mati, event BOSS_KILLED, score +500.
     * - Leviathan tidak vulnerable, damageEnemy(boss, 2): tidak terjadi apa-apa.
     * Dipakai oleh: explodeBomb, Explosion.update.
     */
    public void damageEnemy(Enemy e, int amount) {
        // TODO
    }

    /**
     * Menghancurkan block yang terkena ledakan dan memunculkan power-up kalau ada.
     * Aturan (F03, F04, kontrak no. 14):
     * - Panggil b.destroy(). Tile block itu menjadi bisa dilalui.
     * - Kalau b DestructibleBlock, panggil spawnPowerUp(): hidden power-up kalau di-set lewat [hidden_powerup],
     *   atau peluang 30% power-up acak. Power-up yang muncul dimasukkan ke daftar powerUps.
     * - Kirim event BLOCK_DESTROYED, lalu POWERUP_SPAWNED kalau ada power-up yang muncul.
     * - Method ini hanya dipanggil untuk block di Explosion.getHitBlocks(), yang memang bisa hancur oleh bomb itu.
     * Kondisi gagal:
     * - Block sudah hancur: tidak melakukan apa-apa.
     * Contoh:
     * - Block (9,1) hancur: event BLOCK_DESTROYED, power-up REMOTE_DETONATOR muncul di (9,1), event POWERUP_SPAWNED.
     * - Block (8,8) tanpa hidden power-up hancur dan undian 30% gagal: hanya event BLOCK_DESTROYED.
     * Dipakai oleh: explodeBomb.
     */
    public void destroyBlock(Block b) {
        // TODO
    }

    /**
     * Meledakkan bomb dan memproses semua yang terkena ledakannya.
     * Aturan (F02, F03, kontrak no. 14):
     * - Panggil b.explode() untuk mendapat Explosion, lalu jalankan spread(currentMap, daftar block aktif).
     * - Masukkan explosion ke daftar explosions supaya tampil sebagai '*' selama 0,5 detik.
     * - Proses semua yang ada di affectedTiles:
     *   player (termasuk pemilik bomb) lewat damagePlayer(p, explosion);
     *   Normal Enemy lewat damageEnemy(e, 1), karena Normal Enemy punya 1 health;
     *   boss lewat damageEnemy(boss, b.getBossDamage());
     *   bomb lain di-trigger (chain). Bomb yang sudah triggered tidak dipicu ulang.
     * - Semua block di explosion.getHitBlocks() dihancurkan lewat destroyBlock.
     * - Power-up tidak terkena explosion.
     * - Kembalikan kapasitas bomb ke owner (owner.onBombExploded()), lalu kirim event BOMB_EXPLODED.
     * Kondisi gagal:
     * - b sudah pernah meledak (b.explode() mengembalikan null): tidak melakukan apa-apa.
     * Contoh:
     * - NormalBomb P1 di (2,1) range 1 dengan P1 berdiri di (3,1): P1 kehilangan 1 nyawa, kapasitas P1 kembali.
     * - Bomb A meledak dan bomb B ada di affectedTiles: B triggered dan ikut meledak (chain).
     * - PumpedBomb mengenai boss yang vulnerable: health boss berkurang 2.
     * Dipakai oleh: updateBombsAndMap untuk setiap bomb yang triggered, detonateRemote.
     */
    public void explodeBomb(Bomb b) {
        // TODO
    }

    /**
     * Mengecek kondisi menang.
     * Aturan (F09, B04):
     * - WIN kalau semua Normal Enemy dan boss sudah kalah, lalu minimal satu player yang masih hidup
     *   berada di tile exit.
     * Kondisi gagal (return false):
     * - Masih ada enemy atau boss yang hidup, walaupun player sudah di exit.
     * - Semua musuh kalah tapi belum ada player hidup di exit.
     * Contoh:
     * - 5 enemy dan boss kalah, P1 di exit (12,1): true.
     * - Boss masih hidup, P1 di exit: false.
     * Dipakai oleh: updateBombsAndMap.
     */
    public boolean isWin() {
        // Cek player di exit lebih dulu: tanpa player di exit, daftar musuh tidak perlu diperiksa.
        if (!isAlivePlayerAtExit()) {
            return false;
        }
        for (Enemy e : getEnemies()) {
            if (e.isActive()) {
                return false;
            }
        }
        return true;
    }

    private boolean isAlivePlayerAtExit() {
        Position exit = currentMap.getExit();
        for (Player p : players) {
            if (p.isAlive() && p.getPosition().equals(exit)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Mengecek kondisi kalah.
     * Aturan (F09, B04):
     * - LOSE kalau timer sudah 0, atau semua player kehabisan nyawa.
     * Kondisi gagal (return false):
     * - Timer masih di atas 0 dan minimal satu player masih punya nyawa.
     * Contoh:
     * - Timer 0.0: true.
     * - Co-op, P1 nyawa 0 dan P2 nyawa 2: false.
     * - Co-op, kedua player nyawa 0: true.
     * Dipakai oleh: updateBombsAndMap, damagePlayer.
     */
    public boolean isLose() {
        if (timer <= 0.0) {
            return true;
        }
        return areAllPlayersDead();
    }

    /**
     * True kalau ada player dan semuanya sudah kehabisan nyawa. Daftar player kosong (game belum
     * di-initialize) tidak dianggap kalah.
     */
    private boolean areAllPlayersDead() {
        if (players.isEmpty()) {
            return false;
        }
        for (Player p : players) {
            if (p.isAlive()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Mengecek apakah player boleh masuk ke tile di posisi p saat ini.
     * Aturan (F01, F04, F07, kontrak no. 15):
     * - Boleh kalau p di dalam map, tile-nya bisa dilalui (bukan Gate CLOSED), dan tidak ada block aktif,
     *   bomb aktif, Normal Enemy, atau boss di p.
     * - Water Tile dan Gate OPEN bisa dimasuki.
     * - Player lain tidak dicek di sini.
     * Kondisi gagal (return false):
     * - Salah satu penghalang di atas ada di p.
     * - p null.
     * Contoh:
     * - (1,0) Indestructible: false.
     * - (5,3) Gate CLOSED: false. Setelah Gate dibuka: true.
     * - (5,1) Water kosong: true.
     * - (11,2) ada Normal Enemy: false.
     * Dipakai oleh: movePlayer.
     */
    public boolean isWalkableForPlayer(Position p) {
        // TODO
        return false;
    }

    /**
     * Mengecek apakah Normal Enemy atau boss boleh masuk ke tile di posisi p saat ini.
     * Aturan (F04, F05, F07, kontrak no. 15):
     * - Sama dengan isWalkableForPlayer: di dalam map, bukan Gate CLOSED, tidak ada block aktif, bomb aktif,
     *   Normal Enemy lain, atau boss.
     * - Bedanya, player tidak menghalangi, karena enemy yang masuk ke tile player memberi damage lewat kontak.
     * - Water Tile dan Gate OPEN bisa dimasuki.
     * Kondisi gagal (return false):
     * - Salah satu penghalang di atas ada di p.
     * - p null.
     * Contoh:
     * - (12,1) ditempati P1: true (enemy boleh masuk dan memberi damage).
     * - (12,2) ditempati Normal Enemy lain: false.
     * - (5,3) Gate CLOSED: false.
     * Dipakai oleh: NormalEnemy.patrol, ChaseEnemy, BossEnemy (gerak saat COOLDOWN), Enemy.move.
     */
    public boolean isWalkableForEnemy(Position p) {
        // TODO
        return false;
    }

    /**
     * Mengembalikan block aktif di posisi p.
     * Aturan:
     * - Hanya block yang masih aktif (belum hancur) yang dihitung.
     * Kondisi gagal:
     * - Tidak ada block aktif di p: return null.
     * Contoh:
     * - getBlockAt((9,1)) di awal permainan: DestructibleBlock.
     * - getBlockAt((9,1)) setelah block itu hancur: null.
     * Dipakai oleh: isWalkableForPlayer, isWalkableForEnemy, placeBomb.
     */
    public Block getBlockAt(Position p) {
        // TODO
        return null;
    }

    /**
     * Mencari tile untuk respawn player.
     * Aturan (F01, kontrak no. 7, 14, dan 15):
     * - Tile dianggap terisi kalau ada block, bomb, Normal Enemy, boss, atau player lain, atau tile-nya
     *   tidak bisa dilalui.
     * - Kalau spawn kosong, kembalikan spawn.
     * - Kalau spawn terisi, cari tile kosong terdekat lewat BFS (GameMap.nearestWalkable).
     * Kondisi gagal:
     * - Tidak ada tile kosong sama sekali: kembalikan spawn, lalu catat peringatan lewat GameLogger.getInstance().warning(...).
     * - spawn null: tidak melakukan apa-apa dan mengembalikan null.
     * Contoh:
     * - Spawn (1,1) kosong: (1,1).
     * - Spawn (1,1) ditempati enemy: tile kosong terdekat, misalnya (2,1).
     * - Co-op, P1 berdiri di (1,1) saat P2 respawn: P2 muncul di tile kosong terdekat.
     * Dipakai oleh: respawnPlayer, initialize (posisi player 2 di co-op).
     */
    public Position findRespawnTile(Position spawn) {
        // TODO
        return spawn;
    }

    /**
     * Melakukan respawn player setelah kehilangan nyawa.
     * Aturan (F01, kontrak no. 14 dan 15):
     * - Cari tile lewat findRespawnTile(p.getSpawn()), lalu panggil p.respawn(tile itu).
     * - Player invulnerable 1,5 detik (Player.INVULNERABLE_DURATION).
     * - Panggil p.clearDamageSources(), supaya enemy yang sama bisa memberi damage lagi setelah invulnerable habis.
     * - Kirim event PLAYER_RESPAWNED.
     * Kondisi gagal:
     * - Nyawa player sudah 0: tidak respawn.
     * - player null: tidak melakukan apa-apa.
     * Contoh:
     * - P1 nyawa 2 setelah terkena explosion: pindah ke (1,1), invulnerable 1,5 detik, event PLAYER_RESPAWNED.
     * Dipakai oleh: damagePlayer.
     */
    public void respawnPlayer(Player player) {
        // TODO
    }

    /**
     * Mencari player hidup yang paling dekat dari pos.
     * Aturan (kontrak no. 8):
     * - Hanya player yang isAlive() true yang dihitung.
     * - Target Chase Enemy dan boss adalah player hidup terdekat.
     * - Jarak diukur dengan Position.distanceTo (Manhattan).
     * - Kalau dua player sama jauhnya, pilih player dengan index lebih kecil, yaitu P1 (kontrak no. 15).
     * Kondisi gagal:
     * - Tidak ada player hidup: return null.
     * - pos null: return null.
     * Contoh:
     * - Mode normal, P1 hidup: P1.
     * - Co-op, P1 berjarak 5 dan P2 berjarak 2 dari pos: P2.
     * - Co-op, P1 dan P2 sama-sama berjarak 3: P1.
     * - Co-op, P2 sudah mati: P1.
     * Dipakai oleh: ChaseEnemy, BossEnemy (mengunci target saat warning dan bergerak saat cooldown).
     */
    public Player getNearestAlivePlayer(Position pos) {
        // TODO
        return null;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public int getPlayerCount() {
        return playerCount;
    }

    public GameMap getCurrentMap() {
        return currentMap;
    }

    public List<Enemy> getEnemies() {
        return enemies.getActive();
    }

    public List<Bomb> getBombs() {
        return bombs.getActive();
    }

    public List<Explosion> getExplosions() {
        return explosions.getActive();
    }

    public List<Block> getBlocks() {
        return blocks.getActive();
    }

    public List<PowerUp> getPowerUps() {
        return powerUps.getActive();
    }

    public int getScore() {
        return score.getScore();
    }

    public ScoreManager getScoreManager() {
        return score;
    }

    public GameEventBus getEventBus() {
        return eventBus;
    }

    public double getTimer() {
        return timer;
    }

    public GameState getGameState() {
        return gameState;
    }

    public void setGameState(GameState state) {
        this.gameState = state;
    }
}
