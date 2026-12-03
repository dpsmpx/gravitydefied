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
        p.pause(1200);p.seek(100,1200);p.setSpeed(.25,1200);p.play(1200);check(p.position(1600)==200);
        p.setSpeed(1.5,1600);check(p.position(1800)==500);p.pause(1800);check(p.position(9999)==500);
        java.util.ArrayList<org.happysanta.gd.Storage.Replay.Frame> frames=new java.util.ArrayList<>();
        for(int t:new int[]{0,30,30,75,100})frames.add(new org.happysanta.gd.Storage.Replay.Frame(t));
        org.happysanta.gd.Storage.Replay r=new org.happysanta.gd.Storage.Replay(1,0,0,10,frames);
        check(org.happysanta.gd.Game.ReplayNavigation.step(r,30,true)==75);
        check(org.happysanta.gd.Game.ReplayNavigation.step(r,30,false)==0);
        check(org.happysanta.gd.Game.ReplayNavigation.step(r,74,false)==30);
        check(org.happysanta.gd.Game.ReplayNavigation.step(r,100,true)==100);
        check(org.happysanta.gd.Game.ReplayNavigation.step(r,0,false)==0);
        System.out.println("ReplayPlaybackTest PASS");
    }
}
