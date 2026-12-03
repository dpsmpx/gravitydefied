package org.happysanta.gd.Game;

/** A single sequential run. Times are supplied by a monotonic clock. Added 2026-12-03. */
public final class SpeedrunSession {
    public final int group, league, trackCount;
    public final String recordKey;
    private final long[] splits;
    private int completed, crashes;
    private long elapsed, resumedAt;
    private boolean running, finished, aborted;

    public SpeedrunSession(int group, int league, int count, String recordKey) {
        if (group < 0 || league < 0 || count < 1 || recordKey == null)
            throw new IllegalArgumentException("Invalid speedrun");
        this.group = group;
        this.league = league;
        this.trackCount = count;
        this.recordKey = recordKey;
        splits = new long[count];
    }
    public synchronized void resume(long now) {
        if (!running && !finished && !aborted) { resumedAt = now; running = true; }
    }
    public synchronized void pause(long now) {
        if (running) { elapsed += Math.max(0, now - resumedAt); running = false; }
    }
    public synchronized long elapsed(long now) {
        return elapsed + (running ? Math.max(0, now - resumedAt) : 0);
    }
    public synchronized void crash() {
        if (!finished && !aborted) crashes++;
    }
    public synchronized boolean finishTrack(long now) {
        if (!running || finished || aborted) return false;
        splits[completed++] = elapsed(now);
        if (completed == trackCount) { pause(now); finished = true; }
        return true;
    }
    public synchronized void abort(long now) {
        if (!finished) { pause(now); aborted = true; }
    }
    public synchronized int completed() { return completed; }
    public synchronized int crashes() { return crashes; }
    public synchronized boolean isFinished() { return finished; }
    public synchronized boolean isAborted() { return aborted; }
    public synchronized long[] splits() {
        return java.util.Arrays.copyOf(splits, completed);
    }
}
