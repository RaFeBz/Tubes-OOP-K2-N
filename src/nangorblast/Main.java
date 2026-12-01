package nangorblast;

import java.io.IOException;

import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import nangorblast.controller.GameController;
import nangorblast.core.GameLogger;
import nangorblast.input.KeyboardInputHandler;
import nangorblast.view.CliView;

/**
 * Titik masuk program Nangor Blast.
 * Tanpa argumen: mode CLI. Argumen GUI_ARGUMENT (dipakai "make run-gui"): mode GUI (B01, belum tersedia).
 */
public class Main {

    public static final String GUI_ARGUMENT = "--gui";
    public static final String GUI_NOT_AVAILABLE = "Mode GUI belum tersedia. Jalankan \"make run\" untuk mode CLI.";
    public static final String UNKNOWN_ARGUMENT = "Argumen tidak dikenal: ";

    /**
     * Membuka terminal, menjalankan mode yang dipilih, lalu selalu mengembalikan terminal dari raw mode
     * dan menutupnya di blok finally, termasuk kalau terjadi exception.
     */
    public static void main(String[] args) {
        Terminal terminal = null;
        KeyboardInputHandler input = null;
        try {
            terminal = TerminalBuilder.builder().system(true).build();
            // Ctrl+C tidak langsung mematikan JVM. Thread utama di-interrupt, sehingga GameController berhenti
            // seperti memilih Exit (materi 13-2) dan blok finally di bawah sempat mengembalikan terminal.
            Thread mainThread = Thread.currentThread();
            terminal.handle(Terminal.Signal.INT, signal -> mainThread.interrupt());
            CliView view = new CliView(terminal);
            if (args.length == 0) {
                input = new KeyboardInputHandler(terminal);
                new GameController(view, input).showMenu();
            } else if (args[0].equals(GUI_ARGUMENT)) {
                view.showError(GUI_NOT_AVAILABLE);
            } else {
                view.showError(UNKNOWN_ARGUMENT + args[0]);
            }
        } catch (IOException e) {
            GameLogger.getInstance().error("Terminal tidak bisa dibuka", e);
        } finally {
            if (input != null) {
                input.close();
            }
            closeTerminal(terminal);
        }
    }

    private static void closeTerminal(Terminal terminal) {
        if (terminal == null) {
            return;
        }
        try {
            terminal.close();
        } catch (IOException e) {
            GameLogger.getInstance().error("Terminal gagal ditutup", e);
        }
    }
}
