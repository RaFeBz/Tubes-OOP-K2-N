package nangorblast.audio;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;

/**
 * Data satu lagu (B06, BONUS_DESIGN bagian 5.2): tempo, instrumen, melodi, bass, dan pola drum.
 * Not ditulis per not 1/8 dipisah spasi: nama not (misalnya "C5", "G#5") memulai not baru, "-" menahan not
 * sebelumnya, dan "." berarti diam. Method toSequence mengubah data ini menjadi Sequence MIDI.
 */
public class Song {

    // Resolusi 4 tick per ketukan, jadi 1 tick = not 1/16 dan satu langkah not 1/8 = 2 tick.
    public static final int TICKS_PER_BEAT = 4;
    public static final int TICKS_PER_STEP = 2;
    public static final int STEPS_PER_BAR = 8;

    public static final int MELODY_CHANNEL = 0;
    public static final int BASS_CHANNEL = 1;
    public static final int HARMONY_CHANNEL = 2;
    public static final int DRUM_CHANNEL = 9;

    public static final int KICK = 36;
    public static final int SNARE = 38;
    public static final int HI_HAT = 42;
    public static final int CRASH = 49;

    public static final int MELODY_VELOCITY = 90;
    public static final int BASS_VELOCITY = 80;
    public static final int HARMONY_VELOCITY = 58;
    public static final int DRUM_VELOCITY = 70;
    public static final int RETRO_MELODY_VELOCITY = 86;
    public static final int RETRO_BASS_VELOCITY = 72;
    public static final int RETRO_HARMONY_VELOCITY = 50;
    public static final int RETRO_DRUM_VELOCITY = 58;
    public static final int EXPLOSION_MELODY_VELOCITY = 98;
    public static final int EXPLOSION_BASS_VELOCITY = 88;
    public static final int EXPLOSION_HARMONY_VELOCITY = 66;
    public static final int EXPLOSION_DRUM_VELOCITY = 84;
    public static final int MAP_MAKER_MELODY_VELOCITY = 70;
    public static final int MAP_MAKER_BASS_VELOCITY = 56;
    public static final int MAP_MAKER_HARMONY_VELOCITY = 42;
    public static final int MAP_MAKER_DRUM_VELOCITY = 32;
    public static final int CRASH_BAR_INTERVAL = 4;

    public static final String HOLD = "-";
    public static final String REST = ".";
    // Pada pola drum, 'x' berarti drum dipukul di langkah itu.
    public static final char HIT = 'x';

    public static final int PROGRAM_ELECTRIC_PIANO = 4;
    public static final int PROGRAM_CELESTA = 8;
    public static final int PROGRAM_MARIMBA = 12;
    public static final int PROGRAM_ELECTRIC_BASS_FINGER = 33;
    public static final int PROGRAM_SQUARE_LEAD = 80;
    public static final int PROGRAM_SAW_LEAD = 81;
    public static final int PROGRAM_SYNTH_BASS_1 = 38;
    public static final int PROGRAM_SYNTH_BASS_2 = 39;
    public static final int PROGRAM_OVERDRIVEN_GUITAR = 29;
    public static final int PROGRAM_DISTORTION_GUITAR = 30;
    public static final int PROGRAM_ELECTRIC_BASS_PICK = 34;

    private static final int META_TEMPO = 0x51;
    private static final int META_END_OF_TRACK = 0x2F;
    private static final int MICROS_PER_MINUTE = 60_000_000;
    private static final int SEMITONES_PER_OCTAVE = 12;

    /**
     * Mode aransemen BGM yang mengikuti mode permainan aktif (Normal, Konami/Retro 8-bit, atau Explosion Rock).
     */
    public enum MusicMode {
        NORMAL,
        RETRO,
        EXPLOSION
    }

    // Melodi utama bersama untuk ketiga aransemen tema eksplorasi "Pantai Nangor" (8 bar, C mayor).
    private static final String EXPLORATION_MELODY =
            "E5 . G5 C6 - B5 A5 G5 "
            + "A5 - E5 . C5 E5 A5 - "
            + "F5 . A5 C6 - A5 F5 . "
            + "G5 - B5 D6 - B5 G5 . "
            + "E5 . G5 C6 - D6 E6 - "
            + "C6 - A5 . E5 . A5 C6 "
            + "A5 . F5 . D5 F5 G5 - "
            + "G5 - - . D5 E5 F5 G5";

    // Melodi utama bersama untuk ketiga aransemen tema boss "Leviathan Rising" (8 bar, A minor).
    private static final String BOSS_MELODY =
            "A4 . A4 C5 . E5 . A5 "
            + "G5 - E5 . D5 C5 D5 E5 "
            + "F5 . F5 A5 . C6 . A5 "
            + "G5 - D5 . B4 . D5 G5 "
            + "A5 . E5 A5 . C6 B5 A5 "
            + "G5 . E5 . C5 . E5 . "
            + "E5 . G#5 B5 . E6 . D6 "
            + "B5 - G#5 . E5 - . .";

    /** Tema eksplorasi "Pantai Nangor" (Normal 16-bit): C mayor, 132 BPM, loop 8 bar. */
    public static final Song EXPLORATION = new Song("Pantai Nangor", 132,
            PROGRAM_SQUARE_LEAD, EXPLORATION_MELODY,
            PROGRAM_SYNTH_BASS_1,
            // Per bar: akar oktaf 3, diam, akar oktaf 3, kuin oktaf 3, akar oktaf 3, diam, kuin oktaf 2, diam.
            "C3 . C3 G3 C3 . G2 . "
            + "A3 . A3 E3 A3 . E2 . "
            + "F3 . F3 C3 F3 . C2 . "
            + "G3 . G3 D3 G3 . D2 . "
            + "C3 . C3 G3 C3 . G2 . "
            + "A3 . A3 E3 A3 . E2 . "
            + "F3 . F3 C3 F3 . C2 . "
            + "G3 . G3 D3 G3 . D2 .",
            "x...x...", "..x...x.", "xxxxxxxx", true);

    /** Tema eksplorasi versi 8-bit Game Boy Chiptune (Konami/Retro): Square lead + arpeggio chip + bass oktaf. */
    public static final Song EXPLORATION_RETRO = new Song("Pantai Nangor (8-Bit Retro)", 134,
            PROGRAM_SQUARE_LEAD, EXPLORATION_MELODY, RETRO_MELODY_VELOCITY,
            PROGRAM_SQUARE_LEAD,
            "C2 C3 G2 C3 C2 C3 G2 . "
            + "A2 A3 E2 A3 A2 A3 E2 . "
            + "F2 F3 C2 F3 F2 F3 C2 . "
            + "G2 G3 D2 G3 G2 G3 D2 . "
            + "C2 C3 G2 C3 C2 C3 G2 . "
            + "A2 A3 E2 A3 A2 A3 E2 . "
            + "F2 F3 C2 F3 D2 F2 G2 . "
            + "G2 G3 D2 G3 G2 D2 G2 .", RETRO_BASS_VELOCITY,
            PROGRAM_SQUARE_LEAD,
            "C4 E4 G4 C5 E4 G4 C5 G4 "
            + "A3 C4 E4 A4 C4 E4 A4 E4 "
            + "F3 A3 C4 F4 A3 C4 F4 C4 "
            + "G3 B3 D4 G4 B3 D4 G4 D4 "
            + "C4 E4 G4 C5 E4 G4 C5 G4 "
            + "A3 C4 E4 A4 C4 E4 A4 E4 "
            + "F3 A3 C4 F4 D4 F4 G4 D4 "
            + "G3 B3 D4 G4 B3 D4 G4 .", RETRO_HARMONY_VELOCITY,
            "x...x...", "..x...x.", "x.x.x.x.", false, RETRO_DRUM_VELOCITY, true);

    /** Tema eksplorasi versi Hyper Arcade / Power-Rock (Explosion Mode): +12% tempo, gitar distorsi, bass 1/8 padat. */
    public static final Song EXPLORATION_EXPLOSION = new Song("Pantai Nangor (Explosion Rock)", 148,
            PROGRAM_DISTORTION_GUITAR, EXPLORATION_MELODY, EXPLOSION_MELODY_VELOCITY,
            PROGRAM_ELECTRIC_BASS_PICK,
            "C2 C2 C3 G2 C2 C2 G2 C3 "
            + "A2 A2 A3 E2 A2 A2 E2 A2 "
            + "F2 F2 F3 C2 F2 F2 C2 F2 "
            + "G2 G2 G3 D2 G2 G2 D2 G2 "
            + "C2 C2 C3 G2 C2 C2 G2 C3 "
            + "A2 A2 A3 E2 A2 A2 E2 A2 "
            + "F2 F2 F3 C2 D2 D2 G2 G2 "
            + "G2 G2 G3 D2 G2 A2 B2 D3", EXPLOSION_BASS_VELOCITY,
            PROGRAM_OVERDRIVEN_GUITAR,
            "C4 . G4 . C4 C4 G4 . "
            + "A3 . E4 . A3 A3 E4 . "
            + "F3 . C4 . F3 F3 C4 . "
            + "G3 . D4 . G3 G3 D4 . "
            + "C4 . G4 . C4 C4 G4 C5 "
            + "A3 . E4 . A3 A3 E4 A4 "
            + "F3 . C4 . D4 . G4 - "
            + "G4 . D4 . G3 A3 B3 D4", EXPLOSION_HARMONY_VELOCITY,
            "x.x.x.xx", "..x...x.", "xxxxxxxx", true, EXPLOSION_DRUM_VELOCITY, true);

    /** Tema boss "Leviathan Rising" (Normal 16-bit): A minor, 168 BPM, loop 8 bar. */
    public static final Song BOSS = new Song("Leviathan Rising", 168,
            PROGRAM_SAW_LEAD, BOSS_MELODY,
            PROGRAM_SYNTH_BASS_2,
            // Not 1/8 bergantian akar oktaf 2 dan oktaf 3, mengikuti akor Am Am F G Am Am E E.
            "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "F2 F3 F2 F3 F2 F3 F2 F3 "
            + "G2 G3 G2 G3 G2 G3 G2 G3 "
            + "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "E2 E3 E2 E3 E2 E3 E2 E3 "
            + "E2 E3 E2 E3 E2 E3 E2 E3",
            "x.x.x.x.", "..x...x.", "xxxxxxxx", true);

    /** Tema boss versi 8-bit Game Boy Chiptune (Konami/Retro): Square lead + arpeggio minor cepat + drum renyah. */
    public static final Song BOSS_RETRO = new Song("Leviathan Rising (8-Bit Retro)", 170,
            PROGRAM_SQUARE_LEAD, BOSS_MELODY, RETRO_MELODY_VELOCITY,
            PROGRAM_SQUARE_LEAD,
            "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "F2 F3 F2 F3 F2 F3 F2 F3 "
            + "G2 G3 G2 G3 G2 G3 G2 G3 "
            + "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "A2 A3 A2 A3 A2 A3 A2 A3 "
            + "E2 E3 E2 E3 E2 E3 E2 E3 "
            + "E2 E3 E2 E3 E2 E3 E2 E3", RETRO_BASS_VELOCITY,
            PROGRAM_SQUARE_LEAD,
            "A3 C4 E4 A4 E4 C4 E4 A4 "
            + "A3 C4 E4 A4 G4 E4 D4 C4 "
            + "F3 A3 C4 F4 C4 A3 C4 F4 "
            + "G3 B3 D4 G4 D4 B3 D4 G4 "
            + "A3 C4 E4 A4 E4 C4 E4 A4 "
            + "A3 C4 E4 A4 C4 E4 A4 E4 "
            + "E3 G#3 B3 E4 B3 G#3 B3 E4 "
            + "E3 G#3 B3 E4 B3 G#3 E3 .", RETRO_HARMONY_VELOCITY,
            "x...x.x.", "..x...x.", "x.x.x.x.", false, RETRO_DRUM_VELOCITY, true);

    /** Tema boss versi Hyper Arcade / Power-Rock (Explosion Mode): +11% tempo, gitar distorsi + saw power + gallop. */
    public static final Song BOSS_EXPLOSION = new Song("Leviathan Rising (Explosion Rock)", 186,
            PROGRAM_DISTORTION_GUITAR, BOSS_MELODY, EXPLOSION_MELODY_VELOCITY,
            PROGRAM_ELECTRIC_BASS_PICK,
            "A2 A2 A3 A2 A2 A2 A3 E2 "
            + "A2 A2 A3 A2 A2 A2 A3 E2 "
            + "F2 F2 F3 F2 F2 F2 F3 C2 "
            + "G2 G2 G3 G2 G2 G2 G3 D2 "
            + "A2 A2 A3 A2 A2 A2 A3 E2 "
            + "A2 A2 A3 A2 A2 A2 A3 E2 "
            + "E2 E2 E3 E2 E2 E2 E3 B2 "
            + "E2 E2 E3 E2 E2 E2 E3 B2", EXPLOSION_BASS_VELOCITY,
            PROGRAM_SAW_LEAD,
            "A3 . E4 . A3 A3 E4 A4 "
            + "G4 . E4 . D4 C4 D4 E4 "
            + "F3 . C4 . F3 F3 C4 F4 "
            + "G3 . D4 . G3 G3 D4 G4 "
            + "A3 . E4 . A3 A3 E4 A4 "
            + "G4 . E4 . C4 . E4 . "
            + "E3 . B3 . E3 E3 G#3 B3 "
            + "E4 . B3 . E3 G#3 B3 .", EXPLOSION_HARMONY_VELOCITY,
            "x.xxx.xx", "..x..xx.", "xxxxxxxx", true, EXPLOSION_DRUM_VELOCITY, true);

    /**
     * Tema santai khusus Map Maker "Studio Nangor" (era-inspired 16-bit studio loop):
     * C mayor hangat, 94 BPM, loop 8 bar (64 langkah). Electric Piano utama dengan jeda bernapas,
     * harmoni Celesta renggang, bass finger hangat pelan, dan ketukan hi-hat sangat ringan tanpa kick/snare.
     */
    public static final Song MAP_MAKER = new Song("Studio Nangor", 94,
            PROGRAM_ELECTRIC_PIANO,
            "E5 - G5 . B5 - A5 G5 "
            + "E5 - - . C5 D5 E5 . "
            + "A5 - G5 . F5 - E5 D5 "
            + "D5 - - . . . E5 G5 "
            + "B5 - A5 G5 E5 - G5 . "
            + "A5 - G5 E5 C5 - D5 E5 "
            + "F5 - E5 D5 A4 - C5 D5 "
            + "E5 - D5 - B4 - . .", MAP_MAKER_MELODY_VELOCITY,
            PROGRAM_ELECTRIC_BASS_FINGER,
            "C3 - - . G2 - - . "
            + "A2 - - . E2 - - . "
            + "F2 - - . C3 - - . "
            + "G2 - - . D3 - G2 . "
            + "E2 - - . B2 - - . "
            + "A2 - - . E2 - A2 . "
            + "D2 - - . A2 - - . "
            + "G2 - - . D2 - G2 .", MAP_MAKER_BASS_VELOCITY,
            PROGRAM_CELESTA,
            ". G4 . B4 . E5 . . "
            + ". E4 . A4 . C5 . . "
            + ". A4 . C5 . E5 . . "
            + ". B4 . D5 . E5 . . "
            + ". G4 . B4 . D5 . . "
            + ". E4 . A4 . C5 . . "
            + ". F4 . A4 . C5 . . "
            + ". G4 . B4 . D5 . .", MAP_MAKER_HARMONY_VELOCITY,
            "", "", "..x...x.", false, MAP_MAKER_DRUM_VELOCITY, true);

    /** Jingle WIN: C mayor, 150 BPM, diputar sekali. */
    public static final Song WIN_JINGLE = new Song("WIN", 150,
            PROGRAM_SQUARE_LEAD, "C5 E5 G5 C6 - G5 C6 - - -",
            0, "", "", "", "", false);

    /** Jingle LOSE: 100 BPM, diputar sekali. */
    public static final Song LOSE_JINGLE = new Song("LOSE", 100,
            PROGRAM_SQUARE_LEAD, "G4 - F#4 - F4 - E4 - - - - -",
            0, "", "", "", "", false);

    private final String title;
    private final int bpm;
    private final int melodyProgram;
    private final String[] melody;
    private final int melodyVelocity;
    private final int bassProgram;
    private final String[] bass;
    private final int bassVelocity;
    private final int harmonyProgram;
    private final String[] harmony;
    private final int harmonyVelocity;
    // Pola drum satu bar (8 karakter), diulang di setiap bar. String kosong berarti tanpa drum.
    private final String kickPattern;
    private final String snarePattern;
    private final String hatPattern;
    private final boolean crashAccents;
    private final int drumVelocity;
    private final boolean looping;

    public Song(String title, int bpm, int melodyProgram, String melody, int bassProgram, String bass,
            String kickPattern, String snarePattern, String hatPattern, boolean looping) {
        this(title, bpm, melodyProgram, melody, MELODY_VELOCITY,
                bassProgram, bass, BASS_VELOCITY,
                0, "", HARMONY_VELOCITY,
                kickPattern, snarePattern, hatPattern, false, DRUM_VELOCITY, looping);
    }

    public Song(String title, int bpm,
            int melodyProgram, String melody, int melodyVelocity,
            int bassProgram, String bass, int bassVelocity,
            int harmonyProgram, String harmony, int harmonyVelocity,
            String kickPattern, String snarePattern, String hatPattern,
            boolean crashAccents, int drumVelocity, boolean looping) {
        this.title = title;
        this.bpm = bpm;
        this.melodyProgram = melodyProgram;
        this.melody = splitSteps(melody);
        this.melodyVelocity = melodyVelocity;
        this.bassProgram = bassProgram;
        this.bass = splitSteps(bass);
        this.bassVelocity = bassVelocity;
        this.harmonyProgram = harmonyProgram;
        this.harmony = splitSteps(harmony);
        this.harmonyVelocity = harmonyVelocity;
        this.kickPattern = kickPattern;
        this.snarePattern = snarePattern;
        this.hatPattern = hatPattern;
        this.crashAccents = crashAccents;
        this.drumVelocity = drumVelocity;
        this.looping = looping;
    }

    /**
     * Mengembalikan aransemen tema eksplorasi "Pantai Nangor" sesuai mode musik aktif.
     */
    public static Song forExploration(MusicMode mode) {
        if (mode == MusicMode.RETRO) {
            return EXPLORATION_RETRO;
        }
        if (mode == MusicMode.EXPLOSION) {
            return EXPLORATION_EXPLOSION;
        }
        return EXPLORATION;
    }

    /**
     * Mengembalikan aransemen tema boss "Leviathan Rising" sesuai mode musik aktif.
     */
    public static Song forBoss(MusicMode mode) {
        if (mode == MusicMode.RETRO) {
            return BOSS_RETRO;
        }
        if (mode == MusicMode.EXPLOSION) {
            return BOSS_EXPLOSION;
        }
        return BOSS;
    }

    /**
     * Membangun Sequence MIDI dari data lagu: event tempo, program change, not melodi (channel 0),
     * not bass (channel 1), harmoni/arpeggio opsional (channel 2), dan drum (channel 9).
     * Panjang Sequence tepat sepanjang semua langkah melodi, supaya loop kembali ke awal tepat di akhir bar terakhir.
     */
    public Sequence toSequence() throws InvalidMidiDataException {
        Sequence sequence = new Sequence(Sequence.PPQ, TICKS_PER_BEAT);
        Track track = sequence.createTrack();
        long endTick = (long) melody.length * TICKS_PER_STEP;

        int microsPerBeat = MICROS_PER_MINUTE / bpm;
        byte[] tempoData = {(byte) (microsPerBeat >> 16), (byte) (microsPerBeat >> 8), (byte) microsPerBeat};
        track.add(new MidiEvent(new MetaMessage(META_TEMPO, tempoData, tempoData.length), 0));

        addProgramChange(track, MELODY_CHANNEL, melodyProgram);
        addLine(track, MELODY_CHANNEL, melody, melodyVelocity);
        if (bass.length > 0) {
            addProgramChange(track, BASS_CHANNEL, bassProgram);
            addLine(track, BASS_CHANNEL, bass, bassVelocity);
        }
        if (harmony.length > 0) {
            addProgramChange(track, HARMONY_CHANNEL, harmonyProgram);
            addLine(track, HARMONY_CHANNEL, harmony, harmonyVelocity);
        }
        int bars = melody.length / STEPS_PER_BAR;
        addDrum(track, KICK, kickPattern, bars);
        addDrum(track, SNARE, snarePattern, bars);
        addDrum(track, HI_HAT, hatPattern, bars);
        if (crashAccents) {
            addCrashAccents(track, bars);
        }

        // Akhir track dipasang tepat di endTick, termasuk kalau langkah terakhir berupa diam.
        track.add(new MidiEvent(new MetaMessage(META_END_OF_TRACK, new byte[0], 0), endTick));
        return sequence;
    }

    /**
     * Menulis satu baris not (melodi atau bass) ke track. Not berbunyi dari langkahnya sampai ada
     * nama not baru, "." (diam), atau akhir lagu. "-" membuat not sebelumnya tetap berbunyi.
     */
    private void addLine(Track track, int channel, String[] steps, int velocity) throws InvalidMidiDataException {
        int soundingNote = -1;
        for (int i = 0; i < steps.length; i++) {
            String step = steps[i];
            if (step.equals(HOLD)) {
                continue;
            }
            long tick = (long) i * TICKS_PER_STEP;
            if (soundingNote >= 0) {
                addNoteOff(track, channel, soundingNote, tick);
                soundingNote = -1;
            }
            if (!step.equals(REST)) {
                soundingNote = noteNumber(step);
                addNoteOn(track, channel, soundingNote, velocity, tick);
            }
        }
        if (soundingNote >= 0) {
            addNoteOff(track, channel, soundingNote, (long) steps.length * TICKS_PER_STEP);
        }
    }

    /**
     * Menulis satu jenis drum di channel 9. Pola satu bar diulang sebanyak jumlah bar.
     * Setiap pukulan berbunyi sepanjang satu langkah not 1/8.
     */
    private void addDrum(Track track, int drumNote, String pattern, int bars) throws InvalidMidiDataException {
        if (pattern.isEmpty()) {
            return;
        }
        for (int bar = 0; bar < bars; bar++) {
            for (int step = 0; step < STEPS_PER_BAR; step++) {
                if (pattern.charAt(step) == HIT) {
                    long tick = (long) (bar * STEPS_PER_BAR + step) * TICKS_PER_STEP;
                    addNoteOn(track, DRUM_CHANNEL, drumNote, drumVelocity, tick);
                    addNoteOff(track, DRUM_CHANNEL, drumNote, tick + TICKS_PER_STEP);
                }
            }
        }
    }

    /**
     * Menambahkan aksen crash cymbal di awal bagian (bar 1 dan bar 5) untuk aransemen Explosion Rock.
     */
    private void addCrashAccents(Track track, int bars) throws InvalidMidiDataException {
        for (int bar = 0; bar < bars; bar += CRASH_BAR_INTERVAL) {
            long tick = (long) (bar * STEPS_PER_BAR) * TICKS_PER_STEP;
            addNoteOn(track, DRUM_CHANNEL, CRASH, drumVelocity, tick);
            addNoteOff(track, DRUM_CHANNEL, CRASH, tick + TICKS_PER_STEP * 2L);
        }
    }

    private static void addProgramChange(Track track, int channel, int program) throws InvalidMidiDataException {
        addMessage(track, new ShortMessage(ShortMessage.PROGRAM_CHANGE, channel, program, 0), 0);
    }

    private static void addNoteOn(Track track, int channel, int note, int velocity, long tick)
            throws InvalidMidiDataException {
        addMessage(track, new ShortMessage(ShortMessage.NOTE_ON, channel, note, velocity), tick);
    }

    private static void addNoteOff(Track track, int channel, int note, long tick) throws InvalidMidiDataException {
        addMessage(track, new ShortMessage(ShortMessage.NOTE_OFF, channel, note, 0), tick);
    }

    private static void addMessage(Track track, MidiMessage message, long tick) {
        track.add(new MidiEvent(message, tick));
    }

    /**
     * Mengubah nama not menjadi nomor not MIDI. C4 = 60, dan setiap oktaf berselisih 12.
     * Contoh: "A4" = 69, "G#5" = 80, "C6" = 84.
     * Melempar IllegalArgumentException kalau nama not tidak dikenal.
     */
    public static int noteNumber(String name) {
        if (name == null || name.length() < 2) {
            throw new IllegalArgumentException("Nama not tidak valid: " + name);
        }
        // Jarak semitone dari C dalam satu oktaf.
        int semitone;
        switch (name.charAt(0)) {
            case 'C':
                semitone = 0;
                break;
            case 'D':
                semitone = 2;
                break;
            case 'E':
                semitone = 4;
                break;
            case 'F':
                semitone = 5;
                break;
            case 'G':
                semitone = 7;
                break;
            case 'A':
                semitone = 9;
                break;
            case 'B':
                semitone = 11;
                break;
            default:
                throw new IllegalArgumentException("Nama not tidak valid: " + name);
        }
        int octaveStart = 1;
        if (name.charAt(1) == '#') {
            semitone++;
            octaveStart = 2;
        }
        int octave;
        try {
            octave = Integer.parseInt(name.substring(octaveStart));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Oktaf tidak valid: " + name, e);
        }
        return (octave + 1) * SEMITONES_PER_OCTAVE + semitone;
    }

    /**
     * Memecah teks not menjadi array langkah. Teks kosong menghasilkan array kosong.
     */
    private static String[] splitSteps(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return new String[0];
        }
        return trimmed.split(" +");
    }

    public String getTitle() {
        return title;
    }

    public int getBpm() {
        return bpm;
    }

    public boolean isLooping() {
        return looping;
    }
}
