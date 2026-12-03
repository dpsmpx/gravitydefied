import org.happysanta.gd.GamePalette;
public class GamePaletteTest {
    private static double channel(int c) { double x=c/255.0; return x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4); }
    private static double luminance(int c) {return .2126*channel((c>>16)&255)+.7152*channel((c>>8)&255)+.0722*channel(c&255);}
    private static void contrast(int a,int b,double min) {
        double x=luminance(a),y=luminance(b);
        if ((Math.max(x,y)+.05)/(Math.min(x,y)+.05)<min) throw new AssertionError("contrast "+Integer.toHexString(a)+" "+Integer.toHexString(b));
    }
    public static void main(String[] args) {
        GamePalette classic=GamePalette.of(0);
        if (GamePalette.of(-1)!=classic || GamePalette.of(99)!=classic || classic.dark()) throw new AssertionError("default");
        if (classic.worldColor(0xff00ff00)!=0xff00ff00 || classic.background!=0xffffffff) throw new AssertionError("classic");
        for (int i=1;i<=2;i++) {
            GamePalette p=GamePalette.of(i);
            if (!p.dark() || p.worldColor(0xff000000)!=p.text || p.worldColor(0xff00ff00)!=p.terrain) throw new AssertionError("roles");
            contrast(p.text,p.background,7); contrast(p.text,p.surface,7);
            contrast(p.accent,p.background,4.5); contrast(p.terrain,p.background,4.5);
            contrast(p.editorTrack,p.surface,4.5);
        }
        System.out.println("GamePaletteTest PASS");
    }
}
