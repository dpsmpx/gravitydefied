package org.happysanta.gd.Game;
import org.happysanta.gd.Storage.Replay;

/** Adjacent distinct recorded timestamp, not an arbitrary frame-rate approximation. */
public final class ReplayNavigation {
    private ReplayNavigation(){}
    public static int step(Replay replay,int position,boolean forward){
        int count=replay.frames.size();
        if(count==0)return 0;
        int lo=0,hi=count;
        while(lo<hi){
            int mid=(lo+hi)>>>1;
            int time=replay.frames.get(mid).timeMs;
            if(time<position||forward&&time==position)lo=mid+1;else hi=mid;
        }
        int index=forward?Math.min(lo,count-1):Math.max(0,lo-1);
        return replay.frames.get(index).timeMs;
    }
}
