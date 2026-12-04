package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;
import org.happysanta.gd.Levels.Loader;
import org.happysanta.gd.Game.SpeedrunSession;
import java.io.InputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Local records isolated by content digest, group, league and rule version. */
public final class SpeedrunRecords {
    private static final Object LOCK=new Object();
    private final SharedPreferences preferences;
    public SpeedrunRecords(Context context) {
        preferences = context.getSharedPreferences("GDSpeedrunRecords_v1", Context.MODE_PRIVATE);
    }
    public static String key(Loader loader, int group, int league) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = loader.getLevelsInputStream("levels.mrg")) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = input.read(buffer)) != -1) digest.update(buffer, 0, n);
            }
            StringBuilder hex = new StringBuilder();
            for (byte value : digest.digest()) {
                hex.append(Character.forDigit((value & 255) >>> 4, 16));
                hex.append(Character.forDigit(value & 15, 16));
            }
            return "rules1_" + hex + "_" + group + "_" + league;
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    public static String categoryKey(Loader loader,SpeedrunSession.Route route,int league,boolean noCrash)throws IOException{
        String base=key(loader,route.wholePack?-1:route.groupAt(0),league);
        return noCrash?base+"_no_crash":base;
    }
    public static String categoryKey(Loader loader,SpeedrunSession.Route route,int league,boolean noCrash,int multiplier)throws IOException{
        String base=categoryKey(loader,route,league,noCrash);
        return multiplier==1?base+"_1x":base;
    }
    public long best(String key){synchronized(LOCK){return preferences.getLong(key,0);}}
    public static final class Best{
        public final long millis;public final long[] splits;
        private Best(long millis,long[] splits){this.millis=millis;this.splits=splits;}
    }
    public Best reference(String key,int count){
        synchronized(LOCK){
            long total=best(key);long[] splits=null;
            try{
                String encoded=preferences.getString(key+"_splits",null);
                if(encoded!=null&&encoded.length()<=count*21L){
                    String[] parts=encoded.split(",",-1);
                    if(parts.length==count){
                        long[] values=new long[count];
                        for(int i=0;i<count;i++)values[i]=Long.parseLong(parts[i]);
                        if(SpeedrunSession.validSplits(values,count,total))splits=values;
                    }
                }
            }catch(RuntimeException ignored){}
            return new Best(total,splits);
        }
    }
    public void save(SpeedrunSession session){
        if(!session.isFinished())return;
        long millis=session.elapsed(0);
        if(millis<=0)return;
        synchronized(LOCK){
            long old=best(session.recordKey);
            // Reject slower results before cloning or parsing a potentially large route.
            if(old>0&&millis>old)return;
            if(old>0&&millis==old&&reference(session.recordKey,session.trackCount).splits!=null)return;
            long[] splits=session.splits();
            if(!SpeedrunSession.validSplits(splits,session.trackCount,millis))return;
            StringBuilder encoded=new StringBuilder();
            for(long split:splits){if(encoded.length()>0)encoded.append(',');encoded.append(split);}
            preferences.edit().putLong(session.recordKey,millis)
                .putString(session.recordKey+"_splits",encoded.toString()).apply();
        }
    }
}
