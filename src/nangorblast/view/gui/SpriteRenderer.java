package nangorblast.view.gui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;

import nangorblast.map.MapLoader;

/**
 * Menggambar setiap jenis objek di satu tile dengan bentuk Java2D sederhana (B01 tahap 1).
 * Semua method menerima koordinat piksel pojok kiri atas tile (px, py).
 */
public class SpriteRenderer {

    public static final int TILE_SIZE = 48;
    // Jarak tepi gambar dari pinggir tile.
    public static final int PADDING = 6;
    public static final float HALF_ALPHA = 0.5f;
    public static final Font ICON_FONT = new Font(Font.MONOSPACED, Font.BOLD, 18);
    public static final BasicStroke THIN_STROKE = new BasicStroke(2f);
    public static final BasicStroke THICK_STROKE = new BasicStroke(3f);
    public static final Font WARNING_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 28);

    /**
     * Menggambar tile dasar sesuai simbolnya. Tile lantai diberi warna selang-seling supaya grid terlihat.
     */
    public void drawTile(Graphics2D g, char symbol, int px, int py, boolean pendingClose, boolean alternate) {
        g.setColor(alternate ? Palette.SAND_ALT : Palette.SAND);
        g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
        switch (symbol) {
            case MapLoader.WATER:
                drawWater(g, px, py);
                break;
            case MapLoader.SWITCH:
                drawSwitch(g, px, py);
                break;
            case MapLoader.GATE_CLOSED:
                drawGate(g, px, py, true, pendingClose);
                break;
            case MapLoader.GATE_OPEN:
                drawGate(g, px, py, false, pendingClose);
                break;
            default:
                break;
        }
    }

    // Air: kotak biru dengan satu garis ombak.
    private void drawWater(Graphics2D g, int px, int py) {
        g.setColor(Palette.WATER);
        g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
        g.setColor(Palette.WATER_WAVE);
        Stroke old = g.getStroke();
        g.setStroke(THIN_STROKE);
        int midY = py + TILE_SIZE / 2;
        g.drawArc(px + PADDING, midY - PADDING, TILE_SIZE / 3, PADDING * 2, 0, 180);
        g.drawArc(px + TILE_SIZE / 2, midY - PADDING, TILE_SIZE / 3, PADDING * 2, 180, 180);
        g.setStroke(old);
    }

    // Switch: kerang setengah lingkaran.
    private void drawSwitch(Graphics2D g, int px, int py) {
        g.setColor(Palette.SWITCH);
        g.fillArc(px + PADDING, py + PADDING * 2, TILE_SIZE - PADDING * 2, TILE_SIZE - PADDING * 2, 0, 180);
        g.setColor(Palette.SWITCH_LIGHT);
        g.drawArc(px + PADDING, py + PADDING * 2, TILE_SIZE - PADDING * 2, TILE_SIZE - PADDING * 2, 0, 180);
    }

    /**
     * Gate CLOSED: 4 batang bambu. Gate OPEN: hanya 2 tiang di pinggir.
     * Gate yang menunggu tile kosong (pendingClose) digambar setengah transparan.
     */
    private void drawGate(Graphics2D g, int px, int py, boolean closed, boolean pendingClose) {
        Composite old = g.getComposite();
        if (pendingClose) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, HALF_ALPHA));
        }
        int barWidth = TILE_SIZE / 8;
        int gap = TILE_SIZE / 4;
        for (int i = 0; i < 4; i++) {
            boolean edgeBar = i == 0 || i == 3;
            if (closed || edgeBar) {
                int barX = px + gap / 2 + i * gap - barWidth / 2;
                g.setColor(Palette.GATE);
                g.fillRect(barX, py + 2, barWidth, TILE_SIZE - 4);
                g.setColor(Palette.GATE_LINE);
                g.drawRect(barX, py + 2, barWidth, TILE_SIZE - 4);
            }
        }
        g.setComposite(old);
    }

    // Exit: pelampung merah putih.
    public void drawExit(Graphics2D g, int px, int py) {
        int size = TILE_SIZE - PADDING * 2;
        g.setColor(Palette.EXIT_RED);
        g.fillOval(px + PADDING, py + PADDING, size, size);
        g.setColor(Palette.EXIT_WHITE);
        g.fillArc(px + PADDING, py + PADDING, size, size, 45, 90);
        g.fillArc(px + PADDING, py + PADDING, size, size, 225, 90);
        g.setColor(Palette.SAND);
        g.fillOval(px + TILE_SIZE / 2 - PADDING, py + TILE_SIZE / 2 - PADDING, PADDING * 2, PADDING * 2);
    }

    /**
     * Block: tembok karang (#), peti kayu (D), atau peti berlapis besi (R).
     */
    public void drawBlock(Graphics2D g, char symbol, int px, int py) {
        if (symbol == MapLoader.INDESTRUCTIBLE) {
            g.setColor(Palette.CORAL_SHADOW);
            g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
            g.setColor(Palette.CORAL);
            g.fillRoundRect(px, py, TILE_SIZE - 3, TILE_SIZE - 3, PADDING * 2, PADDING * 2);
            return;
        }
        g.setColor(Palette.CRATE);
        g.fillRect(px + 2, py + 2, TILE_SIZE - 4, TILE_SIZE - 4);
        g.setColor(Palette.CRATE_LINE);
        g.drawRect(px + 2, py + 2, TILE_SIZE - 4, TILE_SIZE - 4);
        g.drawLine(px + 2, py + 2, px + TILE_SIZE - 2, py + TILE_SIZE - 2);
        g.drawLine(px + TILE_SIZE - 2, py + 2, px + 2, py + TILE_SIZE - 2);
        if (symbol == MapLoader.REINFORCED) {
            g.setColor(Palette.IRON_PLATE);
            int plate = PADDING * 2;
            g.fillRect(px + 2, py + 2, plate, plate);
            g.fillRect(px + TILE_SIZE - 2 - plate, py + 2, plate, plate);
            g.fillRect(px + 2, py + TILE_SIZE - 2 - plate, plate, plate);
            g.fillRect(px + TILE_SIZE - 2 - plate, py + TILE_SIZE - 2 - plate, plate, plate);
        }
    }

    /**
     * Power-up: koin kuning dengan huruf simbolnya (+, f, s, r, h).
     */
    public void drawPowerUp(Graphics2D g, char symbol, int px, int py) {
        int size = TILE_SIZE - PADDING * 3;
        int offset = (TILE_SIZE - size) / 2;
        g.setColor(Palette.POWER_UP);
        g.fillOval(px + offset, py + offset, size, size);
        g.setColor(Palette.POWER_UP_ICON);
        drawCenteredText(g, String.valueOf(symbol), ICON_FONT, px, py);
    }

    /**
     * Bomb: lingkaran dengan warna sesuai jenisnya. Pumped lebih besar.
     */
    public void drawBomb(Graphics2D g, char symbol, int px, int py) {
        int padding = PADDING + 2;
        Color color = Palette.NORMAL_BOMB;
        if (symbol == FrameSnapshot.PUMPED_BOMB) {
            color = Palette.PUMPED_BOMB;
            padding = PADDING;
        } else if (symbol == FrameSnapshot.REMOTE_BOMB) {
            color = Palette.REMOTE_BOMB;
        }
        int size = TILE_SIZE - padding * 2;
        g.setColor(color);
        g.fillOval(px + padding, py + padding, size, size);
        g.setColor(Palette.FUSE_SPARK);
        g.fillOval(px + TILE_SIZE / 2 + PADDING, py + PADDING / 2, PADDING, PADDING);
    }

    // Ledakan: cipratan air biru muda.
    public void drawExplosion(Graphics2D g, int px, int py) {
        g.setColor(Palette.EXPLOSION_EDGE);
        g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
        g.setColor(Palette.EXPLOSION_CORE);
        g.fillOval(px + PADDING, py + PADDING, TILE_SIZE - PADDING * 2, TILE_SIZE - PADDING * 2);
    }

    // Warning serangan boss: tile merah transparan dengan tanda '!'.
    public void drawWarning(Graphics2D g, int px, int py) {
        g.setColor(Palette.WARNING);
        g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
        g.setColor(Color.WHITE);
        drawCenteredText(g, "!", WARNING_FONT, px, py);
    }

    // Gelembung Bubble Attack.
    public void drawBubble(Graphics2D g, int px, int py) {
        g.setColor(Palette.BUBBLE);
        g.fillOval(px + PADDING, py + PADDING, TILE_SIZE - PADDING * 2, TILE_SIZE - PADDING * 2);
        g.setColor(Color.WHITE);
        g.fillOval(px + PADDING * 2, py + PADDING * 2, PADDING, PADDING);
    }

    /**
     * Ubur-ubur: kubah dan tentakel. Chase Enemy berwarna merah muda, dan matanya terlihat saat mengejar.
     */
    public void drawEnemy(Graphics2D g, char symbol, int px, int py) {
        boolean chaseType = symbol == FrameSnapshot.CHASE_ENEMY || symbol == FrameSnapshot.CHASING_ENEMY;
        g.setColor(chaseType ? Palette.JELLY_CHASE : Palette.JELLY_PATROL);
        int domeWidth = TILE_SIZE - PADDING * 2;
        g.fillArc(px + PADDING, py + PADDING, domeWidth, domeWidth, 0, 180);
        Stroke old = g.getStroke();
        g.setStroke(THICK_STROKE);
        int tentacleTop = py + PADDING + domeWidth / 2;
        for (int i = 1; i <= 3; i++) {
            int tx = px + PADDING + i * domeWidth / 4;
            g.drawLine(tx, tentacleTop, tx, py + TILE_SIZE - PADDING);
        }
        g.setStroke(old);
        if (symbol == FrameSnapshot.CHASING_ENEMY) {
            g.setColor(Color.BLACK);
            g.fillOval(px + TILE_SIZE / 3, py + TILE_SIZE / 3, PADDING, PADDING);
            g.fillOval(px + TILE_SIZE * 2 / 3 - PADDING, py + TILE_SIZE / 3, PADDING, PADDING);
        }
    }

    /**
     * Leviathan: kepala bulat dengan sirip dan mata. Warnanya lebih gelap di fase 2.
     * Garis tepi putih saat sedang vulnerable.
     */
    public void drawBoss(Graphics2D g, FrameSnapshot.BossInfo boss, int px, int py) {
        boolean phaseTwo = boss.getPhase() >= 2;
        g.setColor(Palette.BOSS_FIN);
        int[] finX = {px + TILE_SIZE / 2 - PADDING, px + TILE_SIZE / 2, px + TILE_SIZE / 2 + PADDING};
        int[] finY = {py + PADDING * 2, py, py + PADDING * 2};
        g.fillPolygon(finX, finY, 3);
        g.setColor(phaseTwo ? Palette.BOSS_SCALE_PHASE_2 : Palette.BOSS_SCALE);
        g.fillOval(px + 2, py + PADDING, TILE_SIZE - 4, TILE_SIZE - PADDING - 2);
        g.setColor(phaseTwo ? Palette.BOSS_EYE_PHASE_2 : Palette.BOSS_EYE);
        g.fillOval(px + TILE_SIZE / 4, py + TILE_SIZE / 3, PADDING + 2, PADDING + 2);
        g.fillOval(px + TILE_SIZE * 3 / 4 - PADDING - 2, py + TILE_SIZE / 3, PADDING + 2, PADDING + 2);
        if (boss.isVulnerable()) {
            g.setColor(Color.WHITE);
            Stroke old = g.getStroke();
            g.setStroke(THICK_STROKE);
            g.drawOval(px + 2, py + PADDING, TILE_SIZE - 4, TILE_SIZE - PADDING - 2);
            g.setStroke(old);
        }
    }

    /**
     * Deeper (penyelam): badan sesuai warna player dan helm dengan kaca.
     * Saat invulnerable digambar setengah transparan.
     */
    public void drawPlayer(Graphics2D g, FrameSnapshot.PlayerInfo player, int px, int py) {
        Composite old = g.getComposite();
        if (player.isInvulnerable()) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, HALF_ALPHA));
        }
        g.setColor(suitColor(player.getIndex()));
        g.fillRoundRect(px + PADDING + 2, py + TILE_SIZE / 2, TILE_SIZE - PADDING * 2 - 4, TILE_SIZE / 2 - 4,
                PADDING, PADDING);
        int helmet = TILE_SIZE / 2 + 2;
        int helmetX = px + (TILE_SIZE - helmet) / 2;
        g.setColor(Palette.HELMET);
        g.fillOval(helmetX, py + 3, helmet, helmet);
        g.setColor(Palette.VISOR);
        g.fillOval(helmetX + PADDING, py + 3 + PADDING, helmet - PADDING * 2, helmet - PADDING * 2);
        g.setComposite(old);
    }

    /**
     * Warna baju player: kuning untuk P1, ungu untuk P2.
     */
    public Color suitColor(int playerIndex) {
        return playerIndex == 0 ? Palette.P1_SUIT : Palette.P2_SUIT;
    }

    private void drawCenteredText(Graphics2D g, String text, Font font, int px, int py) {
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();
        int textX = px + (TILE_SIZE - metrics.stringWidth(text)) / 2;
        int textY = py + (TILE_SIZE - metrics.getHeight()) / 2 + metrics.getAscent();
        g.drawString(text, textX, textY);
    }
}
