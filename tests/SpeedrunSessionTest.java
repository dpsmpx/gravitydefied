import org.happysanta.gd.Game.SpeedrunSession;

public final class SpeedrunSessionTest {
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Speedrun regression");
    }
    public static void main(String[] args) {
        SpeedrunSession run = new SpeedrunSession(0, 0, 2, "test");
        run.resume(100);
        run.pause(200);
        run.pause(300);
        check(run.elapsed(500) == 100);
        run.resume(500);
        run.crash(600);
        check(run.finishTrack(800));
        check(run.completed() == 1 && run.splits()[0] == 400 && run.crashes() == 1);
        check(run.finishTrack(1000));
        check(run.isFinished() && run.elapsed(9999) == 600);
        check(!run.finishTrack(1001));
        run.resume(1200);
        run.abort(1300);
        check(run.isFinished() && !run.isAborted() && run.elapsed(1500) == 600);
        SpeedrunSession aborted = new SpeedrunSession(1, 0, 1, "abort");
        aborted.resume(10);
        aborted.abort(40);
        aborted.resume(60);
        check(aborted.isAborted() && !aborted.finishTrack(100) && aborted.elapsed(100) == 30);
        SpeedrunSession.Route route=SpeedrunSession.Route.create(new int[]{2,0,1,1},0,true,3);
        check(route.count()==4&&route.groupAt(2)==2&&route.trackAt(2)==0&&route.groupAt(3)==3);
        try{SpeedrunSession.Route.create(new int[]{2,0,1,1},0,true,2);throw new AssertionError("locked group accepted");}
        catch(IllegalArgumentException expected){}
        SpeedrunSession noCrash=new SpeedrunSession(route,0,true,"whole_nc",400,new long[]{100,200,300,400});
        noCrash.resume(10);check(noCrash.finishTrack(90));check(noCrash.crash(120));
        check(noCrash.isAborted()&&noCrash.crashes()==1&&noCrash.elapsed(999)==110);
        check(!noCrash.finishTrack(200)&&!noCrash.crash(200));
        check(noCrash.takeSummary().tracks==1&&noCrash.takeSummary()==null);
        check(noCrash.referenceSplits()[0]==100);
        check(!SpeedrunSession.validSplits(new long[]{10,9,30,40},4,40));
        check(!SpeedrunSession.validSplits(new long[]{10,20,30,39},4,40));
        check(SpeedrunSession.validSplits(new long[]{10,20,30,40},4,40));
        SpeedrunSession ordinary=new SpeedrunSession(route,0,false,"whole",0,null);
        ordinary.resume(100);check(!ordinary.crash(120));
        for(int i=0;i<4;i++)check(ordinary.finishTrack(200+100*i));
        check(ordinary.isFinished()&&ordinary.crashes()==1&&ordinary.elapsed(999)==400);
        System.out.println("SpeedrunSessionTest PASS");
    }
}
