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
    public static final long REPEAT_INTERVAL_MILLIS = 16;
    // Lama penyimpanan ketukan gerak singkat jika tombol dilepas saat moveCooldown player belum habis.
    public static final long TAP_BUFFER_MILLIS = 180;
    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final int PLAYER_SLOTS = InputCommand.PLAYER_TWO + 1;

    private final Queue<InputCommand> pendingCommands;
    // Semua tombol yang sedang tertekan. Dipakai untuk membuang event repeat dari OS.
    private final Set<Integer> downKeys;
    // Tombol gerak yang sedang ditahan, urutan tekan: yang paling akhir ada di ujung list.
    private final LinkedList<HeldMove> heldMoves;
    // Ketukan gerak singkat per player yang menunggu moveCooldown selesai.
    private final BufferedMove[] bufferedMoves;
    private boolean repeatEnabled;

    public SwingInputHandler() {
        this.pendingCommands = new LinkedList<>();
        this.downKeys = new HashSet<>();
        this.heldMoves = new LinkedList<>();
        this.bufferedMoves = new BufferedMove[PLAYER_SLOTS];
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
            if (!enabled) {
                clearBufferedMoves();
            }
        }
    }

    /**
     * Dipanggil GameEngine di luar lock game saat sebuah perintah gerak berhasil memindahkan player.
     * Menandai tombol yang ditahan sudah menghasilkan langkah dan menghapus buffer ketukan agar satu
     * ketukan singkat tidak memicu langkah kedua.
     */
    public void notifyMoveExecuted(int playerIndex, PlayerAction action, boolean moved) {
        if (!moved || !isValidPlayerIndex(playerIndex)) {
            return;
        }
        synchronized (pendingCommands) {
            for (HeldMove held : heldMoves) {
                if (held.command.getPlayerIndex() == playerIndex
                        && held.command.getAction() == action) {
                    held.moved = true;
                }
            }
            BufferedMove buffered = bufferedMoves[playerIndex];
            if (buffered != null && buffered.command.getAction() == action) {
                bufferedMoves[playerIndex] = null;
            }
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
            clearBufferedMoves();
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
     * Untuk tiap player, tombol gerak yang terakhir ditahan diulang tiap REPEAT_INTERVAL_MILLIS.
     * Jika tidak ada tombol yang ditahan, ketukan singkat yang masih dalam TAP_BUFFER_MILLIS dicoba ulang
     * sampai player berhasil melangkah atau masa buffer habis. Dipanggil di dalam synchronized (pendingCommands).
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
            if (latest != null) {
                if (now - latest.nextRepeatNanos >= 0) {
                    pendingCommands.add(latest.command);
                    latest.nextRepeatNanos = now + REPEAT_INTERVAL_MILLIS * NANOS_PER_MILLI;
                }
                continue;
            }
            BufferedMove buffered = bufferedMoves[playerIndex];
            if (buffered != null) {
                if (now - buffered.expireNanos >= 0) {
                    bufferedMoves[playerIndex] = null;
                } else if (now - buffered.nextTryNanos >= 0) {
                    pendingCommands.add(buffered.command);
                    buffered.nextTryNanos = now + REPEAT_INTERVAL_MILLIS * NANOS_PER_MILLI;
                }
            }
        }
    }

    private boolean hasHeldMove(int playerIndex) {
        for (HeldMove held : heldMoves) {
            if (held.command.getPlayerIndex() == playerIndex) {
                return true;
            }
        }
        return false;
    }

    private void clearBufferedMoves() {
        for (int i = 0; i < bufferedMoves.length; i++) {
            bufferedMoves[i] = null;
        }
    }

    private static boolean isValidPlayerIndex(int playerIndex) {
        return playerIndex >= 0 && playerIndex < PLAYER_SLOTS;
    }

    private static boolean isMove(InputCommand cmd) {
        PlayerAction action = cmd.getAction();
        return action == PlayerAction.MOVE_UP || action == PlayerAction.MOVE_DOWN
                || action == PlayerAction.MOVE_LEFT || action == PlayerAction.MOVE_RIGHT;
    }

    /**
     * Dipanggil Swing saat tombol dilepas: tombol dihapus dari catatan. Jika tombol gerak dilepas cepat
     * sebelum sempat memindahkan player, arah tersebut disimpan singkat di tap buffer agar tidak hilang.
     */
    @Override
    public void keyReleased(KeyEvent e) {
        int keyCode = e.getKeyCode();
        synchronized (pendingCommands) {
            downKeys.remove(keyCode);
            HeldMove removed = null;
            Iterator<HeldMove> it = heldMoves.iterator();
            while (it.hasNext()) {
                HeldMove held = it.next();
                if (held.keyCode == keyCode) {
                    removed = held;
                    it.remove();
                }
            }
            if (removed != null && repeatEnabled && !removed.moved) {
                int playerIndex = removed.command.getPlayerIndex();
                if (isValidPlayerIndex(playerIndex) && !hasHeldMove(playerIndex)) {
                    long now = System.nanoTime();
                    bufferedMoves[playerIndex] = new BufferedMove(
                            removed.command,
                            now + TAP_BUFFER_MILLIS * NANOS_PER_MILLI,
                            now + REPEAT_INTERVAL_MILLIS * NANOS_PER_MILLI);
                }
            }
        }
    }

    /**
     * Dipanggil Swing setiap kali tombol ditekan. Event repeat dari OS (tombol sudah tercatat tertekan) diabaikan.
     * Pemetaan tombol memakai KeyboardInputHandler.translate, jadi tombol CLI dan GUI selalu sama
     * (termasuk M untuk TOGGLE_MUTE, karena VK_M sama dengan kode 'M').
     * Tombol gerak yang baru ditekan langsung dikirim, membatalkan tap buffer lama, lalu dicatat sebagai ditahan.
     * Tombol modifier (Shift, Ctrl, Alt) diabaikan supaya tidak memunculkan pesan error di menu.
     */
    @Override
    public void keyPressed(KeyEvent e) {
        int keyCode = e.getKeyCode();
        if (isModifierKey(keyCode)) {
            return;
        }
        InputCommand cmd = translateSwingKey(keyCode);
        if (cmd == null) {
            return;
        }
        synchronized (pendingCommands) {
            if (!downKeys.add(keyCode)) {
                return;
            }
            pendingCommands.add(cmd);
            if (isMove(cmd)) {
                int playerIndex = cmd.getPlayerIndex();
                if (isValidPlayerIndex(playerIndex)) {
                    bufferedMoves[playerIndex] = null;
                }
                long nextRepeat = System.nanoTime() + REPEAT_INTERVAL_MILLIS * NANOS_PER_MILLI;
                heldMoves.add(new HeldMove(keyCode, cmd, nextRepeat));
            }
        }
    }

    /**
     * Menerjemahkan tombol Swing: tombol panah dan Enter/Space dipetakan ke aksi navigasi menu GUI,
     * sedangkan tombol huruf, angka (termasuk numpad), dan Esc memakai pemetaan bersama KeyboardInputHandler.
     */
    private static InputCommand translateSwingKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_UP:
                return new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MENU_UP);
            case KeyEvent.VK_DOWN:
                return new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MENU_DOWN);
            case KeyEvent.VK_LEFT:
                return new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MENU_LEFT);
            case KeyEvent.VK_RIGHT:
                return new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MENU_RIGHT);
            case KeyEvent.VK_ENTER:
            case KeyEvent.VK_SPACE:
                return new InputCommand(InputCommand.PLAYER_ONE, PlayerAction.MENU_CONFIRM);
            default:
                return KeyboardInputHandler.translate(toTerminalKey(keyCode));
        }
    }

    /**
     * Mengubah kode tombol Swing menjadi kode karakter seperti yang dibaca terminal.
     * Kode VK huruf dan angka (termasuk numpad) sama dengan kode ASCII-nya, dan Esc sama dengan 27.
     * Tombol lain diubah menjadi 0 supaya translate menghasilkan command NONE.
     */
    private static int toTerminalKey(int keyCode) {
        boolean letter = keyCode >= KeyEvent.VK_A && keyCode <= KeyEvent.VK_Z;
        boolean digit = keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9;
        if (letter || digit) {
            return keyCode;
        }
        if (keyCode >= KeyEvent.VK_NUMPAD0 && keyCode <= KeyEvent.VK_NUMPAD9) {
            return '0' + (keyCode - KeyEvent.VK_NUMPAD0);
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
     * Catatan satu tombol gerak yang sedang ditahan: kode tombol, commandnya, waktu ulang, dan apakah sudah bergerak.
     */
    private static class HeldMove {
        private final int keyCode;
        private final InputCommand command;
        private long nextRepeatNanos;
        private boolean moved;

        private HeldMove(int keyCode, InputCommand command, long nextRepeatNanos) {
            this.keyCode = keyCode;
            this.command = command;
            this.nextRepeatNanos = nextRepeatNanos;
            this.moved = false;
        }
    }

    /**
     * Buffer ketukan gerak singkat yang dilepas sebelum moveCooldown player berakhir.
     */
    private static class BufferedMove {
        private final InputCommand command;
        private final long expireNanos;
        private long nextTryNanos;

        private BufferedMove(InputCommand command, long expireNanos, long nextTryNanos) {
            this.command = command;
            this.expireNanos = expireNanos;
            this.nextTryNanos = nextTryNanos;
        }
    }
}
