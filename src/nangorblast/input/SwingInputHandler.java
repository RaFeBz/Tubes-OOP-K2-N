package nangorblast.input;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

/**
 * Input untuk mode GUI (B01). Window Swing memanggil keyPressed di thread Swing (EDT), lalu tombolnya
 * diterjemahkan menjadi InputCommand dan dimasukkan ke antrean. Thread game mengambilnya lewat nextAction.
 * Antrean dan catatan tombol dipakai dua thread, jadi setiap aksesnya di dalam synchronized (pendingCommands).
 * Tombol gerak yang ditahan dicatat, lalu commandnya dikirim ulang paling cepat tiap REPEAT_INTERVAL_MILLIS
 * selama pengulangan menyala (hanya saat PLAYING). Dengan begitu gerak tidak bergantung pada key repeat milik OS.
 */
public class SwingInputHandler extends KeyAdapter implements InputHandler, RepeatableInput, FocusListener {

    // Jeda minimum antar pengiriman ulang command gerak untuk tombol yang ditahan (milidetik).
    public static final long REPEAT_INTERVAL_MILLIS = 50;
    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final Queue<InputCommand> pendingCommands;
    // Semua tombol yang sedang tertekan. Dipakai untuk membuang event repeat dari OS.
    private final Set<Integer> downKeys;
    // Tombol gerak yang sedang ditahan, urutan tekan: yang paling akhir ada di ujung list.
    private final LinkedList<HeldMove> heldMoves;
    private boolean repeatEnabled;

    public SwingInputHandler() {
        this.pendingCommands = new LinkedList<>();
        this.downKeys = new HashSet<>();
        this.heldMoves = new LinkedList<>();
        this.repeatEnabled = false;
    }

    /**
     * Mengambil satu command tertua dari antrean, atau null kalau belum ada tombol yang ditekan (kontrak no. 13).
     * Kalau pengulangan menyala, command gerak tombol yang ditahan ditambahkan dulu ke antrean.
     */
    @Override
    public InputCommand nextAction() {
        synchronized (pendingCommands) {
            if (repeatEnabled) {
                queueRepeatedMoves();
            }
            return pendingCommands.poll();
        }
    }

    @Override
    public void setRepeatEnabled(boolean enabled) {
        synchronized (pendingCommands) {
            repeatEnabled = enabled;
        }
    }

    /**
     * Mengosongkan semua catatan tombol. Dipanggil saat jendela kehilangan fokus supaya tidak ada tombol macet
     * (event release tidak diterima selama jendela tidak fokus).
     */
    public void clearHeldKeys() {
        synchronized (pendingCommands) {
            downKeys.clear();
            heldMoves.clear();
        }
    }

    @Override
    public void focusGained(FocusEvent e) {
        // Tidak perlu apa-apa: tombol baru tercatat lewat keyPressed.
    }

    @Override
    public void focusLost(FocusEvent e) {
        clearHeldKeys();
    }

    /**
     * Untuk tiap player, hanya tombol gerak yang paling terakhir ditekan yang diulang, dan hanya kalau
     * jatah waktunya sudah lewat. Dipanggil di dalam synchronized (pendingCommands).
     */
    private void queueRepeatedMoves() {
        long now = System.nanoTime();
        for (int playerIndex = InputCommand.PLAYER_ONE; playerIndex <= InputCommand.PLAYER_TWO; playerIndex++) {
            HeldMove latest = null;
            for (HeldMove held : heldMoves) {
                if (held.command.getPlayerIndex() == playerIndex) {
                    latest = held;
                }
            }
            if (latest != null && now - latest.nextRepeatNanos >= 0) {
                pendingCommands.add(latest.command);
                latest.nextRepeatNanos = now + REPEAT_INTERVAL_MILLIS * NANOS_PER_MILLI;
            }
        }
    }

    private static boolean isMove(InputCommand cmd) {
        PlayerAction action = cmd.getAction();
        return action == PlayerAction.MOVE_UP || action == PlayerAction.MOVE_DOWN
                || action == PlayerAction.MOVE_LEFT || action == PlayerAction.MOVE_RIGHT;
    }

    /**
     * Dipanggil Swing saat tombol dilepas: tombol dihapus dari catatan.
     */
    @Override
    public void keyReleased(KeyEvent e) {
        int keyCode = e.getKeyCode();
        synchronized (pendingCommands) {
            downKeys.remove(keyCode);
            Iterator<HeldMove> it = heldMoves.iterator();
            while (it.hasNext()) {
                if (it.next().keyCode == keyCode) {
                    it.remove();
                }
            }
        }
    }

    /**
     * Dipanggil Swing setiap kali tombol ditekan. Event repeat dari OS (tombol sudah tercatat tertekan) diabaikan.
     * Pemetaan tombol memakai KeyboardInputHandler.translate, jadi tombol CLI dan GUI selalu sama
     * (termasuk M untuk TOGGLE_MUTE, karena VK_M sama dengan kode 'M').
     * Tombol gerak yang baru ditekan langsung dikirim, lalu dicatat sebagai tombol yang ditahan.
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
            if (!downKeys.add(keyCode)) {
                return;
            }
            pendingCommands.add(cmd);
            if (isMove(cmd)) {
                long nextRepeat = System.nanoTime() + REPEAT_INTERVAL_MILLIS * NANOS_PER_MILLI;
                heldMoves.add(new HeldMove(keyCode, cmd, nextRepeat));
            }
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

    /**
     * Catatan satu tombol gerak yang sedang ditahan: kode tombol, commandnya, dan waktu pengulangan berikutnya.
     */
    private static class HeldMove {
        private final int keyCode;
        private final InputCommand command;
        private long nextRepeatNanos;

        private HeldMove(int keyCode, InputCommand command, long nextRepeatNanos) {
            this.keyCode = keyCode;
            this.command = command;
            this.nextRepeatNanos = nextRepeatNanos;
        }
    }
}
