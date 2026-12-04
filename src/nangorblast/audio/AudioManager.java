package nangorblast.audio;

import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiChannel;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Receiver;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Synthesizer;

import nangorblast.core.Game;
import nangorblast.core.GameLogger;
import nangorblast.core.Position;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.entity.Player;
import nangorblast.event.GameEvent;
import nangorblast.event.GameEventListener;
import nangorblast.event.GameEventType;

/**
 * Musik latar dinamis dan efek bunyi lewat javax.sound.midi (B06, BONUS_DESIGN bagian 5).
 *
 * Pembagian thread supaya tidak ada masalah lock:
 * - onEvent (thread game) dan observe (thread utama) dipanggil di dalam lock game. Keduanya hanya mencatat
 *   permintaan ke atribut, tidak pernah menyentuh sequencer atau synthesizer.
 *   pendingEffects dan pendingJingle ditulis onEvent dan dibaca observe, dua-duanya di dalam lock game,
 *   jadi sudah aman tanpa lock tambahan.
 * - Method lain (applyChanges, pause, resume, toggleMute, playMenuMusic, startSession) dipanggil thread utama
 *   (GameController) di luar lock game. Hanya method-method ini yang memulai atau menghentikan sequencer.
 * - Thread audio-open (openInBackground) ikut memanggil applyChanges begitu audio siap. Semua method publik
 *   yang menyentuh atribut bersama memakai synchronized pada objek AudioManager ini, jadi dua thread tidak bisa
 *   berjalan bersamaan di dalamnya. Lock game dan lock AudioManager hanya bersarang satu arah (game lalu audio,
 *   lewat observe), dan thread audio-open tidak pernah mengambil lock game, jadi tidak ada deadlock.
 * Kalau MIDI tidak tersedia, semua method tidak melakukan apa-apa dan game tetap jalan tanpa suara.
 */
public class AudioManager implements GameEventListener {

    public static final String AUDIO_OPEN_THREAD_NAME = "audio-open";
    public static final float MENU_TEMPO = 0.85f;
    public static final float NORMAL_TEMPO = 1.0f;
    public static final float PHASE_TWO_TEMPO = 1.1f;
    public static final float HURRY_TEMPO_FACTOR = 1.25f;
    // Sisa timer (detik) yang membuat musik dipercepat.
    public static final double HURRY_TIME = 60.0;
    public static final int BOSS_PHASE_TWO = 2;

    // Efek bunyi (bagian 5.4) memakai channel 2 supaya tidak bertabrakan dengan melodi dan bass.
    public static final int EFFECT_CHANNEL = 2;
    public static final int EFFECT_VELOCITY = 100;
    public static final int UI_EFFECT_VELOCITY = 90;
    // Lama satu not efek (mikrodetik). Not efek dibuat pendek dan cepat.
    public static final long EFFECT_NOTE_MICROS = 100_000;
    public static final long MENU_BLIP_MICROS = 55_000;
    public static final long MENU_START_MICROS = 70_000;
    public static final long MENU_ERROR_MICROS = 80_000;
    public static final long PAUSE_CHIME_MICROS = 65_000;
    public static final long ACHIEVEMENT_NOTE_MICROS = 65_000;
    public static final long NAME_CONFIRM_MICROS = 85_000;
    public static final long COIN_FIRST_MICROS = 70_000;
    public static final long COIN_SECOND_MICROS = 220_000;
    public static final long EXPLOSION_MODE_NOTE_MICROS = 65_000;
    public static final int PROGRAM_WOODBLOCK = 115;
    public static final int PROGRAM_GLOCKENSPIEL = 9;
    public static final int PROGRAM_SQUARE_LEAD = Song.PROGRAM_SQUARE_LEAD;
    public static final int PROGRAM_SAW_LEAD = Song.PROGRAM_SAW_LEAD;
    public static final int CRASH = 49;

    private Sequencer sequencer;
    private Synthesizer synthesizer;
    // Receiver synthesizer untuk efek bunyi yang dikirim langsung, di luar sequencer.
    private Receiver effectReceiver;
    // available, closed, dan atribut sequencer/synthesizer dibaca dan ditulis dua thread (utama dan audio-open),
    // jadi setiap aksesnya lewat method synchronized atau blok synchronized (this).
    private boolean available;
    // True setelah close(). Dibaca thread audio-open supaya tidak memasang perangkat ke manager yang sudah ditutup.
    private boolean closed;
    private boolean muted;
    private boolean paused;

    // Lagu yang sedang dimuat sequencer dan tempo yang sedang dipakai. Hanya dipakai thread utama.
    private Song currentSong;
    private float currentTempo;
    // Lagu dan tempo yang seharusnya diputar, hasil observe. Hanya dipakai thread utama.
    private Song wantedSong;
    private float wantedTempo;
    // Efek yang sudah dipindahkan observe dan siap dibunyikan applyChanges. Hanya dipakai thread utama.
    private final List<GameEventType> readyEffects;

    // Ditulis onEvent (thread game) dan dibaca observe. Keduanya selalu di dalam lock game.
    private final List<GameEventType> pendingEffects;
    private Song pendingJingle;

    // Status satu sesi permainan. Hanya dipakai thread utama.
    private boolean bossThemeUnlocked;
    private boolean phaseTwoReached;
    private boolean sessionOver;

    public AudioManager() {
        this.available = false;
        this.closed = false;
        this.muted = false;
        this.paused = false;
        this.currentSong = null;
        this.currentTempo = NORMAL_TEMPO;
        this.wantedSong = null;
        this.wantedTempo = NORMAL_TEMPO;
        this.readyEffects = new ArrayList<>();
        this.pendingEffects = new ArrayList<>();
        this.pendingJingle = null;
    }

    /**
     * Membuka audio di thread terpisah bernama "audio-open", supaya jendela dan menu tidak menunggu
     * synthesizer MIDI selesai dimuat (sekitar 3 detik). Method ini langsung kembali.
     */
    public void openInBackground() {
        Thread audioOpen = new Thread(new OpenTask(), AUDIO_OPEN_THREAD_NAME);
        // Daemon: kalau program keluar saat audio masih dimuat, thread ini tidak menahan JVM.
        audioOpen.setDaemon(true);
        audioOpen.start();
    }

    /**
     * Isi thread audio-open. Bagian yang lambat (memuat synthesizer) dikerjakan ke variabel lokal, di luar lock,
     * lalu hasilnya dipasang ke atribut di dalam synchronized (this). Sequencer disambungkan ke synthesizer
     * tanpa sambungan otomatis (getSequencer(false)), supaya musik dan efek bunyi memakai synthesizer yang sama.
     * - Kalau perangkat MIDI tidak tersedia: dicatat ke log dan game berjalan tanpa suara.
     * - Kalau close() sudah dipanggil selama pemuatan (flag closed): perangkat yang baru dibuka langsung ditutup
     *   dan tidak dipasang, jadi tidak ada perangkat yang bocor dan program bisa keluar.
     * - Kalau berhasil: status mute yang sempat ditekan pemain diterapkan, lalu applyChanges memutar lagu
     *   yang diminta (musik menu) tanpa menunggu panggilan berikutnya dari thread utama.
     */
    private class OpenTask implements Runnable {

        @Override
        public void run() {
            Synthesizer newSynthesizer = null;
            Sequencer newSequencer = null;
            Receiver newEffectReceiver = null;
            try {
                newSynthesizer = MidiSystem.getSynthesizer();
                newSynthesizer.open();
                newSequencer = MidiSystem.getSequencer(false);
                newSequencer.open();
                newSequencer.getTransmitter().setReceiver(newSynthesizer.getReceiver());
                newEffectReceiver = newSynthesizer.getReceiver();
            } catch (MidiUnavailableException e) {
                GameLogger.getInstance().error("MIDI tidak tersedia, game berjalan tanpa suara", e);
                closeDevices(newSequencer, newEffectReceiver, newSynthesizer);
                return;
            }
            synchronized (AudioManager.this) {
                if (closed) {
                    closeDevices(newSequencer, newEffectReceiver, newSynthesizer);
                    return;
                }
                synthesizer = newSynthesizer;
                sequencer = newSequencer;
                effectReceiver = newEffectReceiver;
                available = true;
                applyMute();
                applyChanges();
                GameLogger.getInstance().info("Audio MIDI siap");
            }
        }
    }

    /**
     * Menghentikan musik lalu menutup semua perangkat MIDI. Aman dipanggil lebih dari sekali.
     * Flag closed memberi tahu thread audio-open yang mungkin masih memuat synthesizer supaya tidak memasang hasilnya.
     */
    public synchronized void close() {
        closed = true;
        available = false;
        closeDevices(sequencer, effectReceiver, synthesizer);
        sequencer = null;
        effectReceiver = null;
        synthesizer = null;
    }

    /**
     * Menutup perangkat MIDI yang tidak null.
     */
    private static void closeDevices(Sequencer seq, Receiver receiver, Synthesizer synth) {
        if (seq != null) {
            if (seq.isOpen()) {
                seq.stop();
            }
            seq.close();
        }
        if (receiver != null) {
            receiver.close();
        }
        if (synth != null) {
            synth.close();
        }
    }

    /**
     * Musik menu utama: tema eksplorasi dengan tempo 0,85 kali. Kalau sequencer sedang berhenti
     * (misalnya kembali ke menu dari pause, atau setelah jingle selesai), lagu diputar ulang dari awal.
     */
    public synchronized void playMenuMusic() {
        sessionOver = true;
        paused = false;
        wantedSong = Song.EXPLORATION;
        wantedTempo = MENU_TEMPO;
        if (available && !sequencer.isRunning()) {
            currentSong = null;
        }
        applyChanges();
    }

    /**
     * Dipanggil setiap Game baru dimulai (Start, main lagi, restart). Status sesi direset dan
     * tema eksplorasi diputar dari awal dengan tempo normal.
     */
    public synchronized void startSession() {
        bossThemeUnlocked = false;
        phaseTwoReached = false;
        sessionOver = false;
        paused = false;
        readyEffects.clear();
        wantedSong = Song.EXPLORATION;
        wantedTempo = NORMAL_TEMPO;
        // currentSong dikosongkan supaya applyChanges memutar ulang lagu dari awal walaupun lagunya sama.
        currentSong = null;
        applyChanges();
    }

    /**
     * Menerima event dari GameEventBus. Dipanggil thread game di dalam lock game, jadi method ini hanya
     * mencatat permintaan. Bunyinya dimainkan applyChanges di luar lock.
     */
    @Override
    public void onEvent(GameEvent event) {
        if (event == null) {
            return;
        }
        GameEventType type = event.getType();
        if (type == GameEventType.GAME_WON) {
            pendingJingle = Song.WIN_JINGLE;
        } else if (type == GameEventType.GAME_LOST) {
            pendingJingle = Song.LOSE_JINGLE;
        } else {
            pendingEffects.add(type);
        }
    }

    /**
     * Membaca kondisi game lalu menentukan lagu dan tempo yang seharusnya diputar (bagian 5.3).
     * Wajib dipanggil di dalam lock game. Tidak menyentuh sequencer.
     * Aturan:
     * - Tema boss mulai saat player hidup pertama kali masuk arena (Leviathan.ARENA_MIN sampai ARENA_MAX),
     *   atau saat boss masuk fase 2. Setelah itu tetap tema boss sampai sesi selesai.
     * - Fase 2 boss: tempo 1,1 kali. Sisa timer di bawah 60 detik: tempo dikali 1,25 lagi.
     * - Event WIN atau LOSE: jingle diputar dan musik tidak berubah lagi sampai sesi baru.
     */
    public synchronized void observe(Game game) {
        readyEffects.addAll(pendingEffects);
        pendingEffects.clear();
        if (pendingJingle != null) {
            wantedSong = pendingJingle;
            wantedTempo = NORMAL_TEMPO;
            pendingJingle = null;
            sessionOver = true;
        }
        if (game == null || sessionOver) {
            return;
        }
        if (!bossThemeUnlocked && isAnyPlayerInArena(game)) {
            bossThemeUnlocked = true;
            GameLogger.getInstance().info("Player masuk arena boss, musik ganti ke tema boss");
        }
        if (!phaseTwoReached && isBossInPhaseTwo(game)) {
            phaseTwoReached = true;
            bossThemeUnlocked = true;
        }
        float tempo = NORMAL_TEMPO;
        if (phaseTwoReached) {
            tempo = PHASE_TWO_TEMPO;
        }
        if (game.getTimer() < HURRY_TIME) {
            tempo = tempo * HURRY_TEMPO_FACTOR;
        }
        wantedSong = bossThemeUnlocked ? Song.BOSS : Song.EXPLORATION;
        wantedTempo = tempo;
    }

    /**
     * Menjalankan semua permintaan yang tercatat: membunyikan efek, mengganti lagu, atau mengubah tempo.
     * Dipanggil thread utama di luar lock game.
     */
    public synchronized void applyChanges() {
        if (!available) {
            readyEffects.clear();
            return;
        }
        for (GameEventType type : readyEffects) {
            playEffect(type);
        }
        readyEffects.clear();
        if (wantedSong == null || paused) {
            return;
        }
        if (wantedSong != currentSong) {
            playSong(wantedSong, wantedTempo);
        } else if (wantedTempo != currentTempo) {
            sequencer.setTempoFactor(wantedTempo);
            currentTempo = wantedTempo;
        }
    }

    /**
     * Menghentikan musik saat game di-pause. Sequencer menyimpan posisinya, jadi resume melanjutkan
     * dari posisi yang sama.
     */
    public synchronized void pause() {
        if (!available || paused) {
            return;
        }
        paused = true;
        sequencer.stop();
        GameLogger.getInstance().info("Musik dijeda di tick " + sequencer.getTickPosition());
    }

    /**
     * Melanjutkan musik dari posisi saat pause.
     */
    public synchronized void resume() {
        if (!available || !paused) {
            return;
        }
        paused = false;
        if (currentSong != null) {
            sequencer.start();
        }
    }

    /**
     * Menyalakan atau mematikan semua suara (tombol M). Semua channel synthesizer di-mute, jadi musik
     * tetap berjalan diam-diam dan langsung terdengar lagi saat unmute.
     */
    public synchronized void toggleMute() {
        muted = !muted;
        GameLogger.getInstance().info(muted ? "Suara dimatikan" : "Suara dinyalakan");
        // Kalau audio belum siap, status muted tetap tersimpan dan diterapkan thread audio-open nanti.
        applyMute();
    }

    /**
     * Menyamakan mute semua channel synthesizer dengan status muted. Tidak melakukan apa-apa kalau audio belum siap.
     */
    private void applyMute() {
        if (!available) {
            return;
        }
        MidiChannel[] channels = synthesizer.getChannels();
        for (MidiChannel channel : channels) {
            if (channel != null) {
                channel.setMute(muted);
            }
        }
    }

    public synchronized boolean isMuted() {
        return muted;
    }

    /**
     * Blip 2-not retro singkat saat navigasi menu, buka/tutup How to Play, atau geser huruf nama arcade.
     */
    public synchronized void playMenuSelect() {
        if (!available || muted) {
            return;
        }
        playNotes(PROGRAM_SQUARE_LEAD, "E5 A5", MENU_BLIP_MICROS, UI_EFFECT_VELOCITY);
    }

    /**
     * Arpeggio retro singkat penuh semangat saat memulai atau mengulang permainan.
     */
    public synchronized void playGameStart() {
        if (!available || muted) {
            return;
        }
        playNotes(PROGRAM_SQUARE_LEAD, "C5 E5 G5 C6", MENU_START_MICROS, EFFECT_VELOCITY);
    }

    /**
     * Buzz 2-not nada rendah saat tombol tidak valid atau fitur belum tersedia ditekan.
     */
    public synchronized void playMenuError() {
        if (!available || muted) {
            return;
        }
        playNotes(PROGRAM_SAW_LEAD, "F3 D3", MENU_ERROR_MICROS, UI_EFFECT_VELOCITY);
    }

    /**
     * Chime 2-not khas konsol retro saat pause (nada naik) dan resume (nada turun cerah).
     */
    public synchronized void playPauseToggle(boolean pausing) {
        if (!available || muted) {
            return;
        }
        String notes = pausing ? "G5 C6" : "E6 C6";
        playNotes(PROGRAM_SQUARE_LEAD, notes, PAUSE_CHIME_MICROS, UI_EFFECT_VELOCITY);
    }

    /**
     * Arpeggio sparkle nada tinggi saat toast achievement muncul.
     */
    public synchronized void playAchievementUnlock() {
        if (!available || muted) {
            return;
        }
        playNotes(PROGRAM_GLOCKENSPIEL, "G5 B5 D6 G6", ACHIEVEMENT_NOTE_MICROS, EFFECT_VELOCITY);
    }

    /**
     * Fanfare mini 3-not saat menyimpan nama high score arcade.
     */
    public synchronized void playNameConfirm() {
        if (!available || muted) {
            return;
        }
        playNotes(PROGRAM_GLOCKENSPIEL, "C5 G5 C6", NAME_CONFIRM_MICROS, EFFECT_VELOCITY);
    }

    /**
     * Bunyi koin retro 2-not cerah (B5 lalu E6) saat Konami Code diaktifkan atau dimatikan (B08).
     */
    public synchronized void playCoinSfx() {
        if (!available || muted) {
            return;
        }
        long now = synthesizer.getMicrosecondPosition();
        send(ShortMessage.PROGRAM_CHANGE, EFFECT_CHANNEL, PROGRAM_GLOCKENSPIEL, 0, now);
        int first = Song.noteNumber("B5");
        int second = Song.noteNumber("E6");
        send(ShortMessage.NOTE_ON, EFFECT_CHANNEL, first, EFFECT_VELOCITY, now);
        send(ShortMessage.NOTE_OFF, EFFECT_CHANNEL, first, 0, now + COIN_FIRST_MICROS);
        send(ShortMessage.NOTE_ON, EFFECT_CHANNEL, second, EFFECT_VELOCITY, now + COIN_FIRST_MICROS);
        send(ShortMessage.NOTE_OFF, EFFECT_CHANNEL, second, 0, now + COIN_FIRST_MICROS + COIN_SECOND_MICROS);
    }

    /**
     * Efek bunyi dramatis singkat saat Mode EXPLOSION diaktifkan atau dimatikan (B08).
     */
    public synchronized void playExplosionModeSfx() {
        if (!available || muted) {
            return;
        }
        long now = synthesizer.getMicrosecondPosition();
        playNotes(PROGRAM_SAW_LEAD, "C4 G4 C5 E5", EXPLOSION_MODE_NOTE_MICROS, EFFECT_VELOCITY);
        long boomTime = now + 3 * EXPLOSION_MODE_NOTE_MICROS;
        send(ShortMessage.NOTE_ON, Song.DRUM_CHANNEL, CRASH, EFFECT_VELOCITY, boomTime);
        send(ShortMessage.NOTE_OFF, Song.DRUM_CHANNEL, CRASH, 0, boomTime + EFFECT_NOTE_MICROS);
        send(ShortMessage.NOTE_ON, Song.DRUM_CHANNEL, Song.KICK, EFFECT_VELOCITY, boomTime);
        send(ShortMessage.NOTE_OFF, Song.DRUM_CHANNEL, Song.KICK, 0, boomTime + EFFECT_NOTE_MICROS);
    }

    /**
     * Memuat lagu ke sequencer lalu memutarnya dari awal. Tema diulang terus, jingle sekali saja.
     */
    private void playSong(Song song, float tempo) {
        try {
            sequencer.stop();
            sequencer.setSequence(song.toSequence());
            sequencer.setTickPosition(0);
            sequencer.setLoopCount(song.isLooping() ? Sequencer.LOOP_CONTINUOUSLY : 0);
            sequencer.setTempoFactor(tempo);
            sequencer.start();
            currentSong = song;
            currentTempo = tempo;
            GameLogger.getInstance().info("Memutar lagu " + song.getTitle() + " dengan tempo " + tempo);
        } catch (InvalidMidiDataException e) {
            GameLogger.getInstance().error("Lagu " + song.getTitle() + " gagal dibuat", e);
        }
    }

    /**
     * Membunyikan efek sesuai jenis event (bagian 5.4). Event tanpa efek diabaikan.
     */
    private void playEffect(GameEventType type) {
        switch (type) {
            case BOMB_PLACED:
                playNotes(PROGRAM_WOODBLOCK, "C5");
                break;
            case BOMB_EXPLODED:
                playDrumHit(CRASH, Song.KICK);
                break;
            case POWERUP_TAKEN:
                playNotes(PROGRAM_GLOCKENSPIEL, "C6 E6 G6");
                break;
            case PLAYER_DAMAGED:
                playNotes(PROGRAM_SAW_LEAD, "E4 C4");
                break;
            case ENEMY_KILLED:
                playNotes(PROGRAM_GLOCKENSPIEL, "G5 C6");
                break;
            case BOSS_KILLED:
                playNotes(PROGRAM_GLOCKENSPIEL, "C5 E5 G5 C6 E6");
                break;
            case GATE_TOGGLED:
                playNotes(PROGRAM_WOODBLOCK, "G4");
                break;
            default:
                break;
        }
    }

    /**
     * Membunyikan not pendek berurutan di channel efek. Pesan dikirim langsung ke synthesizer dengan
     * timestamp (mikrodetik), jadi not berikutnya dan note-off dijadwalkan synthesizer tanpa perlu menunggu.
     */
    private void playNotes(int program, String notes) {
        playNotes(program, notes, EFFECT_NOTE_MICROS, EFFECT_VELOCITY);
    }

    private void playNotes(int program, String notes, long noteMicros, int velocity) {
        String[] names = notes.split(" ");
        long now = synthesizer.getMicrosecondPosition();
        send(ShortMessage.PROGRAM_CHANGE, EFFECT_CHANNEL, program, 0, now);
        for (int i = 0; i < names.length; i++) {
            int note = Song.noteNumber(names[i]);
            long start = now + i * noteMicros;
            send(ShortMessage.NOTE_ON, EFFECT_CHANNEL, note, velocity, start);
            send(ShortMessage.NOTE_OFF, EFFECT_CHANNEL, note, 0, start + noteMicros);
        }
    }

    /**
     * Membunyikan beberapa drum bersamaan di channel drum.
     */
    private void playDrumHit(int... drumNotes) {
        long now = synthesizer.getMicrosecondPosition();
        for (int note : drumNotes) {
            send(ShortMessage.NOTE_ON, Song.DRUM_CHANNEL, note, EFFECT_VELOCITY, now);
            send(ShortMessage.NOTE_OFF, Song.DRUM_CHANNEL, note, 0, now + EFFECT_NOTE_MICROS);
        }
    }

    private void send(int command, int channel, int data1, int data2, long timeStamp) {
        try {
            effectReceiver.send(new ShortMessage(command, channel, data1, data2), timeStamp);
        } catch (InvalidMidiDataException e) {
            GameLogger.getInstance().error("Pesan MIDI efek tidak valid", e);
        }
    }

    /**
     * True kalau ada player hidup di dalam kotak arena boss.
     */
    private boolean isAnyPlayerInArena(Game game) {
        for (Player player : game.getPlayers()) {
            if (player.isAlive() && isInArena(player.getPosition())) {
                return true;
            }
        }
        return false;
    }

    private boolean isInArena(Position pos) {
        return pos != null
                && pos.getX() >= Leviathan.ARENA_MIN.getX()
                && pos.getX() <= Leviathan.ARENA_MAX.getX()
                && pos.getY() >= Leviathan.ARENA_MIN.getY()
                && pos.getY() <= Leviathan.ARENA_MAX.getY();
    }

    /**
     * True kalau boss masih ada dan sudah masuk fase 2.
     */
    private boolean isBossInPhaseTwo(Game game) {
        for (Enemy enemy : game.getEnemies()) {
            if (enemy instanceof BossEnemy) {
                BossEnemy boss = (BossEnemy) enemy;
                return boss.getCurrentPhase() >= BOSS_PHASE_TWO;
            }
        }
        return false;
    }
}
