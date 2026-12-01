package nangorblast.view.gui;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

import nangorblast.core.Game;
import nangorblast.core.GameState;

/**
 * Menggambar layar berbasis teks: menu utama, How to Play, menu pause, layar hasil, HUD, dan pesan error.
 * Isi teks dan nomor tombol sama dengan CliView, supaya mode CLI dan GUI dimainkan dengan cara yang sama.
 */
public class ScreenRenderer {

    public static final int HUD_HEIGHT = 72;
    public static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 44);
    public static final Font SUBTITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 22);
    public static final Font TEXT_FONT = new Font(Font.MONOSPACED, Font.BOLD, 15);
    public static final Font HUD_FONT = new Font(Font.MONOSPACED, Font.BOLD, 16);
    public static final int LINE_HEIGHT = 22;
    public static final int MARGIN = 24;
    public static final int TIMER_BAR_WIDTH = 160;
    public static final int TIMER_BAR_HEIGHT = 10;
    public static final double LOW_TIME_SECONDS = 60.0;
    // Jarak bar timer di bawah angka timer.
    public static final int TIMER_BAR_OFFSET = 8;

    private static final String[] MENU_LINES = {
        "1. Start Game",
        "2. Start Co-op",
        "3. Map Maker",
        "4. How to Play",
        "0. Exit",
        "",
        "Pilih menu (0-4)"
    };

    private static final String[] HOW_TO_PLAY_LINES = {
        "Tujuan: kalahkan 5 Normal Enemy dan boss Leviathan,",
        "lalu capai pintu keluar sebelum timer 300 detik habis.",
        "",
        "P1: W A S D gerak, B pasang bomb",
        "    R Normal, E Pumped, T Remote, Q ledakkan Remote",
        "P2: I J K L gerak, N pasang bomb",
        "    U Normal, O Pumped, Y Remote, P ledakkan Remote",
        "",
        "Menu utama: 1 Start, 2 Co-op, 3 Map Maker,",
        "            4 How to Play, 0 Exit",
        "Saat main : Esc atau X untuk pause",
        "Saat pause: 1 lanjut, 2 restart, 3 menu",
        "WIN/LOSE  : 1 main lagi, 2 menu",
        "",
        "Tekan tombol apa saja untuk kembali ke menu."
    };

    private static final String[] PAUSE_LINES = {
        "1. Lanjut",
        "2. Restart",
        "3. Kembali ke menu"
    };

    private static final String[] RESULT_CHOICES = {
        "1. Main lagi",
        "2. Kembali ke menu"
    };

    private final SpriteRenderer sprites;

    public ScreenRenderer(SpriteRenderer sprites) {
        this.sprites = sprites;
    }

    /**
     * Menu utama: judul, subjudul, dan daftar pilihan. Pesan error (kalau ada) tampil merah di bawahnya.
     */
    public void drawMenu(Graphics2D g, int width, int height, String error) {
        fillBackground(g, width, height);
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, "NANGOR BLAST", TITLE_FONT, width, height / 5);
        g.setColor(Palette.WATER_WAVE);
        drawCentered(g, "Blue Resort", SUBTITLE_FONT, width, height / 5 + LINE_HEIGHT * 2);
        g.setColor(Palette.HUD_TEXT);
        int y = drawLinesCentered(g, MENU_LINES, width, height / 5 + LINE_HEIGHT * 5);
        drawError(g, error, width, y + LINE_HEIGHT);
    }

    public void drawHowToPlay(Graphics2D g, int width, int height) {
        fillBackground(g, width, height);
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, "HOW TO PLAY", SUBTITLE_FONT, width, MARGIN * 2);
        g.setColor(Palette.HUD_TEXT);
        drawLinesLeft(g, HOW_TO_PLAY_LINES, MARGIN, MARGIN * 4);
    }

    /**
     * Menu pause: layar game digelapkan, lalu kotak pilihan di tengah.
     */
    public void drawPauseOverlay(Graphics2D g, int width, int height, String error) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, "PAUSE", TITLE_FONT, width, height / 3);
        g.setColor(Palette.HUD_TEXT);
        int y = drawLinesCentered(g, PAUSE_LINES, width, height / 3 + LINE_HEIGHT * 2);
        drawError(g, error, width, y + LINE_HEIGHT);
    }

    /**
     * Layar hasil: judul MENANG atau KALAH, score akhir, lalu pilihan main lagi atau kembali ke menu.
     */
    public void drawResult(Graphics2D g, FrameSnapshot snapshot, int width, int height, String error) {
        g.setColor(Palette.OVERLAY);
        g.fillRect(0, 0, width, height);
        boolean win = snapshot.getGameState() == GameState.WIN;
        g.setColor(win ? Palette.HUD_ACCENT : Palette.ERROR_TEXT);
        drawCentered(g, win ? "MENANG!" : "KALAH!", TITLE_FONT, width, height / 3);
        g.setColor(Palette.HUD_TEXT);
        String subtitle = win ? "Deeper berhasil keluar dari Blue Resort." : "Coba lagi, Deeper!";
        drawCentered(g, subtitle, TEXT_FONT, width, height / 3 + LINE_HEIGHT * 2);
        drawCentered(g, "Score akhir: " + snapshot.getScore(), SUBTITLE_FONT, width, height / 3 + LINE_HEIGHT * 4);
        int y = drawLinesCentered(g, RESULT_CHOICES, width, height / 3 + LINE_HEIGHT * 6);
        drawError(g, error, width, y + LINE_HEIGHT);
    }

    /**
     * HUD di atas map: per player nyawa, bomb tersedia, dan jenis bomb terpilih; score di tengah; timer di kanan.
     * Nyawa boss ditampilkan di bawah score selama boss masih ada.
     */
    public void drawHud(Graphics2D g, FrameSnapshot snapshot, int width) {
        g.setColor(Palette.HUD_BACKGROUND);
        g.fillRect(0, 0, width, HUD_HEIGHT);
        g.setFont(HUD_FONT);
        int y = LINE_HEIGHT;
        for (FrameSnapshot.PlayerInfo player : snapshot.getPlayers()) {
            g.setColor(sprites.suitColor(player.getIndex()));
            int freeBombs = Math.max(0, player.getBombCapacity() - player.getActiveBombs());
            String line = "P" + (player.getIndex() + 1)
                    + " Nyawa:" + player.getLives()
                    + " Bomb:" + freeBombs + "/" + player.getBombCapacity()
                    + " " + player.getSelectedBomb();
            g.drawString(line, MARGIN / 2, y);
            y += LINE_HEIGHT;
        }
        g.setColor(Palette.HUD_ACCENT);
        drawCentered(g, "Score " + snapshot.getScore(), HUD_FONT, width, LINE_HEIGHT * 2);
        drawTimer(g, snapshot.getTimer(), width);
        FrameSnapshot.BossInfo boss = snapshot.getBoss();
        if (boss != null) {
            g.setColor(Palette.HUD_TEXT);
            drawCentered(g, "Leviathan HP " + boss.getHealth(), HUD_FONT, width, LINE_HEIGHT * 3);
        }
    }

    // Timer berupa angka dan bar. Bar menjadi merah saat sisa waktu di bawah LOW_TIME_SECONDS.
    private void drawTimer(Graphics2D g, double timer, int width) {
        int barX = width - TIMER_BAR_WIDTH - MARGIN / 2;
        g.setFont(HUD_FONT);
        g.setColor(Palette.HUD_TEXT);
        g.drawString("Timer " + (int) timer, barX, LINE_HEIGHT);
        g.drawRect(barX, LINE_HEIGHT + TIMER_BAR_OFFSET, TIMER_BAR_WIDTH, TIMER_BAR_HEIGHT);
        double ratio = Math.min(1.0, timer / Game.START_TIMER);
        g.setColor(timer < LOW_TIME_SECONDS ? Palette.ERROR_TEXT : Palette.WATER_WAVE);
        g.fillRect(barX + 1, LINE_HEIGHT + TIMER_BAR_OFFSET + 1, (int) ((TIMER_BAR_WIDTH - 1) * ratio),
                TIMER_BAR_HEIGHT - 1);
    }

    private void drawError(Graphics2D g, String error, int width, int y) {
        if (error == null) {
            return;
        }
        g.setColor(Palette.ERROR_TEXT);
        // Pesan bisa berisi beberapa baris (misalnya error map lalu "tekan tombol apa saja").
        drawLinesCentered(g, error.split("\n"), width, y);
    }

    private void fillBackground(Graphics2D g, int width, int height) {
        g.setColor(Palette.HUD_BACKGROUND);
        g.fillRect(0, 0, width, height);
    }

    private void drawCentered(Graphics2D g, String text, Font font, int width, int y) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (width - metrics.stringWidth(text)) / 2, y);
    }

    /**
     * Menggambar beberapa baris di tengah layar. Mengembalikan posisi y setelah baris terakhir.
     */
    private int drawLinesCentered(Graphics2D g, String[] lines, int width, int startY) {
        int y = startY;
        for (String line : lines) {
            drawCentered(g, line, TEXT_FONT, width, y);
            y += LINE_HEIGHT;
        }
        return y;
    }

    private void drawLinesLeft(Graphics2D g, String[] lines, int x, int startY) {
        g.setFont(TEXT_FONT);
        int y = startY;
        for (String line : lines) {
            g.drawString(line, x, y);
            y += LINE_HEIGHT;
        }
    }
}
