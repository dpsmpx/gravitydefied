package org.happysanta.gd.Game;

/** One attempt's elapsed milliseconds. All timestamps must use the same monotonic clock.
 * The short synchronized operations protect the game/UI thread handoff; no I/O under the lock.
 */
public final class RaceClock {
    private boolean started,paused;
    private long startedAt,pausedAt,pausedTotal,frozen=-1;

    public synchronized boolean isStarted(){return started;}

    public synchronized void reset(boolean menuPaused){
        started=false;paused=menuPaused;
        startedAt=pausedAt=pausedTotal=0;
        frozen=-1;
    }

    public synchronized void restartAt(long now,boolean menuPaused){
        reset(menuPaused);
        startIfIdle(now);
    }

    public synchronized boolean startIfIdle(long now){
        if(started)return false;
        started=true;startedAt=now;pausedTotal=0;frozen=-1;
        if(paused)pausedAt=now;
        return true;
    }

    public synchronized void pause(long now){
        if(paused)return;
        paused=true;
        if(started)pausedAt=Math.max(now,startedAt);
    }

    public synchronized void resume(long now){
        if(!paused)return;
        if(started)pausedTotal+=Math.max(0,now-pausedAt);
        paused=false;pausedAt=0;
    }

    public synchronized long elapsed(long now){
        if(frozen>=0)return frozen;
        if(!started)return -1;
        long end=paused?Math.min(now,pausedAt):now;
        return Math.max(0,end-startedAt-pausedTotal);
    }

    public synchronized void freeze(long now){
        if(frozen<0)frozen=Math.max(0,elapsed(now));
    }

    /** Arcade recovery retains the existing attempt and continues its clock. */
    public synchronized void unfreeze(){frozen=-1;}
}
