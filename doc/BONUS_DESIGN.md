# BONUS_DESIGN.md: Desain B01 GUI dan bonus kreativitas (B06 sampai B08)

Dokumen ini acuan desain untuk B01 (GUI Swing) dan bonus kreativitas: B06 Soundtrack (soundtrack dan efek bunyi), B07 Achievement (achievement, ranking, leaderboard), dan B08 Easter Egg. PIC: Rafa. Baca bersama AGENTS.md. Kalau ada yang bertentangan, AGENTS.md yang menang.

## 0. Aturan umum

- **Logic game tidak diubah.** Package `core`, `entity`, `bomb`, `block`, `enemy`, `powerup`, dan `map` hanya dibaca. Semua fitur di dokumen ini tinggal di `view`, `input`, `controller`, `audio`, dan `bonus`. Kalau benar-benar butuh getter baru di class milik orang lain, berhenti dan laporkan dulu.
- **Ikuti materi kuliah.** Animasi dan timer GUI pakai `javax.swing.Timer`. Jangan pakai `java.util.concurrent`. Akses data bersama pakai `synchronized`.
- **Semua visual original.** Gambar dibuat sendiri dengan Java2D (`Graphics2D`: bentuk, gradasi, garis). Tidak ada file gambar, logo, atau karakter dari karya lain. Referensi anime dan budaya pop hanya lewat nama dan kalimat pendek.
- **Semua musik original.** Melodi di bagian 5 dikomposisi khusus untuk game ini. Jangan menyalin melodi lagu yang sudah ada.
- **CLI tidak boleh rusak.** `make run` harus tetap jalan seperti sekarang.
- **Kode harus bisa dijelaskan.** Pecah gambar per method kecil (`drawWater`, `drawDiver`, dan seterusnya), beri komentar singkat bahasa Indonesia.

## 1. Arsitektur

| Class | Package | Tugas |
|---|---|---|
| `SwingView implements GameView` | `view` | Jendela utama (`JFrame`). `buildFrame(Game)` dipanggil di dalam lock dan menyalin state ke `FrameSnapshot`. `showFrame` menyerahkan snapshot ke panel lewat `SwingUtilities.invokeLater`. Juga menampilkan menu, How to Play, pause, error, dan layar hasil. |
| `FrameSnapshot` | `view.gui` | Salinan data satu frame yang tidak berubah lagi: tile, block, entity, bomb per jenis, explosion, tile warning, HUD. Panel hanya membaca snapshot, tidak pernah membaca `Game` langsung. |
| `GamePanel extends JPanel` | `view.gui` | Menggambar snapshot di `paintComponent`. Punya `javax.swing.Timer` sekitar 30 fps untuk animasi (ombak, denyut warning, kedip) walaupun frame game belum berganti. |
| `SpriteRenderer` | `view.gui` | Method gambar per jenis objek. |
| `Palette` | `view.gui` | Konstanta warna, termasuk palet retro. |
| `ScreenEffects` | `view.gui` | Layar goyang, kilatan, teks besar, toast achievement. |
| `SwingInputHandler implements InputHandler` | `input` | `KeyListener` yang memasukkan `InputCommand` ke `LinkedList` di dalam `synchronized`. `nextAction` mengembalikan `null` kalau kosong. Pemetaan tombol sama dengan `KeyboardInputHandler` (pakai ulang method pemetaannya kalau bisa). |
| `AudioManager implements GameEventListener` | `audio` | BGM dan efek bunyi lewat `javax.sound.midi`. |
| `Song` | `audio` | Data lagu: tempo, instrumen, daftar not. |
| `AchievementTracker implements GameEventListener` | `bonus` | Mencatat achievement dari event. |
| `Achievement` (enum) | `bonus` | Nama, deskripsi, referensi. |
| `Leaderboard`, `HighScoreEntry` | `bonus` | Top 5 skor, disimpan ke `config/highscore.txt`. |
| `HighScoreException` | `exception` | Dipakai saat file skor gagal dibaca atau ditulis (chained exception). |

- `GameController` mendaftarkan `AudioManager` dan `AchievementTracker` ke `game.getEventBus()` setiap kali `Game` baru dibuat (Start, main lagi, restart).
- `Main`: `--gui` memakai `SwingView` dan `SwingInputHandler`. Tanpa argumen tetap CLI. Audio aktif di kedua mode.
- Menutup jendela menghentikan engine dengan rapi, menghentikan audio, lalu keluar.

## 2. Tampilan

### 2.1 Ukuran

- Tile 48 × 48 px, map 14 × 10 jadi 672 × 480 px.
- HUD di atas map, tinggi 72 px. Jendela sekitar 672 × 552 px plus border, tidak bisa di-resize.
- Font bawaan saja: `Font.MONOSPACED` tebal untuk HUD dan angka, `Font.SANS_SERIF` tebal untuk judul.

### 2.2 Palet (`Palette`)

| Elemen | Warna |
|---|---|
| Lantai pasir | `#F2D9A0`, variasi selang-seling `#EBCF8E` |
| Air | dasar `#2E9CCA`, garis ombak `#7FD1F0` |
| Tembok karang (Indestructible) | `#6B5B73`, bayangan `#4A3F52` |
| Peti kayu (Destructible) | `#A8692E`, garis papan `#6E4219` |
| Peti berlapis besi (Reinforced) | kayu `#A8692E` dengan pelat `#8A8F98` |
| Gerbang bambu (Gate) | `#8DB255`, garis `#5E7F31` |
| Switch kerang | `#F7A8B8`, saat aktif `#FFD6E0` dengan cahaya |
| Exit pelampung | merah `#E84A3C` dan putih belang |
| Deeper P1 | baju `#FFB703`, helm `#D9E4EA`, kaca `#3A86FF` |
| Deeper P2 | baju `#8338EC`, helm dan kaca sama |
| Ubur-ubur Patrol | `#C77DFF` transparan |
| Ubur-ubur Chase | `#FF5D8F` transparan |
| Leviathan | sisik `#0B5563`, sirip `#1B998B`, mata `#FFD23F`. Fase 2: tubuh `#073B44`, mata `#FF2E2E` |
| Normal Bomb | `#222222`, sumbu dengan percikan |
| Pumped Bomb | `#D62828`, lebih besar |
| Remote Bomb | `#1D4ED8`, lampu kecil berkedip |
| Explosion | `#E0F7FF` dan `#5BC0EB` |
| Warning | `#FF3B3B`, alpha berdenyut |
| Power-up | lingkaran `#FFD166` dengan ikon putih |
| HUD | latar `#0B1D3A`, teks `#F1FAEE`, aksen `#FFD166` |
| Palet retro (easter egg) | `#0F380F`, `#306230`, `#8BAC0F`, `#9BBC0F` |

Simpan semua sebagai `public static final Color`. Mode retro memetakan setiap warna ke salah satu dari 4 warna retro berdasarkan kecerahannya.

### 2.3 Sprite (`SpriteRenderer`)

- **Lantai:** kotak pasir dengan beberapa titik kecil yang posisinya tetap per tile (pakai x dan y sebagai seed, jangan acak per frame).
- **Air:** kotak biru dengan 2 garis ombak melengkung yang bergeser pelan sesuai waktu animasi.
- **Tembok karang:** kotak dengan sudut membulat, bayangan di sisi bawah dan kanan, beberapa lubang kecil.
- **Peti kayu:** kotak dengan 3 garis papan horizontal dan silang di tengah. Reinforced ditambah pelat besi di keempat sudut.
- **Gerbang bambu:** CLOSED digambar 4 batang bambu vertikal dengan ruas. OPEN hanya 2 tiang di pinggir. Gate yang sedang menunggu tile kosong (`pendingClose`) digambar transparan setengah.
- **Switch:** kerang setengah lingkaran dengan garis kipas. Saat diinjak menyala sebentar.
- **Exit:** pelampung bulat merah putih. Setelah semua enemy dan boss kalah, pelampung berkedip dan bersinar.
- **Deeper:** badan bulat, helm lingkaran dengan kaca, dua kaki kecil, tabung oksigen di punggung. Hadap mengikuti arah gerak. Saat invulnerable berkedip (gambar setiap 2 dari 4 frame animasi).
- **Ubur-ubur:** kubah setengah lingkaran transparan dengan 3 sampai 4 tentakel bergelombang. Chase Enemy punya mata kecil yang marah saat state CHASE.
- **Leviathan:** kepala ular laut menghadap pemain dengan sirip di atas, mata besar, dan lekukan tubuh di belakangnya. Saat vulnerable, garis tepi berkilau putih. Saat kena damage, kilatan putih 0,15 detik.
- **Bomb:** lingkaran dengan kilap kecil dan sumbu. Fuse tersisa di bawah 1 detik membuat bomb berdenyut lebih cepat.
- **Explosion:** cipratan air berbentuk plus dari pusat ke tiap tile terdampak, dengan beberapa gelembung.
- **Warning:** tile diwarnai merah transparan yang berdenyut, dengan tanda `!` di tengah.
- **Power-up:** koin kuning dengan ikon: `+` Bomb Up, api Fire Up, sepatu Speed Up, antena Remote Detonator, hati Heart. Mengambang naik turun pelan.

### 2.4 HUD

- Kiri: per player, label P1/P2 dengan warna bajunya, ikon hati sesuai nyawa, ikon bomb sesuai kapasitas (yang sedang terpakai diredupkan), dan jenis bomb terpilih.
- Tengah: score dengan animasi angka naik.
- Kanan: timer sebagai angka dan bar. Bar berubah merah dan berdenyut saat sisa di bawah 60 detik.
- Saat boss sudah terlihat (player pernah masuk arena), tampilkan bar nyawa Leviathan di bawah HUD.

### 2.5 Efek (`ScreenEffects`)

- **Layar goyang:** setiap `BOMB_EXPLODED`, geser seluruh gambar acak maksimal 4 px selama 0,2 detik. Mode EXPLOSION memperbesar jadi 10 px dan 0,4 detik.
- **Teks besar:** teks di tengah layar yang muncul, membesar sedikit, lalu memudar dalam 1,5 detik.
- **Toast achievement:** kotak kecil di pojok kanan bawah selama 2,5 detik.
- **Transisi:** fade hitam 0,3 detik antar layar.

### 2.6 Layar

- **Title / menu utama:** judul "NANGOR BLAST" besar di atas ombak animasi, subjudul "Blue Resort", daftar menu sesuai AGENTS.md (`1` Start, `2` Co-op, `3` Map Maker, `4` How to Play, `0` Exit), footer "K2-N · IF2010 2026", dan satu tips acak (bagian 6.4). Tampilkan juga Top 5 leaderboard di sisi kanan.
- **How to Play:** tujuan, kontrol P1 dan P2 dalam dua kolom, legenda sprite (gambar kecil + nama), lalu "tekan tombol apa saja untuk kembali".
- **Pause:** gelapkan layar game, kotak di tengah berisi `1` lanjut, `2` restart, `3` menu.
- **Error input:** teks merah di bawah menu, menu tidak digambar ulang.
- **Hasil WIN/LOSE:** judul, score akhir dengan rincian (enemy, boss, bonus nyawa, bonus timer), ranking, daftar achievement yang didapat di ronde ini, kalimat penutup (bagian 6), lalu `1` main lagi, `2` menu. Kalau WIN dan skor masuk Top 5, tampilkan dulu layar isi nama (bagian 7.2).

## 3. Ranking

| Ranking | Syarat |
|---|---|
| S | WIN dan score ≥ 4000 |
| A | WIN dan score ≥ 3000 |
| B | WIN |
| C | LOSE |

Simpan batasnya sebagai konstanta.

## 4. Tahapan pengerjaan

Kerjakan per tahap. Setiap tahap: `make build` dan `make run` sukses, coba `make run-gui`, lalu commit. Jangan pakai TDD dan jangan bikin tes sementara yang besar.

| Tahap | Branch | Isi | Commit |
|---|---|---|---|
| 1 | `B01-GUI` | Bagian 1 (tanpa audio dan bonus) dan GUI fungsional: semua tile, entity, HUD, dan layar tampil dengan bentuk sederhana, input jalan, `make run-gui` bisa dimainkan sampai WIN/LOSE | `[B01] add Swing GUI view and input` |
| 2 | `B01-GUI` | Bagian 2 lengkap: palet, sprite detail, animasi, efek, HUD, layar | `[B01] add Blue Resort visual design and effects` |
| 3 | `B06-Soundtrack` (dari `dev` terbaru setelah B01 di-merge) | Bagian 5: audio | `[B06] add dynamic MIDI soundtrack and sound effects` |
| 4 | `B07-Achievement` (dari `dev` terbaru) | Bagian 3 dan 7: ranking, achievement, leaderboard | `[B07] add achievements, ranking, and leaderboard` |
| 5 | `B08-EasterEgg` (dari `dev` terbaru) | Bagian 6: easter egg | `[B08] add easter eggs` |

Setelah tahap 1, tambahkan ke AGENTS.md: package baru (`view.gui`, `audio`, `bonus`), PIC B06, B07, dan B08 adalah Rafa, dan rujukan ke dokumen ini.

## 5. Audio (`javax.sound.midi`)

### 5.1 Aturan

- Pakai `MidiSystem.getSequencer()` dan synthesizer bawaan. Lagu dibangun sebagai `Sequence` dari data `Song`, lalu diputar berulang (`setLoopCount(Sequencer.LOOP_CONTINUOUSLY)`) kecuali jingle.
- Resolusi 4 tick per ketukan (1 tick = not 1/16). Not di bawah ditulis per not 1/8, jadi satu langkah = 2 tick. `-` artinya not sebelumnya ditahan, `.` artinya diam.
- Channel 0 melodi, channel 1 bass, channel 9 drum.
- Kalau perangkat audio tidak tersedia (`MidiUnavailableException`), catat ke log lewat `GameLogger`, lalu game tetap jalan tanpa suara.
- Tombol `M` di menu dan saat main untuk mute atau unmute. Tambahkan `PlayerAction.TOGGLE_MUTE` dan petakan di kedua input handler.
- Mulai dan hentikan lagu di luar blok `synchronized`. Kalau event datang dari dalam lock, `AudioManager` cukup mencatat permintaan, lalu permintaan itu dijalankan oleh thread lain atau `javax.swing.Timer`. Sederhanakan sebisa mungkin dan jelaskan pilihannya.

### 5.2 Lagu

**Tema eksplorasi "Pantai Nangor"** (C mayor, 132 BPM, loop 8 bar). Melodi: program 80 (Lead 1 square). Bass: program 38 (Synth Bass 1). Drum: kick (36) di ketukan 1 dan 3, snare (38) di ketukan 2 dan 4, hi-hat (42) setiap not 1/8.

| Bar | Akor | Melodi (8 langkah not 1/8) |
|---|---|---|
| 1 | C | E5 . G5 C6 - B5 A5 G5 |
| 2 | Am | A5 - E5 . C5 E5 A5 - |
| 3 | F | F5 . A5 C6 - A5 F5 . |
| 4 | G | G5 - B5 D6 - B5 G5 . |
| 5 | C | E5 . G5 C6 - D6 E6 - |
| 6 | Am | C6 - A5 . E5 . A5 C6 |
| 7 | F | A5 . F5 . D5 F5 G5 - |
| 8 | G | G5 - - . D5 E5 F5 G5 |

Bass per bar: akar oktaf 3, diam, akar oktaf 3, kuin oktaf 3, akar oktaf 3, diam, kuin oktaf 2, diam. Contoh bar C: `C3 . C3 G3 C3 . G2 .`

**Tema boss "Leviathan Rising"** (A minor, 168 BPM, loop 8 bar). Melodi: program 81 (Lead 2 sawtooth). Bass: program 39 (Synth Bass 2), not 1/8 bergantian akar oktaf 2 dan oktaf 3. Drum: kick setiap ketukan, snare di ketukan 2 dan 4, hi-hat setiap not 1/8.

| Bar | Akor | Melodi |
|---|---|---|
| 1 | Am | A4 . A4 C5 . E5 . A5 |
| 2 | Am | G5 - E5 . D5 C5 D5 E5 |
| 3 | F | F5 . F5 A5 . C6 . A5 |
| 4 | G | G5 - D5 . B4 . D5 G5 |
| 5 | Am | A5 . E5 A5 . C6 B5 A5 |
| 6 | Am | G5 . E5 . C5 . E5 . |
| 7 | E | E5 . G#5 B5 . E6 . D6 |
| 8 | E | B5 - G#5 . E5 - . . |

**Jingle WIN** (C mayor, 150 BPM, sekali, program 80): `C5 E5 G5 C6 - G5 C6 - - -`

**Jingle LOSE** (100 BPM, sekali, program 80): `G4 - F#4 - F4 - E4 - - - - -`

### 5.3 Perilaku dinamis

| Kondisi | Musik |
|---|---|
| Menu utama | tema eksplorasi, tempo 0,85× |
| Main | tema eksplorasi |
| Player pertama kali masuk arena boss (`Leviathan.ARENA_MIN` sampai `ARENA_MAX`) | ganti ke tema boss |
| Boss masuk fase 2 | tema boss, tempo 1,1× |
| Sisa timer < 60 detik | tempo dikali 1,25 (`setTempoFactor`) |
| Pause | sequencer berhenti, lanjut dari posisi yang sama saat resume |
| WIN / LOSE | lagu berhenti, jingle diputar |

### 5.4 Efek bunyi (channel 2, not pendek)

| Event | Bunyi |
|---|---|
| `BOMB_PLACED` | program 115 (Woodblock), C5, 1/16 |
| `BOMB_EXPLODED` | channel drum, not 49 (crash) dan 36 (kick) bersamaan |
| `POWERUP_TAKEN` | program 9 (Glockenspiel), C6 lalu E6 lalu G6 cepat |
| `PLAYER_DAMAGED` | program 81, E4 turun ke C4 |
| `ENEMY_KILLED` | program 9, G5 lalu C6 |
| `BOSS_KILLED` | program 9, arpeggio C5 E5 G5 C6 E6 |
| `GATE_TOGGLED` | program 115, G4 |

## 6. Easter egg

### 6.1 Konami Code: mode retro

Di menu utama, urutan aksi P1 `MOVE_UP MOVE_UP MOVE_DOWN MOVE_DOWN MOVE_LEFT MOVE_RIGHT MOVE_LEFT MOVE_RIGHT PLACE_BOMB SELECT_PUMPED` (tombol `W W S S A D A D B E`, versi WASD dari ↑↑↓↓←→←→BA). Deteksi di `GameController` dengan menyimpan 10 aksi terakhir di menu. Kalau cocok: GUI memakai palet retro (berlaku sampai keluar program), teks besar "RETRO MODE", dan efek bunyi koin. Ulangi kode untuk mematikan. Aksi yang bukan angka menu di layar menu tidak memunculkan pesan error kalau sedang membentuk kode, cukup dicatat.

### 6.2 Mode EXPLOSION

Di menu utama, urutan tombol `E X P L O S I O N` (cocokkan sebagai urutan `InputCommand` yang dihasilkan tombol-tombol itu). Kalau cocok: teks besar "EXPLOSION MODE!", lalu setiap Pumped Bomb meledak di ronde berikutnya muncul teks besar "EXPLOSION!" dengan goyangan 10 px. Referensi: penyihir yang hanya menguasai satu jurus.

### 6.3 Teks spesial

| Momen | Teks besar |
|---|---|
| Player pertama kali masuk arena boss | "A wild LEVIATHAN appeared!" |
| Boss masuk fase 2 (nyawa ≤ 4) | "Kekuatannya... OVER 4?!" |
| Boss kalah | "LEVIATHAN fainted!" |
| LOSE karena kena bom sendiri pada damage terakhir | "Omae wa mou shindeiru." lalu 1 detik kemudian "NANI?!" |
| LOSE karena timer habis | "Waktu habis. Za Warudo nggak berlaku di sini." |
| WIN dengan sisa 1 nyawa | "PLUS ULTRA!" |
| WIN biasa | "Mission complete, Deeper!" |

Di CLI, teks ini dicetak satu baris di bawah HUD atau di layar hasil.

### 6.4 Tips acak (menu utama dan awal ronde)

1. Leviathan cuma bisa dilukai habis Tail Splash atau Tsunami. Sabar, kayak nunggu One Piece tamat.
2. Air bikin jalan setengah kecepatan. Bukan salah koneksi.
3. Ada mantra rahasia di menu. Petunjuk: penyihir yang cuma bisa satu jurus.
4. Remote Detonator ada di salah satu peti dekat pintu keluar.
5. Injak kerang buat buka gerbang bambu. Injak lagi buat nutup.
6. Kerja keras ngalahin bakat. Tapi bom yang tepat waktu ngalahin dua-duanya.
7. Jangan diam di atas bom sendiri. Itu bukan strategi, itu takdir.
8. Gotta bomb 'em all!
9. Kode lama dari era konsol 8-bit masih berlaku di sini. Atas, atas, bawah, bawah...
10. Nangor lagi hujan? Leviathan sih seneng.

### 6.5 Kredit

Ditampilkan di layar WIN setelah achievement: nama dan NIM keempat anggota, lalu "Terima kasih sudah main!".

## 7. Achievement, ranking, dan leaderboard

### 7.1 Achievement (`AchievementTracker`)

Tracker menyimpan referensi `Game` (hanya dibaca) dan mendengarkan event. Achievement dicatat per ronde, lalu yang baru didapat memunculkan toast di GUI.

| Nama | Syarat | Cara deteksi |
|---|---|---|
| Explosion! | 3 bomb atau lebih meledak dalam rentang 0,1 detik | catat waktu tiap `BOMB_EXPLODED` |
| Gotta Bomb 'Em All | kelima Normal Enemy kalah | hitung `ENEMY_KILLED` |
| Plus Ultra | WIN dengan sisa tepat 1 nyawa (total semua player) | `GAME_WON` |
| Ultra Instinct | WIN tanpa pernah kena damage | tidak ada `PLAYER_DAMAGED` sampai `GAME_WON` |
| Speedrun any% | WIN dengan sisa timer > 150 detik | `GAME_WON` dan `game.getTimer()` |
| Za Warudo | pause saat boss sedang WARNING | dicek `GameController` saat pause |
| Omae wa mou shindeiru | kena damage dari bom sendiri | saat `PLAYER_DAMAGED`, cek explosion aktif yang mengenai posisi player dan pemilik bomb-nya player itu, lewat getter publik yang sudah ada. Kalau getter yang dibutuhkan belum ada, lewati achievement ini dan laporkan. |

Daftar achievement yang pernah didapat (lintas ronde) disimpan di memori selama program berjalan dan ditampilkan di How to Play bagian bawah sebagai koleksi (yang belum didapat tampil sebagai "???").

### 7.2 Leaderboard

- File `config/highscore.txt`, satu baris per entri: `NAMA,score,sisaTimer`. Tambahkan ke `.gitignore`.
- Baca saat program mulai. File tidak ada berarti daftar kosong. Baris rusak dilewati dan dicatat ke log. Kesalahan baca atau tulis dibungkus `HighScoreException` (chained).
- Urutkan dengan `Collections.sort` dan `Comparator`: score menurun, lalu sisa timer menurun. Simpan Top 5.
- Isi nama gaya arcade setelah WIN: 3 huruf, `W`/`S` mengganti huruf A sampai Z, `A`/`D` pindah slot, `B` konfirmasi. Tampil di GUI dan CLI.
