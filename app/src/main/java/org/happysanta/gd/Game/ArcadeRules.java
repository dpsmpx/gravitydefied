package org.happysanta.gd.Game;

/** Session-only arcade rules. The original integrator step size never changes. */
public final class ArcadeRules {
    public static final int OPTIONS=8;
    public final int multiplier;
    public final boolean recovery;
    private ArcadeRules(int multiplier,boolean recovery){
        this.multiplier=multiplier;this.recovery=recovery;
    }
    public static ArcadeRules fromChoice(int choice){
        if(choice<0||choice>=OPTIONS)choice=1;
        return new ArcadeRules(choice%4+1,choice>=4);
    }
    public static int multiplier(ArcadeRules rules){return multiplier(rules,2);}
    public static int multiplier(ArcadeRules rules,int normal){return rules==null?(normal==1?1:2):rules.multiplier;}
    public int speedPercent(){return multiplier*50;}
}
