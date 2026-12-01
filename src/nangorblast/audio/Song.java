package nangorblast.audio;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.Sequence;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;

/**
 * Data satu lagu (BXX, BONUS_DESIGN bagian 5.2): tempo, instrumen, melodi, bass, dan pola drum.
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
    public static final int DRUM_CHANNEL = 9;

    public static final int KICK = 36;
    public static final int SNARE = 38;
    public static final int HI_HAT = 42;

    public static final int MELODY_VELOCITY = 90;
    public static final int BASS_VELOCITY = 80;
    public static final int DRUM_VELOCITY = 70;

    public static final String HOLD = "-";
    public static final String REST = ".";
    // Pada pola drum, 'x' berarti drum dipukul di langkah itu.
    public static final char HIT = 'x';

    public static final int PROGRAM_SQUARE_LEAD = 80;
    public static final int PROGRAM_SAW_LEAD = 81;
    public static final int PROGRAM_SYNTH_BASS_1 = 38;
    public static final int PROGRAM_SYNTH_BASS_2 = 39;

    private static final int META_TEMPO = 0x51;
    private static final int META_END_OF_TRACK = 0x2F;
    private static final int MICROS_PER_MINUTE = 60_000_000;
    private static final int SEMITONES_PER_OCTAVE = 12;

    /** Tema eksplorasi "Pantai Nangor": C mayor, 132 BPM, loop 8 bar. */
    public static final Song EXPLORATION = new Song("Pantai Nangor", 132,
            PROGRAM_SQUARE_LEAD,
            "E5 . G5 C6 - B5 A5 G5 "
            + "A5 - E5 . C5 E5 A5 - "
            + "F5 . A5 C6 - A5 F5 . "
            + "G5 - B5 D6 - B5 G5 . "
            + "E5 . G5 C6 - D6 E6 - "
            + "C6 - A5 . E5 . A5 C6 "
            + "A5 . F5 . D5 F5 G5 - "
            + "G5 - - . D5 E5 F5 G5",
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

    /** Tema boss "Leviathan Rising": A minor, 168 BPM, loop 8 bar. */
    public static final Song BOSS = new Song("Leviathan Rising", 168,
            PROGRAM_SAW_LEAD,
            "A4 . A4 C5 . E5 . A5 "
            + "G5 - E5 . D5 C5 D5 E5 "
            + "F5 . F5 A5 . C6 . A5 "
            + "G5 - D5 . B4 . D5 G5 "
            + "A5 . E5 A5 . C6 B5 A5 "
            + "G5 . E5 . C5 . E5 . "
            + "E5 . G#5 B5 . E6 . D6 "
            + "B5 - G#5 . E5 - . .",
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
    private final int bassProgram;
    private final String[] bass;
    // Pola drum satu bar (8 karakter), diulang di setiap bar. String kosong berarti tanpa drum.
    private final String kickPattern;
    private final String snarePattern;
    private final String hatPattern;
    private final boolean looping;

    public Song(String title, int bpm, int melodyProgram, String melody, int bassProgram, String bass,
            String kickPattern, String snarePattern, String hatPattern, boolean looping) {
        this.title = title;
        this.bpm = bpm;
        this.melodyProgram = melodyProgram;
        this.melody = splitSteps(melody);
        this.bassProgram = bassProgram;
        this.bass = splitSteps(bass);
        this.kickPattern = kickPattern;
        this.snarePattern = snarePattern;
        this.hatPattern = hatPattern;
        this.looping = looping;
    }

    /**
     * Membangun Sequence MIDI dari data lagu: event tempo, program change, not melodi (channel 0),
     * not bass (channel 1), dan drum (channel 9). Panjang Sequence tepat sepanjang semua langkah melodi,
     * supaya loop kembali ke awal tepat di akhir bar terakhir.
     */
    public Sequence toSequence() throws InvalidMidiDataException {
        Sequence sequence = new Sequence(Sequence.PPQ, TICKS_PER_BEAT);
        Track track = sequence.createTrack();
        long endTick = (long) melody.length * TICKS_PER_STEP;

        int microsPerBeat = MICROS_PER_MINUTE / bpm;
        byte[] tempoData = {(byte) (microsPerBeat >> 16), (byte) (microsPerBeat >> 8), (byte) microsPerBeat};
        track.add(new MidiEvent(new MetaMessage(META_TEMPO, tempoData, tempoData.length), 0));

        addProgramChange(track, MELODY_CHANNEL, melodyProgram);
        addLine(track, MELODY_CHANNEL, melody, MELODY_VELOCITY);
        if (bass.length > 0) {
            addProgramChange(track, BASS_CHANNEL, bassProgram);
            addLine(track, BASS_CHANNEL, bass, BASS_VELOCITY);
        }
        int bars = melody.length / STEPS_PER_BAR;
        addDrum(track, KICK, kickPattern, bars);
        addDrum(track, SNARE, snarePattern, bars);
        addDrum(track, HI_HAT, hatPattern, bars);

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
                    addNoteOn(track, DRUM_CHANNEL, drumNote, DRUM_VELOCITY, tick);
                    addNoteOff(track, DRUM_CHANNEL, drumNote, tick + TICKS_PER_STEP);
                }
            }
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
