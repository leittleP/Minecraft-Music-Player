package dev.liquidmusic.core;

/** 液态玻璃视觉体系：圆角、渐变、高光、阴影与强调色。 */
public final class Glass {
    public static final int BG_TINT = 0xC405070C;
    public static final int BODY_TOP = 0xB4131C29;
    public static final int BODY_BOTTOM = 0xD2080D15;
    public static final int SIDEBAR_TOP = 0x6E16202E;
    public static final int SIDEBAR_BOTTOM = 0x8C0A0F18;
    public static final int BORDER = 0x3DFFFFFF;
    public static final int BORDER_HI = 0x66FFFFFF;
    public static final int SHEEN = 0x26FFFFFF;
    public static final int TEXT = 0xFFEAF3FF;
    public static final int DIM = 0xFF9FB2CC;
    public static final int FAINT = 0x8090A0B8;
    public static final int ACCENT = 0xFF9BD8FF;
    public static final int ACCENT_DIM = 0x669BD8FF;
    public static final int ACCENT_GLOW = 0x339BD8FF;
    public static final int DANGER = 0xFFFF9E9E;
    public static final int HOVER = 0x22FFFFFF;

    private Glass() {
    }

    public static int argb(int a, int r, int g, int b) {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | ((a & 0xFF) << 24);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a1 = (c1 >>> 24), r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24), r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return argb(a, r, g, b);
    }

    /** 圆角矩形（逐行填充，兼容所有版本）。 */
    public static void roundRect(Painter p, float x, float y, float w, float h, float r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2f));
        int y0 = (int) Math.floor(y);
        int y1 = (int) Math.ceil(y + h);
        for (int yy = y0; yy < y1; yy++) {
            float cy = yy - y + 0.5f;
            float inset = 0;
            if (cy < r) {
                float dy = r - cy;
                inset = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            } else if (cy > h - r) {
                float dy = cy - (h - r);
                inset = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            }
            float x0 = x + inset;
            float x1 = x + w - inset;
            if (x1 > x0) p.rect(x0, yy, x1 - x0, 1, color);
        }
    }

    /** 圆角垂直渐变。 */
    public static void roundGradient(Painter p, float x, float y, float w, float h, float r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2f));
        int y0 = (int) Math.floor(y);
        int y1 = (int) Math.ceil(y + h);
        for (int yy = y0; yy < y1; yy++) {
            float cy = yy - y + 0.5f;
            float inset = 0;
            if (cy < r) {
                float dy = r - cy;
                inset = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            } else if (cy > h - r) {
                float dy = cy - (h - r);
                inset = r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            }
            float x0 = x + inset;
            float x1 = x + w - inset;
            if (x1 > x0) {
                int c = lerp(top, bottom, (yy - y) / h);
                p.rect(x0, yy, x1 - x0, 1, c);
            }
        }
    }

    /** 液态玻璃面板。 */
    public static void panel(Painter p, float x, float y, float w, float h, float r) {
        // 外阴影
        for (int i = 3; i >= 1; i--) {
            roundRect(p, x - i, y - i + 2, w + i * 2, h + i * 2, r + i, argb(10 + i * 3, 0, 0, 0));
        }
        // 描边
        roundRect(p, x - 0.5f, y - 0.5f, w + 1, h + 1, r + 0.5f, BORDER);
        // 主体
        roundGradient(p, x, y, w, h, r, BODY_TOP, BODY_BOTTOM);
        // 顶部高光（液态感）
        float sheenH = Math.min(h * 0.55f, 54);
        roundGradient(p, x + 1, y + 1, w - 2, sheenH, Math.max(0, r - 1), SHEEN, alpha(SHEEN, 0));
        // 顶部亮线
        roundRect(p, x + r * 0.6f, y + 0.5f, w - r * 1.2f, 1, 0.5f, BORDER_HI);
        // 左侧强调光带
        roundGradient(p, x + 0.5f, y + r, 1.2f, h - r * 2, 0.6f, ACCENT_GLOW, argb(0, 0, 0, 0));
    }

    public static void sidePanel(Painter p, float x, float y, float w, float h, float r) {
        roundRect(p, x - 0.5f, y - 0.5f, w + 1, h + 1, r + 0.5f, alpha(BORDER, 0x28));
        roundGradient(p, x, y, w, h, r, SIDEBAR_TOP, SIDEBAR_BOTTOM);
        roundGradient(p, x + 1, y + 1, w - 2, Math.min(40, h * 0.4f), Math.max(0, r - 1), alpha(0xFFFFFFFF, 0x14), alpha(0xFFFFFFFF, 0));
    }

    public static void button(Painter p, float x, float y, float w, float h, float r, boolean hover, boolean active) {
        int top = active ? 0x6E9BD8FF : (hover ? 0x3AFFFFFF : 0x1FFFFFFF);
        int bottom = active ? 0x449BD8FF : (hover ? 0x1FFFFFFF : 0x10FFFFFF);
        roundRect(p, x, y, w, h, r, hover || active ? BORDER_HI : alpha(BORDER, 0x30));
        roundGradient(p, x + 0.5f, y + 0.5f, w - 1, h - 1, Math.max(0, r - 0.5f), top, bottom);
    }

    public static void pill(Painter p, float x, float y, float w, float h, int color) {
        roundRect(p, x, y, w, h, h / 2f, color);
    }

    public static String ellipsize(Painter p, String s, int maxWidth) {
        if (s == null) return "";
        if (maxWidth <= 0) return "";
        if (p.textWidth(s) <= maxWidth) return s;
        String dots = "...";
        int dw = p.textWidth(dots);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (p.textWidth(sb.toString() + s.charAt(i)) + dw > maxWidth) break;
            sb.append(s.charAt(i));
        }
        return sb + dots;
    }

    public static String time(long ms) {
        if (ms < 0) ms = 0;
        long total = ms / 1000;
        long m = total / 60;
        long s = total % 60;
        return String.format("%d:%02d", m, s);
    }
}
