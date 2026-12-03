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
        for (String invalid : new String[]{null, "", "2:60:50:70:0", "1:60:bad:70:0", "1:60:50:70:0:extra"})
            eq(TouchLayoutProfile.decode(invalid).encode(), TouchLayoutProfile.CLASSIC.encode());
        eq(TouchLayoutProfile.COMPACT.rowHeight(60), 45);
        eq(TouchLayoutProfile.COMPACT.alpha(), .85f);
        System.out.println("TouchLayoutProfileTest PASS");
    }
}
