import org.happysanta.gd.TiltSteering;

public final class TiltSteeringTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError("Tilt regression");}
    private static int repeat(TiltSteering t,float x,float y,float z,int keyset,int count){
        int result=0;
        for(int i=0;i<count;i++)result=t.sample(x,y,z,keyset);
        return result;
    }
    public static void main(String[] args){
        for(int keyset=0;keyset<3;keyset++){
            TiltSteering t=new TiltSteering();
            check(repeat(t,8,5,0,keyset,20)==0); // too far off centre
            check(repeat(t,1,9.7f,0,keyset,8)==0);
            check(repeat(t,1.7f,9.6f,0,keyset,20)==0);
            check(repeat(t,-4,9,0,keyset,20)==(1<<(keyset==0?3:4)));
            check(repeat(t,-.6f,9.8f,0,keyset,20)==(1<<(keyset==0?3:4)));
            check(repeat(t,1,9.7f,0,keyset,20)==0);
            check(repeat(t,5,8.4f,0,keyset,20)==(1<<5));
            check(t.sample(Float.NaN,9.8f,0,keyset)==0);
            check(repeat(t,5,8.4f,0,keyset,8)==0); // re-calibrate after invalid sample
            check(t.sample(100,0,0,keyset)==0);
            check(repeat(t,0,9.8f,0,keyset,8)==0);
            check(repeat(t,4,9,0,keyset,20)==(1<<5));
            t.reset();check(t.sample(4,9,0,keyset)==0);
        }
        System.out.println("TiltSteeringTest PASS");
    }
}
