package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;
import org.happysanta.gd.Game.RaceTelemetry;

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

    public synchronized void startAttempt(String trackKey) {
        SharedPreferences.Editor editor = preferences.edit().putLong("attempts", get("attempts") + 1L);
        if (trackKey != null) editor.putLong(trackKey + "attempts", get(trackKey + "attempts") + 1L);
        editor.apply();
    }

    public synchronized void endAttempt(Outcome outcome, long elapsedMillis, String trackKey,
                                         RaceTelemetry.Snapshot telemetry, boolean difficult) {
        String key = outcome == Outcome.CRASH ? "crashes" :
                outcome == Outcome.FINISH ? "finishes" : "abandoned";
        long elapsed = Math.max(0L, elapsedMillis);
        SharedPreferences.Editor editor = preferences.edit();
        add(editor, key, 1);
        add(editor, "raceMillis", elapsed);
        if (trackKey != null) {
            add(editor, trackKey + key, 1);
            add(editor, trackKey + "raceMillis", elapsed);
            if (outcome == Outcome.FINISH && get(trackKey + "finishes") == 0)
                add(editor, trackKey.startsWith("geom2_")?"geometryUniqueTracks":"uniqueTracks", 1);
        }
        if (outcome == Outcome.FINISH) {
            minPositive(editor, "bestMillis", elapsed);
            if (trackKey != null) minPositive(editor, trackKey + "bestMillis", elapsed);
            if (difficult) add(editor, "difficultFinishes", 1);
        }
        if (telemetry != null) {
            add(editor, "distanceMilli", telemetry.distanceMilli);
            max(editor, "maxSpeedMilli", telemetry.maxSpeedMilli);
            max(editor, "longestJumpMilli", telemetry.longestJumpMilli);
            add(editor, "airMillis", telemetry.airMillis);
            add(editor, "wheelieMillis", telemetry.wheelieMillis);
            add(editor, "jumps", telemetry.jumps);
            add(editor, "wheelies", telemetry.wheelies);
            add(editor, "flips", telemetry.flips);
            add(editor, "frontLandings", telemetry.frontLandings);
            add(editor, "rearLandings", telemetry.rearLandings);
        }
        editor.apply();
    }

    private long get(String key) { return preferences.getLong(key, 0L); }
    private void add(SharedPreferences.Editor editor, String key, long value) {
        editor.putLong(key, get(key) + Math.max(0L, value));
    }
    private void max(SharedPreferences.Editor editor, String key, long value) {
        editor.putLong(key, Math.max(get(key), value));
    }
    private void minPositive(SharedPreferences.Editor editor, String key, long value) {
        if (value > 0 && (get(key) == 0 || value < get(key))) editor.putLong(key, value);
    }

    public synchronized java.util.Map<String, ?> catalogSnapshot() { return preferences.getAll(); }

    public synchronized Snapshot snapshot() { return new Snapshot(this, ""); }
    public synchronized Snapshot snapshot(String trackKey) { return new Snapshot(this, trackKey==null?"unverified_empty_":trackKey); }

    public static final class Snapshot {
        public final long legacyUniqueTracks, geometryUniqueTracks;
        public final long attempts, crashes, finishes, abandoned, raceMillis, bestMillis,
                uniqueTracks, difficultFinishes, distanceMilli, maxSpeedMilli, longestJumpMilli,
                airMillis, wheelieMillis, jumps, wheelies, flips, frontLandings, rearLandings;

        private Snapshot(PlayerStatistics stats, String prefix) {
            attempts = stats.get(prefix + "attempts"); crashes = stats.get(prefix + "crashes");
            finishes = stats.get(prefix + "finishes"); abandoned = stats.get(prefix + "abandoned");
            raceMillis = stats.get(prefix + "raceMillis"); bestMillis = stats.get(prefix + "bestMillis");
            legacyUniqueTracks=stats.get(prefix+"uniqueTracks");geometryUniqueTracks=stats.get(prefix+"geometryUniqueTracks");
            uniqueTracks=org.happysanta.gd.Game.TrackHistoryKey.uniqueLowerBound(legacyUniqueTracks,geometryUniqueTracks);
            difficultFinishes = stats.get(prefix + "difficultFinishes");
            distanceMilli = stats.get(prefix + "distanceMilli"); maxSpeedMilli = stats.get(prefix + "maxSpeedMilli");
            longestJumpMilli = stats.get(prefix + "longestJumpMilli"); airMillis = stats.get(prefix + "airMillis");
            wheelieMillis = stats.get(prefix + "wheelieMillis"); jumps = stats.get(prefix + "jumps");
            wheelies = stats.get(prefix + "wheelies"); flips = stats.get(prefix + "flips");
            frontLandings = stats.get(prefix + "frontLandings"); rearLandings = stats.get(prefix + "rearLandings");
        }
    }
}
