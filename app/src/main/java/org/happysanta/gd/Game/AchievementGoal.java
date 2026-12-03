package org.happysanta.gd.Game;

/** Stable local achievement thresholds. UI and notifications use the same definitions. */
public enum AchievementGoal {
    FIRST("finishes",1), FINISHES("finishes",100), ATTEMPTS("attempts",100),
    UNIQUE("uniqueTracks",10), HARD("difficultFinishes",1), JUMP("jumps",10),
    WHEELIE("wheelies",10), FLIP("flips",1),
    STREAK3("bestStreak",3), STREAK10("bestStreak",10),
    FINISHES250("finishes",250), UNIQUE50("uniqueTracks",50),
    JUMP100("jumps",100), FLIP25("flips",25),
    AIR60("airMillis",60000,1000), WHEELIE60("wheelieMillis",60000,1000);

    private static final AchievementGoal[] GOALS=values();
    public interface Values {long get(String metric);}
    public final String metric;
    public final long target,divisor;
    AchievementGoal(String metric,long target){this(metric,target,1);}
    AchievementGoal(String metric,long target,long divisor){
        this.metric=metric;this.target=target;this.divisor=divisor;
    }
    public long progress(Values values){return Math.min(target,Math.max(0,values.get(metric)));}
    public long displayProgress(Values values){return progress(values)/divisor;}
    public long displayTarget(){return target/divisor;}
    public long bit(){return 1L<<ordinal();}
    public static long unlocked(Values values){
        long mask=0;
        for(AchievementGoal goal:GOALS)if(goal.progress(values)>=goal.target)mask|=goal.bit();
        return mask;
    }
    public static long newlyUnlocked(long before,long after){return after&~before;}
    /** Only thresholds crossed by a changed metric; equivalent to a full mask diff for that metric. */
    public static long crossed(String metric,long before,long after){
        if(after<=before)return 0;
        long mask=0;
        for(AchievementGoal goal:GOALS)
            if(goal.metric.equals(metric)&&before<goal.target&&after>=goal.target)mask|=goal.bit();
        return mask;
    }
    public static long nextStreak(long current,boolean finish){
        if(!finish)return 0;
        current=Math.max(0,current);
        return current==Long.MAX_VALUE?current:current+1;
    }
    public static long startingStreak(long current,boolean interrupted){
        return interrupted?0:Math.max(0,current);
    }
}
