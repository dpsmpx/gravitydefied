package org.happysanta.gd.Game;

/** Independent monotonic playback clock; no game engine updates. */
public final class ReplayPlayback {
    private final long duration;
    private double position;
    private long anchor;
    private double speed = 1;
    private boolean playing;

    public ReplayPlayback(long duration) { this.duration = Math.max(0, duration); }
    private double current(long now) {
        return Math.min(duration, position + (playing ? Math.max(0, now-anchor)*speed : 0));
    }
    public long position(long now) {
        double p = current(now);
        if (p >= duration) { position = duration; playing = false; }
        return Math.round(p);
    }
    public boolean isPlaying() { return playing; }
    public void play(long now) {
        if (playing) return;
        if (position >= duration) position = 0;
        anchor = now;
        playing = duration > 0;
    }
    public void pause(long now) { position = current(now); playing = false; }
    public void seek(long value, long now) { position = Math.max(0, Math.min(duration, value)); anchor = now; }
    public void setSpeed(double value, long now) {
        if (value != .25 && value != .5 && value != 1 && value != 1.5 && value != 2) throw new IllegalArgumentException("Invalid playback speed");
        position = current(now); anchor = now; speed = value;
    }
}
