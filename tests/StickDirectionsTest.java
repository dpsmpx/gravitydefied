import org.happysanta.gd.StickDirections;
public final class StickDirectionsTest{
    static void yes(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        StickDirections s=new StickDirections();
        yes(s.sample(1,-1,0,0)==0);
        yes(s.sample(0,0,0,0)==0);
        yes(s.sample(.6f,-.7f,0,0)==((1<<5)|(1<<1)));
        yes(s.sample(.45f,-.4f,0,0)==((1<<5)|(1<<1)));
        yes(s.sample(.2f,-.2f,0,0)==0);
        yes(s.sample(-.7f,.7f,0,0)==((1<<3)|(1<<7)));
        yes(s.sample(.8f,0,0,0)==(1<<5));
        yes(s.sample(Float.NaN,Float.POSITIVE_INFINITY,0,0)==0);
        s=new StickDirections();s.sample(0,0,.65f,.65f);
        yes(s.sample(.7f,0,.65f,.65f)==0);
        yes(s.sample(.9f,0,.65f,.65f)==(1<<5));
        System.out.println("StickDirectionsTest PASS");
    }
}
