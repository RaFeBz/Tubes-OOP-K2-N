# Nangor Blast

Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026, Kelompok **K2-N**.

Nangor Blast adalah game bergaya Bomberman berbasis CLI dan GUI (Java Swing) yang ditulis dalam Java. Pemain mengendalikan Deeper di map **Blue Resort** (14 × 10 tile) yang dilengkapi Water Tile (memperlambat langkah 50%) serta Switch yang membuka dan menutup seluruh Gate. Untuk menang, pemain harus mengalahkan **5 Normal Enemy** dan boss **Leviathan**, lalu mencapai pintu keluar (`X`) sebelum timer 300 detik habis.

Selama bermain, pemain dapat memilih dan memasang tiga jenis bomb (Normal, Pumped, Remote), menendang bomb, serta mengumpulkan lima jenis power-up dari block yang hancur.

## Kebutuhan

- **JDK 17 atau lebih baru.** Kode dikompilasi dengan `--release 17 -encoding UTF-8`.
- **make.** Di Linux dan macOS biasanya sudah tersedia. Di Windows, install sekali lewat:

  ```
  winget install ezwinports.make
  ```

  Jika setelah instalasi `make` belum dikenali, tambahkan folder `bin` milik paket tersebut ke PATH user (`%LOCALAPPDATA%\Microsoft\WinGet\Packages\ezwinports.make_...\bin`), lalu buka terminal baru.
- **JLine 3** untuk membaca input keyboard tanpa Enter di mode CLI. Seluruh `.jar` sudah tersedia di `lib/`, sehingga tidak perlu instalasi tambahan.

## Cara Compile dan Run

Jalankan perintah berikut dari root repository:

```
make build    # compile semua source ke bin/
make run      # build, lalu jalankan game di terminal (mode CLI)
make run-gui  # build, lalu jalankan game dengan tampilan Java Swing (mode GUI)
make clean    # hapus folder bin/
```

Makefile menangani pemisah classpath Windows (`;`) dan Linux/macOS (`:`) secara otomatis. Log permainan ditulis ke `logs/game.log` agar tampilan CLI tidak terganggu.

## Kontrol

Input dibaca langsung tanpa Enter (huruf besar dan kecil sama saja).

| Konteks | Tombol |
|---|---|
| Menu utama | `1` Start Game, `2` Start Co-op, `3` Map Maker, `4` How to Play, `5` Leaderboard, `6` Achievements, `0` Exit (`W`/`S` atau Panah + `Enter` juga didukung di GUI) |
| Konfirmasi keluar | `1` / `A` / `Esc` Batal, `2` / `D` + `Enter` Keluar |
| Pilih map | `W`/`S` atau angka `0`–`9`, `Enter` main, `Esc` kembali |
| Leaderboard | `A`/`D` atau Panah Kiri/Kanan ganti map, `Esc`/`Enter` kembali |
| Saat main | `Esc` atau `X` untuk pause |
| Saat pause | `1` lanjut, `2` restart, `3` kembali ke menu (`Esc` untuk lanjut) |
| Setelah WIN atau LOSE | `1` main lagi, `2` kembali ke menu |
| Audio | `M` untuk mute / unmute (di menu maupun saat bermain) |

| Aksi | Player 1 | Player 2 (Co-op) |
|---|---|---|
| Gerak & tendang bomb | `W` `A` `S` `D` | `I` `J` `K` `L` |
| Pasang bomb | `B` | `N` |
| Pilih Normal Bomb | `R` | `U` |
| Pilih Pumped Bomb | `E` | `O` |
| Pilih Remote Bomb | `T` | `Y` |
| Ledakkan Remote Bomb | `Q` | `P` |

Tekan `Ctrl+C` kapan saja di mode CLI untuk keluar dengan aman.

## Pembagian Tugas

| Nama | NIM | Fitur |
|---|---|---|
| Murtaza Ahsan | 18225004 | F00 Inisialisasi, F01 Player, F02 Bomb, B02 Bomb Kick, B04 Local Multiplayer |
| Rafi Febrian | 18225034 | F03 Explosion, F04 Block, B01 GUI (bersama Rafa), B03 Map Maker |
| Rashid May | 18222014 | F05 Enemy (Normal Enemy & Leviathan), F06 Power-Up |
| Rafa Muhammad Nazfi | 18225044 | F07 Map, F08 Score, F09 Game Flow, B01 GUI (bersama Rafi), B06 Soundtrack & SFX, B07 Achievement & Leaderboard, B08 Easter Egg |

**B05 Design Pattern** (Singleton, Factory, Strategy, State, Event Notification) dirancang dan diterapkan bersama.

## Daftar Fitur dan Status

### Fitur Wajib

| Kode | Fitur | Deskripsi | Status |
|---|---|---|---|
| F00 | Inisialisasi Permainan | Memuat & memvalidasi map 14×10, inisialisasi seluruh entity, dan restart ke kondisi awal. | Selesai |
| F01 | Player | Gerak real-time 4 arah, 3 nyawa awal (maks. 5), respawn dengan invulnerable 1,5 detik. | Selesai |
| F02 | Bomb | Normal Bomb (`o`), Pumped Bomb (`O`), dan Remote Bomb (`@`) dengan visual berbeda, fuse/range/damage berbeda, dan *chain reaction*. | Selesai |
| F03 | Explosion | Ledakan 4 arah selama 0,5 detik yang berinteraksi dengan player, musuh, block, dan bomb lain. | Selesai |
| F04 | Block | Indestructible (`#`), Destructible (`D`, peluang 30% atau hidden power-up), dan Reinforced (`R`, hanya hancur oleh Pumped Bomb). | Selesai |
| F05 | Enemy & Boss | 5 Normal Enemy (Patrol & Chase jarak deteksi 3) serta Boss Leviathan (8 HP, 2 fase, 4 pola serangan, *vulnerable* 4 detik awal cooldown setelah Tail Splash & Tsunami). | Selesai |
| F06 | Power-Up | Bomb Up (`+`), Fire Up (`f`), Speed Up (`s`), Remote Detonator (`r`, min. 1 terjamin di map), dan Heart (`h`). | Selesai |
| F07 | Map (Blue Resort) | Water Tile (`W`, speed 50%), Switch (`S`, toggle semua Gate), Gate (`G`/`g`, *delayed close* saat ditempati), dan BFS bersama. | Selesai |
| F08 | Score | Poin musuh (+100 Normal Enemy, +500 Leviathan) dan bonus WIN (+100/sisa nyawa, +10/detik sisa timer) berbasis Event Notification. | Selesai |
| F09 | Game Flow | Menu utama, How to Play, pause, timer 300 detik, HUD, 4 thread tersinkronisasi, serta layar WIN dan LOSE. | Selesai |

### Fitur Bonus

| Kode | Bonus | Deskripsi | Status |
|---|---|---|---|
| B01 | GUI | Tampilan pixel-art Java Swing (`make run-gui`) dengan animasi, efek layar, transisi, HUD, Map Selector, dan Map Maker GUI (arsitektur MVC). | Selesai |
| B02 | Bomb Kick | Player dapat menendang bomb aktif ke arah gerak hingga membentur rintangan. | Selesai |
| B03 | Map Maker | Editor map (CLI & GUI) dengan validasi penuh, hidden power-up, dan penyimpanan ke `config/custom/`. | Selesai |
| B04 | Local Multiplayer | Mode Co-op 2 player pada satu keyboard dengan nyawa, kontrol, dan power-up terpisah serta score dan timer bersama. | Selesai |
| B05 | Design Pattern | 5 Design Pattern: Singleton (`GameLogger`), Factory (`BombFactory`), Strategy (`AttackPattern`), State (`GameState`, `BossAttackState`, `EnemyState`, `GateState`), dan Event Notification (`GameEventBus`). | Selesai |
| BXX | Soundtrack & SFX (B06) | BGM dinamis berbasis MIDI (menu, eksplorasi, Map Maker, boss, fase 2, timer < 60 dtk) serta SFX retro latensi rendah dan tombol mute (`M`). | Selesai |
| BXX | Achievement, Ranking & Leaderboard (B07) | 7 Achievement dengan toast notifikasi, sistem Ranking (S/A/B/C), dan Top 5 Leaderboard per map di `config/highscore.txt`. | Selesai |
| BXX | Easter Egg (B08) | Konami Code (palet Retro Game Boy), Explosion Mode, teks momen spesial, dan layar kredit. | Selesai |
