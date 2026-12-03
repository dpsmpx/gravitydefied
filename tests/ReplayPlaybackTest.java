import org.happysanta.gd.Game.ReplayPlayback;
public final class ReplayPlaybackTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError("Playback regression"); }
    public static void main(String[] args) {
        ReplayPlayback p = new ReplayPlayback(1000);
        p.play(100); check(p.position(300)==200);
        p.setSpeed(.5,300); check(p.position(500)==300);
        p.pause(500); check(p.position(900)==300);
        p.seek(800,900); p.setSpeed(2,900); p.play(900);
        check(p.position(1000)==1000 && !p.isPlaying());
        p.play(1100); check(p.position(1150)==100);
        p.seek(-10,1200); check(p.position(1200)==0);
        System.out.println("ReplayPlaybackTest PASS");
    }
}
