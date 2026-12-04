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
    private static ReplayCodec.Saved attempt(ReplayIdentity id,ReplayCodec.Outcome outcome,long timeCs,int... samples){
        ArrayList<Replay.Frame> frames=new ArrayList<>();
        for(int i=0;i<samples.length;i+=2){
            Replay.Frame frame=new Replay.Frame(samples[i]);frame.x[0]=samples[i+1];frames.add(frame);
        }
        return new ReplayCodec.Saved(id,outcome,new Replay(id.packId,id.group,id.track,timeCs,frames));
    }
    private static void bestPolicy(ReplayIdentity id)throws Exception{
        ReplayCodec.Outcome crash=ReplayCodec.Outcome.CRASH, abandon=ReplayCodec.Outcome.ABANDONED, finish=ReplayCodec.Outcome.FINISH;
        ReplayCodec.Saved first=attempt(id,crash,100,0,0,500,100,1000,20);
        ReplayCodec.Saved farther=attempt(id,abandon,200,0,0,1800,120,2000,10);
        ReplayCodec.Saved faster=attempt(id,crash,250,0,0,300,120,2500,10);
        ReplayCodec.Saved shorter=attempt(id,crash,10,0,0,100,99);
        ReplayCodec.Saved repeated=attempt(id,crash,250,0,0,300,120,500,0,600,120,2500,10);
        ReplayCodec.Saved completed=attempt(id,finish,300,0,0,3000,150);
        ReplayCodec.Saved quicker=attempt(id,finish,290,0,0,2900,150);
        check(ReplayBest.improves(first,null));
        check(ReplayBest.improves(farther,first));
        check(ReplayBest.improves(faster,farther));
        check(!ReplayBest.improves(shorter,first));
        check(!ReplayBest.improves(repeated,faster));
        check(!ReplayBest.improves(faster,repeated));
        check(ReplayBest.improves(completed,faster));
        check(!ReplayBest.improves(farther,completed));
        check(ReplayBest.improves(quicker,completed));
        check(!ReplayBest.improves(completed,quicker));
        check(!ReplayBest.improves(quicker,quicker));
        ReplayIdentity different=new ReplayIdentity(id.packId,id.group,id.track,1,id.geometry());
        check(!ReplayBest.improves(attempt(different,finish,1,0,0,10,150),completed));
        // Existing v2 codec can already persist the outcome of an incomplete best.
        ByteArrayOutputStream out=new ByteArrayOutputStream();ReplayCodec.write(out,faster);
        ReplayCodec.Saved restored=ReplayCodec.read(new ByteArrayInputStream(out.toByteArray()),id);
        check(restored.outcome==crash&&!ReplayBest.improves(restored,faster)&&ReplayBest.improves(restored,farther));
    }
    public static void main(String[] args) throws Exception {
        int[][] points = {{0, 0}, {100, 5}};
        byte[] hash = ReplayIdentity.hashGeometry(0,0,100,5,0,1,points,2);
        ReplayIdentity id = new ReplayIdentity(1,0,0,0,hash);
        bestPolicy(id);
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
        ReplayIdentity classic=new ReplayIdentity(1,0,0,0,hash,ReplayIdentity.CLASSIC_RULES);
        reject(bytes,classic);
        ByteArrayOutputStream classicOut=new ByteArrayOutputStream();
        ReplayCodec.write(classicOut,new ReplayCodec.Saved(classic,ReplayCodec.Outcome.CRASH,new Replay(1,0,0,10,frames)));
        check(ReplayCodec.read(new ByteArrayInputStream(classicOut.toByteArray()),classic).identity.matches(classic));
        reject(classicOut.toByteArray(),id);
        try {
            ReplayCodec.rebindImported(saved,classic);
            throw new AssertionError("Wrong simulation rules accepted");
        } catch (IOException expected) {}
        b.x[0]=Integer.MAX_VALUE;
        try {
            ReplayCodec.write(new ByteArrayOutputStream(),new ReplayCodec.Saved(id,ReplayCodec.Outcome.FINISH,new Replay(1,0,0,10,frames)));
            throw new AssertionError("Invalid coordinates accepted");
        } catch (IOException expected) {}
        System.out.println("ReplayCodecTest PASS");
    }
}
