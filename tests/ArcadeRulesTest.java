import org.happysanta.gd.Game.ArcadeRules;
public class ArcadeRulesTest {
    private static void yes(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        yes(ArcadeRules.multiplier(null)==2);
        for(int i=0;i<8;i++){
            ArcadeRules r=ArcadeRules.fromChoice(i);
            yes(r.multiplier==i%4+1);
            yes(r.speedPercent()==(i%4+1)*50);
            yes(r.recovery==(i>=4));
        }
        yes(ArcadeRules.fromChoice(-1).speedPercent()==100);
        yes(!ArcadeRules.fromChoice(8).recovery);
        System.out.println("ArcadeRulesTest PASS");
    }
}
