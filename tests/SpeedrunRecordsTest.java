import android.content.Context;
import android.content.SharedPreferences;
import org.happysanta.gd.Game.SpeedrunSession;
import org.happysanta.gd.Storage.SpeedrunRecords;
import java.util.HashMap;
import java.util.Map;

public final class SpeedrunRecordsTest {
    static void yes(boolean value){if(!value)throw new AssertionError();}
    static final class Prefs implements SharedPreferences {
        final Map<String,Object> map=new HashMap<>();
        int stringReads,writes;
        public long getLong(String key,long fallback){Object v=map.get(key);return v==null?fallback:(Long)v;}
        public String getString(String key,String fallback){stringReads++;Object v=map.get(key);return v==null?fallback:(String)v;}
        public Editor edit(){
            return new Editor(){
                final Map<String,Object> pending=new HashMap<>();
                public Editor putLong(String key,long value){pending.put(key,value);return this;}
                public Editor putString(String key,String value){pending.put(key,value);return this;}
                public void apply(){writes++;map.putAll(pending);}
            };
        }
    }
    static SpeedrunSession run(String key,long total){
        SpeedrunSession s=new SpeedrunSession(0,0,2,key);
        s.resume(100);yes(s.finishTrack(100+total/2));yes(s.finishTrack(100+total));return s;
    }
    public static void main(String[] args){
        Prefs p=new Prefs();
        SpeedrunRecords records=new SpeedrunRecords(new Context(){
            public SharedPreferences getSharedPreferences(String name,int mode){return p;}
        });
        records.save(run("a",200));yes(p.writes==1&&p.stringReads==0);
        records.save(run("a",300));yes(p.writes==1&&p.stringReads==0);
        records.save(run("a",150));yes(p.writes==2&&p.stringReads==0);
        records.save(run("a",150));yes(p.writes==2&&p.stringReads==1);
        p.map.remove("a_splits");records.save(run("a",150));yes(p.writes==3&&p.stringReads==2);
        p.map.put("a_splits","broken");records.save(run("a",150));yes(p.writes==4&&p.stringReads==3);
        records.save(run("b",400));yes(p.writes==5&&p.stringReads==3);
        SpeedrunRecords.Best best=records.reference("a",2);
        yes(best.millis==150&&best.splits[0]==75&&best.splits[1]==150&&records.best("b")==400);
        SpeedrunSession aborted=new SpeedrunSession(0,0,2,"a");
        aborted.resume(10);aborted.abort(20);records.save(aborted);yes(p.writes==5);
        System.out.println("SpeedrunRecordsTest PASS");
    }
}
