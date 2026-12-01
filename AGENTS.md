# AGENTS.md: Nangor Blast (Tubes IF2010 OOP, Kelompok K2-N)

File ini konteks utama buat AI coding assistant apa pun (Claude Code, Codex, Cursor, Copilot, dan lain-lain) sekaligus buat anggota tim. Baca sampai habis sebelum nulis kode.

## Ringkasan proyek

Nangor Blast adalah game bergaya Bomberman berbasis **CLI**, ditulis dalam **Java**, untuk Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026.
Pemain mengendalikan Deeper di map **Blue Resort (Map Type B)**. Pemain menang kalau mengalahkan 5 Normal Enemy dan boss **Leviathan**, lalu mencapai pintu keluar sebelum timer 300 detik habis.

- Deadline Milestone 2: **Jumat 4 Desember 2026, 20.10 WIB**. Dikumpulkan lewat GitHub Release, dan repo harus public.
- Class diagram M1 (`doc/K2_N_ClassDiagram.pdf`) adalah acuan struktur class. Nama class dan method di bawah mengikuti diagram itu. Atribut dan method boleh ditambah atau diubah kalau memang perlu, asal tujuan game tetap terpenuhi. Kalau kontrak di bawah berbeda dari diagram (misalnya `List<Player>` dan `GameEventBus`), ikuti kontrak. Class diagram final di buklet harus diperbarui sesuai kode akhir.

## Aturan kerja untuk AI assistant

1. **Semua anggota wajib bisa menjelaskan kodenya saat demo dan asistensi.** Kalau ada yang nggak bisa jelasin, sekelompok kena sanksi berat. Jadi:
   - Tulis kode yang lugas dan mudah dibaca. Hindari trik yang terlalu pintar, stream chain panjang, atau abstraksi berlebihan.
   - Setelah menulis kode yang tidak sepele, AI assistant menjelaskan singkat cara kerjanya ke user.
   - Sebelum merge, PIC wajib membaca dan memahami kode yang dihasilkan AI. Kode yang belum dipahami PIC tidak boleh masuk `dev`.
2. Kerjakan hanya fitur yang diminta user. Jangan mengubah file milik PIC lain (lihat tabel di bawah) kecuali diminta. Kalau perlu perubahan di kontrak bersama, sebutkan dulu ke user.
3. Pastikan `make build` sukses sebelum menganggap tugas selesai.
4. Jangan commit file hasil build (`bin/`) atau log (`logs/`).

## Build dan run

```
make build   # compile ke bin/
make run     # build lalu jalankan nangorblast.Main
make clean
```

- **Make di Windows:** install sekali dengan `winget install ezwinports.make`. Kalau setelah install `make` belum dikenali, tambahkan folder `bin` milik paket itu ke PATH user (lokasinya di `%LOCALAPPDATA%\Microsoft\WinGet\Packages\ezwinports.make_...\bin`), lalu buka terminal baru.
- **Java:** semua anggota pakai **JDK 17 atau lebih baru**, dan Makefile compile dengan `javac --release 17 -encoding UTF-8`. Jadi jangan pakai fitur Java di atas versi 17.
- Main class: `nangorblast.Main`. Source ada di `src/nangorblast/...`.
- Library eksternal (jar) disimpan di `lib/` dan dimasukkan ke classpath lewat Makefile.
- Separator classpath beda per OS (`;` di Windows, `:` di Linux/macOS). Makefile harus menangani keduanya, karena sebagian anggota pakai Windows.
- Langkah build dan run harus tertulis juga di README.md (wajib dari spek).

## Pembagian tugas (PIC)

| Anggota | NIM | Fitur | Class utama |
|---|---|---|---|
| Murtaza Ahsan | 18225004 | F00 Inisialisasi, F01 Player, F02 Bomb | `Game` (initialize, restart), `MapValidator`, `GameEntity`, `Position`, `Direction`, `EntityManager<T>`, `Player`, `Bomb`, `NormalBomb`, `PumpedBomb`, `RemoteBomb`, `BombType`, `BombFactory` |
| Rafi Febrian (Rafeb) | 18225034 | F03 Explosion, F04 Block | `Explosion`, `Block`, `IndestructibleBlock`, `DestructibleBlock`, `ReinforcedBlock` |
| Rashid May | 18222014 | F05 Enemy, F06 Power-Up | `Enemy`, `NormalEnemy`, `PatrolEnemy`, `ChaseEnemy`, `EnemyState`, `BossEnemy`, `Leviathan`, `AttackPattern`, `TailSplash`, `AnglerSmash`, `BubbleAttack`, `Bubble`, `Tsunami`, `BossAttackState`, `PowerUp`, `PowerUpType` |
| Rafa Muhammad Nazfi | 18225044 | F07 Map, F08 Score, F09 Game Flow | `GameMap`, `Tile`, `FloorTile`, `WaterTile`, `SwitchTile`, `GateTile`, `GateState`, `MapLoader`, `InvalidMapException`, `ScoreManager`, `GameState`, `GameEngine`, `GameController`, `GameView`, `CliView`, `InputHandler`, `KeyboardInputHandler`, `PlayerAction`, `GameEventBus`, `Main` |

## Struktur package

```
src/nangorblast/
  Main.java
  controller/   GameController, GameEngine
  view/         GameView (interface), CliView, SwingView (B01)
  view/gui/     FrameSnapshot, GamePanel, SpriteRenderer, ScreenRenderer, Palette, ScreenEffects (B01)
  audio/        AudioManager, Song (B06)
  bonus/        AchievementTracker, Achievement, Leaderboard, HighScoreEntry (B07)
  input/        InputHandler (interface), KeyboardInputHandler, SwingInputHandler (B01), PlayerAction, InputCommand
  core/         Game, GameState, EntityManager, ScoreManager, Position, Direction, GameLogger
  event/        GameEventBus, GameEvent, GameEventListener (Event Notification)
  mapmaker/     MapEditor, MapWriter (B03)
  map/          GameMap, Tile, FloorTile, WaterTile, SwitchTile, GateTile, GateState, MapLoader, MapValidator
  entity/       GameEntity, Player
  bomb/         Bomb, NormalBomb, PumpedBomb, RemoteBomb, BombType, BombFactory, Explosion
  block/        Block, IndestructibleBlock, DestructibleBlock, ReinforcedBlock
  enemy/        Enemy, NormalEnemy, PatrolEnemy, ChaseEnemy, EnemyState
  enemy/boss/   BossEnemy, Leviathan, AttackPattern, BossAttackState, TailSplash, AnglerSmash, BubbleAttack, Bubble, Tsunami
  powerup/      PowerUp, PowerUpType
  exception/    InvalidMapException, dan exception lain kalau perlu
```

## Kontrak bersama (sudah disepakati, jangan diubah sepihak)

1. **Koordinat.** `Position(x, y)` dengan `x` = kolom dan `y` = baris, **0-indexed**. Ukuran map 14 kolom × 10 baris. Spek memakai (baris, kolom) 1-indexed, jadi kurangi 1 saat menerjemahkan.
2. **Waktu.** Semua method `update(double dt, Game game)` menerima `dt` dalam **detik**. Semua durasi di kode juga dalam detik (`3.0`, `4.5`, `0.5`, dan seterusnya).
3. **Concurrency (mengikuti materi 13-1, 13-2, 13-3).** `GameEngine` menjalankan 4 thread bernama (`input-loop`, `enemy-loop`, `bomb-map-loop`, `render-loop`).
   - Setiap loop adalah **inner class privat di `GameEngine` yang `implements Runnable`** (materi 09-2 dan 13-1). Thread dibuat dengan `new Thread(runnable, "enemy-loop")`, lalu `start()`.
   - Sinkronisasi memakai **`synchronized` statement pada satu objek lock bersama**, yaitu `private final Object lock = new Object();` di `GameEngine` (pola `MsLunch` di materi 13-3). **Jangan memakai `ReentrantLock`, `ExecutorService`, atau class `java.util.concurrent` lain**, karena tidak ada di materi.
   - Setiap perubahan state game wajib dilakukan di dalam `synchronized (lock) { ... }`.
   - Render dibagi dua langkah lewat `GameView`: `String buildFrame(Game game)` dipanggil **di dalam** blok `synchronized` (membaca state dan membangun teks frame dengan `StringBuilder`), lalu `void showFrame(String frame)` dipanggil **di luar** blok (mencetak ke layar). `SwingView` juga memakai dua method ini, misalnya menampilkan frame di komponen teks monospace, atau menyimpan data frame lalu melukisnya di `repaint`.
   - `Thread.sleep` dipanggil di luar blok `synchronized`. Tangani `InterruptedException` dengan mengakhiri loop (materi 13-2).
   - Menghentikan engine: panggil `interrupt()` ke setiap thread, lalu `join()` (materi 13-2). Jangan memakai `Thread.stop()`.
   - Hindari deadlock (materi 13-3): hanya ada **satu** objek lock, dan jangan pernah menunggu thread lain di dalam blok `synchronized`.
   - Kalau `GameState` bukan `PLAYING` (misalnya `PAUSED`), semua loop melewati update, tapi thread-nya tetap hidup. Dengan begitu fuse bomb, timer, enemy, dan mekanisme map ikut berhenti.
4. **Input real-time.** Pakai **JLine 3** (jar di `lib/`, satu-satunya library di luar materi, karena Java standar tidak bisa membaca tombol tanpa Enter) supaya tombol terbaca tanpa Enter, termasuk di Windows. `KeyboardInputHandler` menerjemahkan tombol menjadi `PlayerAction`.
5. **Logging.** Pakai `java.util.logging` yang ditulis ke `logs/game.log`, bukan ke console, supaya tampilan map nggak rusak. Pakai nama thread di log. Akses logger lewat class **`GameLogger` (package `core`) yang memakai pola Singleton** persis seperti materi 17-1: constructor `private`, atribut `private static GameLogger instance`, dan method `public static GameLogger getInstance()`.
6. **Pembuatan entity dari map.** `MapLoader` membaca file map, lalu `Game.initialize()` membuat entity dari hasilnya (pakai `BombFactory` dan factory lain kalau perlu).
7. **BFS bersama.** `GameMap` menyediakan pencarian jalur berbasis BFS (misalnya `findPath(from, to)` dan `nearestWalkable(pos)`). Fungsi ini dipakai oleh `MapValidator` (cek jalur), `ChaseEnemy` (mengejar player), dan respawn player.
8. **Multi-player sejak awal (untuk B04).** `Game` menyimpan `List<Player> players`, **bukan** satu `Player`. Mode normal berisi 1 player, mode co-op berisi 2.
   - Jangan pernah menulis kode yang mengasumsikan hanya ada satu player. Pakai `game.getPlayers()` atau `game.getNearestAlivePlayer(Position pos)`.
   - Target Chase Enemy dan boss adalah player hidup terdekat. Untuk boss, target dikunci saat warning dimulai.
   - Setiap `Bomb`, `Explosion`, dan power-up yang diambil terikat ke player pemiliknya. Score dan timer dipakai bersama.
   - Map hanya punya satu `P`. Di mode co-op, player 2 muncul di tile kosong terdekat dari `P` (pakai `nearestWalkable`).
9. **View bisa diganti (untuk B01).** Logic game tidak boleh mencetak ke console atau memanggil Swing secara langsung. Semua tampilan lewat interface `GameView` (`CliView`, `SwingView`), dan semua input lewat interface `InputHandler` (`KeyboardInputHandler` untuk CLI, `SwingInputHandler` untuk GUI). Mode dipilih lewat argumen program, misalnya `make run` untuk CLI dan `make run-gui` untuk GUI.
10. **Event Notification (untuk B05).** Mengikuti presentasi Design Pattern Event Notification kelompok Rafa dan pola `Publisher`/`Listener` di praktikum 6. Kejadian penting dikirim lewat `GameEventBus` ke listener yang terdaftar, misalnya `ScoreManager` dan logger. Jangan menambah score secara langsung dari class lain.
    - `GameEventListener` adalah interface dengan satu method: `void onEvent(GameEvent event)`.
    - `GameEventBus` punya `boolean subscribe(GameEventListener l)`, `boolean unsubscribe(GameEventListener l)`, dan `int publish(GameEvent event)`. Daftar listener disimpan di `List<GameEventListener>`. `publish` memanggil `onEvent` ke semua listener sesuai urutan subscribe. Jangan menamai method `notify`, karena bentrok dengan `Object.notify()` milik Java.
    - `GameEvent` berisi `GameEventType type`, `Object source`, dan `Position position`.
    - Nilai `GameEventType`: `ENEMY_KILLED`, `BOSS_KILLED`, `PLAYER_DAMAGED`, `PLAYER_DIED`, `PLAYER_RESPAWNED`, `BOMB_PLACED`, `BOMB_EXPLODED`, `BLOCK_DESTROYED`, `POWERUP_SPAWNED`, `POWERUP_TAKEN`, `GATE_TOGGLED`, `GAME_WON`, `GAME_LOST`. Kalau butuh jenis baru, tambahkan di sini dulu.
11. **Signature yang berubah dari class diagram (sudah disetujui).**
    - `Game` dibuat dengan `Game(GameMap map, int playerCount)`. Semua aksi player menerima parameter `Player`, misalnya `movePlayer(Player p, Direction d)`, `placeBomb(Player p)`, `selectBomb(Player p, BombType t)`, `detonateRemote(Player p)`.
    - `selectedBomb` ada di `Player`, bukan di `Game`, karena di co-op tiap player memilih bomb sendiri.
    - `Explosion` dibuat dengan `Explosion(Bomb source)` dan menyimpan bomb asalnya. Posisi, range, owner, dan `BombType` diambil dari bomb itu. Damage ke boss memakai `source.getBossDamage()` (polymorphism dari subclass `Bomb`).
    - `GameEngine` menerima `Game`, `GameView`, dan `InputHandler`.
    - `ScoreManager implements GameEventListener`. `GameView` punya `showPauseMenu()`, serta `buildFrame(Game)` dan `showFrame(String)` (lihat kontrak no. 3) sebagai pengganti `render(Game)`.
12. **Kecepatan.** Satuannya tile per detik, jadi jeda antar langkah = `1.0 / speed`.

| Konstanta | Nilai |
|---|---|
| `Player.BASE_SPEED` | 4.0 |
| Speed Up | +2.0 per power-up, maksimal 8.0 (sama dengan +100%) |
| Di Water Tile | speed × `WaterTile.SPEED_FACTOR` (0.5) |
| `NormalEnemy.SPEED` | 2.0 |
| `BossEnemy.SPEED` | 1.0 |

    Kecepatan gelembung Bubble Attack tidak memakai konstanta tetap, tetapi dihitung supaya gelembung tiba tepat di akhir 0,75 detik (kontrak no. 15). `Bubble.SPEED` boleh dihapus.

    Angka ini boleh disetel ulang saat testing, asal diubah di konstanta dan dikabari di grup.
13. **Input P1 dan P2.** `PlayerAction` tidak membedakan player. `InputHandler.nextAction()` mengembalikan `InputCommand` (package `input`) berisi `int playerIndex` (0 untuk P1, 1 untuk P2) dan `PlayerAction action`. Kalau tidak ada tombol yang ditekan, kembalikan `null`. Tombol yang tidak dikenal (termasuk tombol panah) menghasilkan command dengan `PlayerAction.NONE`, supaya menu bisa memunculkan pesan error. Aksi menu dan pause tidak terikat player, jadi `playerIndex`-nya 0.

14. **Keputusan desain alur game (menjawab semua `TANYAKAN` di skeleton).**
    - **Event hanya dikirim oleh `Game`.** Method entity yang tidak menerima `Game` (misalnya `Player.takeDamage`, `Enemy.takeDamage`, `Block.destroy`, `Bomb.explode`) tidak mengirim event. Method itu cukup mengubah state-nya sendiri dan mengembalikan hasil (`boolean` atau objek). `Game` yang memanggilnya, lalu mengirim event.
    - **Semua damage dan penghancuran lewat method di `Game`:**
      - `Game.damagePlayer(Player p, Object source)` memanggil `p.takeDamage(source)`. Kalau damage masuk, `Game` mengirim `PLAYER_DAMAGED`. Kalau nyawa habis, `Game` mengirim `PLAYER_DIED` dan mengecek LOSE. Kalau masih punya nyawa, `Game` memanggil `respawnPlayer(p)`, yang mencari tile kosong lewat BFS lalu memberi invulnerable 1,5 detik.
      - `Game.damageEnemy(Enemy e, int amount)` memanggil `e.takeDamage(amount)`. Kalau enemy mati, `Game` mengirim `ENEMY_KILLED` atau `BOSS_KILLED`.
      - `Game.destroyBlock(Block b)` menghancurkan block, memunculkan power-up (hidden atau peluang 30%), lalu mengirim `BLOCK_DESTROYED` dan `POWERUP_SPAWNED` kalau ada.
      - `Game.explodeBomb(Bomb b)` membuat `Explosion`, menjalankan `spread`, lalu memproses semua yang kena, mengembalikan kapasitas bomb ke owner, dan mengirim `BOMB_EXPLODED`.
    - **`Player.takeDamage(Object source)` mengembalikan `boolean`** (`true` kalau damage masuk). Method ini hanya mengurangi nyawa dan mencatat `damagedBy`. Respawn dilakukan `Game.respawnPlayer`.
    - **`Explosion.spread(GameMap map, List<Block> blocks)` hanya menghitung.** Hasilnya disimpan di `affectedTiles` dan `hitBlocks` (block yang terkena dan memang bisa hancur oleh bomb ini). Penghancuran dilakukan `Game.destroyBlock`.
    - **Damage ke boss:** `BossEnemy.takeDamage(int amount)`. Kalau boss sedang tidak vulnerable, tidak terjadi apa-apa. Explosion memanggil `game.damageEnemy(boss, source.getBossDamage())`.
    - **Pola serangan boss (`AttackPattern`):**
      - `List<Position> getWarningTiles(BossEnemy boss, Player target, Game game)` dipanggil sekali saat WARNING dimulai. Hasilnya dikunci di `boss.lockedTiles` dan ditampilkan sebagai `!`.
      - `void execute(BossEnemy boss, Game game, double dt)` dipanggil berulang selama ACTIVE. Player yang berada di `boss.getLockedTiles()` dikenai `game.damagePlayer(p, boss.getCurrentActivation())`.
      - `boss.getCurrentActivation()` adalah objek baru yang dibuat setiap kali ACTIVE dimulai, supaya satu serangan hanya memberi damage sekali per player.
      - `boolean grantsVulnerability()` di setiap pola menentukan apakah boss vulnerable setelah pola itu. Hapus `Leviathan.isVulnerableAfter`.
    - **Power-up:** logikanya hanya di `PowerUp.applyTo(Player p)`. Hapus `Player.applyPowerUp`. `Player` cukup menyediakan setter yang menahan nilai maksimal.
    - **Jeda langkah:** setiap entity yang bergerak (`Player`, `NormalEnemy`, `BossEnemy`, `Bubble`) punya `moveCooldown`. `update(dt, ...)` menguranginya, dan entity hanya boleh melangkah kalau `moveCooldown <= 0`. Setelah melangkah, `moveCooldown = 1.0 / kecepatanEfektif`. Untuk player di Water Tile, kecepatan efektifnya dikali 0.5.
    - **Chase Enemy:** jarak deteksi diukur dengan jarak Manhattan (`Position.distanceTo`), dan CHASE terjadi kalau jaraknya ≤ 3. Kalau target dalam jarak deteksi tapi tidak ada jalur BFS (misalnya terhalang Gate CLOSED), enemy tetap patrol.
    - **Tsunami:** pilih baris atau kolom secara acak (50:50), yang melewati posisi target. Di fase 2, tambah satu baris atau kolom yang bersebelahan (acak atas/bawah atau kiri/kanan, yang masih di dalam map).
    - **Bubble Attack fase 2:** gelembung pertama ke posisi target. Gelembung kedua ke player lain kalau mode co-op. Di mode 1 player, gelembung kedua ke tile acak yang bisa dilalui dalam jarak 2 tile dari target, dan bukan tile yang sama.
    - **Gerak boss:** boss hanya bergerak saat COOLDOWN, 1 langkah menuju player hidup terdekat lewat BFS, dengan `BossEnemy.SPEED`, dan tidak boleh keluar dari area pertarungan. Saat WARNING dan ACTIVE, boss diam.
    - **Area pertarungan boss (sementara, sampai dijawab asisten):** kotak `x` 9 sampai 12 dan `y` 5 sampai 8 (0-indexed), yaitu kolom 10–13 dan baris 6–9 di layout spek. Simpan sebagai konstanta `Leviathan.ARENA_MIN` dan `Leviathan.ARENA_MAX` supaya mudah diganti.

15. **Keputusan lanjutan (menjawab semua `BELUM DIATUR`).**
    - **Aturan umum:** detail kecil yang hanya berpengaruh di dalam satu fitur boleh diputuskan sendiri oleh PIC-nya. Tulis keputusannya di Javadoc method itu dan kabari grup. Yang menyangkut class milik orang lain wajib ditambahkan ke AGENTS.md dulu.
    - **Pembagian kerja `GameEngine` dan `Game`:** `GameEngine` tidak berisi aturan game. Setiap loop hanya memanggil method `Game` di dalam lock:
      - `input-loop`: `game.handleCommand(InputCommand cmd)`. PAUSE ditangani `GameEngine` sendiri lewat `pause()` (bagian F09) dan tidak diteruskan ke `Game`. NONE tidak diteruskan sama sekali.
      - `enemy-loop`: `game.updateEnemies(double dt)`
      - `bomb-map-loop`: `game.updateBombsAndMap(double dt)`, termasuk mengurangi timer, mengurus explosion, mengurus Gate, dan mengecek WIN/LOSE
      - `render-loop`: `frame = view.buildFrame(game)` di dalam lock, lalu `view.showFrame(frame)` di luar lock
      Kalau `Game.update` sudah ada, method itu boleh dihapus.
    - **Bisa dilewati atau tidak:**
      - `Game.isWalkableForPlayer(Position)`: di dalam map, tile bisa dilalui (bukan Gate CLOSED), tidak ada block aktif, bomb aktif, enemy, atau boss.
      - `Game.isWalkableForEnemy(Position)`: sama, tapi player **tidak** menghalangi (kontak memberi damage) dan enemy lain tetap menghalangi.
      - Water Tile bisa dilewati semuanya.
    - **Tipe enemy** ditentukan di bagian `[patrol]` file map dengan format `x,y TYPE x1,y1 x2,y2 ...` (TYPE = `PATROL` atau `CHASE`). Enemy yang tidak punya baris patrol diam di spawn-nya.
    - **Patrol:** jalur bolak-balik melalui titik-titik patrol. Antar titik bergerak 1 tile per langkah mengikuti BFS. Kalau langkah berikutnya terhalang, enemy menunggu di tempat dan mencoba lagi di langkah berikutnya.
    - **Bomb:** memilih REMOTE sebelum punya Remote Detonator ditolak di `selectBomb` (pilihan tidak berubah). DETONATE meledakkan **semua** Remote Bomb aktif milik player itu. Override `RemoteBomb.trigger` boleh dihapus kalau isinya sama dengan `Bomb.trigger`.
    - **Damage berulang:**
      - Source damage untuk kontak dengan enemy atau boss adalah objek enemy itu sendiri.
      - Explosion tetap memberi damage selama 0,5 detik ke siapa pun yang masuk ke `affectedTiles`, dengan source objek explosion itu.
      - `Player.clearDamageSources()` dipanggil di `Game.respawnPlayer`, supaya enemy yang sama bisa memberi damage lagi setelah invulnerable habis.
    - **Respawn:** tile dianggap terisi kalau ada block, bomb, enemy, boss, atau player lain, atau tile-nya tidak bisa dilalui. Kalau tidak ada tile kosong sama sekali, player tetap ditaruh di spawn dan peringatan dicatat ke log.
    - **Target terdekat:** kalau dua player sama jauhnya, pilih player dengan index lebih kecil (P1).
    - **Boss:**
      - Siklus dimulai dari COOLDOWN (5 detik, tidak vulnerable), supaya pemain punya jeda di awal.
      - Kalau tidak ada target hidup, boss tetap di COOLDOWN dan tidak menyerang.
      - "Pola yang bisa dipakai" untuk Leviathan adalah keempat polanya, dengan syarat tidak mengulang pola sebelumnya.
      - Arah hadap boss untuk Angler Smash ditentukan saat WARNING, menghadap target pada sumbu yang selisihnya paling besar. Kalau selisihnya sama, pakai sumbu horizontal.
      - Tile serangan area yang berada di luar map dibuang.
      - `BossEnemy.showWarning` dihapus. View membaca `boss.getLockedTiles()` dan `BossAttackState` untuk menampilkan `!`.
      - `Enemy.move(Direction, Game)` tetap ada sebagai helper untuk subclass.
    - **Bubble:**
      - Lintasan bergerak horizontal dulu, lalu vertikal, dari boss ke target. Lintasan berhenti sebelum block atau Gate CLOSED.
      - Seluruh tile lintasan ditampilkan sebagai `!` saat WARNING.
      - Gelembung dibuat saat ACTIVE dimulai dan bergerak sepanjang lintasan, dengan kecepatan diatur supaya tiba tepat di akhir 0,75 detik.
      - Player kena damage kalau berada di tile yang sedang ditempati gelembung.
    - **MapValidator:**
      - Jumlah setiap simbol spawn dihitung. Lebih dari satu `P`, `B`, atau `X`, atau jumlah `E` selain 5, berarti map tidak valid.
      - Spawn boleh berada di Water Tile, tapi tidak boleh di Gate, Switch, atau block.
    - **Argumen null:** factory dan constructor melempar `IllegalArgumentException`. Method update dan aksi mengabaikan null (tidak melakukan apa-apa).
    - **B03 Map Maker:** detailnya diputuskan Rafeb sebagai PIC. Syarat minimal: layout awal berisi `#` di pinggir dan `.` di dalam, input yang tidak valid memunculkan pesan lalu meminta input ulang, map wajib lolos `MapValidator` sebelum disimpan ke `config/custom/<nama>.txt`, dan `[patrol]` boleh kosong.

## Acuan materi kuliah (WAJIB diikuti)

Semua kode harus sesuai dengan materi kuliah IF2010 (slide 01 sampai 20) dan gaya praktikum. Kalau ada cara lain yang lebih "modern" tapi tidak ada di materi, **pakai cara yang ada di materi**. Tabel ini merangkum kaidahnya:

| Materi | Kaidah di tubes |
|---|---|
| 01, 02 Kelas dan Objek | Satu class mewakili satu konsep dengan atribut (state) dan method (perilaku). Constructor memakai `this.x = x;`. Constructor yang lain memanggil `this(...)`. |
| 02-2, 08 Enkapsulasi dan Access Control | Pakai akses **paling ketat**. Atribut `private` (atau `protected` kalau memang dipakai subclass). **Tidak ada atribut `public`** kecuali konstanta `public static final`. Akses atribut lewat getter dan setter. |
| 03 Inheritance | Constructor subclass memanggil `super(...)` di baris pertama. Pakai inheritance hanya untuk relasi "is-a". Untuk relasi "has-a" pakai komposisi. Pakai `final` untuk method atau class yang tidak boleh di-override atau diturunkan. |
| 03-2 Abstract | Class yang punya method abstrak harus `abstract`. Perilaku yang beda per subclass dibuat abstract di parent, bukan pakai `if`. |
| 04 Interface | Interface berisi signature tanpa body, dan dipakai sebagai tipe (misalnya variabel bertipe `GameView`). Satu class boleh `implements` beberapa interface. |
| 05 Polymorphism dan Dynamic Binding | Panggil method lewat referensi tipe parent, misalnya `for (Enemy e : enemies) e.update(dt, this);`. Hindari rantai `instanceof` kalau bisa diganti method yang di-override. Selalu tulis `@Override`. |
| 06 Number dan String | Konversi teks ke angka pakai `Integer.parseInt` dan tangkap `NumberFormatException`. Teks panjang (render map, HUD) dibangun dengan `StringBuilder`. |
| 07 Package | Nama package huruf kecil. Satu file satu class publik. Letak file sesuai nama package. |
| 09 Nested dan Inner Class | Class yang hanya dipakai di satu tempat boleh dijadikan inner class `private` (contoh: loop `Runnable` di `GameEngine`). Kalau tidak butuh akses ke atribut outer class, pakai `static` nested class. |
| 10 Initializing Field | Inisialisasi atribut di constructor. Konstanta pakai `static final` dan langsung diberi nilai. |
| 11 Generics | `EntityManager<T extends GameEntity>` (bounded type parameter). Boleh pakai wildcard `? extends` untuk parameter yang hanya dibaca. Jangan membuat `new T()` atau array generik (type erasure). |
| 12 Exceptions | Exception sendiri `extends Exception` dan namanya berakhiran `Exception`. Bungkus exception lain dengan **chained exception**, misalnya `throw new InvalidMapException("File map tidak bisa dibaca", e);`. Urutkan `catch` dari yang paling spesifik. Pakai `finally` untuk menutup resource. Jangan menelan exception dengan `catch` kosong. |
| 13 Concurrency | Lihat kontrak no. 3: `Runnable`, `Thread`, `synchronized`, `interrupt`, `join`. |
| 14 Collections | Deklarasikan dengan tipe interface: `List<Enemy> enemies = new ArrayList<>();`, `Map<Position, Tile>`, `Set<Object>`, `Queue<Position>`. Telusuri dengan for-each. **Kalau perlu menghapus elemen sambil menelusuri (misalnya enemy mati atau explosion selesai), pakai `Iterator` dan `it.remove()`**, jangan `list.remove()` di dalam for-each. |
| 15 Enum | Nilai enum huruf besar. Enum boleh punya field dan constructor seperti contoh `Planet`, misalnya `Direction(int dx, int dy)` dan `PowerUpType(char symbol)`. Pakai `switch` untuk enum. Pakai `values()` untuk menelusuri semua nilai. |
| 17 Design Pattern | Singleton untuk `GameLogger`, sesuai contoh `SingleObject` di materi. Pola lain (Factory, Strategy, State, Event Notification, MVC) dijelaskan di buklet dengan istilah dan struktur yang sama dengan materi dan presentasi kelompok. |
| 18 SOLID | SRP, OCP, LSP, ISP, dan DIP dijelaskan di buklet dengan contoh dari kode tubes. Interface dibuat kecil dan spesifik (ISP). |
| 19 Reflection | Tidak wajib. Ide untuk bonus kreativitas (B06 sampai B08): sistem plugin seperti studi kasus 19-3, misalnya memuat pola serangan boss tambahan dari folder `plugin/` dengan `Class.forName` dan `getDeclaredConstructor().newInstance()`. |
| 20 JUnit | Tidak wajib. Kalau sempat, tes unit gaya JUnit 4 (`@Test`, `assertEquals`) untuk BFS, MapLoader, dan Explosion, ditaruh di folder `test/`. |

Gaya penulisan mengikuti praktikum: loop eksplisit (for atau for-each), percabangan `if`/`switch` yang jelas, dan komentar singkat bahasa Indonesia di atas method. Lambda dan anonymous class boleh untuk hal kecil (misalnya `Predicate` untuk BFS), tapi jangan pakai stream chain.

## Konvensi kode

- Nama class, method, variabel, dan konstanta dalam **bahasa Inggris**. Komentar dan pesan ke pemain dalam **bahasa Indonesia**.
- `PascalCase` untuk class, interface, dan enum. `camelCase` untuk method dan variabel. `UPPER_SNAKE_CASE` untuk konstanta dan nilai enum.
- Satu class publik per file. Nama file sama dengan nama class.
- Atribut selalu `private` (atau `protected` kalau memang dipakai subclass), diakses lewat getter dan setter.
- **Tidak ada angka ajaib.** Nilai dari spek ditulis sebagai konstanta di class pemiliknya, misalnya `Player.MAX_LIVES = 5`, `NormalBomb.FUSE_TIME = 3.0`, `Game.START_TIMER = 300.0`.
- `System.out` dan `System.err` hanya boleh dipakai di package `view`. Class lain pakai logger atau `GameEventBus`.
- Exception buatan sendiri ada di package `exception` dan namanya berakhiran `Exception`.
- Setiap class abstract, interface, dan method publik yang tidak jelas dari namanya diberi Javadoc singkat (1 sampai 2 kalimat).

## Git workflow

- `main` hanya berisi kode stabil dan dokumen. Release M2 dibuat dari `main`.
- `dev` adalah branch integrasi. Semua fitur di-PR ke `dev`, dan `dev` baru di-merge ke `main` saat rilis.
- **Satu branch per fitur dari spek.** Semua branch di tabel ini **sudah dibuat** dari `dev` dan sudah ada di GitHub. Jangan membuat branch fitur baru dengan nama lain. Setiap branch di-PR balik ke `dev`:

| Fitur | Nama branch | PIC |
|---|---|---|
| F00 Inisialisasi Permainan | `F00-Inisialisasi` | Ahsan |
| F01 Player | `F01-Player` | Ahsan |
| F02 Bomb | `F02-Bomb` | Ahsan |
| F03 Explosion | `F03-Explosion` | Rafeb |
| F04 Block | `F04-Block` | Rafeb |
| F05 Enemy | `F05-Enemy` | Rashid |
| F06 Power-Up | `F06-PowerUp` | Rashid |
| F07 Map | `F07-Map` | Rafa |
| F08 Score | `F08-Score` | Rafa |
| F09 Game Flow | `F09-GameFlow` | Rafa |
| B01 GUI | `B01-GUI` | Rafa dan Rafeb |
| B02 Bomb Kick | `B02-BombKick` | Ahsan |
| B03 Map Maker | `B03-MapMaker` | Rafeb |
| B04 Local Multiplayer | `B04-LocalMultiplayer` | Ahsan |
| B05 Design Pattern | `B05-DesignPattern` | semua |
| B06 Soundtrack | `B06-Soundtrack` | Rafa |
| B07 Achievement | `B07-Achievement` | Rafa |
| B08 Easter Egg | `B08-EasterEgg` | Rafa |

- Perbaikan bug di `dev` pakai branch `FIX-<short-description>` dalam bahasa Inggris, misalnya `FIX-gate-not-closing`.
- Aturan branch per fitur:
  1. **Satu orang, satu branch aktif.** Selesaikan satu fitur, PR, merge ke `dev`, baru buka fitur berikutnya.
  2. **PR kecil dan cepat.** Tidak perlu menunggu sempurna, asal `make build` sukses dan tidak merusak fitur lain.
  3. **Sebelum mulai kerja di sebuah branch, tarik `dev` terbaru ke branch itu** (terminal: `git checkout F0x-...` lalu `git pull origin dev`. GitHub Desktop: **Branch → Merge into current branch… → pilih `dev`**, jangan pakai "Update from main"), karena branch dibuat lebih awal dan bisa ketinggalan. Lakukan juga sebelum membuat PR. Kalau fitur butuh fitur lain (misalnya F02 butuh F01), tunggu yang dibutuhkan masuk `dev` dulu.
  4. Jangan hapus branch setelah di-merge, supaya riwayat per fitur tetap terlihat untuk buklet.
- Tujuannya sesuai Pedoman di spek: kalau satu fitur bermasalah, cukup revert merge-nya tanpa mengganggu fitur lain.
- Pesan commit dalam **bahasa Inggris**, format `[code] short message` dengan kata kerja bentuk perintah (add, fix, update, remove), misalnya `[F07] add BFS pathfinding to GameMap`, `[B02] add basic bomb kick`, `[DOC] update README`, `[FIX] gate not closing when bomb is on tile`, `[SETUP] add class skeleton and Makefile`.
- PR ke `dev` wajib `make build` sukses dan dicek sekilas oleh satu anggota lain sebelum merge. Kalau mendesak, boleh merge sendiri asal dikabari di grup.
- Setiap hari sebelum mulai kerja, jalankan `git pull origin dev` di branch yang sedang dikerjakan.
- Repo punya `.gitattributes` berisi `* text=auto` dan `Makefile text eol=lf` supaya line ending Windows tidak merusak Makefile.

## Format file map: `config/blue_resort.txt`

Baris yang diawali `#` di luar bagian `[layout]` dianggap komentar. Bagian `[layout]` berisi tepat 10 baris dengan masing-masing 14 karakter.

```
[layout]
##############
#P...W...D..X#
#.##W##.##.E.#
#..SWG...D...#
###WWW##.##..#
#.E.W...#....#
#D..G...W..B.#
#...S.E.W....#
#E......D...E#
##############

[patrol]
# satu baris per Normal Enemy: x,y titik spawn lalu urutan titik patrol (x,y), jalurnya bolak-balik
# DIISI Rashid dan Rafa. Tentukan juga tiap enemy PATROL atau CHASE.

[hidden_powerup]
# x,y posisi Destructible Block lalu jenis power-up
# Spek mewajibkan minimal satu Remote Detonator yang pasti bisa didapat. Usulan: di block (9,1).
9,1 REMOTE_DETONATOR
```

Legenda: `#` Indestructible, `D` Destructible, `R` Reinforced, `.` lantai, `P` spawn player, `E` spawn Normal Enemy, `B` spawn boss, `X` exit, `W` Water, `S` Switch, `G` Gate CLOSED, `g` Gate OPEN.
Saat game berjalan, simbol tambahan untuk tampilan: `*` explosion, `!` warning, `+` Bomb Up, `f` Fire Up, `s` Speed Up, `r` Remote Detonator, `h` Heart. Tiap jenis bomb harus punya simbol yang berbeda.

## Aturan spek per fitur (ringkas)

### F00 Inisialisasi (Ahsan)
- Load map, buat entity dari map, taruh player (1 atau 2, lihat kontrak no. 8) dan 5 Normal Enemy di spawn masing-masing, dan boss di spawn boss.
- Daftar bomb dan explosion dimulai kosong. Score 0, timer 300 detik. Mekanisme map mulai dari kondisi awal (semua Gate CLOSED). Lalu masuk state `PLAYING`.
- **Validasi map** (`MapValidator`), lempar `InvalidMapException` kalau gagal, lalu tampilkan error dan game tidak dimulai:
  - ukuran 14×10
  - tepat 1 spawn player, 5 spawn Normal Enemy, 1 spawn boss, 1 exit
  - semua spawn ada di tile yang bisa dilalui dan tidak bertumpuk
  - ada jalur dari player ke area boss dan ke exit, dengan memperhitungkan block dan mekanisme (Gate bisa dibuka lewat Switch, Destructible bisa dihancurkan)
- **Restart:** semua entity, mekanisme map, nyawa, kapasitas bomb, blast range, jenis bomb terpilih, score, dan timer kembali ke nilai awal.

### F01 Player (Ahsan)
- Awal: 3 nyawa (maks 5), kapasitas bomb 1 (maks 3), blast range 1 (maks 5).
- Gerak WASD real-time sesuai `speed`. Tidak bisa menembus block, enemy, bomb aktif, Gate CLOSED, atau batas map.
- Boleh keluar dari tile bomb yang baru dipasang, tapi tidak boleh masuk lagi ke tile bomb aktif.
- Kehilangan 1 nyawa kalau kena Explosion, serangan boss, kontak Normal Enemy, atau hazard. Damage dari satu aktivasi yang sama hanya sekali (`damagedBy`). Saat invulnerable tidak kena damage.
- Setelah kehilangan nyawa, respawn di titik spawn dan invulnerable 1,5 detik. Kalau spawn sedang terisi, cari tile kosong terdekat (BFS). Nyawa habis berarti `LOSE`.
- Efek power-up tidak hilang saat mati.

### F02 Bomb (Ahsan)
| Jenis | Fuse | Range | Damage ke boss | Catatan |
|---|---|---|---|---|
| Normal | 3 detik | blastRange player | 1 | default saat mulai |
| Pumped | 4,5 detik | blastRange + 2, maks 7 | 2 | bisa menghancurkan Reinforced Block |
| Remote | tanpa fuse | blastRange player | 1 | perlu Remote Detonator, diledakkan pakai DETONATE |

- Tiap bomb aktif memakai 1 kapasitas, dan kapasitas kembali setelah meledak.
- Jenis bomb terpilih berlaku untuk pemasangan berikutnya dan ditampilkan di HUD.
- Bomb hanya bisa dipasang di tile yang bisa dilalui dan belum ada bomb aktif. Bomb tidak bisa dipindah (kecuali bonus Bomb Kick).
- Bomb yang kena explosion lain langsung meledak. Satu bomb hanya menghasilkan satu Explosion.
- Tombol P1: `B` pasang bomb, `E` pilih Pumped, `R` pilih Normal, `T` pilih Remote, `Q` detonate. Tombol P2 ada di bagian Bonus B04.

### F03 Explosion (Rafeb)
- Berlangsung 0,5 detik. Menyebar ke 4 arah ditambah tile pusat, sejauh blastRange.
- Bisa mengenai player (termasuk pemilik bomb), Normal Enemy, boss (hanya kalau sedang vulnerable), dan bomb lain (memicu chain). Power-up tidak kena.
- Chain ledakan harus dibatasi supaya game nggak macet. Bomb yang sudah triggered jangan dipicu ulang.
- Indestructible: penyebaran berhenti, dan tile-nya tidak ikut area explosion.
- Destructible: block hancur, penyebaran berhenti di situ, dan tile-nya tidak ikut area explosion. Setelah itu tile bisa dilalui.
- Reinforced: menghentikan semua jenis ledakan, tapi hanya hancur oleh Pumped (penyebaran tetap berhenti di situ). Catatan: Blue Resort tidak punya Reinforced Block, tapi class-nya tetap dibuat.
- Gate CLOSED menghentikan penyebaran, Gate OPEN dilewati. Water tidak menghalangi.

### F04 Block (Rafeb)
- Semua block menghalangi gerak player dan enemy selama masih aktif. Indestructible juga tidak bisa ditempati bomb.
- `DestructibleBlock` punya peluang 30% memunculkan power-up acak (1 dari 5 jenis) saat hancur. Block yang di-set lewat `[hidden_powerup]` selalu memunculkan jenis yang ditentukan.

### F05 Enemy (Rashid)
- Tepat 5 Normal Enemy, masing-masing 1 health. Campuran Patrol dan Chase bebas, asal totalnya 5.
- Patrol: mengikuti jalur patrol terus.
- Chase: `PATROL` sampai player masuk jarak deteksi 3 tile, lalu `CHASE` mendekati player (BFS). Kalau player keluar jarak deteksi, kembali ke jalur patrol.
- Kontak dengan player membuat player kehilangan 1 nyawa.
- **Boss umum:** menempati 1 tile, 8 health, 2 fase (fase 2 saat health ≤ 4). Siklus serangan:
  1. Pilih pola acak yang bisa dipakai, tidak boleh sama dua kali berturut-turut kalau masih ada pilihan lain.
  2. `WARNING` 1 detik, tile target ditampilkan `!`. Arah dan target dikunci saat warning dimulai.
  3. `ACTIVE` sesuai durasi pola. Player di area serangan kehilangan 1 nyawa.
  4. `COOLDOWN` 5 detik. Boss **vulnerable hanya selama 4 detik pertama cooldown**, dan hanya setelah pola tertentu.
  - Serangan boss tidak merusak block. Serangan garis dan projectile berhenti saat kena block.
  - Boss tidak bisa melewati Indestructible atau batas area pertarungan. Kontak dengan boss juga memberi damage.
- **Leviathan** (vulnerable setelah **Tail Splash** dan **Tsunami**):

| Pola | Area | Durasi | Fase 2 |
|---|---|---|---|
| Tail Splash | 8 tile di sekeliling (termasuk diagonal) | 1 detik | durasi jadi 0,5 detik |
| Angler Smash | garis lurus 3 tile ke arah hadap | 1 detik | jangkauan jadi 4 tile |
| Bubble Attack | projectile ke posisi player saat warning, gerak horizontal/vertikal, berhenti di block atau target | 0,75 detik | 2 gelembung ke 2 target berbeda |
| Tsunami | seluruh 1 baris atau 1 kolom yang melewati player saat warning | 1,5 detik | 2 baris atau kolom |

### F06 Power-Up (Rashid)
| Jenis | Efek |
|---|---|
| Bomb Up | bombCapacity +1, maks 3 |
| Fire Up | blastRange +1, maks 5 |
| Speed Up | speed +50% dari speed awal, maks +100% |
| Remote Detonator | membuka Remote Bomb |
| Heart | nyawa +1, maks 5 |

- Diambil saat player masuk ke tile power-up, lalu hilang dari map. Enemy tidak bisa mengambilnya.
- Efek berlaku sampai game selesai atau restart.

### F07 Map: Blue Resort (Rafa)
- **Water Tile:** bisa dimasuki, tapi speed player turun 50% selama berada di atasnya (`WaterTile.SPEED_FACTOR = 0.5`).
- **Switch:** saat player masuk tile Switch, **semua** Gate toggle (OPEN jadi CLOSED atau sebaliknya). Kedua Switch fungsinya sama. Kondisi bertahan sampai player menginjak Switch lagi. Toggle hanya terjadi saat player *masuk* tile, bukan saat diam di atasnya.
- **Gate:** semua mulai CLOSED. OPEN bisa dilewati player, enemy, dan explosion. CLOSED menghalangi semuanya. Gate yang berubah ke CLOSED menunggu tile-nya kosong (tidak ada player, enemy, atau bomb) sebelum benar-benar menutup (`pendingClose`).

### F08 Score (Rafa)
| Sumber | Poin |
|---|---|
| Normal Enemy dikalahkan | 100 |
| Boss (Leviathan) dikalahkan | 500 |
| Sisa nyawa (hanya saat WIN) | 100 per nyawa |
| Sisa timer (hanya saat WIN) | 10 per detik |

Score ditampilkan selama main, score akhir ditampilkan saat WIN maupun LOSE, dan kembali 0 saat restart.

### F09 Game Flow (Rafa)
- **Menu utama:** Start Game, How to Play (tujuan dan daftar kontrol, lalu bisa kembali ke menu), Exit. Input yang tidak valid memunculkan pesan error dan meminta input ulang.
- **GameState:** `MENU`, `PLAYING`, `PAUSED`, `WIN`, `LOSE`.
- **Game process** (paralel, berulang selama `PLAYING`): user input, aksi player, enemy loop (patrol/chase dan pola boss), bomb dan map loop (fuse, explosion, block hancur, Water/Switch/Gate), lalu print map dengan HUD berisi nyawa, score, timer, dan jenis bomb terpilih. Timer berkurang selama `PLAYING`.
- **Game over** dicek di setiap siklus. `WIN` kalau semua enemy dan boss kalah, lalu player mencapai exit. `LOSE` kalau nyawa habis atau timer 0. Setelah itu proses berhenti dan score akhir ditampilkan.
- **Pause:** semua proses berhenti (enemy, fuse, mekanisme map, timer). Pilihan saat pause: lanjut, restart, atau kembali ke menu. Setelah dilanjutkan, kondisi sama persis seperti sebelum pause.
- **Tombol menu dan pause:**

| Konteks | Tombol |
|---|---|
| Menu utama | `1` Start Game, `2` Start Co-op (B04), `3` Map Maker (B03), `4` How to Play, `0` Exit |
| Saat main | `Esc` atau `X` untuk pause |
| Saat pause | `1` lanjut, `2` restart, `3` kembali ke menu |
| Setelah WIN atau LOSE | `1` main lagi, `2` kembali ke menu |

Kontrol P1 ada di F02, kontrol P2 ada di bagian Bonus B04. Daftar tombol di How to Play harus sama dengan tabel ini.

## Kewajiban OOP (dinilai, dan harus bisa dijelaskan)

| Konsep | Di mana |
|---|---|
| Inheritance | `GameEntity` → `Player`, `Enemy`, `Bomb`, `Block`, `PowerUp`, `Explosion`. `Tile` → 4 subclass |
| Abstract class / interface | `GameEntity`, `Enemy`, `NormalEnemy`, `BossEnemy`, `Bomb`, `Block`, `Tile`, `AttackPattern`, `GameView`, `InputHandler` |
| Polymorphism | `update(dt, game)`, `getBossDamage()`, `isDestructible(BombType)`, `onEnter(...)`, `execute(...)` |
| Generics | `EntityManager<T extends GameEntity>` |
| Exceptions | `InvalidMapException`, tambah exception lain kalau perlu (misalnya untuk aksi yang tidak valid) |
| Collections | `List`, `Map<Position, ...>`, `Set` untuk `damagedBy`, `Queue` untuk BFS |
| Concurrency | 4 thread (inner class `Runnable`) di `GameEngine` dengan `synchronized` pada satu objek lock |

- **Design pattern (minimal 2):** Singleton (`GameLogger`, dari materi 17-1), Factory (`BombFactory`), Strategy (`AttackPattern`), State (`GameState`, `EnemyState`, `BossAttackState`), dan Event Notification (`GameEventBus`, dari presentasi kelompok). MVC (`GameController`, `Game`, `GameView`) juga bisa dihitung untuk bonus B05.
- **SOLID (minimal 3):** SRP (`MapLoader`, `MapValidator`, `GameMap` dipisah), OCP (pola boss baru cukup tambah class `AttackPattern`), LSP (semua subclass `Bomb` bisa dipakai lewat tipe `Bomb`), DIP (`GameController` bergantung ke interface `GameView` dan `InputHandler`).

## Bonus (semua diambil)

Aturan: bonus dikerjakan di branch masing-masing (lihat Git workflow) dan baru dimulai setelah integrasi fitur wajib (Rabu 2 Desember) lolos. Bonus yang belum stabil pada Jumat jam 15.00 **tidak di-merge**.

| Bonus | PIC | Ringkasan implementasi |
|---|---|---|
| B05 Design Pattern | semua (Rafa merangkum di buklet) | 5 pola: Singleton (`GameLogger`), Factory (`BombFactory`, pembuatan entity dari map), Strategy (`AttackPattern`), Event Notification (`GameEventBus` dan listener), dan State (`GameState`, `EnemyState`, `BossAttackState`). MVC (`Game` sebagai model, `GameView` sebagai view, `GameController` sebagai controller) sebagai cadangan. Tiap pola wajib dijelaskan alasan dan lokasi kodenya di buklet. |
| B02 Bomb Kick | Ahsan | Player yang berjalan ke tile bomb menendangnya. Bomb meluncur ke arah gerak player sampai bertemu block, bomb lain, entity, Gate CLOSED, atau batas map. Fuse tetap berjalan dan aturan Explosion tetap berlaku saat bomb bergerak. |
| B03 Map Maker | Rafeb | Editor map di CLI (dan GUI kalau sempat): pasang block, spawn, enemy, power-up, exit, Water, Switch, Gate. Map wajib lolos `MapValidator` sebelum disimpan ke `config/custom/<nama>.txt` dengan format yang sama seperti `blue_resort.txt`. Menu Start Game bisa memilih map. |
| B01 GUI | Rafa dan Rafeb | Java Swing (tanpa install library tambahan). `SwingView implements GameView` dan `SwingInputHandler implements InputHandler`. Logic game tidak berubah. |
| B04 Local Multiplayer | Ahsan, dibantu semua | Mode co-op 2 player di menu. P1: `WASD`, `B` pasang bomb, `E` Pumped, `R` Normal, `T` Remote, `Q` detonate. P2: `IJKL`, `N` pasang bomb, `O` Pumped, `U` Normal, `Y` Remote, `P` detonate. Tombol pause: `Esc` atau `X`. LOSE kalau timer 0 atau semua player kehabisan nyawa. WIN kalau semua enemy dan boss kalah, lalu minimal satu player yang masih aktif mencapai exit. |
| B06 Soundtrack | Rafa | Musik latar MIDI dinamis (`javax.sound.midi`) dan efek bunyi. Desain ada di `doc/BONUS_DESIGN.md` bagian 5. |
| B07 Achievement | Rafa | Achievement, ranking, dan leaderboard. Desain ada di `doc/BONUS_DESIGN.md` bagian 3 dan 7. |
| B08 Easter Egg | Rafa | Easter egg dengan interaksi yang berarti. Desain ada di `doc/BONUS_DESIGN.md` bagian 6. |

## Timeline

| Hari | Target |
|---|---|
| Sen 30 Nov | Skeleton semua class dan setup build di `dev`. Kontak asisten untuk Asistensi 2. Log activity mulai diisi. |
| Sel 1 Des | Semua PIC mengerjakan fitur wajib di branch masing-masing. Rafa push `GameMap` dan BFS secepatnya karena dipakai yang lain. |
| Rab 2 Des | **Integrasi 1:** game bisa dimainkan tanpa boss (gerak, bomb, explosion, block, enemy, Water/Switch/Gate, timer, score). Asistensi 2. |
| Kam 3 Des | Leviathan, pause, restart, menu lengkap, bonus mulai dikerjakan. Draft buklet. |
| Jum 4 Des | Code freeze jam 15.00. Testing bareng, README, buklet, dan log activity final. Merge ke `main`, repo public, GitHub Release sebelum 20.10, submit form. |

## Checklist testing sebelum merge ke `main`

Tes manual bareng (integration test) dengan skenario berikut:

- [ ] Map valid ter-load. Map rusak memunculkan pesan error dan game tidak dimulai.
- [ ] Player tidak bisa menembus block, enemy, bomb aktif, Gate CLOSED, atau batas map.
- [ ] Ketiga jenis bomb meledak sesuai fuse dan range-nya. Kapasitas bomb kembali setelah meledak.
- [ ] Chain ledakan jalan dan game tidak macet.
- [ ] Destructible hancur, power-up kadang muncul, Remote Detonator pasti bisa didapat.
- [ ] Player kena damage, respawn, invulnerable 1,5 detik. Nyawa habis berarti LOSE.
- [ ] Patrol dan Chase Enemy bergerak benar. Enemy mati menambah score 100.
- [ ] Water memperlambat. Switch membuka dan menutup semua Gate. Gate menunggu kosong sebelum menutup.
- [ ] Leviathan: warning `!` 1 detik, keempat pola jalan, vulnerable hanya setelah Tail Splash dan Tsunami, fase 2 aktif.
- [ ] Pause benar-benar menghentikan timer, fuse, dan enemy. Restart mengembalikan semuanya ke awal.
- [ ] WIN hanya setelah semua enemy dan boss kalah lalu mencapai exit. Bonus score nyawa dan timer muncul.
- [ ] Timer 0 berarti LOSE.
- [ ] `make build` dan `make run` sukses di Windows dan Linux.

## Deliverable M2 (selain kode)

- `README.md`: penjelasan program, kebutuhan dan cara compile, cara run, pembagian tugas, dan daftar fitur beserta statusnya. Hapus sisa template lama (IF2110, `main.c`).
- `doc/`: buklet (A5, maksimal 15 halaman, PDF) dan log activity.
- **Log activity:** satu dokumen gabungan. Setiap anggota punya tabel sendiri dengan judul `Nama / NIM` dan kolom `Waktu | Kegiatan | Hasil`. Isi setiap hari kerja, termasuk kalau hasilnya masih ada bug (misalnya "Class X masih ada bug Y").
- GitHub Release sebelum 4 Desember 2026 jam 20.10, repo di-set public, lalu submit form.

## Pertanyaan yang masih terbuka (tanyakan ke asisten)

- Batas "area pertarungan" boss di Blue Resort itu yang mana?
- Jalur patrol Normal Enemy boleh ditentukan sendiri?
- Input real-time pakai JLine sudah sesuai harapan?
