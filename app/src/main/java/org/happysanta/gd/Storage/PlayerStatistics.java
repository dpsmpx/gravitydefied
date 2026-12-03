package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Local-only cumulative statistics. Added 2026-12-03 to the dpsmpx fork.
 * The game thread reports lifecycle events, never individual physics ticks.
 */
public final class PlayerStatistics {
    private static final String FILE = "GDPlayerStatistics_v1";
    private final SharedPreferences preferences;

    public PlayerStatistics(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public enum Outcome { CRASH, FINISH, ABANDONED }

    public synchronized void startAttempt() {
        preferences.edit().putLong("attempts", get("attempts") + 1L).apply();
    }

    public synchronized void endAttempt(Outcome outcome, long elapsedMillis) {
        String key = outcome == Outcome.CRASH ? "crashes" :
                outcome == Outcome.FINISH ? "finishes" : "abandoned";
        long elapsed = Math.max(0L, elapsedMillis);
        SharedPreferences.Editor editor = preferences.edit()
                .putLong(key, get(key) + 1L)
                .putLong("raceMillis", get("raceMillis") + elapsed);
        if (outcome == Outcome.FINISH && elapsed > 0L) {
            long best = get("bestMillis");
            if (best == 0L || elapsed < best) editor.putLong("bestMillis", elapsed);
        }
        editor.apply();
    }

    private long get(String key) {
        return preferences.getLong(key, 0L);
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(get("attempts"), get("crashes"), get("finishes"),
                get("abandoned"), get("raceMillis"), get("bestMillis"));
    }

    public static final class Snapshot {
        public final long attempts, crashes, finishes, abandoned, raceMillis, bestMillis;

        private Snapshot(long attempts, long crashes, long finishes, long abandoned,
                         long raceMillis, long bestMillis) {
            this.attempts = attempts;
            this.crashes = crashes;
            this.finishes = finishes;
            this.abandoned = abandoned;
            this.raceMillis = raceMillis;
            this.bestMillis = bestMillis;
        }
    }
}
