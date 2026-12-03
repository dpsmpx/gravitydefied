import org.happysanta.gd.Storage.*;
import java.io.*;
import java.util.*;

public final class ReplayCodecTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError("Replay regression"); }
    private static void reject(byte[] data, ReplayIdentity id) throws Exception {
        try { ReplayCodec.read(new ByteArrayInputStream(data), id); }
        catch (IOException expected) { return; }
        throw new AssertionError("Invalid replay accepted");
    }
    public static void main(String[] args) throws Exception {
        int[][] points = {{0, 0}, {100, 5}};
        byte[] hash = ReplayIdentity.hashGeometry(0,0,100,5,0,1,points,2);
        ReplayIdentity id = new ReplayIdentity(1,0,0,0,hash);
        ArrayList<Replay.Frame> frames = new ArrayList<>();
        Replay.Frame a = new Replay.Frame(0), b = new Replay.Frame(100);
        b.x[0] = 100;
        frames.add(a); frames.add(b);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ReplayCodec.write(out,new ReplayCodec.Saved(id,ReplayCodec.Outcome.CRASH,new Replay(1,0,0,10,frames)));
        byte[] bytes = out.toByteArray();
        ReplayCodec.Saved saved = ReplayCodec.read(new ByteArrayInputStream(bytes),id);
        check(saved.identity.matches(id) && saved.outcome==ReplayCodec.Outcome.CRASH);
        check(saved.replay.getFrameAt(50).x[0]==50);
        ReplayIdentity target = new ReplayIdentity(77, 2, 4, 0, hash);
        ReplayCodec.Saved imported = ReplayCodec.rebindImported(saved,target);
        check(imported.identity.matches(target) && imported.replay.levelId==77 && imported.replay.track==4);
        try {
            ReplayCodec.rebindImported(saved,new ReplayIdentity(77,2,4,1,hash));
            throw new AssertionError("Wrong imported league accepted");
        } catch (IOException expected) {}
        reject(bytes,new ReplayIdentity(1,0,0,1,hash));
        points[1][1]++;
        reject(bytes,new ReplayIdentity(1,0,0,0,ReplayIdentity.hashGeometry(0,0,100,5,0,1,points,2)));
        reject(Arrays.copyOf(bytes,bytes.length-5),id);
        b.x[0]=Integer.MAX_VALUE;
        try {
            ReplayCodec.write(new ByteArrayOutputStream(),new ReplayCodec.Saved(id,ReplayCodec.Outcome.FINISH,new Replay(1,0,0,10,frames)));
            throw new AssertionError("Invalid coordinates accepted");
        } catch (IOException expected) {}
        System.out.println("ReplayCodecTest PASS");
    }
}
