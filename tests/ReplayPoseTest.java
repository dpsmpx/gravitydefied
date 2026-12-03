import org.happysanta.gd.Storage.Replay;
import java.util.*;

public final class ReplayPoseTest {
    static void yes(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        Replay.Pose scratch=new Replay.Pose(),other=new Replay.Pose();
        yes(!new Replay(1,0,0,0,null).samplePoseAt(10,scratch));
        Random rng=new Random(42);
        for(int n:new int[]{1,2,100,1000}){
            ArrayList<Replay.Frame> frames=new ArrayList<>();
            for(int i=0;i<n;i++){
                Replay.Frame f=new Replay.Frame(i/2*40+10);
                for(int p=0;p<6;p++){f.x[p]=rng.nextInt();f.y[p]=rng.nextInt();f.angle[p]=rng.nextInt();}
                frames.add(f);
            }
            Replay r=new Replay(1,0,0,0,frames);
            int[] original=frames.get(0).x.clone();
            for(int i=0;i<2000;i++){
                long at=i==0?Long.MIN_VALUE:i==1?Long.MAX_VALUE:rng.nextInt(n*25+100)-50;
                Replay.Frame expected=r.getFrameAt(at);
                yes(r.samplePoseAt(at,scratch));
                yes(Arrays.equals(expected.x,scratch.x)&&Arrays.equals(expected.y,scratch.y)&&Arrays.equals(expected.angle,scratch.angle));
            }
            yes(r.samplePoseAt(0,other));
            int[] first=other.x.clone();
            r.samplePoseAt(Long.MAX_VALUE,scratch);
            yes(Arrays.equals(first,other.x)&&Arrays.equals(original,frames.get(0).x));
            yes(scratch.x!=frames.get(0).x);
        }
        System.out.println("ReplayPoseTest PASS");
    }
}
