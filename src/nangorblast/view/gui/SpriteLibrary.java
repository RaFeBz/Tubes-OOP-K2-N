package nangorblast.view.gui;

import java.awt.Color;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import nangorblast.bonus.Achievement;

/**
 * Semua sprite pixel art GUI, dibuat sekali saat GUI mulai (B01 tahap 2).
 * Gambar ditulis sebagai array String 16 x 16: satu karakter satu piksel, '.' transparan.
 * Huruf menunjuk warna di legend. Setiap material memakai 3 nada (gelap, tengah, terang) dan outline 'K'.
 * Sprite yang bentuknya geometris (bomb, koin, pelampung, gerbang) dibuat lewat rumus, bukan diketik manual.
 */
public class SpriteLibrary {

    public static final int SIZE = 16;
    public static final int ICON_SIZE = 8;
    public static final int UI_ICON_SIZE = 12;

    // ===== Data pixel art yang diketik manual =====

    private static final String[] SAND = {
        "2222222222222222",
        "2222232222222222",
        "2222222222221222",
        "2122222222222222",
        "2222222223222222",
        "2222222222222222",
        "2222212222222232",
        "2222222222222222",
        "2232222222222222",
        "2222222221222222",
        "2222222222222222",
        "2222322222222222",
        "2222222222223222",
        "2212222222222222",
        "2222222232222222",
        "2222222222222222"
    };

    private static final String[] WATER = {
        "5555555555555555",
        "5555555555555555",
        "5566655555555555",
        "5655565555566655",
        "4555554555655565",
        "5555555556555554",
        "5555555555555555",
        "5555555555555555",
        "5555555555555555",
        "5555555555555555",
        "5555556665555555",
        "5555565556555666",
        "6555654555655655",
        "5555455555545555",
        "5555555555555555",
        "5555555555555555"
    };

    private static final String[] CORAL = {
        "KKKKKKKKKKKKKKKK",
        "KppppppCCCCCCCcK",
        "KpCCCCCCCCCCCCcK",
        "KpCCcCCCCCCpCCcK",
        "KCCcKcCCCCCCCCcK",
        "KCCCcCCCCCCCCCcK",
        "KCCCCCCCCcCCCCcK",
        "KCCCCCCCcKcCCCcK",
        "KCCpCCCCCcCCCCcK",
        "KCCCCCCCCCCCCCcK",
        "KCCCCCcCCCCCpCcK",
        "KCCCCcKcCCCCCCcK",
        "KCCCCCcCCCCCCCcK",
        "KCCCCCCCCCCCCCcK",
        "KccccccccccccccK",
        "KKKKKKKKKKKKKKKK"
    };

    private static final String[] CRATE = {
        "KKKKKKKKKKKKKKKK",
        "KnnnnnnnnnnnnnnK",
        "KnBBBBBBBBBBBBbK",
        "KnbnBBBBBBBBnbbK",
        "KnBbnBBBBBBnbBbK",
        "KnBBbnBBBBnbBBbK",
        "KbbbbbbbbbbbbbbK",
        "KnBBBBbnnbBBBBbK",
        "KnBBBBbnnbBBBBbK",
        "KbbbbbbbbbbbbbbK",
        "KnBBbnBBBBnbBBbK",
        "KnBbnBBBBBBnbBbK",
        "KnbnBBBBBBBBnbbK",
        "KnBBBBBBBBBBBBbK",
        "KbbbbbbbbbbbbbbK",
        "KKKKKKKKKKKKKKKK"
    };

    private static final String[] SHELL = {
        "................",
        "................",
        "................",
        "................",
        "......KKKK......",
        "....KKqSSqKK....",
        "...KqSsSSsSqK...",
        "..KqSsSqqSsSqK..",
        "..KSsSSqqSSsSK..",
        ".KSsSSSqqSSSsSK.",
        ".KsSSsSqqSsSSsK.",
        ".KSSsSSqqSSsSSK.",
        "..KKKKKKKKKKKK..",
        "................",
        "................",
        "................"
    };

    // Deeper menghadap kanan. Frame A diam, frame B langkah kaki.
    private static final String[] DIVER_A = {
        "................",
        ".....KKKKK......",
        "....KlllMMK.....",
        "...KlMMKKKKK....",
        "...KlMKVVVVvK...",
        "...KMMKVlVVvK...",
        "...KmMKvvvvvK...",
        "....KmMKKKKKK...",
        "..KiKKYYYYuK....",
        ".KiiKyYYYYYuK...",
        ".KiiKyYYYYYYKK..",
        ".KiiKyyYYYYYK...",
        "..KKKyyyyyyK....",
        "....KyyKKyyK....",
        "....KyyK.KyyK...",
        "....KKKK.KKKK..."
    };

    private static final String[] DIVER_B = {
        "................",
        ".....KKKKK......",
        "....KlllMMK.....",
        "...KlMMKKKKK....",
        "...KlMKVVVVvK...",
        "...KMMKVlVVvK...",
        "...KmMKvvvvvK...",
        "....KmMKKKKKK...",
        "..KiKKYYYYuK....",
        ".KiiKyYYYYYuK...",
        ".KiiKyYYYYYYKK..",
        ".KiiKyyYYYYYK...",
        "..KKKyyyyyyK....",
        "....KyyKKyyK....",
        "...KyyK..KyyK...",
        "...KKKK...KKKK.."
    };

    // Ubur-ubur. Frame A dan B berbeda di tentakel supaya terlihat bergoyang.
    private static final String[] JELLY_A = {
        "................",
        "................",
        ".....KKKKKK.....",
        "...KKkkJJJJKK...",
        "..KkkJJJJJJJjK..",
        ".KkJJJJJJJJJJjK.",
        ".KkJJJJJJJJJJjK.",
        ".KJJJJJJJJJJJjK.",
        ".KjjjjjjjjjjjjK.",
        ".KKKKKKKKKKKKKK.",
        "..Kj.Kj.Kj.Kj...",
        "...Kj.Kj.Kj.Kj..",
        "..Kj.Kj.Kj.Kj...",
        "...Kj.Kj.Kj.Kj..",
        "..Kj.Kj.Kj.Kj...",
        "................"
    };

    private static final String[] JELLY_B = {
        "................",
        "................",
        ".....KKKKKK.....",
        "...KKkkJJJJKK...",
        "..KkkJJJJJJJjK..",
        ".KkJJJJJJJJJJjK.",
        ".KkJJJJJJJJJJjK.",
        ".KJJJJJJJJJJJjK.",
        ".KjjjjjjjjjjjjK.",
        ".KKKKKKKKKKKKKK.",
        "...Kj.Kj.Kj.Kj..",
        "..Kj.Kj.Kj.Kj...",
        "...Kj.Kj.Kj.Kj..",
        "..Kj.Kj.Kj.Kj...",
        "...Kj.Kj.Kj.Kj..",
        "................"
    };

    // Leviathan menghadap kanan: sirip di atas, kepala dan mata di kanan, lekukan tubuh di kiri bawah.
    private static final String[] LEVIATHAN_A = {
        "........FF......",
        ".......FfF......",
        "......FfKKKKK...",
        ".....KKDDDDDeK..",
        "....KDDDDDDDDeK.",
        "....KDDDDDDKEEK.",
        "....KDDDDDDDKEK.",
        "...KDDDDDDDDDDDK",
        "...KdDDDDDDWdWdK",
        "..KdddDDDDKKKKK.",
        ".KdDDDdddK......",
        "KdDKKDDdK.......",
        "KDdK.KDdK.......",
        "KDdK..KdDK......",
        ".KddKKKddK......",
        "..KKK..KK......."
    };

    private static final String[] LEVIATHAN_B = {
        ".......FF.......",
        "......FfFF......",
        "......FfKKKKK...",
        ".....KKDDDDDeK..",
        "....KDDDDDDDDeK.",
        "....KDDDDDDKEEK.",
        "....KDDDDDDDKEK.",
        "...KDDDDDDDDDDDK",
        "...KdDDDDDDWdWdK",
        "..KdddDDDDKKKKK.",
        ".KdDDDdddK......",
        "KdDKKDDdK.......",
        "KDdK.KdDK.......",
        ".KDdK.KdDK......",
        "..KddKKddK......",
        "...KKK.KK......."
    };

    // Ikon 8 x 8 di atas koin power-up.
    private static final String[] ICON_BOMB_UP = {
        "..KKKK..",
        "..KWWK..",
        "KKKWWKKK",
        "KWWWWWWK",
        "KWWWWWWK",
        "KKKWWKKK",
        "..KWWK..",
        "..KKKK.."
    };

    private static final String[] ICON_FIRE_UP = {
        "...K....",
        "..KWK...",
        "..KWWK..",
        ".KWWWK..",
        ".KWWWWK.",
        "KWWKWWK.",
        "KWWWWWWK",
        ".KKKKKK."
    };

    private static final String[] ICON_SPEED_UP = {
        "..KKK...",
        "..KWK...",
        "..KWK...",
        "..KWKK..",
        ".KWWWWK.",
        "KWWWWWWK",
        "KKKKKKKK",
        "........"
    };

    private static final String[] ICON_REMOTE = {
        "......K.",
        ".....KWK",
        "....KWK.",
        "...KWK..",
        "KKKKKK..",
        "KWWWWK..",
        "KWKWWK..",
        "KKKKKK.."
    };

    private static final String[] ICON_HEART = {
        ".KK..KK.",
        "KWWKKWWK",
        "KWWWWWWK",
        "KWWWWWWK",
        ".KWWWWK.",
        "..KWWK..",
        "...KK...",
        "........"
    };

    // Ikon 12 x 12 untuk 7 achievement, gembok terkunci, medali leaderboard, dan ikon baris menu.
    private static final String[] ACH_EXPLOSION = {
        ".....KK.....",
        "....KORK....",
        "..KKOGGK.K..",
        "..KOGlGOKK..",
        ".KROlWlGOK..",
        "KROGlWWlORK.",
        "KROlWWlGORK.",
        ".KROGlGORK..",
        "..KROGGORK..",
        "..KKROORKK..",
        "....KKKK....",
        "............"
    };

    private static final String[] ACH_GOTTA_BOMB = {
        ".....KK.....",
        "...KKRRKK...",
        "..KmmRRmmK..",
        ".KmmmRRmmmK.",
        ".KmmKmmKmmK.",
        "KRRRRWWWRRRK",
        ".KmmmmmmmmK.",
        "..KKKKKKKK..",
        "..Km.KK.mK..",
        "...K.RR.K...",
        ".....KK.....",
        "............"
    };

    private static final String[] ACH_PLUS_ULTRA = {
        "....K..K....",
        "...KOKKOK...",
        "..KGlKKlGK..",
        ".KOGlKKlGOK.",
        "KRRROGGORRRK",
        "KRlRRRRRRrRK",
        "KRRRRRRRRrRK",
        ".KRRRRRRrRK.",
        "..KRRRRrRK..",
        "...KRRrRK...",
        "....KrrK....",
        ".....KK....."
    };

    private static final String[] ACH_ULTRA_INSTINCT = {
        ".....KK.....",
        "...KKCCKK...",
        "..KCWWWWCK..",
        ".KCWWllWWCK.",
        ".KCUWllWUCK.",
        ".KCUUWWUUCK.",
        ".KCUUUUuUCK.",
        "..KCUUuUCK..",
        "..KCUUuUCK..",
        "...KCUUCK...",
        "....KCCK....",
        ".....KK....."
    };

    private static final String[] ACH_SPEEDRUN = {
        "....KKKK....",
        "....KGGK....",
        ".....KK.....",
        "..KKKKKKKK..",
        ".KGGWWWWGGK.",
        ".KGWWWRWWGK.",
        ".KGWWRWWWGK.",
        ".KGWWKWWWGK.",
        ".KGGWWWWGGK.",
        "..KgGGGGgK..",
        "...KKKKKK...",
        "............"
    };

    private static final String[] ACH_ZA_WARUDO = {
        ".KKKKKKKKKK.",
        ".KllGGGGggK.",
        "..KKKKKKKK..",
        "..KCWWWWCK..",
        "...KCCCCK...",
        "....KccK....",
        "....KccK....",
        "...KCWWCK...",
        "..KCCCCCCK..",
        "..KKKKKKKK..",
        ".KllGGGGggK.",
        ".KKKKKKKKKK."
    };

    private static final String[] ACH_OMAE_WA = {
        "........KO..",
        ".......KOlK.",
        "....KKKKK...",
        "..KKDDDDKK..",
        ".KDDWWWWDDK.",
        ".KDWWWWWWDK.",
        ".KDWKWWKWDK.",
        ".KDDWWWWDDK.",
        ".KdDDWKDDdK.",
        "..KKddddKK..",
        "....KKKK....",
        "............"
    };

    private static final String[] ACH_LOCKED = {
        "....KKKK....",
        "...KLLLLK...",
        "..KLKKKKLK..",
        "..KLK..KLK..",
        ".KKKKKKKKKK.",
        ".KLLMMMMMkK.",
        ".KLMKKKKMkK.",
        ".KLMKkkKMkK.",
        ".KLMKKKKMkK.",
        ".KMMkKKkMkK.",
        ".KkkkkkkkkK.",
        "..KKKKKKKK.."
    };

    private static final String[] MEDAL_GOLD = {
        "............",
        ".....KK.....",
        ".KK.KllK.KK.",
        "KGlKKllKKGlK",
        "KGlKGGGGKGlK",
        "KGGGlGGlGGgK",
        "KGRGGGGGGGRK",
        "KGGGGGGGGggK",
        ".KggggggggK.",
        ".KllGGGGggK.",
        "..KKKKKKKK..",
        "............"
    };

    private static final String[] MEDAL_SILVER = {
        "..KK....KK..",
        "..KUKKKKUK..",
        "...KUUUUK...",
        "....KKKK....",
        "..KKxxxxKK..",
        ".KxxSSSSssK.",
        ".KxSSxxSSsK.",
        ".KxSSSSSSsK.",
        ".KSSssssSSK.",
        "..KKssssKK..",
        "....KKKK....",
        "............"
    };

    private static final String[] MEDAL_BRONZE = {
        "..KK....KK..",
        "..KRKKKKRK..",
        "...KRRRRK...",
        "....KKKK....",
        "..KKnnnnKK..",
        ".KnnBBBBbbK.",
        ".KnBBnnBBbK.",
        ".KnBBBBBBbK.",
        ".KBBbbbbBBK.",
        "..KKbbbbKK..",
        "....KKKK....",
        "............"
    };

    private static final String[] MENU_START = {
        "........KO..",
        ".......KOlK.",
        "....KKKKK...",
        "..KKDDDDKK..",
        ".KDDxSDDDdK.",
        ".KDxSDDDDDK.",
        ".KDDDDDDDdK.",
        ".KDDDDDDddK.",
        ".KdDDDDdddK.",
        "..KKddddKK..",
        "....KKKK....",
        "............"
    };

    private static final String[] MENU_COOP = {
        "............",
        "..KKK..KKK..",
        ".KlllKKlllK.",
        ".KlUUKKlUUK.",
        "..KKK..KKK..",
        ".KGGGKKPPPK.",
        ".KGGgKKPPPK.",
        ".KGGgKKPPPK.",
        "..KKK..KKK..",
        "..KgK..KPK..",
        "..KKK..KKK..",
        "............"
    };

    private static final String[] MENU_MAPMAKER = {
        ".KKKKKKKKKK.",
        ".KhhhhhhhhK.",
        ".KhFFFFFFfK.",
        ".KhfFhhFffK.",
        ".KffffffffK.",
        ".KhFFffFFfK.",
        ".KhFFffFFfK.",
        ".KffffffffK.",
        ".KhfFhhFffK.",
        ".KhFFFFFFfK.",
        ".KffffffffK.",
        ".KKKKKKKKKK."
    };

    private static final String[] MENU_HELP = {
        "..KKKKKKKK..",
        ".KUUCCCCUUK.",
        ".KUWWWWWWUK.",
        ".KUUUWWUUUK.",
        ".KUUWWUUUUK.",
        ".KUUWWUUUUK.",
        ".KUUUUUUUUK.",
        ".KUUWWUUUUK.",
        ".KUUWWUUUUK.",
        ".KuuUUUUuuK.",
        "..KKKKKKKK..",
        "............"
    };

    private static final String[] MENU_EXIT = {
        ".KKKKKKK....",
        ".KhhhhhK....",
        ".KhFFFfK.K..",
        ".KhFFFfKRKK.",
        ".KhFFfKRRRK.",
        ".KhFFRRRRRRK",
        ".KhFFfKRRRK.",
        ".KhFFFfKRKK.",
        ".KhFFFfK.K..",
        ".KfffffK....",
        ".KKKKKKK....",
        "............"
    };

    // Simbol power-up sama dengan PowerUpType.getSymbol().
    private static final char BOMB_UP_SYMBOL = '+';
    private static final char FIRE_UP_SYMBOL = 'f';
    private static final char SPEED_UP_SYMBOL = 's';
    private static final char REMOTE_SYMBOL = 'r';
    private static final char HEART_SYMBOL = 'h';

    // Ukuran bentuk geometris (dalam piksel sprite).
    private static final double SMALL_BOMB_RADIUS = 5.5;
    private static final double BIG_BOMB_RADIUS = 6.5;
    private static final double COIN_RADIUS = 7.0;
    private static final double BUOY_OUTER = 7.5;
    private static final double BUOY_INNER = 3.0;

    private final PixelSprite sand;
    private final PixelSprite water;
    private final PixelSprite coral;
    private final PixelSprite crate;
    private final PixelSprite shell;
    private final PixelSprite gateClosed;
    private final PixelSprite gateOpen;
    private final PixelSprite buoy;
    private final PixelSprite[] diverP1;
    private final PixelSprite[] diverP2;
    private final PixelSprite[] jellyPatrol;
    private final PixelSprite[] jellyChase;
    private final PixelSprite[] leviathan;
    private final PixelSprite[] leviathanPhaseTwo;
    private final PixelSprite[] leviathanFlash;
    private final PixelSprite normalBomb;
    private final PixelSprite pumpedBomb;
    private final PixelSprite remoteBomb;
    private final Map<Character, PixelSprite> powerUps;
    private final PixelSprite heartIcon;
    private final PixelSprite coin;
    private final Map<Achievement, PixelSprite> achievementIcons;
    private final PixelSprite lockedAchievementIcon;
    private final PixelSprite[] medalIcons;
    private final PixelSprite[] menuIcons;

    /**
     * Membangun semua sprite. Kalau ada data sprite yang salah ketik, PixelSprite langsung melempar exception.
     */
    public SpriteLibrary() {
        Map<Character, Color> legend = baseLegend();
        this.sand = new PixelSprite(SAND, legend);
        this.water = new PixelSprite(WATER, legend);
        this.coral = new PixelSprite(CORAL, legend);
        this.crate = new PixelSprite(CRATE, legend);
        this.shell = new PixelSprite(SHELL, legend);
        this.gateClosed = new PixelSprite(gateRows(true), legend);
        this.gateOpen = new PixelSprite(gateRows(false), legend);
        this.buoy = new PixelSprite(buoyRows(), legend);
        this.diverP1 = twoFrames(DIVER_A, DIVER_B, legend);
        this.diverP2 = twoFrames(DIVER_A, DIVER_B,
                recolor(legend, 'y', Palette.P2_SUIT_DARK, 'Y', Palette.P2_SUIT, 'u', Palette.P2_SUIT_LIGHT));
        this.jellyPatrol = twoFrames(JELLY_A, JELLY_B, legend);
        this.jellyChase = twoFrames(JELLY_A, JELLY_B,
                recolor(legend, 'j', Palette.JELLY_CHASE_DARK, 'J', Palette.JELLY_CHASE, 'k', Palette.JELLY_CHASE_LIGHT));
        this.leviathan = twoFrames(LEVIATHAN_A, LEVIATHAN_B, legend);
        Map<Character, Color> phaseTwo = recolor(legend, 'd', Palette.BOSS_SCALE_PHASE_2_DARK,
                'D', Palette.BOSS_SCALE_PHASE_2, 'e', Palette.BOSS_SCALE_PHASE_2_LIGHT);
        phaseTwo.put('E', Palette.BOSS_EYE_PHASE_2);
        this.leviathanPhaseTwo = twoFrames(LEVIATHAN_A, LEVIATHAN_B, phaseTwo);
        this.leviathanFlash = new PixelSprite[] {
            leviathan[0].silhouette(Palette.WHITE), leviathan[1].silhouette(Palette.WHITE)
        };
        String[] smallBall = ballRows(SMALL_BOMB_RADIUS);
        this.normalBomb = new PixelSprite(smallBall, legend);
        this.pumpedBomb = new PixelSprite(ballRows(BIG_BOMB_RADIUS),
                recolor(legend, 'o', Palette.PUMPED_BOMB_DARK, 'O', Palette.PUMPED_BOMB, 'w', Palette.PUMPED_BOMB_LIGHT));
        this.remoteBomb = new PixelSprite(smallBall,
                recolor(legend, 'o', Palette.REMOTE_BOMB_DARK, 'O', Palette.REMOTE_BOMB, 'w', Palette.REMOTE_BOMB_LIGHT));
        this.powerUps = new HashMap<>();
        powerUps.put(BOMB_UP_SYMBOL, new PixelSprite(ICON_BOMB_UP, legend));
        powerUps.put(FIRE_UP_SYMBOL, new PixelSprite(ICON_FIRE_UP, legend));
        powerUps.put(SPEED_UP_SYMBOL, new PixelSprite(ICON_SPEED_UP, legend));
        powerUps.put(REMOTE_SYMBOL, new PixelSprite(ICON_REMOTE, legend));
        powerUps.put(HEART_SYMBOL, new PixelSprite(ICON_HEART, legend));
        Map<Character, Color> redHeart = new HashMap<>(legend);
        redHeart.put('W', Palette.EXIT_RED);
        this.heartIcon = new PixelSprite(ICON_HEART, redHeart);
        this.coin = new PixelSprite(shadedDisc(COIN_RADIUS, 't', 'A', 'a'), legend);

        Map<Character, Color> uiLegend = uiIconLegend();
        this.achievementIcons = new EnumMap<>(Achievement.class);
        achievementIcons.put(Achievement.EXPLOSION, new PixelSprite(ACH_EXPLOSION, uiLegend));
        achievementIcons.put(Achievement.GOTTA_BOMB_EM_ALL, new PixelSprite(ACH_GOTTA_BOMB, uiLegend));
        achievementIcons.put(Achievement.PLUS_ULTRA, new PixelSprite(ACH_PLUS_ULTRA, uiLegend));
        achievementIcons.put(Achievement.ULTRA_INSTINCT, new PixelSprite(ACH_ULTRA_INSTINCT, uiLegend));
        achievementIcons.put(Achievement.SPEEDRUN_ANY_PERCENT, new PixelSprite(ACH_SPEEDRUN, uiLegend));
        achievementIcons.put(Achievement.ZA_WARUDO, new PixelSprite(ACH_ZA_WARUDO, uiLegend));
        achievementIcons.put(Achievement.OMAE_WA_MOU_SHINDEIRU, new PixelSprite(ACH_OMAE_WA, uiLegend));
        this.lockedAchievementIcon = new PixelSprite(ACH_LOCKED, uiLegend);
        this.medalIcons = new PixelSprite[] {
            new PixelSprite(MEDAL_GOLD, uiLegend),
            new PixelSprite(MEDAL_SILVER, uiLegend),
            new PixelSprite(MEDAL_BRONZE, uiLegend)
        };
        this.menuIcons = new PixelSprite[] {
            new PixelSprite(MENU_START, uiLegend),
            new PixelSprite(MENU_COOP, uiLegend),
            new PixelSprite(MENU_MAPMAKER, uiLegend),
            new PixelSprite(MENU_HELP, uiLegend),
            new PixelSprite(MENU_EXIT, uiLegend)
        };
    }

    private static Map<Character, Color> uiIconLegend() {
        Map<Character, Color> map = new HashMap<>();
        map.put('K', Palette.OUTLINE);
        map.put('W', Palette.WHITE);
        map.put('g', Palette.MEDAL_GOLD_DARK);
        map.put('G', Palette.MEDAL_GOLD);
        map.put('l', Palette.MEDAL_GOLD_LIGHT);
        map.put('s', Palette.MEDAL_SILVER_DARK);
        map.put('S', Palette.MEDAL_SILVER);
        map.put('x', Palette.MEDAL_SILVER_LIGHT);
        map.put('b', Palette.MEDAL_BRONZE_DARK);
        map.put('B', Palette.MEDAL_BRONZE);
        map.put('n', Palette.MEDAL_BRONZE_LIGHT);
        map.put('r', Palette.EXIT_RED_DARK);
        map.put('R', Palette.EXIT_RED);
        map.put('O', Palette.FIRE_ORANGE);
        map.put('u', Palette.VISOR_DARK);
        map.put('U', Palette.VISOR);
        map.put('c', Palette.ICE_DARK);
        map.put('C', Palette.ICE_CYAN);
        map.put('P', Palette.P2_SUIT);
        map.put('m', Palette.JELLY_CHASE);
        map.put('k', Palette.LOCK_DARK);
        map.put('M', Palette.LOCK_MID);
        map.put('L', Palette.LOCK_LIGHT);
        map.put('d', Palette.NORMAL_BOMB_DARK);
        map.put('D', Palette.NORMAL_BOMB);
        map.put('f', Palette.CRATE_LINE);
        map.put('F', Palette.CRATE);
        map.put('h', Palette.CRATE_LIGHT);
        return map;
    }

    /**
     * Legend dasar: setiap huruf di data sprite dipetakan ke satu warna Palette.
     */
    private static Map<Character, Color> baseLegend() {
        Map<Character, Color> map = new HashMap<>();
        map.put('K', Palette.OUTLINE);
        map.put('W', Palette.WHITE);
        // Pasir dan air
        map.put('1', Palette.SAND_DARK);
        map.put('2', Palette.SAND);
        map.put('3', Palette.SAND_LIGHT);
        map.put('4', Palette.WATER_DARK);
        map.put('5', Palette.WATER);
        map.put('6', Palette.WATER_WAVE);
        // Karang, kayu, bambu, kerang, pelampung
        map.put('c', Palette.CORAL_SHADOW);
        map.put('C', Palette.CORAL);
        map.put('p', Palette.CORAL_LIGHT);
        map.put('b', Palette.CRATE_LINE);
        map.put('B', Palette.CRATE);
        map.put('n', Palette.CRATE_LIGHT);
        map.put('g', Palette.GATE_LINE);
        map.put('G', Palette.GATE);
        map.put('h', Palette.GATE_LIGHT);
        map.put('s', Palette.SWITCH_DARK);
        map.put('S', Palette.SWITCH);
        map.put('q', Palette.SWITCH_LIGHT);
        map.put('r', Palette.EXIT_RED_DARK);
        map.put('R', Palette.EXIT_RED);
        // Deeper
        map.put('y', Palette.P1_SUIT_DARK);
        map.put('Y', Palette.P1_SUIT);
        map.put('u', Palette.P1_SUIT_LIGHT);
        map.put('m', Palette.HELMET_DARK);
        map.put('M', Palette.HELMET);
        map.put('l', Palette.HELMET_LIGHT);
        map.put('v', Palette.VISOR_DARK);
        map.put('V', Palette.VISOR);
        map.put('i', Palette.IRON_PLATE);
        // Ubur-ubur
        map.put('j', Palette.JELLY_PATROL_DARK);
        map.put('J', Palette.JELLY_PATROL);
        map.put('k', Palette.JELLY_PATROL_LIGHT);
        // Leviathan
        map.put('d', Palette.BOSS_SCALE_DARK);
        map.put('D', Palette.BOSS_SCALE);
        map.put('e', Palette.BOSS_SCALE_LIGHT);
        map.put('f', Palette.BOSS_FIN_DARK);
        map.put('F', Palette.BOSS_FIN);
        map.put('E', Palette.BOSS_EYE);
        // Bomb dan koin
        map.put('o', Palette.NORMAL_BOMB_DARK);
        map.put('O', Palette.NORMAL_BOMB);
        map.put('w', Palette.NORMAL_BOMB_LIGHT);
        map.put('a', Palette.POWER_UP_DARK);
        map.put('A', Palette.POWER_UP);
        map.put('t', Palette.POWER_UP_LIGHT);
        return map;
    }

    /**
     * Salinan legend dengan 3 huruf diganti warnanya. Dipakai untuk varian warna, misalnya baju P2 atau
     * Leviathan fase 2, tanpa mengetik ulang data sprite.
     */
    private static Map<Character, Color> recolor(Map<Character, Color> base, char k1, Color c1, char k2, Color c2,
            char k3, Color c3) {
        Map<Character, Color> copy = new HashMap<>(base);
        copy.put(k1, c1);
        copy.put(k2, c2);
        copy.put(k3, c3);
        return copy;
    }

    private static PixelSprite[] twoFrames(String[] frameA, String[] frameB, Map<Character, Color> colors) {
        return new PixelSprite[] {new PixelSprite(frameA, colors), new PixelSprite(frameB, colors)};
    }

    /**
     * Bola pixel art dengan rumus jarak dari pusat:
     * - piksel di pinggir lingkaran menjadi outline 'K';
     * - shading 3 nada berdasarkan arah cahaya dari kiri atas: terang 'w', tengah 'O', gelap 'o'.
     * Dipakai untuk bomb (koin memakai rumus yang sama dengan huruf lain).
     */
    private static String[] ballRows(double radius) {
        return shadedDisc(radius, 'w', 'O', 'o');
    }

    private static String[] shadedDisc(double radius, char light, char mid, char dark) {
        String[] rows = new String[SIZE];
        double center = SIZE / 2.0;
        for (int y = 0; y < SIZE; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < SIZE; x++) {
                double dx = x + 0.5 - center;
                double dy = y + 0.5 - center;
                double distance = Math.sqrt(dx * dx + dy * dy);
                if (distance > radius) {
                    row.append(PixelSprite.TRANSPARENT);
                } else if (distance > radius - 1.0) {
                    row.append('K');
                } else {
                    // Nilai negatif berarti menghadap cahaya (kiri atas), positif berarti membelakangi.
                    double shade = (dx + dy) / radius;
                    if (shade < -0.45) {
                        row.append(light);
                    } else if (shade > 0.35) {
                        row.append(dark);
                    } else {
                        row.append(mid);
                    }
                }
            }
            rows[y] = row.toString();
        }
        return rows;
    }

    /**
     * Pelampung: cincin merah putih dengan outline di sisi luar dan dalam.
     * Warna berganti setiap seperempat lingkaran (dihitung dari sudut piksel terhadap pusat).
     */
    private static String[] buoyRows() {
        String[] rows = new String[SIZE];
        double center = SIZE / 2.0;
        for (int y = 0; y < SIZE; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < SIZE; x++) {
                double dx = x + 0.5 - center;
                double dy = y + 0.5 - center;
                double distance = Math.sqrt(dx * dx + dy * dy);
                if (distance > BUOY_OUTER || distance < BUOY_INNER) {
                    row.append(PixelSprite.TRANSPARENT);
                } else if (distance > BUOY_OUTER - 1.0 || distance < BUOY_INNER + 1.0) {
                    row.append('K');
                } else {
                    // Sudut 0..360 derajat dibagi 4 bagian: merah, putih, merah, putih.
                    double angle = Math.toDegrees(Math.atan2(dy, dx)) + 360.0 + 45.0;
                    boolean red = ((int) (angle / 90.0)) % 2 == 0;
                    boolean shaded = dx + dy > 0;
                    if (red) {
                        row.append(shaded ? 'r' : 'R');
                    } else {
                        row.append('W');
                    }
                }
            }
            rows[y] = row.toString();
        }
        return rows;
    }

    /**
     * Gerbang bambu. CLOSED: 4 batang bambu. OPEN: hanya batang paling kiri dan paling kanan.
     * Setiap batang selebar 3 piksel (gelap, tengah, terang) dengan ruas setiap 5 baris.
     */
    private static String[] gateRows(boolean closed) {
        String[] rows = new String[SIZE];
        int stalkCount = 4;
        int stalkStep = SIZE / stalkCount;
        for (int y = 0; y < SIZE; y++) {
            StringBuilder row = new StringBuilder();
            boolean cap = y == 0 || y == SIZE - 1;
            boolean node = y % 5 == 0;
            for (int i = 0; i < stalkCount; i++) {
                boolean visible = closed || i == 0 || i == stalkCount - 1;
                row.append(PixelSprite.TRANSPARENT);
                if (!visible) {
                    row.append("...");
                } else if (cap) {
                    row.append("KKK");
                } else if (node) {
                    row.append("ggg");
                } else {
                    row.append("gGh");
                }
            }
            rows[y] = row.toString();
            if (rows[y].length() != stalkStep * stalkCount) {
                throw new IllegalStateException("Lebar gerbang salah");
            }
        }
        return rows;
    }

    /**
     * Koin power-up: lingkaran emas dengan shading 3 nada (huruf t, A, a).
     */
    public PixelSprite getCoin() {
        return coin;
    }

    public PixelSprite getSand() {
        return sand;
    }

    public PixelSprite getWater() {
        return water;
    }

    public PixelSprite getCoral() {
        return coral;
    }

    public PixelSprite getCrate() {
        return crate;
    }

    public PixelSprite getShell() {
        return shell;
    }

    public PixelSprite getGate(boolean closed) {
        return closed ? gateClosed : gateOpen;
    }

    public PixelSprite getBuoy() {
        return buoy;
    }

    /**
     * Frame Deeper. playerIndex 0 untuk P1 (baju kuning), selain itu P2 (baju ungu). frame 0 atau 1.
     */
    public PixelSprite getDiver(int playerIndex, int frame) {
        PixelSprite[] frames = playerIndex == 0 ? diverP1 : diverP2;
        return frames[frame % 2];
    }

    public PixelSprite getJelly(boolean chaseType, int frame) {
        PixelSprite[] frames = chaseType ? jellyChase : jellyPatrol;
        return frames[frame % 2];
    }

    /**
     * Frame Leviathan sesuai fase. Kalau flash true, yang dikembalikan siluet putih (kilatan kena damage).
     */
    public PixelSprite getLeviathan(int phase, int frame, boolean flash) {
        if (flash) {
            return leviathanFlash[frame % 2];
        }
        PixelSprite[] frames = phase >= 2 ? leviathanPhaseTwo : leviathan;
        return frames[frame % 2];
    }

    /**
     * Sprite bomb sesuai simbol di FrameSnapshot (o Normal, O Pumped, @ Remote).
     */
    public PixelSprite getBomb(char symbol) {
        if (symbol == FrameSnapshot.PUMPED_BOMB) {
            return pumpedBomb;
        }
        if (symbol == FrameSnapshot.REMOTE_BOMB) {
            return remoteBomb;
        }
        return normalBomb;
    }

    /**
     * Ikon power-up 8 x 8 sesuai simbol PowerUpType, atau null kalau simbolnya tidak dikenal.
     */
    public PixelSprite getPowerUpIcon(char symbol) {
        return powerUps.get(symbol);
    }

    /**
     * Ikon hati merah untuk HUD nyawa.
     */
    public PixelSprite getHeartIcon() {
        return heartIcon;
    }

    /**
     * Ikon pixel-art 12 x 12 untuk satu achievement, atau ikon gembok kalau achievement null.
     */
    public PixelSprite getAchievementIcon(Achievement achievement) {
        if (achievement == null) {
            return lockedAchievementIcon;
        }
        PixelSprite icon = achievementIcons.get(achievement);
        return (icon != null) ? icon : lockedAchievementIcon;
    }

    /**
     * Ikon gembok terkunci 12 x 12 untuk achievement yang belum terbuka.
     */
    public PixelSprite getLockedAchievementIcon() {
        return lockedAchievementIcon;
    }

    /**
     * Ikon medali leaderboard 12 x 12: 0 mahkota emas, 1 medali perak, 2 medali perunggu.
     * Mengembalikan null untuk peringkat di bawah top 3.
     */
    public PixelSprite getMedalIcon(int rankIndex) {
        if (rankIndex < 0 || rankIndex >= medalIcons.length) {
            return null;
        }
        return medalIcons[rankIndex];
    }

    /**
     * Ikon mini 12 x 12 untuk baris menu utama (0 Start, 1 Co-op, 2 Map Maker, 3 How to Play, 4 Exit).
     */
    public PixelSprite getMenuIcon(int menuIndex) {
        if (menuIndex < 0 || menuIndex >= menuIcons.length) {
            return null;
        }
        return menuIcons[menuIndex];
    }
}
