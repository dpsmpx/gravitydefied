package org.happysanta.gd;

/** Versioned, immutable gameplay touch layout. Menu navigation remains classic. */
public final class TouchLayoutProfile {
    public static final int LEFT = 0, CENTER = 1, RIGHT = 2;
    public static final TouchLayoutProfile CLASSIC = new TouchLayoutProfile(100, 100, 100, CENTER);
    public static final TouchLayoutProfile COMPACT = new TouchLayoutProfile(75, 85, 75, CENTER);
    public static final TouchLayoutProfile LEFT_HANDED = new TouchLayoutProfile(85, 90, 75, LEFT);
    public final int size, opacity, width, alignment;
    public TouchLayoutProfile(int size, int opacity, int width, int alignment) {
        this.size = clamp(size, 60, 125);
        this.opacity = clamp(opacity, 20, 100);
        this.width = clamp(width, 65, 100);
        this.alignment = clamp(alignment, LEFT, RIGHT);
    }
    private static int clamp(int value, int lo, int hi) { return Math.min(hi, Math.max(lo, value)); }
    public int rowHeight(int base) { return Math.max(1, Math.round(base * size / 100f)); }
    public int layoutWidth(int available) { return Math.max(1, Math.round(available * width / 100f)); }
    public float alpha() { return opacity / 100f; }
    public String encode() { return "1:" + size + ":" + opacity + ":" + width + ":" + alignment; }
    public static TouchLayoutProfile decode(String value) {
        if (value == null) return CLASSIC;
        String[] parts = value.split(":", -1);
        if (parts.length != 5 || !"1".equals(parts[0])) return CLASSIC;
        try {
            return new TouchLayoutProfile(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3]), Integer.parseInt(parts[4]));
        } catch (NumberFormatException e) { return CLASSIC; }
    }
}
