package nangorblast.audio;

import java.util.EnumMap;
import java.util.Map;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;

import nangorblast.core.GameLogger;

/**
 * Generator dan pemutar efek bunyi retro 16-bit berbasis javax.sound.sampled (PCM 16-bit 22050 Hz).
 * Semua bunyi disintesis secara prosedural saat startup ke pool Clip di memori supaya pemutaran berlangsung
 * instan tanpa latensi synthesizer MIDI dan tanpa file audio eksternal.
 */
public class RetroSfx {

    public static final float SAMPLE_RATE = 22050.0f;
    public static final int SAMPLE_BITS = 16;
    public static final int CHANNELS = 1;
    public static final int MAX_AMPLITUDE = 32767;
    private static final double TWO_PI = 2.0 * Math.PI;
    private static final double CLICK_FADE_SECONDS = 0.004;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, SAMPLE_BITS, CHANNELS, true, false);

    /**
     * Daftar efek bunyi game beserta jumlah salinan Clip di pool agar bunyi berulang tidak saling memotong.
     */
    public enum Sound {
        MENU_SELECT(2),
        GAME_START(1),
        MENU_ERROR(1),
        PAUSE_ON(1),
        PAUSE_OFF(1),
        ACHIEVEMENT(1),
        NAME_CONFIRM(1),
        SCORE_TICK(3),
        RANK_STAMP(1),
        COIN(1),
        EXPLOSION_MODE(1),
        BOMB_PLACED(3),
        BOMB_EXPLODED(3),
        POWERUP_TAKEN(2),
        PLAYER_DAMAGED(1),
        ENEMY_KILLED(2),
        BOSS_KILLED(1),
        GATE_TOGGLED(2),
        BOSS_WARNING(1),
        BOSS_TSUNAMI(1),
        BOSS_TAIL_SPLASH(1),
        BOSS_ANGLER_SMASH(1),
        BOSS_BUBBLE(1);

        private final int poolSize;

        Sound(int poolSize) {
            this.poolSize = poolSize;
        }

        public int getPoolSize() {
            return poolSize;
        }
    }

    private enum Wave {
        SQUARE,
        TRIANGLE,
        SINE
    }

    private final Map<Sound, Clip[]> clipPools;
    private final Map<Sound, Integer> nextIndices;
    private boolean available;
    private int noiseSeed;

    public RetroSfx() {
        this.clipPools = new EnumMap<>(Sound.class);
        this.nextIndices = new EnumMap<>(Sound.class);
        this.available = false;
        this.noiseSeed = 0x5A17C3;
    }

    /**
     * Mensintesis semua efek bunyi ke Clip dan membukanya di perangkat audio.
     * Dipanggil di thread audio-open agar pembukaan jendela tidak menunggu.
     * Kalau perangkat audio tidak tersedia, error dicatat ke log dan game tetap berjalan tanpa SFX.
     */
    public synchronized void open() {
        if (available) {
            return;
        }
        int loadedCount = 0;
        for (Sound sound : Sound.values()) {
            byte[] pcm = synthesize(sound);
            Clip[] pool = openPool(sound, pcm);
            if (pool != null && pool.length > 0) {
                clipPools.put(sound, pool);
                nextIndices.put(sound, 0);
                loadedCount++;
            } else if (loadedCount == 0) {
                // Baris audio sama sekali tidak bisa dibuka di lingkungan ini; hentikan percobaan sisanya.
                closePools();
                return;
            }
        }
        available = loadedCount > 0;
    }

    /**
     * Memutar satu efek bunyi secara instan dari pool Clip. Mengutamakan Clip yang sedang diam supaya
     * bunyi yang berdekatan (seperti ledakan berantai) terdengar bertumpuk alami.
     */
    public synchronized void play(Sound sound) {
        if (!available || sound == null) {
            return;
        }
        Clip[] pool = clipPools.get(sound);
        if (pool == null || pool.length == 0) {
            return;
        }
        Clip chosen = null;
        for (Clip clip : pool) {
            if (!clip.isRunning()) {
                chosen = clip;
                break;
            }
        }
        if (chosen == null) {
            int idx = nextIndices.get(sound);
            chosen = pool[idx];
            nextIndices.put(sound, (idx + 1) % pool.length);
            chosen.stop();
        }
        chosen.setFramePosition(0);
        chosen.start();
    }

    /**
     * Menghentikan semua efek yang sedang berbunyi (misalnya saat pemain menekan mute).
     */
    public synchronized void stopAll() {
        for (Clip[] pool : clipPools.values()) {
            for (Clip clip : pool) {
                if (clip != null && clip.isRunning()) {
                    clip.stop();
                }
            }
        }
    }

    /**
     * Menutup semua Clip dan melepas resource audio. Aman dipanggil lebih dari sekali.
     */
    public synchronized void close() {
        available = false;
        closePools();
    }

    public synchronized boolean isAvailable() {
        return available;
    }

    private Clip[] openPool(Sound sound, byte[] pcm) {
        int requested = sound.getPoolSize();
        Clip[] temp = new Clip[requested];
        int opened = 0;
        for (int i = 0; i < requested; i++) {
            Clip clip = null;
            try {
                clip = AudioSystem.getClip();
                clip.open(FORMAT, pcm, 0, pcm.length);
                temp[opened++] = clip;
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
                if (clip != null) {
                    clip.close();
                }
                if (opened == 0) {
                    GameLogger.getInstance().error("Audio line tidak tersedia untuk SFX " + sound, e);
                    return null;
                }
                // Mixer sudah mencapai batas line; cukup pakai salinan Clip yang berhasil dibuka.
                break;
            }
        }
        Clip[] result = new Clip[opened];
        System.arraycopy(temp, 0, result, 0, opened);
        return result;
    }

    private void closePools() {
        for (Clip[] pool : clipPools.values()) {
            for (Clip clip : pool) {
                if (clip != null) {
                    if (clip.isRunning()) {
                        clip.stop();
                    }
                    clip.close();
                }
            }
        }
        clipPools.clear();
        nextIndices.clear();
    }

    private byte[] synthesize(Sound sound) {
        switch (sound) {
            case MENU_SELECT:
                return synthArpeggio(new int[] {76, 81}, 0.055, Wave.SQUARE, 0.25, 0.42);
            case GAME_START:
                return synthArpeggio(new int[] {72, 76, 79, 84}, 0.072, Wave.SQUARE, 0.35, 0.48);
            case MENU_ERROR:
                return synthArpeggio(new int[] {53, 50}, 0.085, Wave.SQUARE, 0.20, 0.44);
            case PAUSE_ON:
                return synthArpeggio(new int[] {79, 84}, 0.068, Wave.SQUARE, 0.50, 0.44);
            case PAUSE_OFF:
                return synthArpeggio(new int[] {88, 84}, 0.068, Wave.SQUARE, 0.50, 0.44);
            case ACHIEVEMENT:
                return synthSparkle(new int[] {79, 83, 86, 91}, 0.075, 0.48);
            case NAME_CONFIRM:
                return synthSparkle(new int[] {72, 79, 84}, 0.090, 0.48);
            case SCORE_TICK:
                return synthScoreTick();
            case RANK_STAMP:
                return synthRankStamp();
            case COIN:
                return synthCoin();
            case EXPLOSION_MODE:
                return synthExplosionMode();
            case BOMB_PLACED:
                return synthBombPlaced();
            case BOMB_EXPLODED:
                return synthBombExploded();
            case POWERUP_TAKEN:
                return synthSparkle(new int[] {84, 88, 91}, 0.062, 0.48);
            case PLAYER_DAMAGED:
                return synthPlayerDamaged();
            case ENEMY_KILLED:
                return synthEnemyKilled();
            case BOSS_KILLED:
                return synthBossKilled();
            case GATE_TOGGLED:
                return synthGateToggled();
            case BOSS_WARNING:
                return synthBossWarning();
            case BOSS_TSUNAMI:
                return synthBossTsunami();
            case BOSS_TAIL_SPLASH:
                return synthBossTailSplash();
            case BOSS_ANGLER_SMASH:
                return synthBossAnglerSmash();
            case BOSS_BUBBLE:
                return synthBossBubble();
            default:
                return toPcm(new double[1]);
        }
    }

    private byte[] synthArpeggio(int[] midiNotes, double stepSeconds, Wave wave, double duty, double gain) {
        int stepSamples = samplesFor(stepSeconds);
        int tailSamples = samplesFor(stepSeconds * 0.5);
        double[] buffer = new double[midiNotes.length * stepSamples + tailSamples];
        for (int i = 0; i < midiNotes.length; i++) {
            int start = i * stepSamples;
            int length = (i == midiNotes.length - 1) ? stepSamples + tailSamples : stepSamples;
            double freq = midiToFreq(midiNotes[i]);
            addTone(buffer, start, length, freq, freq, wave, duty, gain);
        }
        return toPcm(buffer);
    }

    private byte[] synthSparkle(int[] midiNotes, double stepSeconds, double gain) {
        int stepSamples = samplesFor(stepSeconds);
        int sustain = samplesFor(stepSeconds * 1.4);
        double[] buffer = new double[midiNotes.length * stepSamples + sustain];
        for (int i = 0; i < midiNotes.length; i++) {
            int start = i * stepSamples;
            int length = (i == midiNotes.length - 1) ? stepSamples + sustain : stepSamples + stepSamples / 2;
            double freq = midiToFreq(midiNotes[i]);
            addTone(buffer, start, length, freq, freq, Wave.SINE, 0.5, gain * 0.72);
            addTone(buffer, start, length / 2, freq * 2.0, freq * 2.0, Wave.TRIANGLE, 0.5, gain * 0.28);
        }
        return toPcm(buffer);
    }

    private byte[] synthCoin() {
        int first = samplesFor(0.068);
        int second = samplesFor(0.220);
        double[] buffer = new double[first + second];
        double b5 = midiToFreq(83);
        double e6 = midiToFreq(88);
        addTone(buffer, 0, first, b5, b5, Wave.SQUARE, 0.25, 0.42);
        addTone(buffer, first, second, e6, e6, Wave.SQUARE, 0.25, 0.42);
        addTone(buffer, first, second, e6, e6, Wave.SINE, 0.5, 0.22);
        return toPcm(buffer);
    }

    /**
     * Blip singkat dan renyah (38 ms) saat angka skor layar hasil sedang naik (count-up).
     */
    private byte[] synthScoreTick() {
        int total = samplesFor(0.038);
        double[] buffer = new double[total];
        addTone(buffer, 0, total, midiToFreq(84), midiToFreq(88), Wave.SQUARE, 0.25, 0.26);
        addTone(buffer, 0, total / 2, midiToFreq(91), midiToFreq(91), Wave.SINE, 0.5, 0.12);
        return toPcm(buffer);
    }

    /**
     * Bantingan thud tegas diikuti akor fanfare 16-bit singkat saat stempel Rank mendarat di layar hasil.
     */
    private byte[] synthRankStamp() {
        int total = samplesFor(0.380);
        double[] buffer = new double[total];
        addTone(buffer, 0, samplesFor(0.140), 175.0, 42.0, Wave.TRIANGLE, 0.5, 0.50);
        addFilteredNoise(buffer, 0, samplesFor(0.055), 0.42, 0.08, 0.34);
        int chordStart = samplesFor(0.035);
        int stagger = samplesFor(0.018);
        int[] chordNotes = {72, 76, 79, 84};
        for (int i = 0; i < chordNotes.length; i++) {
            int start = chordStart + i * stagger;
            int length = total - start;
            double freq = midiToFreq(chordNotes[i]);
            addTone(buffer, start, length, freq, freq, Wave.SQUARE, 0.30, 0.14);
            addTone(buffer, start, length, freq, freq, Wave.SINE, 0.50, 0.10);
        }
        return toPcm(buffer);
    }

    private byte[] synthExplosionMode() {
        int step = samplesFor(0.060);
        int boomStart = 3 * step;
        int boomLen = samplesFor(0.280);
        double[] buffer = new double[boomStart + boomLen];
        int[] notes = {60, 67, 72, 76};
        for (int i = 0; i < notes.length; i++) {
            double freq = midiToFreq(notes[i]);
            addTone(buffer, i * step, step + step / 3, freq, freq, Wave.SQUARE, 0.25, 0.42);
        }
        addTone(buffer, boomStart, boomLen, 150.0, 36.0, Wave.TRIANGLE, 0.5, 0.58);
        addFilteredNoise(buffer, boomStart, boomLen, 0.24, 0.04, 0.55);
        return toPcm(buffer);
    }

    private byte[] synthBombPlaced() {
        int total = samplesFor(0.085);
        double[] buffer = new double[total];
        addTone(buffer, 0, total, 430.0, 145.0, Wave.TRIANGLE, 0.5, 0.52);
        addFilteredNoise(buffer, 0, samplesFor(0.018), 0.45, 0.20, 0.20);
        return toPcm(buffer);
    }

    private byte[] synthBombExploded() {
        int total = samplesFor(0.360);
        double[] buffer = new double[total];
        addTone(buffer, 0, samplesFor(0.220), 165.0, 32.0, Wave.TRIANGLE, 0.5, 0.65);
        addFilteredNoise(buffer, 0, total, 0.35, 0.03, 0.68);
        return toPcm(buffer);
    }

    private byte[] synthPlayerDamaged() {
        int part = samplesFor(0.095);
        int tail = samplesFor(0.145);
        double[] buffer = new double[part + tail];
        addTone(buffer, 0, part, midiToFreq(64), midiToFreq(61), Wave.SQUARE, 0.25, 0.46);
        addTone(buffer, part, tail, midiToFreq(60), midiToFreq(52), Wave.SQUARE, 0.20, 0.46);
        addFilteredNoise(buffer, 0, samplesFor(0.070), 0.30, 0.08, 0.32);
        return toPcm(buffer);
    }

    private byte[] synthEnemyKilled() {
        int popLen = samplesFor(0.055);
        int step = samplesFor(0.065);
        double[] buffer = new double[popLen + step * 2];
        addFilteredNoise(buffer, 0, popLen, 0.42, 0.14, 0.34);
        addTone(buffer, popLen / 2, step, midiToFreq(79), midiToFreq(79), Wave.SQUARE, 0.25, 0.40);
        addTone(buffer, popLen / 2 + step, step + popLen / 2, midiToFreq(84), midiToFreq(84), Wave.SINE, 0.5, 0.46);
        return toPcm(buffer);
    }

    private byte[] synthBossKilled() {
        int step = samplesFor(0.095);
        int[] notes = {72, 76, 79, 84, 88};
        int total = notes.length * step + samplesFor(0.280);
        double[] buffer = new double[total];
        addFilteredNoise(buffer, 0, samplesFor(0.550), 0.26, 0.02, 0.48);
        addTone(buffer, 0, samplesFor(0.450), 120.0, 34.0, Wave.TRIANGLE, 0.5, 0.45);
        for (int i = 0; i < notes.length; i++) {
            int start = i * step;
            int len = (i == notes.length - 1) ? total - start : step + step / 2;
            double freq = midiToFreq(notes[i]);
            addTone(buffer, start, len, freq, freq, Wave.SQUARE, 0.35, 0.36);
            addTone(buffer, start, len, freq, freq, Wave.SINE, 0.5, 0.28);
        }
        return toPcm(buffer);
    }

    private byte[] synthGateToggled() {
        int click = samplesFor(0.055);
        int gap = samplesFor(0.045);
        double[] buffer = new double[click * 2 + gap];
        addTone(buffer, 0, click, 300.0, 210.0, Wave.TRIANGLE, 0.5, 0.48);
        addFilteredNoise(buffer, 0, samplesFor(0.020), 0.40, 0.15, 0.22);
        addTone(buffer, click + gap, click, 410.0, 320.0, Wave.TRIANGLE, 0.5, 0.48);
        return toPcm(buffer);
    }

    private byte[] synthBossWarning() {
        int pulse = samplesFor(0.115);
        int gap = samplesFor(0.055);
        double[] buffer = new double[pulse * 2 + gap];
        addTone(buffer, 0, pulse, 640.0, 980.0, Wave.SQUARE, 0.25, 0.44);
        addTone(buffer, pulse + gap, pulse, 640.0, 1080.0, Wave.SQUARE, 0.25, 0.48);
        return toPcm(buffer);
    }

    /**
     * Gemuruh ombak Tsunami: sapuan white noise deras yang mengembang lalu pecah, dipadukan
     * bass rendah bergelombang agar serangan terasa besar dan mengancam.
     */
    private byte[] synthBossTsunami() {
        int total = samplesFor(1.050);
        double[] buffer = new double[total];
        noiseSeed = 0x750A11;
        double lowpass = 0.0;
        double prevLowpass = 0.0;
        double bassPhase = 0.0;
        int fade = samplesFor(CLICK_FADE_SECONDS);

        for (int i = 0; i < total; i++) {
            double t = (double) i / total;
            double timeSec = i / SAMPLE_RATE;

            // Amplop gelombang: naik cepat saat ombak menerjang, bertahan deras, lalu surut.
            double swell;
            if (t < 0.14) {
                swell = t / 0.14;
            } else if (t < 0.68) {
                swell = 1.0 - 0.12 * Math.sin(timeSec * 14.0);
            } else {
                swell = (1.0 - t) / 0.32;
            }

            // Cutoff noise menyapu ke atas di puncak ombak lalu merendah saat surut.
            double cutoff = 0.06 + 0.34 * swell;
            double white = nextWhiteNoise();
            lowpass += cutoff * (white - lowpass);
            double spray = (lowpass - prevLowpass) * 1.4;
            prevLowpass = lowpass;

            // Bass rendah bergelombang (54 Hz .. 94 Hz) mengikuti ritme ombak.
            double bassFreq = 64.0 + 24.0 * Math.sin(timeSec * 11.0) * (1.0 - 0.4 * t);
            bassPhase += bassFreq / SAMPLE_RATE;
            double bass = sampleWave(Wave.TRIANGLE, bassPhase, 0.5) * 0.42
                    + sampleWave(Wave.SINE, bassPhase * 0.5, 0.5) * 0.26;

            double edgeFade = edgeEnvelope(i, total, fade);
            buffer[i] = (lowpass * 0.72 + spray * 0.22 + bass * 0.52) * swell * edgeFade;
        }
        return toPcm(buffer);
    }

    private byte[] synthBossTailSplash() {
        int total = samplesFor(0.340);
        double[] buffer = new double[total];
        addTone(buffer, 0, samplesFor(0.240), 340.0, 72.0, Wave.TRIANGLE, 0.5, 0.52);
        addFilteredNoise(buffer, 0, total, 0.46, 0.06, 0.62);
        return toPcm(buffer);
    }

    private byte[] synthBossAnglerSmash() {
        int total = samplesFor(0.290);
        double[] buffer = new double[total];
        addTone(buffer, 0, samplesFor(0.150), 215.0, 42.0, Wave.SQUARE, 0.50, 0.52);
        addTone(buffer, 0, total, 130.0, 36.0, Wave.TRIANGLE, 0.50, 0.62);
        addFilteredNoise(buffer, 0, samplesFor(0.110), 0.38, 0.07, 0.45);
        return toPcm(buffer);
    }

    private byte[] synthBossBubble() {
        int bloop = samplesFor(0.082);
        int stride = samplesFor(0.095);
        double[] buffer = new double[stride * 2 + bloop];
        addTone(buffer, 0, bloop, 270.0, 620.0, Wave.SINE, 0.5, 0.54);
        addTone(buffer, stride, bloop, 350.0, 780.0, Wave.SINE, 0.5, 0.54);
        addTone(buffer, stride * 2, bloop, 440.0, 980.0, Wave.SINE, 0.5, 0.56);
        return toPcm(buffer);
    }

    private void addTone(double[] buffer, int start, int length,
            double startFreq, double endFreq, Wave wave, double duty, double gain) {
        int fade = samplesFor(CLICK_FADE_SECONDS);
        double phase = 0.0;
        int end = Math.min(buffer.length, start + length);
        int actualLength = end - start;
        if (actualLength <= 0) {
            return;
        }
        for (int i = 0; i < actualLength; i++) {
            double progress = (double) i / actualLength;
            double freq = startFreq + (endFreq - startFreq) * progress;
            phase += freq / SAMPLE_RATE;
            double decay = Math.pow(1.0 - progress, 0.75);
            double env = decay * edgeEnvelope(i, actualLength, fade);
            buffer[start + i] += sampleWave(wave, phase, duty) * gain * env;
        }
    }

    private void addFilteredNoise(double[] buffer, int start, int length,
            double startCutoff, double endCutoff, double gain) {
        int fade = samplesFor(CLICK_FADE_SECONDS);
        int end = Math.min(buffer.length, start + length);
        int actualLength = end - start;
        if (actualLength <= 0) {
            return;
        }
        double filtered = 0.0;
        for (int i = 0; i < actualLength; i++) {
            double progress = (double) i / actualLength;
            double cutoff = startCutoff + (endCutoff - startCutoff) * progress;
            double white = nextWhiteNoise();
            filtered += cutoff * (white - filtered);
            double decay = Math.pow(1.0 - progress, 1.35);
            double env = decay * edgeEnvelope(i, actualLength, fade);
            buffer[start + i] += filtered * gain * env;
        }
    }

    private double nextWhiteNoise() {
        noiseSeed = noiseSeed * 1103515245 + 12345;
        int value = (noiseSeed >> 16) & 0x7FFF;
        return (value / 16383.5) - 1.0;
    }

    private static double sampleWave(Wave wave, double phase, double duty) {
        double frac = phase - Math.floor(phase);
        switch (wave) {
            case SQUARE:
                return frac < duty ? 1.0 : -1.0;
            case TRIANGLE:
                return 4.0 * Math.abs(frac - 0.5) - 1.0;
            default:
                return Math.sin(TWO_PI * frac);
        }
    }

    private static double edgeEnvelope(int index, int length, int fadeSamples) {
        int safeFade = Math.min(fadeSamples, Math.max(1, length / 4));
        if (index < safeFade) {
            return (double) index / safeFade;
        }
        int remaining = length - 1 - index;
        if (remaining < safeFade) {
            return (double) remaining / safeFade;
        }
        return 1.0;
    }

    private static int samplesFor(double seconds) {
        return Math.max(1, (int) Math.round(seconds * SAMPLE_RATE));
    }

    private static double midiToFreq(int midiNote) {
        return 440.0 * Math.pow(2.0, (midiNote - 69) / 12.0);
    }

    private static byte[] toPcm(double[] samples) {
        byte[] pcm = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            double clamped = Math.max(-1.0, Math.min(1.0, samples[i]));
            short value = (short) Math.round(clamped * MAX_AMPLITUDE);
            pcm[i * 2] = (byte) (value & 0xFF);
            pcm[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
        }
        return pcm;
    }
}
