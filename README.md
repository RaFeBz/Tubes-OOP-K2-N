# Nangor Blast

Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026, Kelompok K2-N.

Nangor Blast adalah game bergaya Bomberman berbasis CLI yang ditulis dalam Java. Kamu mengendalikan Deeper di map **Blue Resort**, kawasan pantai seluas 14 × 10 tile dengan Water Tile yang memperlambat langkah, serta Switch yang membuka dan menutup Gate. Kalahkan 5 Normal Enemy dan boss **Leviathan**, lalu capai pintu keluar sebelum timer 300 detik habis.

Selama bermain, kamu bisa memasang tiga jenis bomb (Normal, Pumped, Remote) dan mengambil power-up dari block yang hancur.

## Kebutuhan

- **JDK 17 atau lebih baru.** Kode dikompilasi dengan `--release 17`.
- **make.** Di Linux dan macOS biasanya sudah tersedia. Di Windows, install sekali lewat:

  ```
  winget install ezwinports.make
  ```

  Kalau setelah itu `make` belum dikenali, tambahkan folder `bin` milik paket tersebut ke PATH user (lokasinya di `%LOCALAPPDATA%\Microsoft\WinGet\Packages\ezwinports.make_...\bin`), lalu buka terminal baru.
- **JLine 3** untuk membaca tombol tanpa Enter. Jar-nya sudah ada di `lib/`, jadi tidak perlu install apa pun.

## Cara Compile dan Run

Jalankan dari root repo:

```
make build   # compile semua source ke bin/
make run     # build, lalu jalankan game di terminal
make clean   # hapus folder bin/
```

Makefile menangani pemisah classpath Windows (`;`) dan Linux/macOS (`:`), jadi perintahnya sama di semua OS. Log game ditulis ke `logs/game.log`, bukan ke layar, supaya tampilan map tetap rapi.

Untuk mode GUI (B01), pakai `make run-gui`. Mode GUI masih dalam pengerjaan.

## Kontrol

Tombol dibaca langsung tanpa Enter. Huruf besar dan kecil sama saja.

| Konteks | Tombol |
|---|---|
| Menu utama | `1` Start Game, `2` Start Co-op, `3` Map Maker, `4` How to Play, `0` Exit |
| Saat main | `Esc` atau `X` untuk pause |
| Saat pause | `1` lanjut, `2` restart, `3` kembali ke menu |
| Setelah WIN atau LOSE | `1` main lagi, `2` kembali ke menu |

| Aksi | Player 1 | Player 2 (co-op) |
|---|---|---|
| Gerak | `W` `A` `S` `D` | `I` `J` `K` `L` |
| Pasang bomb | `B` | `N` |
| Pilih Normal Bomb | `R` | `U` |
| Pilih Pumped Bomb | `E` | `O` |
| Pilih Remote Bomb | `T` | `Y` |
| Ledakkan Remote Bomb | `Q` | `P` |

Tekan `Ctrl+C` kapan saja untuk keluar. Terminal dikembalikan ke kondisi normal sebelum program berhenti.

## Pembagian Tugas

| Nama | NIM | Fitur |
|---|---|---|
| Murtaza Ahsan | 18225004 | F00 Inisialisasi, F01 Player, F02 Bomb, B02 Bomb Kick, B04 Local Multiplayer |
| Rafi Febrian | 18225034 | F03 Explosion, F04 Block, B01 GUI (bersama Rafa), B03 Map Maker |
| Rashid May | 18222014 | F05 Enemy, F06 Power-Up |
| Rafa Muhammad Nazfi | 18225044 | F07 Map, F08 Score, F09 Game Flow, B01 GUI (bersama Rafeb) |

B05 Design Pattern dikerjakan bersama.

## Fitur

### Fitur Wajib

| Fitur | Isi |
|---|---|
| F00 Inisialisasi Permainan | Memuat dan memvalidasi map, membuat player, enemy, boss, dan block dari map, serta restart ke kondisi awal. |
| F01 Player | Gerak real-time, 3 nyawa (maksimal 5), respawn dengan invulnerable 1,5 detik. |
| F02 Bomb | Normal Bomb, Pumped Bomb, dan Remote Bomb dengan fuse, jangkauan, dan damage ke boss yang berbeda. |
| F03 Explosion | Ledakan 4 arah selama 0,5 detik, termasuk chain ke bomb lain. |
| F04 Block | Indestructible, Destructible (bisa menjatuhkan power-up), dan Reinforced Block. |
| F05 Enemy | 5 Normal Enemy (Patrol dan Chase) serta boss Leviathan dengan 4 pola serangan dan 2 fase. |
| F06 Power-Up | Bomb Up, Fire Up, Speed Up, Remote Detonator, dan Heart. |
| F07 Map | Map Blue Resort dengan Water Tile, Switch, dan Gate, plus pencarian jalur BFS. |
| F08 Score | Poin dari musuh yang dikalahkan, ditambah bonus sisa nyawa dan sisa timer saat menang. |
| F09 Game Flow | Menu utama, How to Play, pause, timer, HUD, serta layar WIN dan LOSE. |

### Bonus

| Bonus | Isi |
|---|---|
| B01 GUI | Tampilan dan input lewat Java Swing (`make run-gui`). |
| B02 Bomb Kick | Player bisa menendang bomb sampai bomb membentur sesuatu. |
| B03 Map Maker | Editor map di CLI yang menyimpan map ke `config/custom/`. |
| B04 Local Multiplayer | Mode co-op 2 player di satu keyboard. |
| B05 Design Pattern | Singleton, Factory, Strategy, State, dan Event Notification. |
