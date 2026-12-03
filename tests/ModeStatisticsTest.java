import org.happysanta.gd.Game.TrainingAttempt;
import org.happysanta.gd.Game.SpeedrunSession;
public class ModeStatisticsTest{
    static void yes(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        TrainingAttempt a=new TrainingAttempt();
        yes(!a.begin(false,false,false,false));
        yes(!a.begin(true,true,false,false));
        yes(!a.begin(true,false,true,false));
        yes(!a.begin(true,false,false,true));
        yes(a.begin(true,false,false,false));
        yes(!a.begin(true,false,false,false));
        yes(a.end()&&!a.end());
        yes(a.begin(true,false,false,false)&&a.end());
        SpeedrunSession s=new SpeedrunSession(0,0,2,"test");
        yes(s.takeSummary()==null);
        s.resume(100);s.crash(150);yes(s.finishTrack(200));s.pause(250);
        s.resume(1000);yes(s.finishTrack(1200));
        s.abort(2000);
        SpeedrunSession.Summary summary=s.takeSummary();
        yes(summary.finished&&summary.tracks==2&&summary.crashes==1&&summary.elapsedMillis==350);
        yes(s.takeSummary()==null);
        SpeedrunSession b=new SpeedrunSession(0,0,3,"abort");
        b.resume(100);yes(b.finishTrack(200));b.crash(250);b.abort(300);b.abort(999);
        summary=b.takeSummary();
        yes(!summary.finished&&summary.tracks==1&&summary.crashes==1&&summary.elapsedMillis==200);
        yes(b.takeSummary()==null);
        System.out.println("ModeStatisticsTest PASS");
    }
}
