package id.rn11.supremeduelist.ui;

/**
 * Exact Supreme Duelist v4.0.7 visual design tokens & color palette.
 * Zero allocations; all colors are compile-time ARGB constants.
 */
public final class UiTheme {

    // Core backgrounds (matched to gallery screenshots #2, #4, #10)
    public static final int BG_STEEL_MAIN   = 0xFF090D16;
    public static final int BG_STEEL_LIGHT  = 0xFF111827;
    public static final int BG_STEEL_DARK   = 0xFF060911;
    public static final int HEADER_NAVY     = 0xFF0D1322;
    public static final int HEADER_NAVY_DK  = 0xFF070B14;
    public static final int SETTINGS_BLUE   = 0xFF0B1120;
    public static final int SETTINGS_BLUE_HI= 0xFF162036;
    public static final int SETTINGS_BLUE_DK= 0xFF070B14;

    // Ink / outlines / shadows
    public static final int INK_DARK        = 0xFF080E18;
    public static final int BORDER_NAVY     = 0xFF0A1D38;
    public static final int SHADOW_SOFT     = 0x55041022;
    public static final int SHADOW_DEEP     = 0x88041022;

    // Bevel Button Palettes (top, highlight, dark lip)
    public static final int BTN_BLUE_TOP    = 0xFF0EA5E9;
    public static final int BTN_BLUE_HI     = 0xFF38BDF8;
    public static final int BTN_BLUE_DARK   = 0xFF0369A1;

    public static final int BTN_GREEN_TOP   = 0xFF1E293B;
    public static final int BTN_GREEN_HI    = 0xFF38BDF8;
    public static final int BTN_GREEN_DARK  = 0xFF0F172A;

    public static final int BTN_GOLD_TOP    = 0xFFFFCA28;
    public static final int BTN_GOLD_HI     = 0xFFFFE57F;
    public static final int BTN_GOLD_DARK   = 0xFFC68400;

    public static final int BTN_RED_TOP     = 0xFFDC2626;
    public static final int BTN_RED_HI      = 0xFFF87171;
    public static final int BTN_RED_DARK    = 0xFF7F1D1D;

    public static final int BTN_CRIMSON_TOP = 0xFFDC2626;
    public static final int BTN_CRIMSON_HI  = 0xFFF59E0B;
    public static final int BTN_CRIMSON_DARK= 0xFF7F1D1D;

    public static final int BTN_SLATE_TOP   = 0xFF1E293B;
    public static final int BTN_SLATE_HI    = 0xFF334155;
    public static final int BTN_SLATE_DARK  = 0xFF0F172A;

    public static final int BTN_NAVY_TOP    = 0xFF162036;
    public static final int BTN_NAVY_HI     = 0xFF38BDF8;
    public static final int BTN_NAVY_DARK   = 0xFF0B1120;

    public static final int BTN_PURPLE_TOP  = 0xFF1E293B;
    public static final int BTN_PURPLE_HI   = 0xFF475569;
    public static final int BTN_PURPLE_DARK = 0xFF0F172A;

    public static final int BTN_ORANGE_TOP  = 0xFFFF9800;
    public static final int BTN_ORANGE_HI   = 0xFFFFB74D;
    public static final int BTN_ORANGE_DARK = 0xFFB26A00;

    // Settings cards (Screenshot #10)
    public static final int CARD_ICE_WHITE  = 0xFF131C30;
    public static final int CARD_ICE_PRESS  = 0xFF1E293B;
    public static final int CARD_ICON_NAVY  = 0xFF38BDF8;
    public static final int CARD_TITLE_NAVY = 0xFFF1F5F9;

    // Drawer / Picker cards (Screenshot #5)
    public static final int DRAWER_BG       = 0xFF0B1120;
    public static final int DRAWER_HEADER   = 0xFF090D16;
    public static final int TILE_SKY_TOP    = 0xFF162036;
    public static final int TILE_STEEL_BOT  = 0xFF0E1627;
    public static final int TILE_FOOTER     = 0xFF090D16;

    // Accent & status colors
    public static final int ACCENT_GOLD     = 0xFFF59E0B;
    public static final int ACCENT_CYAN     = 0xFF38BDF8;
    public static final int ACCENT_ORANGE   = 0xFFFF8F00;
    public static final int ACCENT_GREEN    = 0xFF22C55E;

    // Corner HUD & Round-End Plate tokens
    public static final int HUD_CORNER_BG        = 0xCC090D16;
    public static final int HUD_CORNER_BG_ACTIVE = 0xEE162036;
    public static final int HUD_CORNER_LOADOUT   = 0xEE0284C7;
    public static final int HUD_CORNER_HOME      = 0xEEDC2626;
    public static final int HUD_PILL_BG          = 0xD8090D16;
    public static final int ROUND_PLATE_BG       = 0xF20D1322;
    public static final int ROUND_PLATE_STAT_BG  = 0xCC080C16;

    // Main Menu 10x polish tokens
    public static final int HEADER_TRIM_CYAN = 0x662CE3FF;
    public static final int HEADER_SHEEN     = 0x1AFFFFFF;
    public static final int GLASS_SPECULAR   = 0x44FFFFFF;
    public static final int GLASS_RIM        = 0x66FFFFFF;
    public static final int PRESS_FLASH      = 0x2EFFFFFF;
    public static final int BADGE_BG         = 0xFF0E1627;
    public static final int BADGE_BORDER     = 0xFF38BDF8;
    public static final int SILHOUETTE_DARK  = 0xFF091E3A;
    public static final int SILHOUETTE_RIM_L = 0x882CE3FF;
    public static final int SILHOUETTE_RIM_R = 0x88FF8F00;

    // 12 Vibrant Stickman Colors for Color Picker Drawer
    public static final int[] STICK_COLORS = {
        0xFF00E5FF, // Cyan
        0xFFFFEA00, // Yellow
        0xFFFF3B5C, // Crimson Red
        0xFF22C55E, // Emerald Green
        0xFFA855F7, // Royal Purple
        0xFFFF8C00, // Blazing Orange
        0xFFF8FAFC, // Pure White
        0xFFFF4FD8, // Hot Pink
        0xFF3B82F6, // Cobalt Blue
        0xFF84CC16, // Toxic Lime
        0xFF1E293B, // Shadow Black
        0xFF14B8A6  // Cyber Teal
    };

    public static final String[] STICK_COLOR_NAMES = {
        "Cyan", "Yellow", "Red", "Green",
        "Purple", "Orange", "White", "Pink",
        "Blue", "Lime", "Shadow", "Teal"
    };

    private UiTheme() {}
}
