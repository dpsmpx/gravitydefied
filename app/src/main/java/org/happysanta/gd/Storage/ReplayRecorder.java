package org.happysanta.gd.Storage;

import org.happysanta.gd.Game.Physics;

import java.util.ArrayList;

public final class ReplayRecorder {

    private static final int MAX_FRAMES = 120000;

    private ArrayList<Replay.Frame> frames = new ArrayList<>();
    private boolean recording;
    private boolean truncated;

    public void start() {
        frames.clear();
        recording = true;
        truncated = false;
    }

    public void cancel() {
        frames.clear();
        recording = false;
    }

    public boolean isRecording() {
        return recording;
    }

    public void record(Physics physics, long elapsedMs) {
        if (!recording) return;
        if (frames.size() >= MAX_FRAMES) { truncated = true; return; }

        Replay.Frame frame = new Replay.Frame((int) Math.max(0, Math.min(Integer.MAX_VALUE, elapsedMs)));
        frame.inputX = physics.getReplayInputX();
        frame.inputY = physics.getReplayInputY();
        physics.copyReplayState(frame);
        frames.add(frame);
    }

    public Replay finish(long levelId, int level, int track, long timeCs) {
        if (!recording || truncated || frames.isEmpty() || timeCs <= 0) {
            cancel();
            return null;
        }

        recording = false;
        // Each frame was allocated and populated exactly once by record().
        // Transfer ownership; subsequent attempts receive a new list.
        ArrayList<Replay.Frame> completed=frames;
        frames=new ArrayList<>();
        return new Replay(levelId, level, track, timeCs, completed);
    }
}
