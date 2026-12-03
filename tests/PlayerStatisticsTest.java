import android.content.*;
import java.util.*;
import org.happysanta.gd.Storage.PlayerStatistics;
import org.happysanta.gd.Game.*;
public class PlayerStatisticsTest {
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static void eq(long a,long b){if(a!=b)throw new AssertionError(a+" != "+b);}
    static final class Prefs implements SharedPreferences {
        final Map<String,Object> data=new HashMap<>();
        int reads,writes,applies;
        public long getLong(String k,long fallback){reads++;return (Long)data.getOrDefault(k,fallback);}
        public boolean getBoolean(String k,boolean fallback){reads++;return (Boolean)data.getOrDefault(k,fallback);}
        public Map<String,?> getAll(){return new HashMap<>(data);}
        public Editor edit(){return new Editor(){
            final Map<String,Object> pending=new HashMap<>();
            public Editor putLong(String k,long v){writes++;pending.put(k,v);return this;}
            public Editor putBoolean(String k,boolean v){writes++;pending.put(k,v);return this;}
            public void apply(){applies++;data.putAll(pending);}
        };}
        void resetCounts(){reads=writes=applies=0;}
    }
    static final class Ctx extends Context {
        final Prefs p=new Prefs();
        public SharedPreferences getSharedPreferences(String n,int m){return p;}
    }
    static String geom(int i){return "geom2_1_0_"+String.format("%064x",i)+"_";}
    static void compareStart(PlayerStatistics s,String key){
        long before=AchievementGoal.unlocked(s.snapshot());
        long actual=s.startAttempt(key);
        eq(actual,AchievementGoal.newlyUnlocked(before,AchievementGoal.unlocked(s.snapshot())));
    }
    static void compareEnd(PlayerStatistics s,PlayerStatistics.Outcome outcome,long elapsed,String key,RaceTelemetry.Snapshot telemetry,boolean hard){
        long before=AchievementGoal.unlocked(s.snapshot());
        long actual=s.endAttempt(outcome,elapsed,key,telemetry,hard);
        eq(actual,AchievementGoal.newlyUnlocked(before,AchievementGoal.unlocked(s.snapshot())));
    }
    public static void main(String[] args){
        Ctx c=new Ctx();PlayerStatistics s=new PlayerStatistics(c);
        c.p.data.put("attempts",99L);c.p.data.put("uniqueTracks",10L);
        c.p.resetCounts();
        eq(s.startAttempt(geom(0)),AchievementGoal.ATTEMPTS.bit());
        eq(c.p.applies,1);yes(c.p.reads<=4);
        c.p.resetCounts();
        eq(s.endAttempt(PlayerStatistics.Outcome.FINISH,200,geom(0),null,true),
            AchievementGoal.FIRST.bit()|AchievementGoal.HARD.bit());
        eq(c.p.applies,1);eq(s.snapshot().geometryUniqueTracks,1);
        eq(s.snapshot().uniqueTracks,10);eq(s.snapshot().bestMillis,200);
        compareStart(s,geom(0));compareEnd(s,PlayerStatistics.Outcome.FINISH,500,geom(0),null,false);
        eq(s.snapshot().geometryUniqueTracks,1);eq(s.snapshot().bestMillis,200);
        // A pending interrupted attempt resets the streak, including after recreation.
        compareStart(s,geom(1));s=new PlayerStatistics(c);
        compareStart(s,geom(1));eq(s.snapshot().currentStreak,0);
        compareEnd(s,PlayerStatistics.Outcome.CRASH,0,geom(1),null,false);
        Random random=new Random(47);
        for(int i=0;i<800;i++){
            String key=i%7==0?null:i%5==0?"track_1_0_"+random.nextInt(60)+"_":geom(random.nextInt(80));
            compareStart(s,key);
            PlayerStatistics.Outcome outcome=PlayerStatistics.Outcome.values()[random.nextInt(3)];
            RaceTelemetry.Snapshot telemetry=new RaceTelemetry.Snapshot(
                random.nextInt(10000),random.nextInt(1000),random.nextInt(1000),
                random.nextInt(1000),random.nextInt(1000),random.nextInt(4),
                random.nextInt(4),random.nextInt(2),random.nextInt(2),random.nextInt(2));
            compareEnd(s,outcome,random.nextInt(1000),key,telemetry,random.nextBoolean());
        }
        Ctx zero=new Ctx();PlayerStatistics z=new PlayerStatistics(zero);
        z.startAttempt(null);zero.p.resetCounts();
        z.endAttempt(PlayerStatistics.Outcome.ABANDONED,0,null,
            new RaceTelemetry.Snapshot(0,0,0,0,0,0,0,0,0,0),false);
        eq(zero.p.applies,1);eq(zero.p.writes,2);
        yes(zero.p.reads<=5);
        eq(z.snapshot().abandoned,1);eq(z.snapshot().raceMillis,0);
        System.out.println("PlayerStatisticsTest PASS");
    }
}
