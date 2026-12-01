package nangorblast.input;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.LinkedList;
import java.util.Queue;

/**
 * Input untuk mode GUI (B01). Window Swing memanggil keyPressed di thread Swing (EDT), lalu tombolnya
 * diterjemahkan menjadi InputCommand dan dimasukkan ke antrean. Thread game mengambilnya lewat nextAction.
 * Antrean dipakai dua thread, jadi setiap aksesnya di dalam synchronized (pendingCommands).
 */
public class SwingInputHandler extends KeyAdapter implements InputHandler {

    private final Queue<InputCommand> pendingCommands;

    public SwingInputHandler() {
        this.pendingCommands = new LinkedList<>();
    }

    /**
     * Mengambil satu command tertua dari antrean, atau null kalau belum ada tombol yang ditekan (kontrak no. 13).
     */
    @Override
    public InputCommand nextAction() {
        synchronized (pendingCommands) {
            return pendingCommands.poll();
        }
    }

    /**
     * Dipanggil Swing setiap kali tombol ditekan (termasuk tombol yang ditahan dan berulang).
     * Pemetaan tombol memakai KeyboardInputHandler.translate, jadi tombol CLI dan GUI selalu sama
     * (termasuk M untuk TOGGLE_MUTE, karena VK_M sama dengan kode 'M').
     * Tombol modifier (Shift, Ctrl, Alt) diabaikan supaya tidak memunculkan pesan error di menu.
     */
    @Override
    public void keyPressed(KeyEvent e) {
        int keyCode = e.getKeyCode();
        if (isModifierKey(keyCode)) {
            return;
        }
        InputCommand cmd = KeyboardInputHandler.translate(toTerminalKey(keyCode));
        if (cmd == null) {
            return;
        }
        synchronized (pendingCommands) {
            pendingCommands.add(cmd);
        }
    }

    /**
     * Mengubah kode tombol Swing menjadi kode karakter seperti yang dibaca terminal.
     * Kode VK huruf dan angka sama dengan kode ASCII-nya ('A' sampai 'Z', '0' sampai '9'), dan Esc sama dengan 27.
     * Tombol lain (misalnya panah) diubah menjadi 0 supaya translate menghasilkan command NONE.
     */
    private static int toTerminalKey(int keyCode) {
        boolean letter = keyCode >= KeyEvent.VK_A && keyCode <= KeyEvent.VK_Z;
        boolean digit = keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9;
        if (letter || digit) {
            return keyCode;
        }
        if (keyCode == KeyEvent.VK_ESCAPE) {
            return KeyboardInputHandler.ESCAPE;
        }
        return 0;
    }

    private static boolean isModifierKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_SHIFT:
            case KeyEvent.VK_CONTROL:
            case KeyEvent.VK_ALT:
            case KeyEvent.VK_ALT_GRAPH:
            case KeyEvent.VK_META:
            case KeyEvent.VK_CAPS_LOCK:
                return true;
            default:
                return false;
        }
    }
}
