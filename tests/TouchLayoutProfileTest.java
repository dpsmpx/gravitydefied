import org.happysanta.gd.TouchLayoutProfile;
public class TouchLayoutProfileTest {
    private static void eq(Object a, Object b) { if (!a.equals(b)) throw new AssertionError(a+" != "+b); }
    public static void main(String[] args) {
        TouchLayoutProfile p = TouchLayoutProfile.CLASSIC;
        eq(p.rowHeight(60), 60); eq(p.layoutWidth(300), 300); eq(p.alpha(), 1f);
        p = TouchLayoutProfile.decode(TouchLayoutProfile.LEFT_HANDED.encode());
        eq(p.alignment, TouchLayoutProfile.LEFT); eq(p.layoutWidth(400), 300); eq(p.rowHeight(60), 51);
        p = TouchLayoutProfile.decode("1:-5:999:0:77");
        eq(p.size, 60); eq(p.opacity, 100); eq(p.width, 65); eq(p.alignment, TouchLayoutProfile.RIGHT);
        for (String invalid : new String[]{null, "", "2:60:50:70:0", "1:60:bad:70:0", "1:60:50:70:0:extra", "3:60:50:70:0:2:5:0"})
            eq(TouchLayoutProfile.decode(invalid).encode(), TouchLayoutProfile.CLASSIC.encode());
        eq(TouchLayoutProfile.COMPACT.rowHeight(60), 45);
        eq(TouchLayoutProfile.COMPACT.alpha(), .85f);
        p = TouchLayoutProfile.decode("1:90:80:75:2");
        eq(p.spacing, 0); eq(p.lift, 0); eq(p.visibleMask, 511);
        p = TouchLayoutProfile.decode(new TouchLayoutProfile(90, 80, 75, 2, 7, 64, 0x101).encode());
        eq(p.spacing, 7); eq(p.lift, 64); eq(p.visible(0), true); eq(p.visible(8), true);
        eq(p.visible(1), false); eq(p.visible(-1), false); eq(p.visible(9), false);
        p = TouchLayoutProfile.decode("2:100:100:100:1:99:-5:999");
        eq(p.spacing, 12); eq(p.lift, 0); eq(p.visibleMask, 511);
        p = TouchLayoutProfile.decode("2:100:100:100:1:0:96:0");
        eq(p.visibleMask, 0); eq(p.lift, 96);
        System.out.println("TouchLayoutProfileTest PASS");
    }
}
