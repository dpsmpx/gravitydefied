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
        // Page boundaries, cumulative deltas, partial/empty routes and legacy totals.
        SpeedrunSession empty=new SpeedrunSession(0,0,1,"empty");
        check(empty.splitPageCount()==1&&empty.splitPage(0).length==0&&empty.latestSplitDelta()==null);
        SpeedrunSession.Route largeRoute=SpeedrunSession.Route.create(new int[]{12,0,201},0,true,2);
        long[] ref=new long[largeRoute.count()];
        for(int i=0;i<ref.length;i++)ref[i]=(i+1)*100L;
        SpeedrunSession large=new SpeedrunSession(largeRoute,0,false,"large",ref[ref.length-1],ref);
        large.resume(100);
        for(int i=0;i<ref.length;i++)check(large.finishTrack(100+(i+1)*90L));
        check(large.splitPageCount()==18&&large.latestSplitDelta()==-2130L);
        SpeedrunSession.SplitRow row=large.splitPage(1)[0];
        check(row.index==12&&row.group==2&&row.track==0&&row.duration==90&&row.cumulative==1170&&row.delta==-130L);
        SpeedrunSession.SplitRow[] last=large.splitPage(17);
        check(last.length==9&&last[8].index==212&&last[8].duration==90);
        try{large.splitPage(18);throw new AssertionError("out of range page");}catch(IllegalArgumentException expected){}
        try{large.splitPage(-1);throw new AssertionError("negative page");}catch(IllegalArgumentException expected){}
        SpeedrunSession legacy=new SpeedrunSession(largeRoute,0,false,"legacy",1000,null);
        legacy.resume(100);legacy.finishTrack(190);legacy.abort(200);
        check(legacy.splitPageCount()==1&&legacy.splitPage(0).length==1&&legacy.splitPage(0)[0].delta==null);
        check(legacy.latestSplitDelta()==null);
        // Pause races with a step already admitted by the game thread.
        SpeedrunSession paused=new SpeedrunSession(0,0,2,"pause-race");
        paused.resume(100);
        check(paused.beginPhysicsStep()&&!paused.beginPhysicsStep());
        paused.pause(200);
        check(paused.completePhysicsStep(1,false,210)==SpeedrunSession.StepOutcome.CROSSING);
        check(paused.completed()==1&&paused.splits()[0]==100&&!paused.isAborted());
        check(!paused.beginPhysicsStep());
        check(paused.completePhysicsStep(1,false,220)==SpeedrunSession.StepOutcome.NONE);
        paused.resume(500);
        check(paused.pendingTrackIndex()==1&&!paused.beginPhysicsStep());
        check(!paused.finishTrack(510)&&!paused.crash(510));
        check(!paused.markTrackReady(0)&&!paused.markTrackReady(2));
        check(paused.markTrackReady(1)&&!paused.markTrackReady(1));
        check(paused.beginPhysicsStep());
        paused.pause(650); // crossing timestamp was sampled before the pause
        check(paused.completePhysicsStep(2,false,620)==SpeedrunSession.StepOutcome.CROSSING);
        check(paused.isFinished()&&paused.elapsed(900)==220&&paused.splits()[1]==220);
        check(paused.takeSummary().elapsedMillis==220&&paused.takeSummary()==null);
        SpeedrunSession failed=new SpeedrunSession(route,0,true,"pause-crash",0,null);
        failed.resume(100);check(failed.beginPhysicsStep());failed.pause(150);
        check(failed.completePhysicsStep(5,true,160)==SpeedrunSession.StepOutcome.TERMINAL_CRASH);
        check(failed.isAborted()&&failed.crashes()==1&&failed.elapsed(999)==50);
        SpeedrunSession abandoned=new SpeedrunSession(0,0,2,"abandon-step");
        abandoned.resume(100);check(abandoned.beginPhysicsStep());abandoned.abort(120);
        check(abandoned.completePhysicsStep(1,false,130)==SpeedrunSession.StepOutcome.NONE);
        check(abandoned.completed()==0&&abandoned.takeSummary().tracks==0);
        SpeedrunSession normal=new SpeedrunSession(0,0,2,"normal-step");
        normal.resume(100);check(normal.beginPhysicsStep());
        check(normal.completePhysicsStep(3,true,150)==SpeedrunSession.StepOutcome.NONE);
        check(normal.beginPhysicsStep());
        check(normal.completePhysicsStep(5,false,160)==SpeedrunSession.StepOutcome.NONE);
        check(normal.crashes()==1&&normal.beginPhysicsStep());
        check(normal.completePhysicsStep(1,false,180)==SpeedrunSession.StepOutcome.CROSSING);
        check(normal.elapsed(200)==100&&normal.splits()[0]==80);
        check(normal.pendingTrackIndex()==1&&!normal.beginPhysicsStep());
        normal.pause(210);normal.resume(300);
        check(normal.pendingTrackIndex()==1&&!normal.beginPhysicsStep());
        normal.abort(350);
        check(normal.pendingTrackIndex()==-1&&!normal.markTrackReady(1));
        check(normal.takeSummary().tracks==1&&normal.takeSummary()==null);
        check(paused.pendingTrackIndex()==-1&&!paused.markTrackReady(2));
        System.out.println("SpeedrunSessionTest PASS");
    }
}
