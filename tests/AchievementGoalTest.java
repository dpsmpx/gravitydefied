import org.happysanta.gd.Game.AchievementGoal;
import java.util.HashMap;
import java.util.Map;
public class AchievementGoalTest{
    static void yes(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        Map<String,Long> metrics=new HashMap<>();
        AchievementGoal.Values values=k->metrics.containsKey(k)?metrics.get(k):0;
        yes(AchievementGoal.values().length==16);
        long old=AchievementGoal.unlocked(values);
        yes(old==0);
        metrics.put("finishes",1L);
        long next=AchievementGoal.unlocked(values);
        yes(AchievementGoal.newlyUnlocked(old,next)==AchievementGoal.FIRST.bit());
        yes(AchievementGoal.newlyUnlocked(next,next)==0);
        metrics.put("finishes",250L);
        yes(AchievementGoal.newlyUnlocked(next,AchievementGoal.unlocked(values))==
            (AchievementGoal.FINISHES.bit()|AchievementGoal.FINISHES250.bit()));
        long streak=0,best=0;
        for(int i=0;i<10;i++){streak=AchievementGoal.nextStreak(streak,true);best=Math.max(best,streak);}
        yes(streak==10&&best==10);
        metrics.put("bestStreak",best);
        yes((AchievementGoal.unlocked(values)&AchievementGoal.STREAK3.bit())!=0);
        yes((AchievementGoal.unlocked(values)&AchievementGoal.STREAK10.bit())!=0);
        yes(AchievementGoal.nextStreak(streak,false)==0);
        yes(AchievementGoal.startingStreak(streak,true)==0);
        yes(AchievementGoal.startingStreak(streak,false)==10);
        yes(AchievementGoal.nextStreak(Long.MAX_VALUE,true)==Long.MAX_VALUE);
        metrics.put("airMillis",59999L);
        yes(AchievementGoal.AIR60.displayProgress(values)==59);
        yes((AchievementGoal.unlocked(values)&AchievementGoal.AIR60.bit())==0);
        metrics.put("airMillis",60000L);
        yes(AchievementGoal.AIR60.displayProgress(values)==60);
        yes((AchievementGoal.unlocked(values)&AchievementGoal.AIR60.bit())!=0);
        // Compare direct threshold checks with full mask diffs over seeded changes.
        java.util.Random random=new java.util.Random(47);
        for(AchievementGoal g:AchievementGoal.values()){
            for(int i=0;i<1000;i++){
                long a=random.nextInt(200000)-100,b=random.nextInt(200000)-100;
                long expected=AchievementGoal.newlyUnlocked(
                    AchievementGoal.unlocked(k->k.equals(g.metric)?a:0),
                    AchievementGoal.unlocked(k->k.equals(g.metric)?b:0));
                yes(AchievementGoal.crossed(g.metric,a,b)==expected);
            }
            yes((AchievementGoal.crossed(g.metric,g.target-1,g.target)&g.bit())!=0);
        }
        System.out.println("AchievementGoalTest PASS");
    }
}
