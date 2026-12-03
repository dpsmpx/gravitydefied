import org.happysanta.gd.Game.RaceClock;
public final class RaceClockTest {
    static void eq(long a,long b){if(a!=b)throw new AssertionError(a+" != "+b);}
    static void yes(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        RaceClock c=new RaceClock();
        eq(c.elapsed(100),-1);
        c.pause(100);c.resume(200);eq(c.elapsed(300),-1);
        yes(c.startIfIdle(0));yes(!c.startIfIdle(10));eq(c.elapsed(100),100);
        c.pause(120);c.pause(150);eq(c.elapsed(900),120);
        c.resume(1000);c.resume(1100);eq(c.elapsed(1100),220);
        c.pause(1200);c.resume(1600);eq(c.elapsed(1800),520);
        c.freeze(1800);c.freeze(2000);eq(c.elapsed(8000),520);
        c.pause(9000);c.resume(10000);eq(c.elapsed(12000),520);
        c.reset(false);yes(!c.isStarted());eq(c.elapsed(20000),-1);
        c.restartAt(21000,true);eq(c.elapsed(22000),0);
        c.resume(23000);eq(c.elapsed(23500),500);
        c.freeze(23600);eq(c.elapsed(25000),600);
        c.unfreeze();eq(c.elapsed(25000),2000);
        c.reset(true);yes(c.startIfIdle(26000));eq(c.elapsed(27000),0);
        c.resume(28000);eq(c.elapsed(28500),500);
        c.reset(false);c.startIfIdle(30000);eq(c.elapsed(29999),0);
        c.freeze(30050);eq(c.elapsed(999999),50);
        System.out.println("RaceClockTest PASS");
    }
}
