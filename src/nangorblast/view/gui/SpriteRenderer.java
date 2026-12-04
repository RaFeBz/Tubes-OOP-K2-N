package nangorblast.view.gui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;

import nangorblast.bonus.Achievement;
import nangorblast.map.MapLoader;

/**
 * Menggambar setiap objek di satu tile (B01 tahap 2). Bentuk dasarnya sprite pixel art dari SpriteLibrary,
 * lalu animasinya dihitung dari jam animasi (detik): ombak bergeser, bomb berdenyut, power-up melayang,
 * player berkedip saat invulnerable, dan aura boss saat vulnerable.
 * Semua method menerima koordinat piksel pojok kiri atas tile (px, py).
 */
public class SpriteRenderer {

    public static final int TILE_SIZE = 48;
    // Satu piksel sprite 16 x 16 menjadi kotak 3 x 3 di layar.
    public static final int SCALE = TILE_SIZE / SpriteLibrary.SIZE;
    public static final int ICON_SCALE = 2;
    public static final float HALF_ALPHA = 0.5f;
    public static final float DIM_ALPHA = 0.3f;
    public static final Font WARNING_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 30);
    public static final BasicStroke THICK_STROKE = new BasicStroke(3f);

    // Kecepatan animasi
    public static final double WATER_DRIFT_PIXELS_PER_SECOND = 4.0;
    public static final double FRAME_SECONDS = 0.35;
    public static final double WALK_FRAME_SECONDS = 0.12;
    public static final double BLINK_PER_SECOND = 10.0;
    public static final double WARNING_PULSE_SPEED = 12.0;
    public static final double FLOAT_SPEED = 3.0;
    public static final int FLOAT_PIXELS = 4;
    public static final double BOMB_PULSE_SPEED = 6.0;
    public static final double BOMB_FAST_PULSE_SPEED = 20.0;
    public static final double BOMB_PULSE_AMOUNT = 0.08;
    // Fuse di bawah angka ini membuat bomb berdenyut lebih cepat (tanda hampir meledak).
    public static final double FUSE_WARNING_SECONDS = 1.0;
    public static final double REMOTE_BLINK_SECONDS = 0.5;
    public static final double TSUNAMI_FLOW_SPEED = 24.0;
    public static final int TSUNAMI_BASE_ALPHA = 225;
    public static final int TSUNAMI_EDGE_GLOW_ALPHA = 235;
    public static final int TSUNAMI_SPRAY_COUNT = 3;

    private final SpriteLibrary library;

    public SpriteRenderer() {
        this.library = new SpriteLibrary();
    }

    // ===== Tile =====

    /**
     * Lantai pasir. Tile selang-seling dicerminkan supaya pola titik pasir tidak terlihat berulang.
     */
    public void drawFloor(Graphics2D g, int px, int py, boolean alternate) {
        library.getSand().draw(g, px, py, SCALE, alternate);
    }

    /**
     * Air dengan ombak yang bergeser terus ke kanan. Baris yang berbeda digeser berbeda supaya tidak kaku.
     */
    public void drawWater(Graphics2D g, int px, int py, int row, double time) {
        int offset = (int) (time * WATER_DRIFT_PIXELS_PER_SECOND) + row * 5;
        library.getWater().drawWrapped(g, px, py, SCALE, offset);
    }

    /**
     * Switch kerang. Setelah Gate berubah, kerang bercahaya sebentar sebagai tanda Switch baru diinjak.
     */
    public void drawSwitch(Graphics2D g, int px, int py, boolean glowing, double time) {
        drawFloor(g, px, py, false);
        if (glowing) {
            int alpha = 120 + (int) (80 * Math.sin(time * WARNING_PULSE_SPEED));
            g.setColor(Palette.withAlpha(Palette.SWITCH_LIGHT, alpha));
            g.fillOval(px + SCALE, py + SCALE * 3, TILE_SIZE - SCALE * 2, TILE_SIZE - SCALE * 4);
        }
        library.getShell().draw(g, px, py, SCALE, false);
    }

    /**
     * Gerbang bambu di atas pasir. Gate yang menunggu tile kosong (pendingClose) digambar terbuka, ditambah
     * bayangan gerbang tertutup setengah transparan, sebagai tanda "akan menutup".
     */
    public void drawGate(Graphics2D g, int px, int py, char symbol, boolean pendingClose) {
        drawFloor(g, px, py, false);
        boolean closed = symbol == MapLoader.GATE_CLOSED;
        library.getGate(closed).draw(g, px, py, SCALE, false);
        if (pendingClose && !closed) {
            drawWithAlpha(g, library.getGate(true), px, py, HALF_ALPHA);
        }
    }

    /**
     * Exit pelampung. Setelah semua enemy dan boss kalah, pelampung bersinar emas dan berkedip (hadiah).
     */
    public void drawExit(Graphics2D g, int px, int py, boolean open, double time) {
        if (open) {
            int alpha = 110 + (int) (90 * Math.sin(time * FLOAT_SPEED * 2));
            g.setColor(Palette.withAlpha(Palette.POWER_UP, alpha));
            g.fillOval(px - SCALE, py - SCALE, TILE_SIZE + SCALE * 2, TILE_SIZE + SCALE * 2);
        }
        library.getBuoy().draw(g, px, py, SCALE, false);
    }

    // ===== Block =====

    /**
     * Tembok karang (#), peti kayu (D), atau peti kayu dengan pelat besi di keempat sudut (R).
     */
    public void drawBlock(Graphics2D g, char symbol, int px, int py) {
        if (symbol == MapLoader.INDESTRUCTIBLE) {
            library.getCoral().draw(g, px, py, SCALE, false);
            return;
        }
        library.getCrate().draw(g, px, py, SCALE, false);
        if (symbol == MapLoader.REINFORCED) {
            drawIronPlate(g, px + SCALE, py + SCALE);
            drawIronPlate(g, px + TILE_SIZE - SCALE * 5, py + SCALE);
            drawIronPlate(g, px + SCALE, py + TILE_SIZE - SCALE * 5);
            drawIronPlate(g, px + TILE_SIZE - SCALE * 5, py + TILE_SIZE - SCALE * 5);
        }
    }

    // Pelat besi 4 x 4 piksel sprite dengan outline dan satu paku terang.
    private void drawIronPlate(Graphics2D g, int x, int y) {
        int size = SCALE * 4;
        g.setColor(Palette.OUTLINE);
        g.fillRect(x, y, size, size);
        g.setColor(Palette.IRON_PLATE);
        g.fillRect(x + SCALE, y + SCALE, SCALE * 2, SCALE * 2);
        g.setColor(Palette.WHITE);
        g.fillRect(x + SCALE, y + SCALE, SCALE, SCALE);
    }

    // ===== Objek di atas tile =====

    /**
     * Bayangan oval di bawah entity supaya terlihat berdiri di atas lantai, bukan menempel.
     */
    public void drawShadow(Graphics2D g, int px, int py) {
        g.setColor(Palette.SHADOW);
        g.fillOval(px + SCALE * 3, py + TILE_SIZE - SCALE * 4, TILE_SIZE - SCALE * 6, SCALE * 3);
    }

    /**
     * Power-up: koin emas dengan ikon, melayang naik turun pelan. seed membuat tiap koin tidak bergerak serempak.
     */
    public void drawPowerUp(Graphics2D g, char symbol, int px, int py, double time, int seed) {
        int lift = (int) Math.round(Math.sin(time * FLOAT_SPEED + seed) * FLOAT_PIXELS);
        drawShadow(g, px, py);
        int coinSize = SpriteLibrary.SIZE * ICON_SCALE;
        int coinX = px + (TILE_SIZE - coinSize) / 2;
        int coinY = py + (TILE_SIZE - coinSize) / 2 - lift;
        library.getCoin().draw(g, coinX, coinY, ICON_SCALE, false);
        PixelSprite icon = library.getPowerUpIcon(symbol);
        if (icon != null) {
            int iconSize = SpriteLibrary.ICON_SIZE * ICON_SCALE;
            icon.draw(g, coinX + (coinSize - iconSize) / 2, coinY + (coinSize - iconSize) / 2, ICON_SCALE, false);
        }
    }

    /**
     * Bomb berdenyut (membesar dan mengecil). Saat sisa fuse di bawah FUSE_WARNING_SECONDS denyutnya jauh lebih
     * cepat. Normal dan Pumped punya sumbu dengan percikan, Remote punya lampu yang berkedip.
     */
    public void drawBomb(Graphics2D g, char symbol, double fuseLeft, int px, int py, double time) {
        boolean remote = symbol == FrameSnapshot.REMOTE_BOMB;
        double speed = !remote && fuseLeft < FUSE_WARNING_SECONDS ? BOMB_FAST_PULSE_SPEED : BOMB_PULSE_SPEED;
        double pulse = 1.0 + BOMB_PULSE_AMOUNT * Math.sin(time * speed);
        drawShadow(g, px, py);
        Graphics2D copy = (Graphics2D) g.create();
        try {
            // Skala di sekitar pusat tile, jadi bomb membesar ke segala arah.
            copy.translate(px + TILE_SIZE / 2.0, py + TILE_SIZE / 2.0);
            copy.scale(pulse, pulse);
            copy.translate(-TILE_SIZE / 2.0, -TILE_SIZE / 2.0);
            library.getBomb(symbol).draw(copy, 0, 0, SCALE, false);
            if (remote) {
                boolean lightOn = ((int) (time / REMOTE_BLINK_SECONDS)) % 2 == 0;
                drawPixel(copy, 0, 0, 8, 3, lightOn ? Palette.REMOTE_LIGHT_ON : Palette.REMOTE_LIGHT_OFF);
                drawPixel(copy, 0, 0, 8, 2, Palette.OUTLINE);
            } else {
                drawFuse(copy, time);
            }
        } finally {
            copy.dispose();
        }
    }

    // Sumbu 3 piksel di kanan atas bomb, dengan percikan yang berganti warna 2 frame.
    private void drawFuse(Graphics2D g, double time) {
        drawPixel(g, 0, 0, 10, 3, Palette.FUSE);
        drawPixel(g, 0, 0, 11, 2, Palette.FUSE);
        boolean sparkFrame = animationFrame(time, 1.0 / BLINK_PER_SECOND) == 0;
        if (sparkFrame) {
            drawPixel(g, 0, 0, 12, 1, Palette.FUSE_SPARK);
        } else {
            drawPixel(g, 0, 0, 13, 0, Palette.WHITE);
            drawPixel(g, 0, 0, 12, 1, Palette.FUSE_SPARK);
        }
    }

    /**
     * Ledakan berupa cipratan air. life = sisa umur (1 baru muncul, 0 hampir hilang): warnanya memudar dan
     * butiran air terlempar makin jauh dari tengah tile. Tile pusat punya inti putih lebih besar.
     */
    public void drawExplosion(Graphics2D g, FrameSnapshot.Cell cell, int px, int py) {
        double life = Math.max(0.0, Math.min(1.0, cell.getValue()));
        int alpha = 110 + (int) (145 * life);
        g.setColor(Palette.withAlpha(Palette.EXPLOSION_EDGE, alpha));
        g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
        boolean center = cell.getSymbol() == FrameSnapshot.EXPLOSION_CENTER;
        int coreInset = center ? SCALE * 2 : SCALE * 4;
        g.setColor(Palette.withAlpha(Palette.EXPLOSION_CORE, alpha));
        g.fillOval(px + coreInset, py + coreInset, TILE_SIZE - coreInset * 2, TILE_SIZE - coreInset * 2);
        // 4 butiran air bergerak keluar ke arah pojok tile.
        int spread = (int) ((1.0 - life) * SCALE * 5);
        int middle = TILE_SIZE / 2 - SCALE;
        g.setColor(Palette.withAlpha(Palette.WHITE, alpha));
        g.fillRect(px + middle - spread, py + middle - spread, SCALE * 2, SCALE * 2);
        g.fillRect(px + middle + spread, py + middle - spread, SCALE * 2, SCALE * 2);
        g.fillRect(px + middle - spread, py + middle + spread, SCALE * 2, SCALE * 2);
        g.fillRect(px + middle + spread, py + middle + spread, SCALE * 2, SCALE * 2);
    }

    /**
     * Warning serangan boss: tile merah yang berdenyut dengan tanda '!' di tengah.
     */
    public void drawWarning(Graphics2D g, int px, int py, double time) {
        double wave = 0.5 + 0.5 * Math.sin(time * WARNING_PULSE_SPEED);
        g.setColor(Palette.withAlpha(Palette.WARNING, 70 + (int) (100 * wave)));
        g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
        g.setColor(Palette.withAlpha(Palette.WARNING, 230));
        g.drawRect(px + 1, py + 1, TILE_SIZE - 3, TILE_SIZE - 3);
        g.setFont(WARNING_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int textX = px + (TILE_SIZE - metrics.stringWidth("!")) / 2;
        int textY = py + (TILE_SIZE - metrics.getHeight()) / 2 + metrics.getAscent();
        g.setColor(Palette.OUTLINE);
        g.drawString("!", textX + 2, textY + 2);
        g.setColor(Palette.WHITE);
        g.drawString("!", textX, textY);
    }

    /**
     * Area serangan boss saat ACTIVE (dibaca dari tile yang dikunci boss). Gayanya mengikuti bentuk serangan:
     * - ATTACK_WAVE (Tsunami): air gelap dengan garis buih yang bergerak;
     * - ATTACK_SPLASH (Tail Splash, Angler Smash): cipratan putih dengan cincin yang melebar;
     * - ATTACK_TRAIL (Bubble Attack): hanya jejak titik, karena damage ada di posisi gelembung.
     */
    public void drawAttack(Graphics2D g, char style, int px, int py, double time) {
        if (style == FrameSnapshot.ATTACK_WAVE) {
            drawTsunami(g, px, py, px / TILE_SIZE, py / TILE_SIZE, true, true, true, time);
        } else if (style == FrameSnapshot.ATTACK_SPLASH) {
            g.setColor(Palette.withAlpha(Palette.EXPLOSION_EDGE, 190));
            g.fillRect(px, py, TILE_SIZE, TILE_SIZE);
            double ring = (time * 2.0) % 1.0;
            int inset = (int) ((1.0 - ring) * TILE_SIZE / 2);
            Stroke old = g.getStroke();
            g.setStroke(THICK_STROKE);
            g.setColor(Palette.withAlpha(Palette.WHITE, (int) (230 * (1.0 - ring))));
            g.drawOval(px + inset, py + inset, TILE_SIZE - inset * 2, TILE_SIZE - inset * 2);
            g.setStroke(old);
        } else if (style == FrameSnapshot.ATTACK_TRAIL) {
            g.setColor(Palette.withAlpha(Palette.BUBBLE, 120));
            g.fillOval(px + TILE_SIZE / 2 - SCALE, py + TILE_SIZE / 2 - SCALE, SCALE * 2, SCALE * 2);
        }
    }

    /**
     * Menggambar satu tile ombak Tsunami bergaya pixel-art 16-bit yang hidup dan menyambung antar tile:
     * 3 lapis arus bergelombang cepat (biru dalam, cyan elektrik, puncak busa putih) mengikuti arah
     * jalur (horizontal atau vertikal), ditambah highlight cyan dan percikan buih di tepi luar jalur.
     */
    public void drawTsunami(Graphics2D g, int px, int py, int tileX, int tileY,
            boolean horizontal, boolean edgeStart, boolean edgeEnd, double time) {
        int grid = SpriteLibrary.SIZE;
        int flowBase = (horizontal ? tileX : tileY) * grid;
        int crossBase = (horizontal ? tileY : tileX) * grid;
        double flowShift = time * TSUNAMI_FLOW_SPEED;

        // Lapis 1: dasar biru samudra dalam menutup penuh area bahaya.
        g.setColor(Palette.withAlpha(Palette.TSUNAMI_DEEP, TSUNAMI_BASE_ALPHA));
        g.fillRect(px, py, TILE_SIZE, TILE_SIZE);

        // Lapis 2 dan 3: arus biru terang, pita cyan elektrik bergelombang, dan puncak busa putih berkilau.
        for (int u = 0; u < grid; u++) {
            double globalU = flowBase + u;
            double swellPhase = globalU * 0.34 - flowShift * 0.55;
            double midPhase = globalU * 0.46 - flowShift * 0.85 + crossBase * 0.25;
            double crestPhase = globalU * 0.58 - flowShift * 1.15;

            int midBand = 4 + (int) Math.round(Math.sin(swellPhase) * 2.0);
            drawOrientedRun(g, px, py, horizontal, u, midBand, 8, Palette.withAlpha(Palette.TSUNAMI_MID, 215));

            int ribbon1 = clampGrid(3 + (int) Math.round(Math.sin(midPhase) * 1.6), grid - 2);
            int ribbon2 = clampGrid(8 + (int) Math.round(Math.sin(crestPhase + 1.4) * 2.1), grid - 2);
            int ribbon3 = clampGrid(12 + (int) Math.round(Math.sin(swellPhase + 2.8) * 1.5), grid - 2);
            drawOrientedRun(g, px, py, horizontal, u, ribbon1, 2, Palette.TSUNAMI_CYAN);
            drawOrientedRun(g, px, py, horizontal, u, ribbon2, 2, Palette.TSUNAMI_CYAN);
            drawOrientedRun(g, px, py, horizontal, u, ribbon3, 2, Palette.TSUNAMI_CYAN);

            if (Math.cos(crestPhase + 1.4) > 0.15) {
                drawOrientedPixel(g, px, py, horizontal, u, ribbon2, Palette.TSUNAMI_FOAM);
                if (Math.cos(crestPhase + 1.4) > 0.65) {
                    drawOrientedPixel(g, px, py, horizontal, u, Math.max(0, ribbon2 - 1), Palette.WHITE);
                }
            }
            if (Math.cos(midPhase) > 0.35) {
                drawOrientedPixel(g, px, py, horizontal, u, ribbon1, Palette.TSUNAMI_FOAM);
            }
            if (Math.cos(swellPhase + 2.8) > 0.35) {
                drawOrientedPixel(g, px, py, horizontal, u, ribbon3 + 1, Palette.TSUNAMI_FOAM);
            }

            // Garis buih putih melesat cepat di sepanjang arus.
            int streakPos = ((int) Math.floor(globalU - flowShift * 1.35)) % 7;
            if (streakPos < 0) {
                streakPos += 7;
            }
            if (streakPos == 0) {
                int streakV = 2 + Math.abs((flowBase / grid + u * 3) % (grid - 4));
                drawOrientedPixel(g, px, py, horizontal, u, streakV, Palette.WHITE);
            }
        }

        // Highlight cahaya cyan dan partikel percikan buih di sepanjang tepi luar jalur Tsunami.
        int edgeAlpha = 185 + (int) (50 * (0.5 + 0.5 * Math.sin(time * WARNING_PULSE_SPEED)));
        Color edgeGlow = Palette.withAlpha(Palette.TSUNAMI_CYAN, Math.min(TSUNAMI_EDGE_GLOW_ALPHA, edgeAlpha));
        Color edgeCore = Palette.withAlpha(Palette.TSUNAMI_FOAM, edgeAlpha);
        if (edgeStart) {
            drawTsunamiEdge(g, px, py, horizontal, true, flowBase, time, edgeGlow, edgeCore);
        }
        if (edgeEnd) {
            drawTsunamiEdge(g, px, py, horizontal, false, flowBase, time, edgeGlow, edgeCore);
        }
    }

    private void drawTsunamiEdge(Graphics2D g, int px, int py, boolean horizontal, boolean startSide,
            int flowBase, double time, Color glowColor, Color foamColor) {
        int grid = SpriteLibrary.SIZE;
        int edgeV = startSide ? 0 : grid - 1;
        int innerV = startSide ? 1 : grid - 2;
        int outerV = startSide ? -1 : grid;

        if (horizontal) {
            g.setColor(glowColor);
            g.fillRect(px, py + edgeV * SCALE, TILE_SIZE, SCALE);
            g.setColor(Palette.withAlpha(Palette.TSUNAMI_CYAN, 110));
            g.fillRect(px, py + innerV * SCALE, TILE_SIZE, SCALE);
        } else {
            g.setColor(glowColor);
            g.fillRect(px + edgeV * SCALE, py, SCALE, TILE_SIZE);
            g.setColor(Palette.withAlpha(Palette.TSUNAMI_CYAN, 110));
            g.fillRect(px + innerV * SCALE, py, SCALE, TILE_SIZE);
        }

        for (int i = 0; i < TSUNAMI_SPRAY_COUNT; i++) {
            double cycle = (time * 3.8 + i * 0.37 + (flowBase * 0.11)) % 1.0;
            int u = ((int) Math.floor(cycle * grid + i * 5)) % grid;
            boolean highHop = Math.sin(cycle * Math.PI) > 0.45;
            int dropV = highHop ? outerV : edgeV;
            drawOrientedPixel(g, px, py, horizontal, u, dropV, highHop ? Palette.WHITE : foamColor);
            if (highHop && u + 1 < grid) {
                drawOrientedPixel(g, px, py, horizontal, u + 1, edgeV, foamColor);
            }
        }
    }

    private void drawOrientedRun(Graphics2D g, int px, int py, boolean horizontal,
            int u, int vStart, int thickness, Color color) {
        int grid = SpriteLibrary.SIZE;
        int clampedStart = Math.max(0, Math.min(grid - 1, vStart));
        int clampedLen = Math.min(thickness, grid - clampedStart);
        if (clampedLen <= 0) {
            return;
        }
        g.setColor(color);
        if (horizontal) {
            g.fillRect(px + u * SCALE, py + clampedStart * SCALE, SCALE, clampedLen * SCALE);
        } else {
            g.fillRect(px + clampedStart * SCALE, py + u * SCALE, clampedLen * SCALE, SCALE);
        }
    }

    private void drawOrientedPixel(Graphics2D g, int px, int py, boolean horizontal, int u, int v, Color color) {
        g.setColor(color);
        if (horizontal) {
            g.fillRect(px + u * SCALE, py + v * SCALE, SCALE, SCALE);
        } else {
            g.fillRect(px + v * SCALE, py + u * SCALE, SCALE, SCALE);
        }
    }

    private static int clampGrid(int value, int max) {
        return Math.max(0, Math.min(max, value));
    }

    /**
     * Gelembung Bubble Attack yang sedang terbang, sedikit bergoyang.
     */
    public void drawBubble(Graphics2D g, int px, int py, double time) {
        int wobble = (int) Math.round(Math.sin(time * BOMB_FAST_PULSE_SPEED) * SCALE);
        int size = TILE_SIZE - SCALE * 4 + wobble;
        int offset = (TILE_SIZE - size) / 2;
        g.setColor(Palette.BUBBLE);
        g.fillOval(px + offset, py + offset, size, size);
        Stroke old = g.getStroke();
        g.setStroke(THICK_STROKE);
        g.setColor(Palette.WATER_DARK);
        g.drawOval(px + offset, py + offset, size, size);
        g.setStroke(old);
        g.setColor(Palette.WHITE);
        g.fillRect(px + offset + SCALE * 2, py + offset + SCALE * 2, SCALE * 2, SCALE * 2);
    }

    // ===== Makhluk =====

    /**
     * Ubur-ubur: 2 frame tentakel bergantian dan naik turun pelan. Chase Enemy berwarna merah muda.
     * Mata merah dan alis marah muncul saat Chase Enemy sedang mengejar (state CHASE).
     */
    public void drawEnemy(Graphics2D g, char symbol, int px, int py, double time, int seed) {
        boolean chaseType = symbol == FrameSnapshot.CHASE_ENEMY || symbol == FrameSnapshot.CHASING_ENEMY;
        int frame = animationFrame(time + seed * FRAME_SECONDS, FRAME_SECONDS);
        int bob = frame == 0 ? 0 : -SCALE;
        drawShadow(g, px, py);
        library.getJelly(chaseType, frame).draw(g, px, py + bob, SCALE, false);
        if (symbol == FrameSnapshot.CHASING_ENEMY) {
            drawPixel(g, px, py + bob, 5, 5, Palette.OUTLINE);
            drawPixel(g, px, py + bob, 10, 5, Palette.OUTLINE);
            drawPixel(g, px, py + bob, 6, 6, Palette.ANGRY_EYE);
            drawPixel(g, px, py + bob, 9, 6, Palette.ANGRY_EYE);
        } else {
            drawPixel(g, px, py + bob, 6, 6, Palette.OUTLINE);
            drawPixel(g, px, py + bob, 9, 6, Palette.OUTLINE);
        }
    }

    /**
     * Leviathan: 2 frame (sirip dan ekor bergerak), menghadap kiri atau kanan, warna lebih gelap di fase 2.
     * Saat vulnerable dikelilingi aura putih berdenyut dengan kilauan yang berputar. Saat kena damage digambar
     * sebagai siluet putih sebentar.
     */
    public void drawBoss(Graphics2D g, FrameSnapshot.BossInfo boss, int px, int py, AnimationState anim) {
        double time = anim.getTime();
        if (boss.isVulnerable()) {
            drawVulnerableAura(g, px, py, time);
        }
        drawShadow(g, px, py);
        int frame = animationFrame(time, FRAME_SECONDS);
        PixelSprite sprite = library.getLeviathan(boss.getPhase(), frame, anim.isBossFlashing());
        sprite.draw(g, px, py, SCALE, anim.isBossFacingLeft());
    }

    private void drawVulnerableAura(Graphics2D g, int px, int py, double time) {
        double pulse = 0.5 + 0.5 * Math.sin(time * WARNING_PULSE_SPEED);
        g.setColor(Palette.withAlpha(Palette.WHITE, 60 + (int) (90 * pulse)));
        g.fillOval(px - SCALE * 2, py - SCALE * 2, TILE_SIZE + SCALE * 4, TILE_SIZE + SCALE * 4);
        // 4 kilauan kecil berputar mengelilingi boss.
        double radius = TILE_SIZE / 2.0 + SCALE;
        g.setColor(Palette.WHITE);
        for (int i = 0; i < 4; i++) {
            double angle = time * FLOAT_SPEED + i * Math.PI / 2.0;
            int sparkX = (int) (px + TILE_SIZE / 2.0 + Math.cos(angle) * radius) - SCALE / 2;
            int sparkY = (int) (py + TILE_SIZE / 2.0 + Math.sin(angle) * radius) - SCALE / 2;
            g.fillRect(sparkX, sparkY, SCALE * 2, SCALE * 2);
        }
    }

    /**
     * Deeper (penyelam). Saat berjalan, 2 frame kaki bergantian. Saat diam, badan naik turun pelan (bernapas).
     * Saat invulnerable, player berkedip (digambar setengah dari waktu).
     */
    public void drawPlayer(Graphics2D g, FrameSnapshot.PlayerInfo player, int px, int py, AnimationState anim) {
        double time = anim.getTime();
        if (player.isInvulnerable() && animationFrame(time, 1.0 / BLINK_PER_SECOND) == 1) {
            return;
        }
        int index = player.getIndex();
        int frame = 0;
        int bob = 0;
        if (anim.isWalking(index)) {
            frame = animationFrame(time, WALK_FRAME_SECONDS);
        } else if (animationFrame(time, FRAME_SECONDS * 2) == 1) {
            bob = -SCALE;
        }
        drawShadow(g, px, py);
        library.getDiver(index, frame).draw(g, px, py + bob, SCALE, anim.isFacingLeft(index));
    }

    /**
     * Warna baju player: kuning untuk P1, ungu untuk P2. Dipakai juga untuk label HUD.
     */
    public Color suitColor(int playerIndex) {
        return playerIndex == 0 ? Palette.P1_SUIT : Palette.P2_SUIT;
    }

    // ===== Ikon HUD dan legenda =====

    /**
     * Deeper diam, untuk legenda How to Play dan dekorasi layar judul.
     */
    public void drawPlayerIcon(Graphics2D g, int playerIndex, int px, int py) {
        drawPlayerIcon(g, playerIndex, px, py, false);
    }

    /**
     * Deeper diam dengan opsi menghadap kiri untuk komposisi layar judul.
     */
    public void drawPlayerIcon(Graphics2D g, int playerIndex, int px, int py, boolean facingLeft) {
        drawShadow(g, px, py);
        library.getDiver(playerIndex, 0).draw(g, px, py, SCALE, facingLeft);
    }

    /**
     * Ikon achievement 12 x 12 (atau ikon gembok jika unlocked false) dengan skala piksel tertentu.
     */
    public void drawAchievementIcon(Graphics2D g, Achievement achievement, boolean unlocked, int x, int y, int scale) {
        PixelSprite sprite = unlocked ? library.getAchievementIcon(achievement) : library.getLockedAchievementIcon();
        sprite.draw(g, x, y, scale, false);
    }

    /**
     * Ikon medali leaderboard 12 x 12 (#1 mahkota emas, #2 perak, #3 perunggu).
     */
    public void drawMedalIcon(Graphics2D g, int rankIndex, int x, int y, int scale) {
        PixelSprite sprite = library.getMedalIcon(rankIndex);
        if (sprite != null) {
            sprite.draw(g, x, y, scale, false);
        }
    }

    /**
     * Ikon mini 12 x 12 untuk baris menu utama.
     */
    public void drawMenuIcon(Graphics2D g, int menuIndex, int x, int y, int scale) {
        PixelSprite sprite = library.getMenuIcon(menuIndex);
        if (sprite != null) {
            sprite.draw(g, x, y, scale, false);
        }
    }

    /**
     * Leviathan fase 1 dengan animasi sirip, untuk legenda How to Play.
     */
    public void drawBossIcon(Graphics2D g, int px, int py, double time) {
        drawShadow(g, px, py);
        library.getLeviathan(1, animationFrame(time, FRAME_SECONDS), false).draw(g, px, py, SCALE, false);
    }

    /**
     * Ikon hati kecil (16 x 16 piksel layar) untuk nyawa di HUD.
     */
    public void drawHeartIcon(Graphics2D g, int x, int y) {
        library.getHeartIcon().draw(g, x, y, ICON_SCALE, false);
    }

    /**
     * Ikon bomb kecil (16 x 16 piksel layar). Kalau dim true, ikon diredupkan (bomb sedang terpakai).
     */
    public void drawBombIcon(Graphics2D g, char symbol, int x, int y, boolean dim) {
        PixelSprite sprite = library.getBomb(symbol);
        if (dim) {
            drawWithAlpha(g, sprite, x, y, DIM_ALPHA, 1);
        } else {
            sprite.draw(g, x, y, 1, false);
        }
    }

    // ===== Helper =====

    /**
     * Nomor frame (0 atau 1) yang berganti setiap frameSeconds detik.
     */
    private int animationFrame(double time, double frameSeconds) {
        return ((int) (time / frameSeconds)) % 2;
    }

    /**
     * Mengisi satu piksel sprite (kotak SCALE x SCALE) di kolom col dan baris row dari pojok (px, py).
     */
    private void drawPixel(Graphics2D g, int px, int py, int col, int row, Color color) {
        g.setColor(color);
        g.fillRect(px + col * SCALE, py + row * SCALE, SCALE, SCALE);
    }

    private void drawWithAlpha(Graphics2D g, PixelSprite sprite, int px, int py, float alpha) {
        drawWithAlpha(g, sprite, px, py, alpha, SCALE);
    }

    private void drawWithAlpha(Graphics2D g, PixelSprite sprite, int px, int py, float alpha, int scale) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        sprite.draw(g, px, py, scale, false);
        g.setComposite(old);
    }
}
