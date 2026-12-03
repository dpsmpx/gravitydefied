package org.happysanta.gd.Storage;

import java.util.ArrayList;

public final class Replay {

    public static final int STATE_PARTS = 6;

    public final long levelId;
    public final int level;
    public final int track;
    public final long timeCs;
    public final ArrayList<Frame> frames;

    public Replay(long levelId, int level, int track, long timeCs, ArrayList<Frame> frames) {
        this.levelId = levelId;
        this.level = level;
        this.track = track;
        this.timeCs = timeCs;
        this.frames = frames == null ? new ArrayList<Frame>() : frames;
    }

    public boolean isEmpty() {
        return frames.isEmpty();
    }

    public Frame getFrameAt(long elapsedMs) {
        if (frames.isEmpty()) {
            return null;
        }

        if (elapsedMs <= frames.get(0).timeMs) {
            return frames.get(0);
        }

        int lastIndex = frames.size() - 1;
        Frame last = frames.get(lastIndex);
        if (elapsedMs >= last.timeMs) {
            return last;
        }

        int low=lowerFrameIndex(elapsedMs);
        int high=low+1;
        Frame a = frames.get(low);
        Frame b = frames.get(high);
        if (b.timeMs <= a.timeMs) {
            return a;
        }

        float factor = (float) (elapsedMs - a.timeMs) / (float) (b.timeMs - a.timeMs);
        return Frame.interpolate(a, b, factor);
    }

    private int lowerFrameIndex(long elapsedMs) {
        int low = 0;
        int high = frames.size()-1;
        while (low + 1 < high) {
            int mid = (low + high) >>> 1;
            if (frames.get(mid).timeMs <= elapsedMs) {
                low = mid;
            } else {
                high = mid;
            }
        }

        return low;
    }

    /** Caller-owned render scratch: never stored in a replay or shared between threads. */
    public static final class Pose {
        public final int[] x=new int[STATE_PARTS],y=new int[STATE_PARTS],angle=new int[STATE_PARTS];
    }

    public boolean samplePoseAt(long elapsedMs,Pose out){
        if(frames.isEmpty())return false;
        Frame first=frames.get(0),last=frames.get(frames.size()-1);
        Frame a,b;
        if(elapsedMs<=first.timeMs){a=b=first;}
        else if(elapsedMs>=last.timeMs){a=b=last;}
        else{int low=lowerFrameIndex(elapsedMs);a=frames.get(low);b=frames.get(low+1);}
        if(b.timeMs<=a.timeMs){
            System.arraycopy(a.x,0,out.x,0,STATE_PARTS);
            System.arraycopy(a.y,0,out.y,0,STATE_PARTS);
            System.arraycopy(a.angle,0,out.angle,0,STATE_PARTS);
        }else{
            float factor=(float)(elapsedMs-a.timeMs)/(float)(b.timeMs-a.timeMs);
            interpolatePose(a,b,Math.max(0f,Math.min(1f,factor)),out.x,out.y,out.angle);
        }
        return true;
    }

    private static void interpolatePose(Frame a,Frame b,float factor,int[] x,int[] y,int[] angle){
        for(int i=0;i<STATE_PARTS;i++){
            x[i]=(int)Math.round(a.x[i]+((double)b.x[i]-a.x[i])*factor);
            y[i]=(int)Math.round(a.y[i]+((double)b.y[i]-a.y[i])*factor);
            angle[i]=(int)Math.round(a.angle[i]+((double)b.angle[i]-a.angle[i])*factor);
        }
    }

    public static final class Frame {
        public final int timeMs;
        public int inputX;
        public int inputY;
        public final int[] x = new int[STATE_PARTS];
        public final int[] y = new int[STATE_PARTS];
        public final int[] angle = new int[STATE_PARTS];

        public Frame(int timeMs) {
            this.timeMs = Math.max(0, timeMs);
        }

        private Frame(int timeMs, int inputX, int inputY) {
            this.timeMs = Math.max(0, timeMs);
            this.inputX = inputX;
            this.inputY = inputY;
        }

        public Frame copy() {
            Frame copy = new Frame(timeMs, inputX, inputY);
            System.arraycopy(x, 0, copy.x, 0, STATE_PARTS);
            System.arraycopy(y, 0, copy.y, 0, STATE_PARTS);
            System.arraycopy(angle, 0, copy.angle, 0, STATE_PARTS);
            return copy;
        }

        private static Frame interpolate(Frame a, Frame b, float factor) {
            factor = Math.max(0f, Math.min(1f, factor));
            Frame frame = new Frame(
                    Math.round(a.timeMs + (b.timeMs - a.timeMs) * factor),
                    Math.round(a.inputX + (b.inputX - a.inputX) * factor),
                    Math.round(a.inputY + (b.inputY - a.inputY) * factor)
            );

            interpolatePose(a,b,factor,frame.x,frame.y,frame.angle);
            return frame;
        }
    }
}
