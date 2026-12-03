import org.happysanta.gd.Game.FinishTransition;
import static org.happysanta.gd.Game.FinishTransition.Action.*;
public class FinishTransitionTest {
    static void yes(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        FinishTransition f=new FinishTransition();
        long t=7_000_000_000L;
        yes(f.poll(t,false)==NONE);
        f.begin(t,1234);
        yes(f.poll(t,false)==ANIMATE);
        yes(f.poll(t+1,false)==WAIT);
        yes(f.poll(t+30_000_000L,false)==ANIMATE);
        f.begin(t+31_000_000L,9999);
        yes(f.resultCs()==1234);
        yes(f.poll(t+900_000_000L,false)==ANIMATE);
        yes(f.poll(t+901_000_000L,false)==WAIT);
        yes(f.poll(t+1_000_000_000L,false)==RESULT);
        yes(f.poll(t+1_000_000_001L,false)==NONE);
        f.begin(t,55);yes(f.poll(t,true)==RESULT);
        yes(f.poll(t,true)==NONE);
        f.begin(t,3);f.cancel();yes(f.poll(t,false)==NONE);
        f.begin(Long.MAX_VALUE-10,42);
        yes(f.poll(Long.MAX_VALUE-10,false)==ANIMATE);
        yes(f.poll(Long.MIN_VALUE+20,false)==WAIT);
        yes(f.poll(Long.MIN_VALUE+1_000_000_000L,false)==RESULT);
        yes(FinishTransition.elapsed(1000,200,0,5000)==3800);
        yes(FinishTransition.elapsed(1000,200,3000,5000)==1800);
        yes(FinishTransition.elapsed(0,0,0,5000)==-1);
        yes(FinishTransition.elapsed(1000,0,0,999)==0);
        System.out.println("FinishTransitionTest PASS");
    }
}
