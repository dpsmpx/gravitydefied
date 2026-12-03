package org.happysanta.gd.Game;

/** Game-thread finish presentation. No nested loop, sleeps or wall-clock deadlines. */
public final class FinishTransition {
    public enum Action { NONE, WAIT, ANIMATE, RESULT }
    private static final long DURATION=1_000_000_000L, FRAME=30_000_000L;
    private boolean active;
    private long started,nextFrame;
    private long resultCs;
    public void begin(long now,long centiseconds){
        if(active)return;
        active=true;started=nextFrame=now;resultCs=Math.max(0,centiseconds);
    }
    public boolean active(){return active;}
    public long resultCs(){return resultCs;}
    public Action poll(long now,boolean skip){
        if(!active)return Action.NONE;
        if(skip||now-started>=DURATION){active=false;return Action.RESULT;}
        if(now-nextFrame<0)return Action.WAIT;
        // Never catch up a burst of missed animation frames.
        nextFrame=now+FRAME;return Action.ANIMATE;
    }
    public void cancel(){active=false;}
    /** Freeze elapsed time at the outcome, not after persistence or animation. */
    public static long elapsed(long started,long paused,long pauseStarted,long now){
        if(started<=0)return -1;
        long currentPaused=Math.max(0,paused);
        if(pauseStarted>0)currentPaused+=Math.max(0,now-pauseStarted);
        return Math.max(0,now-started-currentPaused);
    }
}
