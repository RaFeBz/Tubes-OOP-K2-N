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
 * - Method lain (applyChanges, pause, resume, toggleMute, playMenuMusic, startSession) hanya dipanggil thread utama
 *   (GameController) di luar lock game. Hanya method-method ini yang memulai atau menghentikan sequencer.
 * Kalau MIDI tidak tersedia, semua method tidak melakukan apa-apa dan game tetap jalan tanpa suara.
 */
public class AudioManager implements GameEventListener {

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
    // Lama satu not efek (mikrodetik). Not efek dibuat pendek dan cepat.
    public static final long EFFECT_NOTE_MICROS = 100_000;
    public static final int PROGRAM_WOODBLOCK = 115;
    public static final int PROGRAM_GLOCKENSPIEL = 9;
    public static final int PROGRAM_SAW_LEAD = Song.PROGRAM_SAW_LEAD;
    public static final int CRASH = 49;

    private Sequencer sequencer;
    private Synthesizer synthesizer;
    // Receiver synthesizer untuk efek bunyi yang dikirim langsung, di luar sequencer.
    private Receiver effectReceiver;
    private boolean available;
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
     * Membuka synthesizer dan sequencer bawaan Java, lalu menyambungkan sequencer ke synthesizer itu.
     * Sequencer diambil tanpa sambungan otomatis (getSequencer(false)), supaya musik dan efek bunyi
     * memakai synthesizer yang sama dan tombol mute cukup diatur di satu tempat.
     * Kalau perangkat MIDI tidak tersedia, kejadiannya dicatat ke log dan audio dimatikan.
     */
    public void open() {
        try {
            synthesizer = MidiSystem.getSynthesizer();
            synthesizer.open();
            sequencer = MidiSystem.getSequencer(false);
            sequencer.open();
            sequencer.getTransmitter().setReceiver(synthesizer.getReceiver());
            effectReceiver = synthesizer.getReceiver();
            available = true;
            GameLogger.getInstance().info("Audio MIDI siap");
        } catch (MidiUnavailableException e) {
            GameLogger.getInstance().error("MIDI tidak tersedia, game berjalan tanpa suara", e);
            close();
        }
    }

    /**
     * Menghentikan musik lalu menutup semua perangkat MIDI. Aman dipanggil lebih dari sekali.
     */
    public void close() {
        available = false;
        if (sequencer != null) {
            if (sequencer.isOpen()) {
                sequencer.stop();
            }
            sequencer.close();
            sequencer = null;
        }
        if (effectReceiver != null) {
            effectReceiver.close();
            effectReceiver = null;
        }
        if (synthesizer != null) {
            synthesizer.close();
            synthesizer = null;
        }
    }

    /**
     * Musik menu utama: tema eksplorasi dengan tempo 0,85 kali. Kalau sequencer sedang berhenti
     * (misalnya kembali ke menu dari pause, atau setelah jingle selesai), lagu diputar ulang dari awal.
     */
    public void playMenuMusic() {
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
    public void startSession() {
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
    public void observe(Game game) {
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
    public void applyChanges() {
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
    public void pause() {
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
    public void resume() {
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
    public void toggleMute() {
        muted = !muted;
        if (!available) {
            return;
        }
        MidiChannel[] channels = synthesizer.getChannels();
        for (MidiChannel channel : channels) {
            if (channel != null) {
                channel.setMute(muted);
            }
        }
        GameLogger.getInstance().info(muted ? "Suara dimatikan" : "Suara dinyalakan");
    }

    public boolean isMuted() {
        return muted;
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
        String[] names = notes.split(" ");
        long now = synthesizer.getMicrosecondPosition();
        send(ShortMessage.PROGRAM_CHANGE, EFFECT_CHANNEL, program, 0, now);
        for (int i = 0; i < names.length; i++) {
            int note = Song.noteNumber(names[i]);
            long start = now + i * EFFECT_NOTE_MICROS;
            send(ShortMessage.NOTE_ON, EFFECT_CHANNEL, note, EFFECT_VELOCITY, start);
            send(ShortMessage.NOTE_OFF, EFFECT_CHANNEL, note, 0, start + EFFECT_NOTE_MICROS);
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
