import org.happysanta.gd.Game.CameraViewport;
public class CameraViewportTest {
    private static void eq(int a, int b) { if (a != b) throw new AssertionError(a+" != "+b); }
    private static void near(float a, float b) { if (Math.abs(a-b) > .001f) throw new AssertionError(a+" != "+b); }
    public static void main(String[] args) {
        CameraViewport p = CameraViewport.of(0, 360, 800);
        eq(p.width, 360); eq(p.height, 800); near(p.scale, 1);
        p = CameraViewport.of(2, 640, 960);
        eq(p.width, 320); eq(p.height, 480); near(p.scale, 2); near(p.toWorld(120), 60);
        CameraViewport smaller = CameraViewport.of(2, 320, 480);
        eq(smaller.width, p.width); eq(smaller.height, p.height);
        p = CameraViewport.of(1, 360, 800);
        eq(p.width, 240); eq(p.height, 534); near(p.scale, 1.5f);
        p = CameraViewport.of(3, 800, 360);
        eq(p.width, 400); eq(p.height, 180);
        p = CameraViewport.of(99, 360, 800);
        eq(p.width, 360); near(p.scale, 1);
        p = CameraViewport.of(2, 0, 100);
        eq(p.width, 0); eq(p.height, 100); near(p.scale, 1);
        System.out.println("CameraViewportTest PASS");
    }
}
