package org.happysanta.gd.Game;

/** Allocation-free hot-path timing, with bounded diagnostic frequency per stream. */
public final class SlowFrameProbe {
    private final long threshold,interval;
    private long lastReport;
    private boolean reported;
    public SlowFrameProbe(long threshold,long interval){
        if(threshold<=0||interval<0)throw new IllegalArgumentException();
        this.threshold=threshold;this.interval=interval;
    }
    public boolean shouldReport(long now,long duration){
        if(duration<threshold||reported&&now-lastReport<interval)return false;
        reported=true;lastReport=now;return true;
    }
}
