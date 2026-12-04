package nangorblast.audio;

import java.util.ArrayList;
import java.util.List;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiChannel;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Sequencer;
import javax.sound.midi.Synthesizer;

import nangorblast.core.Direction;
import nangorblast.core.Game;
import nangorblast.core.GameLogger;
import nangorblast.core.Position;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.AnglerSmash;
import nangorblast.enemy.boss.AttackPattern;
import nangorblast.enemy.boss.BossAttackState;
import nangorblast.enemy.boss.BossEnemy;
import nangorblast.enemy.boss.BubbleAttack;
import nangorblast.enemy.boss.Leviathan;
import nangorblast.enemy.boss.TailSplash;
import nangorblast.enemy.boss.Tsunami;
import nangorblast.entity.Player;
import nangorblast.event.GameEvent;
import nangorblast.event.GameEventListener;
import nangorblast.event.GameEventType;
import nangorblast.map.GameMap;

/**
 * Musik latar dinamis lewat javax.sound.midi dan efek bunyi retro berlatensi rendah lewat RetroSfx (B06).
 *
 * Pembagian thread supaya tidak ada masalah lock:
 * - onEvent (thread game) dan observe (thread utama) dipanggil di dalam lock game. Keduanya hanya mencatat
 *   permintaan ke atribut, tidak pernah menyentuh sequencer, synthesizer, atau Clip SFX.
 *   pendingEffects dan pendingJingle ditulis onEvent dan dibaca observe, dua-duanya di dalam lock game,
 *   jadi sudah aman tanpa lock tambahan.
 * - Method lain (applyChanges, pause, resume, toggleMute, playMenuMusic, startSession) dipanggil thread utama
 *   (GameController) di luar lock game. Hanya method-method ini yang memutar musik atau SFX.
 * - Thread audio-open (openInBackground) membuka RetroSfx dan perangkat MIDI di latar belakang, lalu
 *   memasangnya di dalam synchronized (this). Lock game dan lock AudioManager hanya bersarang satu arah
 *   (game lalu audio, lewat observe), dan thread audio-open tidak pernah mengambil lock game, jadi bebas deadlock.
 * Kalau perangkat audio tidak tersedia, game tetap berjalan tanpa suara.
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
    // MIDI Control Change 7 mengatur volume tiap channel untuk fade-out/fade-in saat ganti mode remix.
    public static final int CHANNEL_VOLUME_CC = 7;
    public static final int MAX_CHANNEL_VOLUME = 127;
    public static final long MODE_FADE_OUT_NANOS = 200_000_000L;
    public static final long MODE_FADE_IN_NANOS = 200_000_000L;

    private enum TransitionPhase {
        NONE,
        FADING_OUT,
        FADING_IN
    }

    private Sequencer sequencer;
    private Synthesizer synthesizer;
    // Pemutar SFX PCM berlatensi rendah (javax.sound.sampled) supaya bunyi langsung keluar tanpa jeda MIDI.
    private RetroSfx sfx;
    // available, closed, sfx, dan atribut MIDI dibaca dan ditulis thread utama dan audio-open,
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
    // Mode aransemen BGM aktif (NORMAL, RETRO, EXPLOSION) dan state transisi fade CC 7.
    private Song.MusicMode musicMode;
    private TransitionPhase transitionPhase;
    private long transitionStartNanos;
    private int lastAppliedVolume;
    // Efek yang sudah dipindahkan observe dan siap dibunyikan applyChanges. Hanya dipakai thread utama.
    private final List<GameEventType> readyEffects;
    private final List<RetroSfx.Sound> readyBossSfx;

    // Ditulis onEvent (thread game) dan dibaca observe. Keduanya selalu di dalam lock game.
    private final List<GameEventType> pendingEffects;
    private Song pendingJingle;

    // Status satu sesi permainan. Hanya dipakai thread utama.
    private boolean bossThemeUnlocked;
    private boolean phaseTwoReached;
    private boolean sessionOver;
    private BossAttackState lastBossAttackState;

    public AudioManager() {
        this.available = false;
        this.closed = false;
        this.muted = false;
        this.paused = false;
        this.sfx = null;
        this.currentSong = null;
        this.currentTempo = NORMAL_TEMPO;
        this.wantedSong = null;
        this.wantedTempo = NORMAL_TEMPO;
        this.musicMode = Song.MusicMode.NORMAL;
        this.transitionPhase = TransitionPhase.NONE;
        this.transitionStartNanos = 0L;
        this.lastAppliedVolume = MAX_CHANNEL_VOLUME;
        this.readyEffects = new ArrayList<>();
        this.readyBossSfx = new ArrayList<>();
        this.pendingEffects = new ArrayList<>();
        this.pendingJingle = null;
        this.lastBossAttackState = null;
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
     * Isi thread audio-open. RetroSfx disiapkan lebih dulu agar SFX segera aktif, lalu perangkat MIDI
     * dibuka ke variabel lokal di luar lock sebelum dipasang di dalam synchronized (this).
     * Kalau close() sudah dipanggil selama pemuatan, perangkat yang baru dibuka langsung ditutup agar tidak bocor.
     */
    private class OpenTask implements Runnable {

        @Override
        public void run() {
            RetroSfx newSfx = new RetroSfx();
            newSfx.open();
            synchronized (AudioManager.this) {
                if (closed) {
                    newSfx.close();
                    return;
                }
                if (newSfx.isAvailable()) {
                    sfx = newSfx;
                    GameLogger.getInstance().info("Audio SFX retro siap");
                }
            }

            Synthesizer newSynthesizer = null;
            Sequencer newSequencer = null;
            try {
                newSynthesizer = MidiSystem.getSynthesizer();
                newSynthesizer.open();
                newSequencer = MidiSystem.getSequencer(false);
                newSequencer.open();
                newSequencer.getTransmitter().setReceiver(newSynthesizer.getReceiver());
            } catch (MidiUnavailableException e) {
                GameLogger.getInstance().error("MIDI tidak tersedia, BGM dinonaktifkan", e);
                closeDevices(newSequencer, newSynthesizer);
                return;
            }
            synchronized (AudioManager.this) {
                if (closed) {
                    closeDevices(newSequencer, newSynthesizer);
                    return;
                }
                synthesizer = newSynthesizer;
                sequencer = newSequencer;
                available = true;
                lastAppliedVolume = -1;
                setChannelVolumes(MAX_CHANNEL_VOLUME);
                applyMute();
                applyChanges();
                GameLogger.getInstance().info("Audio MIDI siap");
            }
        }
    }

    /**
     * Menghentikan musik lalu menutup semua perangkat MIDI dan Clip SFX. Aman dipanggil lebih dari sekali.
     * Flag closed memberi tahu thread audio-open yang mungkin masih memuat perangkat supaya tidak memasang hasilnya.
     */
    public synchronized void close() {
        closed = true;
        available = false;
        if (sfx != null) {
            sfx.close();
            sfx = null;
        }
        closeDevices(sequencer, synthesizer);
        sequencer = null;
        synthesizer = null;
    }

    /**
     * Menutup perangkat MIDI yang tidak null.
     */
    private static void closeDevices(Sequencer seq, Synthesizer synth) {
        if (seq != null) {
            if (seq.isOpen()) {
                seq.stop();
            }
            seq.close();
        }
        if (synth != null) {
            synth.close();
        }
    }

    /**
     * Mengubah mode aransemen BGM (NORMAL, RETRO 8-bit, atau EXPLOSION Power-Rock) dengan transisi
     * fade-out cepat lalu fade-in singkat lewat MIDI CC 7 tanpa memblokir thread atau memakai Thread.sleep.
     */
    public synchronized void setMusicMode(Song.MusicMode mode) {
        Song.MusicMode nextMode = (mode != null) ? mode : Song.MusicMode.NORMAL;
        if (nextMode == this.musicMode) {
            return;
        }
        this.musicMode = nextMode;
        if (wantedSong != Song.WIN_JINGLE && wantedSong != Song.LOSE_JINGLE
                && wantedSong != Song.MAP_MAKER && wantedSong != null) {
            wantedSong = (!sessionOver && bossThemeUnlocked)
                    ? Song.forBoss(musicMode)
                    : Song.forExploration(musicMode);
        }
        if (available && !paused && currentSong != null && sequencer.isRunning()
                && wantedSong != null && wantedSong != currentSong) {
            transitionPhase = TransitionPhase.FADING_OUT;
            transitionStartNanos = System.nanoTime();
        } else {
            transitionPhase = TransitionPhase.NONE;
            setChannelVolumes(MAX_CHANNEL_VOLUME);
        }
        applyChanges();
    }

    public synchronized Song.MusicMode getMusicMode() {
        return musicMode;
    }

    public synchronized boolean isTransitioning() {
        return transitionPhase != TransitionPhase.NONE;
    }

    /**
     * Musik menu utama: tema eksplorasi sesuai mode aktif dengan tempo 0,85 kali. Kalau sequencer sedang berhenti
     * (misalnya kembali ke menu dari pause, atau setelah jingle selesai), lagu diputar ulang dari awal.
     * Jika baru keluar dari Map Maker, transisi fade CC 7 dijalankan secara mulus.
     */
    public synchronized void playMenuMusic() {
        sessionOver = true;
        paused = false;
        lastBossAttackState = null;
        readyBossSfx.clear();
        wantedSong = Song.forExploration(musicMode);
        wantedTempo = MENU_TEMPO;
        if (available && !sequencer.isRunning()) {
            currentSong = null;
            transitionPhase = TransitionPhase.NONE;
            setChannelVolumes(MAX_CHANNEL_VOLUME);
        } else if (available && currentSong == Song.MAP_MAKER && wantedSong != currentSong) {
            transitionPhase = TransitionPhase.FADING_OUT;
            transitionStartNanos = System.nanoTime();
        }
        applyChanges();
    }

    /**
     * Musik santai khusus Map Maker ("Studio Nangor", tempo 1,0 kali).
     * Menghormati status mute dan langsung mengganti lagu karena Map Maker menunggu input editor.
     */
    public synchronized void playMapMakerMusic() {
        sessionOver = true;
        paused = false;
        lastBossAttackState = null;
        readyBossSfx.clear();
        wantedSong = Song.MAP_MAKER;
        wantedTempo = NORMAL_TEMPO;
        transitionPhase = TransitionPhase.NONE;
        setChannelVolumes(MAX_CHANNEL_VOLUME);
        if (available && !sequencer.isRunning()) {
            currentSong = null;
        }
        applyChanges();
    }

    /**
     * Dipanggil setiap Game baru dimulai (Start, main lagi, restart). Status sesi direset dan
     * tema eksplorasi sesuai mode aktif diputar dari awal dengan tempo normal.
     */
    public synchronized void startSession() {
        bossThemeUnlocked = false;
        phaseTwoReached = false;
        sessionOver = false;
        paused = false;
        lastBossAttackState = null;
        readyEffects.clear();
        readyBossSfx.clear();
        transitionPhase = TransitionPhase.NONE;
        setChannelVolumes(MAX_CHANNEL_VOLUME);
        wantedSong = Song.forExploration(musicMode);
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
        observeBossAttack(game);
        float tempo = NORMAL_TEMPO;
        if (phaseTwoReached) {
            tempo = PHASE_TWO_TEMPO;
        }
        if (game.getTimer() < HURRY_TIME) {
            tempo = tempo * HURRY_TEMPO_FACTOR;
        }
        wantedSong = bossThemeUnlocked ? Song.forBoss(musicMode) : Song.forExploration(musicMode);
        wantedTempo = tempo;
    }

    /**
     * Menjalankan semua permintaan yang tercatat: membunyikan SFX retro, memproses transisi fade CC 7,
     * mengganti lagu, atau mengubah tempo. Dipanggil thread utama di luar lock game.
     */
    public synchronized void applyChanges() {
        for (GameEventType type : readyEffects) {
            playEffect(type);
        }
        readyEffects.clear();
        for (RetroSfx.Sound sound : readyBossSfx) {
            playSfx(sound);
        }
        readyBossSfx.clear();
        if (!available || wantedSong == null || paused) {
            return;
        }
        if (processModeTransition()) {
            return;
        }
        if (lastAppliedVolume != MAX_CHANNEL_VOLUME) {
            setChannelVolumes(MAX_CHANNEL_VOLUME);
        }
        if (wantedSong != currentSong) {
            playSong(wantedSong, wantedTempo);
        } else if (wantedTempo != currentTempo) {
            sequencer.setTempoFactor(wantedTempo);
            currentTempo = wantedTempo;
        }
    }

    /**
     * Memproses fase FADING_OUT dan FADING_IN dengan timestamp System.nanoTime().
     * Mengembalikan true jika transisi masih berlangsung di siklus ini.
     */
    private boolean processModeTransition() {
        if (transitionPhase == TransitionPhase.NONE) {
            return false;
        }
        long now = System.nanoTime();
        long elapsed = Math.max(0L, now - transitionStartNanos);
        if (transitionPhase == TransitionPhase.FADING_OUT) {
            if (elapsed < MODE_FADE_OUT_NANOS) {
                double ratio = 1.0 - (elapsed / (double) MODE_FADE_OUT_NANOS);
                setChannelVolumes((int) Math.round(MAX_CHANNEL_VOLUME * ratio));
                return true;
            }
            setChannelVolumes(0);
            playSong(wantedSong, wantedTempo);
            transitionPhase = TransitionPhase.FADING_IN;
            transitionStartNanos = now;
            return true;
        }
        if (wantedSong != currentSong) {
            setChannelVolumes(0);
            playSong(wantedSong, wantedTempo);
            transitionStartNanos = now;
            return true;
        }
        if (wantedTempo != currentTempo) {
            sequencer.setTempoFactor(wantedTempo);
            currentTempo = wantedTempo;
        }
        if (elapsed < MODE_FADE_IN_NANOS) {
            double ratio = elapsed / (double) MODE_FADE_IN_NANOS;
            setChannelVolumes((int) Math.round(MAX_CHANNEL_VOLUME * ratio));
            return true;
        }
        setChannelVolumes(MAX_CHANNEL_VOLUME);
        transitionPhase = TransitionPhase.NONE;
        return false;
    }

    /**
     * Mengatur volume MIDI CC 7 (0..127) pada seluruh channel synthesizer.
     */
    private void setChannelVolumes(int volume) {
        int clamped = Math.max(0, Math.min(MAX_CHANNEL_VOLUME, volume));
        if (!available || synthesizer == null || clamped == lastAppliedVolume) {
            return;
        }
        MidiChannel[] channels = synthesizer.getChannels();
        for (MidiChannel channel : channels) {
            if (channel != null) {
                channel.controlChange(CHANNEL_VOLUME_CC, clamped);
            }
        }
        lastAppliedVolume = clamped;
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
        if (transitionPhase != TransitionPhase.NONE) {
            transitionStartNanos = System.nanoTime();
        }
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
        if (muted && sfx != null) {
            sfx.stopAll();
        }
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
        playSfx(RetroSfx.Sound.MENU_SELECT);
    }

    /**
     * Arpeggio retro singkat penuh semangat saat memulai atau mengulang permainan.
     */
    public synchronized void playGameStart() {
        playSfx(RetroSfx.Sound.GAME_START);
    }

    /**
     * Buzz 2-not nada rendah saat tombol tidak valid atau fitur belum tersedia ditekan.
     */
    public synchronized void playMenuError() {
        playSfx(RetroSfx.Sound.MENU_ERROR);
    }

    /**
     * Chime 2-not khas konsol retro saat pause (nada naik) dan resume (nada turun cerah).
     */
    public synchronized void playPauseToggle(boolean pausing) {
        playSfx(pausing ? RetroSfx.Sound.PAUSE_ON : RetroSfx.Sound.PAUSE_OFF);
    }

    /**
     * Arpeggio sparkle nada tinggi saat toast achievement muncul.
     */
    public synchronized void playAchievementUnlock() {
        playSfx(RetroSfx.Sound.ACHIEVEMENT);
    }

    /**
     * Fanfare mini 3-not saat menyimpan nama high score arcade.
     */
    public synchronized void playNameConfirm() {
        playSfx(RetroSfx.Sound.NAME_CONFIRM);
    }

    /**
     * Blip singkat dan renyah saat angka rincian skor naik di layar hasil.
     */
    public synchronized void playScoreTick() {
        playSfx(RetroSfx.Sound.SCORE_TICK);
    }

    /**
     * Bunyi bantingan thud dan akor fanfare singkat saat stempel Rank mendarat di layar hasil.
     */
    public synchronized void playRankStamp() {
        playSfx(RetroSfx.Sound.RANK_STAMP);
    }

    /**
     * Bunyi koin retro 2-not cerah (B5 lalu E6) saat Konami Code diaktifkan atau dimatikan (B08).
     */
    public synchronized void playCoinSfx() {
        playSfx(RetroSfx.Sound.COIN);
    }

    /**
     * Efek bunyi dramatis singkat saat Mode EXPLOSION diaktifkan atau dimatikan (B08).
     */
    public synchronized void playExplosionModeSfx() {
        playSfx(RetroSfx.Sound.EXPLOSION_MODE);
    }

    private void playSfx(RetroSfx.Sound sound) {
        if (!muted && sfx != null) {
            sfx.play(sound);
        }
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
                playSfx(RetroSfx.Sound.BOMB_PLACED);
                break;
            case BOMB_EXPLODED:
                playSfx(RetroSfx.Sound.BOMB_EXPLODED);
                break;
            case POWERUP_TAKEN:
                playSfx(RetroSfx.Sound.POWERUP_TAKEN);
                break;
            case PLAYER_DAMAGED:
                playSfx(RetroSfx.Sound.PLAYER_DAMAGED);
                break;
            case ENEMY_KILLED:
                playSfx(RetroSfx.Sound.ENEMY_KILLED);
                break;
            case BOSS_KILLED:
                playSfx(RetroSfx.Sound.BOSS_KILLED);
                break;
            case GATE_TOGGLED:
                playSfx(RetroSfx.Sound.GATE_TOGGLED);
                break;
            default:
                break;
        }
    }

    /**
     * Mencatat transisi state serangan Leviathan saat observe (di dalam lock) supaya applyChanges
     * membunyikan SFX warning atau SFX pola serangan yang tepat di luar lock.
     */
    private void observeBossAttack(Game game) {
        BossEnemy boss = findActiveBoss(game);
        if (boss == null) {
            lastBossAttackState = null;
            return;
        }
        BossAttackState current = boss.getAttackState();
        if (current == BossAttackState.WARNING && lastBossAttackState != BossAttackState.WARNING) {
            readyBossSfx.add(RetroSfx.Sound.BOSS_WARNING);
        } else if (current == BossAttackState.ACTIVE && lastBossAttackState != BossAttackState.ACTIVE) {
            RetroSfx.Sound attackSfx = resolveBossAttackSfx(boss, game);
            if (attackSfx != null) {
                readyBossSfx.add(attackSfx);
            }
        }
        lastBossAttackState = current;
    }

    private RetroSfx.Sound resolveBossAttackSfx(BossEnemy boss, Game game) {
        AttackPattern active = inferActivePattern(boss, game);
        if (active instanceof Tsunami) {
            return RetroSfx.Sound.BOSS_TSUNAMI;
        }
        if (active instanceof TailSplash) {
            return RetroSfx.Sound.BOSS_TAIL_SPLASH;
        }
        if (active instanceof AnglerSmash) {
            return RetroSfx.Sound.BOSS_ANGLER_SMASH;
        }
        if (active instanceof BubbleAttack) {
            return RetroSfx.Sound.BOSS_BUBBLE;
        }
        return null;
    }

    /**
     * Menentukan pola serangan boss yang sedang aktif tanpa mengubah BossEnemy, berdasarkan
     * lockedTiles dan proyektil BubbleAttack yang sudah tersedia publik.
     */
    private AttackPattern inferActivePattern(BossEnemy boss, Game game) {
        List<AttackPattern> patterns = boss.getPatterns();
        if (patterns == null || patterns.isEmpty()) {
            return null;
        }
        GameMap map = game.getCurrentMap();
        List<Position> locked = boss.getLockedTiles();
        if (map != null && isTsunamiTiles(locked, map.getWidth(), map.getHeight())) {
            return findPattern(patterns, Tsunami.class);
        }
        if (map != null && isTailSplashTiles(boss.getPosition(), locked, map.getWidth(), map.getHeight())) {
            return findPattern(patterns, TailSplash.class);
        }
        if (hasActiveBubbles(patterns)) {
            return findPattern(patterns, BubbleAttack.class);
        }
        if (map != null && matchesAnglerSmash(boss, locked, game, map)) {
            return findPattern(patterns, AnglerSmash.class);
        }
        return findPattern(patterns, BubbleAttack.class);
    }

    private static AttackPattern findPattern(List<AttackPattern> patterns, Class<?> type) {
        for (AttackPattern pattern : patterns) {
            if (type.isInstance(pattern)) {
                return pattern;
            }
        }
        return null;
    }

    private static boolean hasActiveBubbles(List<AttackPattern> patterns) {
        for (AttackPattern pattern : patterns) {
            if (pattern instanceof BubbleAttack && !((BubbleAttack) pattern).getProjectiles().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTsunamiTiles(List<Position> tiles, int width, int height) {
        if (tiles == null || tiles.isEmpty() || width <= 0 || height <= 0) {
            return false;
        }
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Position p : tiles) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }
        boolean fullRows = minX == 0 && maxX == width - 1
                && (maxY - minY) <= 1
                && tiles.size() == (maxY - minY + 1) * width;
        boolean fullCols = minY == 0 && maxY == height - 1
                && (maxX - minX) <= 1
                && tiles.size() == (maxX - minX + 1) * height;
        return fullRows || fullCols;
    }

    private static boolean isTailSplashTiles(Position bossPos, List<Position> tiles, int width, int height) {
        if (bossPos == null || tiles == null || tiles.isEmpty()) {
            return false;
        }
        int expected = 0;
        for (int dy = -TailSplash.RADIUS; dy <= TailSplash.RADIUS; dy++) {
            for (int dx = -TailSplash.RADIUS; dx <= TailSplash.RADIUS; dx++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                int nx = bossPos.getX() + dx;
                int ny = bossPos.getY() + dy;
                if (nx >= 0 && ny >= 0 && nx < width && ny < height) {
                    expected++;
                    if (!tiles.contains(new Position(nx, ny))) {
                        return false;
                    }
                }
            }
        }
        return expected > 0 && tiles.size() == expected;
    }

    private static boolean matchesAnglerSmash(BossEnemy boss, List<Position> locked, Game game, GameMap map) {
        if (locked == null || boss.getPosition() == null || boss.getDirection() == null) {
            return false;
        }
        int range = boss.getCurrentPhase() >= BOSS_PHASE_TWO
                ? AnglerSmash.PHASE_2_LENGTH
                : AnglerSmash.LENGTH;
        Position current = boss.getPosition();
        Direction dir = boss.getDirection();
        List<Position> expected = new ArrayList<>();
        for (int i = 0; i < range; i++) {
            Position next = current.move(dir);
            if (!map.isInside(next) || !map.isWalkable(next) || game.getBlockAt(next) != null) {
                break;
            }
            expected.add(next);
            current = next;
        }
        return locked.equals(expected);
    }

    private static BossEnemy findActiveBoss(Game game) {
        for (Enemy enemy : game.getEnemies()) {
            if (enemy instanceof BossEnemy && enemy.isActive()) {
                return (BossEnemy) enemy;
            }
        }
        return null;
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
