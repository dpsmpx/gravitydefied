import org.happysanta.gd.Levels.MrgValidator;
public class TrackMetricsTest {
    static void yes(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        byte[] a=MrgValidatorTest.pack(true,false),b=MrgValidatorTest.pack(false,true);
        MrgValidator.Inspection first=MrgValidator.inspect(a),second=MrgValidator.inspect(b);
        yes(first.tracks[0][0]!=null&&first.tracks[1][0]!=null);
        yes(first.tracks[0][0].geometry.equals(second.tracks[0][0].geometry));
        yes(Math.abs(first.tracks[0][0].length-2*Math.hypot(10,5))<1e-8);
        byte[] changed=a.clone();changed[changed.length-1]=1;
        yes(!first.tracks[0][0].geometry.equals(MrgValidator.inspect(changed).tracks[0][0].geometry));
        byte[] truncated=java.util.Arrays.copyOf(a,a.length-1);
        yes(MrgValidator.inspect(truncated).tracks[0][0]==null);
        System.out.println("TrackMetricsTest PASS");
    }
}
