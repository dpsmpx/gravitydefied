import org.happysanta.gd.Levels.*;
import java.io.*;
import java.nio.file.*;
public class TrackLoadTest {
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static void rejected(Loader l,int group,int track)throws Exception{
        try{l._doIII(group,track);throw new AssertionError("accepted bad track");}catch(InvalidTrackException expected){}
    }
    static void record(DataOutputStream d,boolean bad)throws Exception{
        d.writeByte(51);d.writeInt(0);d.writeInt(0);d.writeInt(20*8192);d.writeInt(0);
        d.writeShort(3);d.writeInt(0);d.writeInt(0);d.writeByte(10);d.writeByte(5);
        if(!bad){d.writeByte(10);d.writeByte(-5);}
    }
    public static void main(String[] args)throws Exception{
        Path file=Files.createTempFile("gd-track",".mrg");
        try{
            try(DataOutputStream d=new DataOutputStream(Files.newOutputStream(file))){
                // Three groups, two unique offsets. Group 1 aliases the valid record.
                for(int i=0;i<3;i++){d.writeInt(1);d.writeInt(i==2?61:30);d.writeByte('A'+i);d.writeByte(0);}
                record(d,false);record(d,true);
            }
            Loader l=new Loader(file.toFile());
            Level old=l.levels;yes(old!=null&&old.pointsCount==3&&l.m_nullI==0&&l.m_fI==0);
            int[] state=l.captureCollisionState();int progress=l._aII(8192);
            rejected(l,2,0);rejected(l,-1,0);rejected(l,0,-1);rejected(l,3,0);
            yes(l.levels==old&&l.m_nullI==0&&l.m_fI==0&&java.util.Arrays.equals(state,l.captureCollisionState()));
            yes(l._aII(8192)==progress);
            Level invalid=new Level();invalid.points=new int[][]{{0,0},{0,1}};invalid.pointsCount=2;
            try{l.load(invalid);throw new AssertionError("bad geometry");}catch(InvalidTrackException expected){}
            yes(l.levels==old&&java.util.Arrays.equals(state,l.captureCollisionState()));
            yes(l._doIII(1,99)==0&&l.levels!=old&&l.m_nullI==1);
            yes(l.levels.pointsCount==3&&old.pointsCount==3);
        }finally{Files.deleteIfExists(file);}
        System.out.println("TrackLoadTest PASS");
    }
}
