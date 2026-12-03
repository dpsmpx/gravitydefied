import org.happysanta.gd.Storage.Replay;
import org.happysanta.gd.Game.GhostProgress;
import org.happysanta.gd.Game.GhostSet;
import java.util.ArrayList;
public class GhostProgressTest{
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static Replay replay(int... pairs){
        ArrayList<Replay.Frame> frames=new ArrayList<>();
        for(int i=0;i<pairs.length;i+=2){Replay.Frame f=new Replay.Frame(pairs[i+1]);f.x[0]=pairs[i];frames.add(f);}
        return new Replay(1,0,0,100,frames);
    }
    public static void main(String[] args){
        Replay r=replay(0,0,100,100,50,200,150,300,150,350,200,400);
        GhostProgress p=new GhostProgress(r);
        yes(p.firstCrossing(0)==0&&p.firstCrossing(100)==100);
        yes(p.firstCrossing(125)==275&&p.firstCrossing(150)==300);
        yes(p.firstCrossing(175)==375&&p.firstCrossing(201)==GhostProgress.UNKNOWN);
        yes(p.firstCrossing(-1)==GhostProgress.UNKNOWN);
        GhostProgress.Tracker t=new GhostProgress.Tracker();
        yes(t.observe(p,100,120)==20);
        yes(t.observe(p,50,250)==20);
        yes(t.observe(p,125,290)==15);
        yes(t.observe(p,210,500)==GhostProgress.UNKNOWN);
        yes(t.observe(p,50,60)==10);
        GhostProgress equal=new GhostProgress(replay(0,0,20,0,10,10,30,20));
        yes(equal.firstCrossing(10)==0&&equal.firstCrossing(25)==18);
        GhostSet set=new GhostSet(new Replay[]{null,null,null});
        yes(set.reference==null&&set.referenceSlot==-1);
        set=new GhostSet(new Replay[]{null,r,r});
        yes(set.referenceSlot==1&&set.get(0)==null&&set.get(2)==r);
        ArrayList<Replay.Frame> large=new ArrayList<>();
        for(int i=0;i<120000;i++)large.add(r.frames.get(0));
        Replay big=new Replay(1,0,0,100,large);
        set=new GhostSet(new Replay[]{big,big,r});
        yes(set.referenceSlot==0&&set.get(1)==big&&set.get(2)==null);
        System.out.println("GhostProgressTest PASS");
    }
}
