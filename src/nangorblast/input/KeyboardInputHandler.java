package nangorblast.input;

import java.io.IOException;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.utils.NonBlockingReader;

import nangorblast.core.GameLogger;

/**
 * Membaca tombol dari terminal secara real-time (tanpa Enter) lewat JLine, lalu menerjemahkannya menjadi InputCommand.
 */
public class KeyboardInputHandler implements InputHandler {

    public static final int ESCAPE = 27;
    // Lama menunggu satu tombol (milidetik). Kecil supaya input-loop tidak tertahan.
    public static final long READ_TIMEOUT_MILLIS = 10;
    // Setelah Esc, tunggu sebentar untuk membedakan Esc biasa dari tombol panah (Esc [ A).
    public static final long ESCAPE_SEQUENCE_MILLIS = 20;

    private final Terminal terminal;
    // Pengaturan terminal sebelum raw mode, dikembalikan di close().
    private final Attributes originalAttributes;

    /**
     * Memasang terminal ke raw mode supaya tombol terbaca satu per satu tanpa Enter dan tanpa ditampilkan.
     * Melempar IllegalArgumentException kalau terminal null (kontrak no. 15).
     */
    public KeyboardInputHandler(Terminal terminal) {
        if (terminal == null) {
            throw new IllegalArgumentException("Terminal tidak boleh null");
        }
        this.terminal = terminal;
        this.originalAttributes = terminal.enterRawMode();
    }

    /**
     * Membaca satu tombol (menunggu paling lama READ_TIMEOUT_MILLIS) lalu menerjemahkannya.
     * Mengembalikan null kalau tidak ada tombol. Tombol yang tidak dikenal, termasuk tombol panah, menjadi
     * command NONE supaya menu bisa memunculkan pesan error (F09).
     */
    @Override
    public InputCommand nextAction() {
        NonBlockingReader reader = terminal.reader();
        int key;
        try {
            key = reader.read(READ_TIMEOUT_MILLIS);
            if (key == ESCAPE && skipEscapeSequence(reader)) {
                return command(InputCommand.PLAYER_ONE, PlayerAction.NONE);
            }
        } catch (IOException e) {
            GameLogger.getInstance().error("Gagal membaca tombol", e);
            return null;
        }
        if (key < 0) {
            // READ_EXPIRED (tidak ada tombol) atau EOF.
            return null;
        }
        InputCommand cmd = translate(key);
        logKey(key, cmd);
        return cmd;
    }

    /**
     * Tombol panah dan tombol khusus dikirim terminal sebagai Esc diikuti '[' atau 'O' lalu beberapa karakter.
     * Kalau itu yang terjadi, buang seluruh urutannya dan return true. Kalau Esc biasa, return false.
     */
    private boolean skipEscapeSequence(NonBlockingReader reader) throws IOException {
        int next = reader.peek(ESCAPE_SEQUENCE_MILLIS);
        if (next != '[' && next != 'O') {
            return false;
        }
        reader.read(ESCAPE_SEQUENCE_MILLIS);
        int c = reader.read(ESCAPE_SEQUENCE_MILLIS);
        // Urutan berakhir di karakter penutup '@' sampai '~', misalnya 'A' pada Esc [ A.
        while (c >= 0 && (c < '@' || c > '~')) {
            c = reader.read(ESCAPE_SEQUENCE_MILLIS);
        }
        return true;
    }

    private void logKey(int key, InputCommand cmd) {
        String keyText = key == ESCAPE ? "Esc" : "'" + (char) key + "'";
        if (cmd.getAction() == PlayerAction.NONE) {
            GameLogger.getInstance().info("Tombol " + keyText + " tidak dikenal");
        } else {
            GameLogger.getInstance().info("Tombol " + keyText + " -> P" + (cmd.getPlayerIndex() + 1) + " " + cmd.getAction());
        }
    }

    /**
     * Mengembalikan terminal ke pengaturan sebelum raw mode. Dipanggil saat keluar dari game.
     */
    public void close() {
        terminal.setAttributes(originalAttributes);
    }

    /**
     * Menerjemahkan kode tombol menjadi InputCommand sesuai tabel tombol di AGENTS.md (F02, F09, B04)
     * dan tombol M untuk mute (B06).
     * Huruf besar dan kecil diperlakukan sama. Tombol yang tidak dikenal menghasilkan command NONE,
     * sedangkan key negatif (tidak ada tombol) menghasilkan null (kontrak no. 13).
     */
    static InputCommand translate(int key) {
        if (key == ESCAPE) {
            return command(InputCommand.PLAYER_ONE, PlayerAction.PAUSE);
        }
        if (key < 0) {
            return null;
        }
        char c = Character.toLowerCase((char) key);
        switch (c) {
            // Player 1: WASD, B pasang bomb, E Pumped, R Normal, T Remote, Q detonate.
            case 'w':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MOVE_UP);
            case 'a':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MOVE_LEFT);
            case 's':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MOVE_DOWN);
            case 'd':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MOVE_RIGHT);
            case 'b':
                return command(InputCommand.PLAYER_ONE, PlayerAction.PLACE_BOMB);
            case 'e':
                return command(InputCommand.PLAYER_ONE, PlayerAction.SELECT_PUMPED);
            case 'r':
                return command(InputCommand.PLAYER_ONE, PlayerAction.SELECT_NORMAL);
            case 't':
                return command(InputCommand.PLAYER_ONE, PlayerAction.SELECT_REMOTE);
            case 'q':
                return command(InputCommand.PLAYER_ONE, PlayerAction.DETONATE);
            // Player 2: IJKL, N pasang bomb, O Pumped, U Normal, Y Remote, P detonate.
            case 'i':
                return command(InputCommand.PLAYER_TWO, PlayerAction.MOVE_UP);
            case 'j':
                return command(InputCommand.PLAYER_TWO, PlayerAction.MOVE_LEFT);
            case 'k':
                return command(InputCommand.PLAYER_TWO, PlayerAction.MOVE_DOWN);
            case 'l':
                return command(InputCommand.PLAYER_TWO, PlayerAction.MOVE_RIGHT);
            case 'n':
                return command(InputCommand.PLAYER_TWO, PlayerAction.PLACE_BOMB);
            case 'o':
                return command(InputCommand.PLAYER_TWO, PlayerAction.SELECT_PUMPED);
            case 'u':
                return command(InputCommand.PLAYER_TWO, PlayerAction.SELECT_NORMAL);
            case 'y':
                return command(InputCommand.PLAYER_TWO, PlayerAction.SELECT_REMOTE);
            case 'p':
                return command(InputCommand.PLAYER_TWO, PlayerAction.DETONATE);
            // Pause dan angka menu tidak terikat player, jadi playerIndex 0 (kontrak no. 13).
            case 'x':
                return command(InputCommand.PLAYER_ONE, PlayerAction.PAUSE);
            // M untuk mute atau unmute suara (B06), di menu maupun saat main.
            case 'm':
                return command(InputCommand.PLAYER_ONE, PlayerAction.TOGGLE_MUTE);
            case '0':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MENU_0);
            case '1':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MENU_1);
            case '2':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MENU_2);
            case '3':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MENU_3);
            case '4':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MENU_4);
            case '5':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MENU_5);
            case '6':
                return command(InputCommand.PLAYER_ONE, PlayerAction.MENU_6);
            default:
                return command(InputCommand.PLAYER_ONE, PlayerAction.NONE);
        }
    }

    private static InputCommand command(int playerIndex, PlayerAction action) {
        return new InputCommand(playerIndex, action);
    }
}
