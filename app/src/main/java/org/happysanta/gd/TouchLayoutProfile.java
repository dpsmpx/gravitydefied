package org.happysanta.gd;

/** Versioned, immutable gameplay touch layout. Hidden keys keep their hit zones. */
public final class TouchLayoutProfile {
    public static final int LEFT = 0, CENTER = 1, RIGHT = 2;
    public static final int ALL_VISIBLE = 0x1ff;
    public static final TouchLayoutProfile CLASSIC = new TouchLayoutProfile(100, 100, 100, CENTER);
    public static final TouchLayoutProfile COMPACT = new TouchLayoutProfile(75, 85, 75, CENTER);
    public static final TouchLayoutProfile LEFT_HANDED = new TouchLayoutProfile(85, 90, 75, LEFT);
    public final int size, opacity, width, alignment, spacing, lift, visibleMask;
    public TouchLayoutProfile(int size, int opacity, int width, int alignment) {
        this(size, opacity, width, alignment, 0, 0, ALL_VISIBLE);
    }
    public TouchLayoutProfile(int size, int opacity, int width, int alignment, int spacing, int lift, int visibleMask) {
        this.size = clamp(size, 60, 125);
        this.opacity = clamp(opacity, 20, 100);
        this.width = clamp(width, 65, 100);
        this.alignment = clamp(alignment, LEFT, RIGHT);
        this.spacing = clamp(spacing, 0, 12);
        this.lift = clamp(lift, 0, 96);
        this.visibleMask = clamp(visibleMask, 0, ALL_VISIBLE);
    }
    private static int clamp(int value, int lo, int hi) { return Math.min(hi, Math.max(lo, value)); }
    public int rowHeight(int base) { return Math.max(1, Math.round(base * size / 100f)); }
    public int layoutWidth(int available) { return Math.max(1, Math.round(available * width / 100f)); }
    public float alpha() { return opacity / 100f; }
    public boolean visible(int key) { return key >= 0 && key < 9 && (visibleMask & (1 << key)) != 0; }
    public String encode() { return "2:" + size + ":" + opacity + ":" + width + ":" + alignment + ":" + spacing + ":" + lift + ":" + visibleMask; }
    public static TouchLayoutProfile decode(String value) {
        if (value == null) return CLASSIC;
        String[] parts = value.split(":", -1);
        boolean old = parts.length == 5 && "1".equals(parts[0]);
        if (!old && (parts.length != 8 || !"2".equals(parts[0]))) return CLASSIC;
        try {
            int size = Integer.parseInt(parts[1]), opacity = Integer.parseInt(parts[2]),
                    width = Integer.parseInt(parts[3]), alignment = Integer.parseInt(parts[4]);
            return old ? new TouchLayoutProfile(size, opacity, width, alignment) :
                    new TouchLayoutProfile(size, opacity, width, alignment,
                            Integer.parseInt(parts[5]), Integer.parseInt(parts[6]), Integer.parseInt(parts[7]));
        } catch (NumberFormatException e) { return CLASSIC; }
    }
}
