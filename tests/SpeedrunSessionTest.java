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
        run.crash();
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
        System.out.println("SpeedrunSessionTest PASS");
    }
}
