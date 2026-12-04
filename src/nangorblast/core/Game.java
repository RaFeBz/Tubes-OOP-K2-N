package nangorblast.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import nangorblast.block.Block;
import nangorblast.block.DestructibleBlock;
import nangorblast.block.IndestructibleBlock;
import nangorblast.block.ReinforcedBlock;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombFactory;
import nangorblast.bomb.BombType;
import nangorblast.bomb.Explosion;
import nangorblast.enemy.ChaseEnemy;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.PatrolEnemy;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.entity.GameEntity;
import nangorblast.entity.Player;
import nangorblast.event.GameEvent;
import nangorblast.event.GameEventBus;
import nangorblast.event.GameEventType;
import nangorblast.input.InputCommand;
import nangorblast.input.PlayerAction;
import nangorblast.map.GameMap;
import nangorblast.map.GateTile;
import nangorblast.map.MapLoader;
import nangorblast.map.PatrolRoute;
import nangorblast.map.SwitchTile;
import nangorblast.map.Tile;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

/**
 * Model utama (MVC): menyimpan seluruh state satu sesi permainan.
 */
public class Game {

    public static final double START_TIMER = 300.0;
    public static final int NORMAL_ENEMY_COUNT = 5;
    public static final int SINGLE_PLAYER_COUNT = 1;
    public static final int CO_OP_PLAYER_COUNT = 2;
    // Damage explosion ke Normal Enemy. Normal Enemy punya 1 health, jadi sekali kena langsung kalah.
    public static final int NORMAL_ENEMY_EXPLOSION_DAMAGE = 1;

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
        // Semua daftar dikosongkan dulu, supaya method ini aman dipanggil ulang oleh restart.
        players.clear();
        enemies.clear();
        bombs.clear();
        explosions.clear();
        blocks.clear();
        powerUps.clear();

        score.reset();
        // subscribe menolak listener yang sudah terdaftar, jadi ScoreManager tidak terdaftar dua kali saat restart.
        eventBus.subscribe(score);
        timer = START_TIMER;

        closeAllGates();
        createBlocks();
        createEnemies();
        createPlayers();
        gameState = GameState.PLAYING;
    }

    /**
     * Membuat entity block dari posisi block di layout. Simbol D, R, dan # menentukan jenis block-nya (Factory dari map).
     */
    private void createBlocks() {
        for (Map.Entry<Position, Character> entry : currentMap.getBlockSpawns().entrySet()) {
            Position pos = entry.getKey();
            char symbol = entry.getValue();
            switch (symbol) {
                case MapLoader.DESTRUCTIBLE:
                    blocks.add(new DestructibleBlock(pos, createHiddenPowerUp(pos)));
                    break;
                case MapLoader.REINFORCED:
                    blocks.add(new ReinforcedBlock(pos));
                    break;
                default:
                    blocks.add(new IndestructibleBlock(pos));
                    break;
            }
        }
    }

    /**
     * Power-up tersembunyi dari bagian [hidden_powerup] untuk block di pos, atau null kalau tidak ada.
     */
    private PowerUp createHiddenPowerUp(Position pos) {
        PowerUpType type = currentMap.getPowerUpSpawns().get(pos);
        if (type == null) {
            return null;
        }
        return new PowerUp(pos, type);
    }

    /**
     * Membuat 5 Normal Enemy dari spawn E dan bagian [patrol], lalu boss Leviathan di spawn B.
     * Enemy tanpa baris patrol dibuat sebagai PatrolEnemy dengan jalur kosong, jadi diam di spawn-nya.
     */
    private void createEnemies() {
        for (Position spawn : currentMap.getEnemySpawns()) {
            PatrolRoute route = currentMap.getPatrolRoute(spawn);
            if (route == null) {
                enemies.add(new PatrolEnemy(spawn, new ArrayList<>()));
            } else if (route.getType() == PatrolRoute.Type.CHASE) {
                enemies.add(new ChaseEnemy(spawn, new ArrayList<>(route.getWaypoints())));
            } else {
                enemies.add(new PatrolEnemy(spawn, new ArrayList<>(route.getWaypoints())));
            }
        }
        enemies.add(new Leviathan(currentMap.getBossSpawn()));
    }

    /**
     * P1 muncul di spawn P. Player berikutnya (co-op) muncul di tile kosong terdekat dari P.
     * Karena P1 sudah berdiri di P, findRespawnTile otomatis mencari tile lain.
     */
    private void createPlayers() {
        Position spawn = currentMap.getPlayerSpawn();
        players.add(new Player(spawn));
        for (int i = 1; i < playerCount; i++) {
            players.add(new Player(findRespawnTile(spawn)));
        }
    }

    /**
     * Menutup semua Gate di map. Gate OPEN diminta menutup lalu langsung di-update dengan tile kosong.
     */
    private void closeAllGates() {
        for (int y = 0; y < currentMap.getHeight(); y++) {
            for (int x = 0; x < currentMap.getWidth(); x++) {
                Tile tile = currentMap.getTile(new Position(x, y));
                if (tile instanceof GateTile) {
                    GateTile gate = (GateTile) tile;
                    gate.requestClose();
                    gate.update(0.0, false);
                }
            }
        }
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
        // initialize sudah mengosongkan semua daftar, membuat ulang entity dari map, menutup Gate,
        // me-reset score dan timer, lalu mengubah state ke PLAYING. Player dibuat baru, jadi power-up ikut hilang.
        initialize();
    }

    /**
     * Menggerakkan player satu tile ke arah d kalau tile tujuannya boleh dimasuki.
     * Aturan (F01, F07, kontrak no. 14):
     * - Player hanya boleh melangkah kalau player.getMoveCooldown() <= 0.
     * - Player tidak bisa menembus block, enemy, bomb aktif, Gate CLOSED, atau batas map.
     *   Tile tujuan dicek dengan isWalkableForPlayer, kecuali bomb yang ditendang.
     * - Kalau tile tujuan berisi bomb, player menendangnya ke arah gerak sampai tile berikutnya terhalang.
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
        if (player == null || d == null || gameState != GameState.PLAYING || !player.isAlive()) {
            return;
        }
        // Arah hadap tetap berubah walaupun langkahnya nanti ditolak.
        player.setDirection(d);
        if (player.getMoveCooldown() > 0.0) {
            return;
        }
        Position target = player.getPosition().move(d);
        Bomb bomb = getBombAt(target);
        if (bomb != null) {
            if (!kickBomb(bomb, d)) {
                return;
            }
        } else if (!isWalkableForPlayer(target)) {
            return;
        }
        player.move(d);

        // Water Tile memperlambat lewat speedModifier() (polymorphism Tile), tile lain bernilai 1.0.
        Tile tile = currentMap.getTile(target);
        double effectiveSpeed = player.getSpeed() * tile.speedModifier();
        player.setMoveCooldown(1.0 / effectiveSpeed);

        // onEnter hanya dipanggil saat player masuk tile, jadi diam di atas Switch tidak men-toggle Gate.
        tile.onEnter(player, currentMap);
        if (tile instanceof SwitchTile) {
            eventBus.publish(new GameEvent(GameEventType.GATE_TOGGLED, player, target));
        }

        PowerUp powerUp = getPowerUpAt(target);
        if (powerUp != null) {
            powerUp.applyTo(player);
            powerUp.deactivate();
            eventBus.publish(new GameEvent(GameEventType.POWERUP_TAKEN, powerUp, target));
        }
    }

    /**
     * Menendang bomb sampai sebelum tile pertama yang terhalang.
     * Bomb tidak bergerak jika tile tepat di depannya tidak bisa dimasuki.
     */
    private boolean kickBomb(Bomb bomb, Direction direction) {
        Position destination = bomb.getPosition().move(direction);
        if (isBombKickBlocked(destination)) {
            return false;
        }

        while (true) {
            Position next = destination.move(direction);
            if (isBombKickBlocked(next)) {
                break;
            }
            destination = next;
        }
        bomb.setPosition(destination);
        return true;
    }

    /**
     * Memeriksa penghalang yang menghentikan bomb saat ditendang, termasuk semua player hidup.
     */
    private boolean isBombKickBlocked(Position position) {
        if (!currentMap.isWalkable(position)
                || getBlockAt(position) != null
                || getBombAt(position) != null
                || getEnemyAt(position) != null) {
            return true;
        }
        for (Player player : players) {
            if (player.isAlive() && player.getPosition().equals(position)) {
                return true;
            }
        }
        return false;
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
        if (player == null || gameState != GameState.PLAYING || !player.canPlaceBomb()) {
            return;
        }
        Position pos = player.getPosition();
        if (getBombAt(pos) != null) {
            return;
        }
        BombType type = player.getSelectedBomb();
        if (type == BombType.REMOTE && !player.isRemoteUnlocked()) {
            return;
        }
        Bomb bomb = bombFactory.create(type, pos, player);
        bombs.add(bomb);
        player.onBombPlaced();
        eventBus.publish(new GameEvent(GameEventType.BOMB_PLACED, bomb, pos));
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
        if (player == null || type == null || !player.isAlive()) {
            return;
        }
        if (type == BombType.REMOTE && !player.isRemoteUnlocked()) {
            return;
        }
        player.setSelectedBomb(type);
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
        if (player == null) {
            return;
        }
        for (Bomb b : getBombs()) {
            if (b.getOwner() == player && b.getType() == BombType.REMOTE) {
                b.trigger();
            }
        }
        processTriggeredBombs();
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
        if (cmd == null || cmd.getAction() == null || cmd.getAction() == PlayerAction.NONE) {
            return;
        }
        if (cmd.getAction() == PlayerAction.PAUSE) {
            if (gameState == GameState.PLAYING) {
                gameState = GameState.PAUSED;
            }
            return;
        }
        if (gameState != GameState.PLAYING) {
            return;
        }
        int index = cmd.getPlayerIndex();
        if (index < 0 || index >= players.size()) {
            return;
        }
        Player player = players.get(index);
        switch (cmd.getAction()) {
            case MOVE_UP:
                movePlayer(player, Direction.UP);
                break;
            case MOVE_DOWN:
                movePlayer(player, Direction.DOWN);
                break;
            case MOVE_LEFT:
                movePlayer(player, Direction.LEFT);
                break;
            case MOVE_RIGHT:
                movePlayer(player, Direction.RIGHT);
                break;
            case PLACE_BOMB:
                placeBomb(player);
                break;
            case SELECT_NORMAL:
                selectBomb(player, BombType.NORMAL);
                break;
            case SELECT_PUMPED:
                selectBomb(player, BombType.PUMPED);
                break;
            case SELECT_REMOTE:
                selectBomb(player, BombType.REMOTE);
                break;
            case DETONATE:
                detonateRemote(player);
                break;
            default:
                // Tombol menu (MENU_0 sampai MENU_4) diurus GameController, bukan di sini.
                break;
        }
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
        if (gameState != GameState.PLAYING) {
            return;
        }
        // Polymorphism: PatrolEnemy, ChaseEnemy, dan Leviathan masing-masing punya update sendiri.
        for (Enemy e : getEnemies()) {
            e.update(dt, this);
        }
        checkEnemyContact();
    }

    /**
     * Enemy atau boss yang berada di tile yang sama dengan player hidup memberi damage. Source-nya objek enemy itu.
     */
    private void checkEnemyContact() {
        for (Enemy e : getEnemies()) {
            for (Player p : players) {
                if (p.isAlive() && p.getPosition().equals(e.getPosition())) {
                    damagePlayer(p, e);
                }
            }
        }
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
        for (Player p : players) {
            p.update(dt, this);
        }
        // Explosion yang sudah ada di-update dulu (durasi 0,5 detik), baru fuse bomb berjalan.
        for (Explosion e : getExplosions()) {
            e.update(dt, this);
        }
        for (Bomb b : getBombs()) {
            b.update(dt, this);
        }
        processTriggeredBombs();
        currentMap.updateGates(dt, collectOccupiedPositions());
        removeInactiveEntities();
        // damagePlayer bisa sudah mengubah state ke LOSE di siklus ini, jadi event akhir tidak dikirim dua kali.
        if (gameState == GameState.PLAYING) {
            checkGameOver();
        }
    }

    /**
     * Meledakkan semua bomb yang triggered, termasuk bomb yang ikut ter-trigger karena chain.
     * Loop pasti berhenti: setiap bomb hanya bisa meledak sekali, dan bomb yang sudah meledak tidak aktif lagi.
     */
    private void processTriggeredBombs() {
        boolean foundTriggered = true;
        while (foundTriggered) {
            foundTriggered = false;
            for (Bomb b : getBombs()) {
                if (b.isTriggered() && !b.isExploded()) {
                    explodeBomb(b);
                    foundTriggered = true;
                }
            }
        }
    }

    /**
     * Membuang entity yang sudah tidak aktif dari semua daftar, di akhir siklus update.
     */
    private void removeInactiveEntities() {
        enemies.removeInactive();
        bombs.removeInactive();
        explosions.removeInactive();
        blocks.removeInactive();
        powerUps.removeInactive();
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
        if (p == null) {
            return;
        }
        if (!p.takeDamage(source)) {
            return;
        }
        eventBus.publish(new GameEvent(GameEventType.PLAYER_DAMAGED, p, p.getPosition()));
        if (p.isAlive()) {
            respawnPlayer(p);
            return;
        }
        eventBus.publish(new GameEvent(GameEventType.PLAYER_DIED, p, p.getPosition()));
        if (gameState == GameState.PLAYING) {
            checkGameOver();
        }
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
        if (e == null || !e.isActive()) {
            return;
        }
        // Boss yang tidak vulnerable mengabaikan damage di takeDamage-nya sendiri.
        e.takeDamage(amount);
        if (e.isActive()) {
            return;
        }
        GameEventType type = GameEventType.ENEMY_KILLED;
        if (e instanceof BossEnemy) {
            type = GameEventType.BOSS_KILLED;
        }
        eventBus.publish(new GameEvent(type, e, e.getPosition()));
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
        if (b == null || !b.isActive()) {
            return;
        }
        b.destroy();
        eventBus.publish(new GameEvent(GameEventType.BLOCK_DESTROYED, b, b.getPosition()));
        if (b instanceof DestructibleBlock) {
            PowerUp powerUp = ((DestructibleBlock) b).spawnPowerUp();
            if (powerUp != null) {
                powerUps.add(powerUp);
                eventBus.publish(new GameEvent(GameEventType.POWERUP_SPAWNED, powerUp, powerUp.getPosition()));
            }
        }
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
        if (b == null) {
            return;
        }
        Explosion explosion = b.explode();
        if (explosion == null) {
            return;
        }
        explosion.spread(currentMap, getBlocks());
        explosions.add(explosion);

        for (Position tile : explosion.getAffectedTiles()) {
            hitEntitiesAt(tile, explosion, b);
        }
        for (Block block : explosion.getHitBlocks()) {
            destroyBlock(block);
        }

        Player owner = b.getOwner();
        if (owner != null) {
            owner.onBombExploded();
        }
        eventBus.publish(new GameEvent(GameEventType.BOMB_EXPLODED, b, b.getPosition()));
    }

    /**
     * Memproses semua yang berdiri di satu tile ledakan: player kena damage, enemy dan boss kena damage,
     * dan bomb lain di-trigger (chain). Power-up tidak terkena.
     */
    private void hitEntitiesAt(Position tile, Explosion explosion, Bomb source) {
        for (Player p : players) {
            if (p.isAlive() && p.getPosition().equals(tile)) {
                damagePlayer(p, explosion);
            }
        }
        for (Enemy e : getEnemies()) {
            if (e.getPosition().equals(tile)) {
                if (e instanceof BossEnemy) {
                    damageEnemy(e, source.getBossDamage());
                } else {
                    damageEnemy(e, NORMAL_ENEMY_EXPLOSION_DAMAGE);
                }
            }
        }
        for (Bomb other : getBombs()) {
            if (other != source && other.getPosition().equals(tile)) {
                // trigger() sendiri menolak bomb yang sudah triggered, jadi chain tidak dipicu ulang.
                other.trigger();
            }
        }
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
        return isFreeOfObstacles(p);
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
        // Aturannya sama dengan player. Player memang tidak dihitung sebagai penghalang di isFreeOfObstacles,
        // jadi enemy boleh masuk ke tile player lalu memberi damage lewat kontak.
        return isFreeOfObstacles(p);
    }

    /**
     * True kalau p di dalam map, tile-nya bisa dilalui (bukan Gate CLOSED), dan tidak ada block aktif,
     * bomb aktif, Normal Enemy, atau boss di p. Player tidak dihitung sebagai penghalang.
     */
    private boolean isFreeOfObstacles(Position p) {
        if (p == null || !currentMap.isWalkable(p)) {
            return false;
        }
        return getBlockAt(p) == null && getBombAt(p) == null && getEnemyAt(p) == null;
    }

    /**
     * Bomb aktif di posisi p, atau null kalau tidak ada.
     */
    public Bomb getBombAt(Position p) {
        for (Bomb b : getBombs()) {
            if (b.getPosition().equals(p)) {
                return b;
            }
        }
        return null;
    }

    /**
     * Normal Enemy atau boss yang masih aktif di posisi p, atau null kalau tidak ada.
     */
    public Enemy getEnemyAt(Position p) {
        for (Enemy e : getEnemies()) {
            if (e.getPosition().equals(p)) {
                return e;
            }
        }
        return null;
    }

    /**
     * Power-up yang masih ada di map di posisi p, atau null kalau tidak ada.
     */
    public PowerUp getPowerUpAt(Position p) {
        for (PowerUp powerUp : getPowerUps()) {
            if (powerUp.getPosition().equals(p)) {
                return powerUp;
            }
        }
        return null;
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
        for (Block b : getBlocks()) {
            if (b.getPosition().equals(p)) {
                return b;
            }
        }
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
        return findRespawnTile(spawn, null);
    }

    /**
     * Sama dengan findRespawnTile(spawn), tapi player ignored tidak dihitung sebagai penghalang.
     * Dipakai saat respawn, supaya player yang sedang respawn tidak menghalangi dirinya sendiri.
     */
    private Position findRespawnTile(Position spawn, Player ignored) {
        if (spawn == null) {
            return null;
        }
        // BFS dari GameMap (kontrak no. 7). Lambda ini menentukan tile mana yang dianggap kosong.
        Position tile = currentMap.nearestWalkable(spawn, pos -> isFreeForRespawn(pos, ignored));
        if (tile == null) {
            GameLogger.getInstance().warning("Tidak ada tile kosong untuk respawn, player ditaruh di spawn " + spawn);
            return spawn;
        }
        return tile;
    }

    /**
     * Tile kosong untuk respawn: bisa dilalui player dan tidak ditempati player hidup lain.
     */
    private boolean isFreeForRespawn(Position pos, Player ignored) {
        if (!isWalkableForPlayer(pos)) {
            return false;
        }
        for (Player other : players) {
            if (other != ignored && other.isAlive() && other.getPosition().equals(pos)) {
                return false;
            }
        }
        return true;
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
        if (player == null || !player.isAlive()) {
            return;
        }
        Position tile = findRespawnTile(player.getSpawn(), player);
        player.respawn(tile);
        player.clearDamageSources();
        eventBus.publish(new GameEvent(GameEventType.PLAYER_RESPAWNED, player, tile));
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
        if (pos == null) {
            return null;
        }
        Player nearest = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Player p : players) {
            if (!p.isAlive()) {
                continue;
            }
            int distance = pos.distanceTo(p.getPosition());
            // Pakai '<' (bukan '<='), jadi kalau jaraknya sama, player dengan index lebih kecil (P1) yang dipilih.
            if (distance < bestDistance) {
                bestDistance = distance;
                nearest = p;
            }
        }
        return nearest;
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
