package org.happysanta.gd.Storage;

/** Compare only compatible, local recordings. A finish always outranks an incomplete attempt. */
public final class ReplayBest {
    private ReplayBest(){}
    public static boolean improves(ReplayCodec.Saved candidate,ReplayCodec.Saved best){
        if(candidate==null||candidate.replay==null||candidate.replay.isEmpty())return false;
        if(best==null||best.replay==null||best.replay.isEmpty())return true;
        if(!candidate.identity.matches(best.identity))return false;
        boolean finished=candidate.outcome==ReplayCodec.Outcome.FINISH;
        boolean bestFinished=best.outcome==ReplayCodec.Outcome.FINISH;
        if(finished!=bestFinished)return finished;
        if(finished)return candidate.replay.timeCs<best.replay.timeCs;
        // Match GhostProgress: use the furthest recorded bike-centre X, not the
        // final frame or accumulated distance (which can reward backtracking).
        Replay.Frame a=furthest(candidate.replay),b=furthest(best.replay);
        return a.x[0]>b.x[0]||(a.x[0]==b.x[0]&&a.timeMs<b.timeMs);
    }
    private static Replay.Frame furthest(Replay replay){
        Replay.Frame result=replay.frames.get(0);
        for(Replay.Frame frame:replay.frames)
            if(frame.x[0]>result.x[0])result=frame;
        return result;
    }
}
