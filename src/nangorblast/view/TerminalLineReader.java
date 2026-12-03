package nangorblast.view;

import java.io.IOException;
import java.io.InterruptedIOException;

import org.jline.terminal.Terminal;

import nangorblast.core.GameLogger;

/**
 * Membaca satu baris teks dari terminal JLine yang sedang dalam raw mode.
 * Di raw mode terminal tidak menampilkan ketikan dan tidak mengurus backspace, jadi dua hal itu
 * dikerjakan di sini. Dipakai CliView untuk input Map Maker.
 */
public class TerminalLineReader {

    // Jeda baca (milidetik). Dipakai supaya interrupt thread bisa terdeteksi.
    public static final long POLL_MILLIS = 100;
    // Waktu tunggu karakter lanjutan setelah Esc (milidetik). Esc yang berdiri sendiri tidak memblokir lama.
    public static final long ESCAPE_WAIT_MILLIS = 20;

    // Nilai kembalian NonBlockingReader.read(timeout): -1 input berakhir, -2 waktu tunggu habis.
    private static final int READ_EOF = -1;
    private static final int READ_TIMEOUT = -2;
    private static final int BACKSPACE = 8;
    private static final int ESCAPE = 27;
    private static final int DELETE = 127;
    private static final int FIRST_PRINTABLE = 32;
    private static final int FINAL_BYTE_MIN = 0x40;
    private static final int FINAL_BYTE_MAX = 0x7E;

    private final Terminal terminal;

    /**
     * Melempar IllegalArgumentException kalau terminal null (kontrak no. 15).
     */
    public TerminalLineReader(Terminal terminal) {
        if (terminal == null) {
            throw new IllegalArgumentException("Terminal tidak boleh null");
        }
        this.terminal = terminal;
    }

    /**
     * Menampilkan prompt, membaca ketikan sampai Enter, lalu mengembalikan teksnya (tanpa Enter).
     * Aturan:
     * - Karakter yang bisa dicetak ditampilkan saat diketik. Backspace menghapus satu karakter.
     * - Tombol panah dan tombol khusus lain (diawali Esc) diabaikan, ketikan sesudahnya tetap terbaca.
     * Kondisi gagal:
     * - Input ditutup atau terminal gagal dibaca: mengembalikan null (error dicatat ke log).
     * - Thread di-interrupt (termasuk Ctrl+C saat JLine sedang menunggu): melempar InterruptedException.
     * Contoh:
     * - Mengetik "abc", Backspace, "d", Enter: mengembalikan "abd".
     */
    public String readLine(String prompt) throws InterruptedException {
        print(prompt == null ? "" : prompt);
        StringBuilder line = new StringBuilder();
        try {
            while (true) {
                int ch = terminal.reader().read(POLL_MILLIS);
                if (ch == READ_TIMEOUT) {
                    if (Thread.interrupted()) {
                        throw new InterruptedException();
                    }
                } else if (ch == READ_EOF) {
                    return null;
                } else if (ch == '\r' || ch == '\n') {
                    print("\n");
                    return line.toString();
                } else if (ch == BACKSPACE || ch == DELETE) {
                    eraseLast(line);
                } else if (ch == ESCAPE) {
                    skipEscapeSequence();
                } else if (ch >= FIRST_PRINTABLE && ch < DELETE) {
                    line.append((char) ch);
                    print(String.valueOf((char) ch));
                }
            }
        } catch (InterruptedIOException e) {
            // Ctrl+C (lihat Main) meng-interrupt thread saat JLine sedang menunggu tombol. Diteruskan sebagai
            // InterruptedException supaya GameController berhenti seperti memilih Exit, bukan dianggap error baca.
            throw new InterruptedException();
        } catch (IOException e) {
            GameLogger.getInstance().error("Gagal membaca input terminal", e);
            return null;
        }
    }

    private void eraseLast(StringBuilder line) {
        if (line.length() > 0) {
            line.deleteCharAt(line.length() - 1);
            print("\b \b");
        }
    }

    // Membuang kode tombol khusus. Panah atas dikirim sebagai Esc [ A: setelah Esc ada '[' (atau 'O'),
    // lalu parameter, lalu satu karakter penutup (kode 0x40 sampai 0x7E). Dibaca sampai karakter penutup
    // supaya ketikan sesudahnya tidak ikut terbuang. Esc yang berdiri sendiri cukup diabaikan.
    private void skipEscapeSequence() throws IOException {
        int next = terminal.reader().read(ESCAPE_WAIT_MILLIS);
        if (next != '[' && next != 'O') {
            return;
        }
        while (true) {
            int ch = terminal.reader().read(ESCAPE_WAIT_MILLIS);
            if (ch < 0 || (ch >= FINAL_BYTE_MIN && ch <= FINAL_BYTE_MAX)) {
                return;
            }
        }
    }

    private void print(String text) {
        terminal.writer().print(text);
        terminal.flush();
    }
}