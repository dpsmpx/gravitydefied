package org.happysanta.gd.Game;

import org.happysanta.gd.Storage.Replay;

/** Earliest crossing of a horizontal coordinate, including backtracking and repeated timestamps. */
public final class GhostProgress {
    public static final long UNKNOWN=Long.MIN_VALUE;
    private final int[] frontier,fromX,fromTime,toTime;
    private int size;
    public GhostProgress(Replay replay){
        int count=replay.frames.size();
        frontier=new int[count];fromX=new int[count];fromTime=new int[count];toTime=new int[count];
        int previousX=0,previousTime=0;
        for(Replay.Frame f:replay.frames){
            int x=f.x[0],time=f.timeMs;
            if(size==0||x>frontier[size-1]){
                frontier[size]=x;fromX[size]=size==0?x:previousX;
                fromTime[size]=size==0?time:previousTime;toTime[size]=time;size++;
            }
            previousX=x;previousTime=time;
        }
    }
    public long firstCrossing(int x){
        if(size==0||x<frontier[0]||x>frontier[size-1])return UNKNOWN;
        int low=0,high=size-1;
        while(low<high){int mid=(low+high)>>>1;if(frontier[mid]<x)low=mid+1;else high=mid;}
        if(low==0||x==frontier[low])return toTime[low];
        long span=(long)frontier[low]-fromX[low];
        if(span<=0)return UNKNOWN;
        return fromTime[low]+Math.round((toTime[low]-(long)fromTime[low])*((x-(long)fromX[low])/ (double)span));
    }
    /** UI observation: retain the first delta at the furthest observed position. */
    public static final class Tracker{
        private boolean seen;
        private int furthest;
        private long delta=UNKNOWN,lastElapsed=-1;
        public long observe(GhostProgress reference,int x,long elapsed){
            if(elapsed<0||reference==null){reset();return UNKNOWN;}
            if(elapsed<lastElapsed)reset();
            lastElapsed=elapsed;
            if(!seen||x>furthest){
                seen=true;furthest=x;
                long crossing=reference.firstCrossing(x);
                delta=crossing==UNKNOWN?UNKNOWN:elapsed-crossing;
            }
            return delta;
        }
        public void reset(){seen=false;lastElapsed=-1;delta=UNKNOWN;}
    }
}
