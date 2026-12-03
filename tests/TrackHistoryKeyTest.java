import org.happysanta.gd.Levels.MrgValidator;
import org.happysanta.gd.Game.TrackHistoryKey;
public class TrackHistoryKeyTest{
    static void yes(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        int u=8192;
        int[][] points={{0,0},{10*u,5*u},{20*u,0}};
        String hash=MrgValidator.loadedGeometryHash(0,15*u,20*u,0,points,3);
        yes(hash.equals(MrgValidator.inspect(MrgValidatorTest.pack(true,false)).tracks[0][0].geometry));
        yes(hash.equals(MrgValidator.inspect(MrgValidatorTest.pack(false,true)).tracks[1][0].geometry));
        String key=TrackHistoryKey.of(1,0,hash);
        yes(key!=null&&key.startsWith("geom2_"));
        yes(!key.equals(TrackHistoryKey.of(2,0,hash)));
        yes(!key.equals(TrackHistoryKey.of(1,1,hash)));
        points[1][1]+=u;
        yes(!key.equals(TrackHistoryKey.of(1,0,MrgValidator.loadedGeometryHash(0,15*u,20*u,0,points,3))));
        yes(TrackHistoryKey.of(1,0,null)==null&&TrackHistoryKey.of(1,4,hash)==null);
        yes(TrackHistoryKey.of(1,0,"z"+hash.substring(1))==null);
        yes(MrgValidator.loadedGeometryHash(0,0,0,0,points,3)==null);
        points[1][0]=0;
        yes(MrgValidator.loadedGeometryHash(0,15*u,20*u,0,points,3)==null);
        yes(TrackHistoryKey.uniqueLowerBound(9,7)==9&&TrackHistoryKey.uniqueLowerBound(9,12)==12);
        System.out.println("TrackHistoryKeyTest PASS");
    }
}
