package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;
import org.happysanta.gd.Game.RaceTelemetry;
import org.happysanta.gd.Game.AchievementGoal;

/**
 * Local-only cumulative statistics. Added 2026-12-03; extended without
 * resetting v1 counters. The game thread writes once per lifecycle event.
 */
public final class PlayerStatistics {
    private static final String FILE = "GDPlayerStatistics_v1";
    private final SharedPreferences preferences;

    public PlayerStatistics(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public enum Outcome { CRASH, FINISH, ABANDONED }

    public static String trackKey(long packId, int group, int track) {
        return "track_" + packId + "_" + group + "_" + track + "_";
    }

    public static String geometryKey(long packId,int group,String geometry){
        return org.happysanta.gd.Game.TrackHistoryKey.of(packId,group,geometry);
    }

    public synchronized long startAttempt(String trackKey) {
        Update update=new Update();
        update.add("attempts",1);
        if(trackKey!=null)update.add(trackKey+"attempts",1);
        // An interrupted process must not silently preserve an uncompleted streak.
        long current=get("currentStreak");
        update.put("currentStreak",current,AchievementGoal.startingStreak(current,
                preferences.getBoolean("streakAttemptPending",false)));
        update.editor.putBoolean("streakAttemptPending",true);
        return update.apply();
    }

    public synchronized long endAttempt(Outcome outcome, long elapsedMillis, String trackKey,
                                         RaceTelemetry.Snapshot telemetry, boolean difficult) {
        String key=outcome==Outcome.CRASH?"crashes":outcome==Outcome.FINISH?"finishes":"abandoned";
        long elapsed=Math.max(0L,elapsedMillis);
        Update update=new Update();
        update.add(key,1);
        update.add("raceMillis",elapsed);
        long current=get("currentStreak");
        long streak=AchievementGoal.nextStreak(current,outcome==Outcome.FINISH);
        update.put("currentStreak",current,streak);
        update.max("bestStreak",streak);
        update.editor.putBoolean("streakAttemptPending",false);
        if(trackKey!=null){
            long previous=get(trackKey+key);
            update.put(trackKey+key,previous,previous+1);
            update.add(trackKey+"raceMillis",elapsed);
            if(outcome==Outcome.FINISH&&previous==0)
                update.addUnique(trackKey.startsWith("geom2_"));
        }
        if(outcome==Outcome.FINISH){
            update.minPositive("bestMillis",elapsed);
            if(trackKey!=null)update.minPositive(trackKey+"bestMillis",elapsed);
            if(difficult)update.add("difficultFinishes",1);
        }
        if(telemetry!=null){
            update.add("distanceMilli",telemetry.distanceMilli);
            update.max("maxSpeedMilli",telemetry.maxSpeedMilli);
            update.max("longestJumpMilli",telemetry.longestJumpMilli);
            update.add("airMillis",telemetry.airMillis);
            update.add("wheelieMillis",telemetry.wheelieMillis);
            update.add("jumps",telemetry.jumps);
            update.add("wheelies",telemetry.wheelies);
            update.add("flips",telemetry.flips);
            update.add("frontLandings",telemetry.frontLandings);
            update.add("rearLandings",telemetry.rearLandings);
        }
        return update.apply();
    }

    private long get(String key){return preferences.getLong(key,0L);}

    /** One editor per event. Each changed metric is evaluated with its pre-write value.
     * Each counter is updated at most once per event; no persistent cache across attempts.
     */
    private final class Update {
        final SharedPreferences.Editor editor=preferences.edit();
        long newly;
        void put(String key,long previous,long next){
            if(previous==next)return;
            editor.putLong(key,next);
            newly|=AchievementGoal.crossed(key,previous,next);
        }
        void add(String key,long value){
            if(value<=0)return;
            long previous=get(key);
            put(key,previous,previous+value);
        }
        void max(String key,long value){
            long previous=get(key);
            put(key,previous,Math.max(previous,value));
        }
        void minPositive(String key,long value){
            if(value<=0)return;
            long previous=get(key);
            if(previous==0||value<previous)put(key,previous,value);
        }
        void addUnique(boolean geometry){
            String key=geometry?"geometryUniqueTracks":"uniqueTracks";
            long previous=get(key),other=get(geometry?"uniqueTracks":"geometryUniqueTracks");
            long next=previous+1;
            // Do not announce a legacy/content threshold twice: their histories overlap.
            editor.putLong(key,next);
            newly|=AchievementGoal.crossed("uniqueTracks",
                org.happysanta.gd.Game.TrackHistoryKey.uniqueLowerBound(previous,other),
                org.happysanta.gd.Game.TrackHistoryKey.uniqueLowerBound(next,other));
        }
        long apply(){editor.apply();return newly;}
    }

    public synchronized java.util.Map<String, ?> catalogSnapshot() { return preferences.getAll(); }

    public synchronized Snapshot snapshot() { return new Snapshot(this, ""); }
    public synchronized Snapshot snapshot(String trackKey) { return new Snapshot(this, trackKey==null?"unverified_empty_":trackKey); }

    public static final class Snapshot implements AchievementGoal.Values {
        public final long legacyUniqueTracks, geometryUniqueTracks,currentStreak,bestStreak;
        public final long attempts, crashes, finishes, abandoned, raceMillis, bestMillis,
                uniqueTracks, difficultFinishes, distanceMilli, maxSpeedMilli, longestJumpMilli,
                airMillis, wheelieMillis, jumps, wheelies, flips, frontLandings, rearLandings;

        @Override public long get(String metric){
            switch(metric){
                case "finishes":return finishes;
                case "attempts":return attempts;
                case "uniqueTracks":return uniqueTracks;
                case "difficultFinishes":return difficultFinishes;
                case "jumps":return jumps;
                case "wheelies":return wheelies;
                case "flips":return flips;
                case "bestStreak":return bestStreak;
                case "airMillis":return airMillis;
                case "wheelieMillis":return wheelieMillis;
                default:return 0;
            }
        }
        private Snapshot(PlayerStatistics stats, String prefix) {
            attempts = stats.get(prefix + "attempts"); crashes = stats.get(prefix + "crashes");
            finishes = stats.get(prefix + "finishes"); abandoned = stats.get(prefix + "abandoned");
            raceMillis = stats.get(prefix + "raceMillis"); bestMillis = stats.get(prefix + "bestMillis");
            legacyUniqueTracks=stats.get(prefix+"uniqueTracks");geometryUniqueTracks=stats.get(prefix+"geometryUniqueTracks");
            uniqueTracks=org.happysanta.gd.Game.TrackHistoryKey.uniqueLowerBound(legacyUniqueTracks,geometryUniqueTracks);
            currentStreak=stats.get(prefix+"currentStreak");bestStreak=stats.get(prefix+"bestStreak");
            difficultFinishes = stats.get(prefix + "difficultFinishes");
            distanceMilli = stats.get(prefix + "distanceMilli"); maxSpeedMilli = stats.get(prefix + "maxSpeedMilli");
            longestJumpMilli = stats.get(prefix + "longestJumpMilli"); airMillis = stats.get(prefix + "airMillis");
            wheelieMillis = stats.get(prefix + "wheelieMillis"); jumps = stats.get(prefix + "jumps");
            wheelies = stats.get(prefix + "wheelies"); flips = stats.get(prefix + "flips");
            frontLandings = stats.get(prefix + "frontLandings"); rearLandings = stats.get(prefix + "rearLandings");
        }
    }
}
