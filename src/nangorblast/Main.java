package nangorblast;

import java.io.IOException;

import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import nangorblast.audio.AudioManager;
import nangorblast.controller.GameController;
import nangorblast.core.GameLogger;
import nangorblast.input.KeyboardInputHandler;
import nangorblast.input.SwingInputHandler;
import nangorblast.view.CliView;
import nangorblast.view.SwingView;

/**
 * Titik masuk program Nangor Blast.
 * Tanpa argumen: mode CLI. Argumen GUI_ARGUMENT (dipakai "make run-gui"): mode GUI Swing (B01).
 * Audio (B06) aktif di kedua mode dan selalu ditutup saat program keluar.
 */
public class Main {

    public static final String GUI_ARGUMENT = "--gui";
    public static final String UNKNOWN_ARGUMENT = "Argumen tidak dikenal: ";

    public static void main(String[] args) {
        AudioManager audio = new AudioManager();
        // Audio dimuat di thread lain supaya jendela dan menu langsung muncul. Musik menu mulai begitu audio siap.
        audio.openInBackground();
        try {
            if (args.length > 0 && args[0].equals(GUI_ARGUMENT)) {
                runGui(audio);
            } else {
                runCli(args, audio);
            }
        } finally {
            audio.close();
        }
    }

    /**
     * Mode GUI: GameController yang sama dipakai dengan SwingView dan SwingInputHandler (DIP, kontrak no. 9).
     * Window selalu ditutup di blok finally, termasuk setelah tombol close window ditekan.
     */
    private static void runGui(AudioManager audio) {
        SwingInputHandler input = new SwingInputHandler();
        SwingView view = new SwingView(input, Thread.currentThread());
        view.setNavigationSound(() -> audio.playMenuSelect());
        view.setScoreTickSound(() -> audio.playScoreTick());
        view.setRankStampSound(() -> audio.playRankStamp());
        try {
            GameController controller = new GameController(view, input, audio);
            controller.setMapMakerView(view);
            controller.setMapSelectionView(view);
            controller.showMenu();
        } finally {
            view.close();
        }
    }

    /**
     * Membuka terminal, menjalankan mode CLI, lalu selalu mengembalikan terminal dari raw mode
     * dan menutupnya di blok finally, termasuk kalau terjadi exception.
     * Argumen yang tidak dikenal ditampilkan sebagai pesan error.
     */
    private static void runCli(String[] args, AudioManager audio) {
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
                GameController controller = new GameController(view, input, audio);
                // Menu 3 (Map Maker, B03) memakai CliView sebagai tampilan dan pembaca input teksnya.
                controller.setMapMakerView(view);
                // Start Game dan Co-op (menu 1 dan 2) bisa memilih map custom buatan Map Maker.
                controller.setMapSelectionView(view);
                controller.showMenu();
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