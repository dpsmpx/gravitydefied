import org.happysanta.gd.Levels.LevelPackEditor;
import org.happysanta.gd.Levels.LevelPackEditor.*;
import org.happysanta.gd.Levels.MrgValidator;
import java.io.*;
import java.util.Arrays;

public class EditorMrgWriteTest {
    static void yes(boolean condition){if(!condition)throw new AssertionError();}
    static class Sink extends ByteArrayOutputStream {
        boolean closed;
        @Override public void close(){closed=true;}
    }
    static Track fixture(String name){
        Track t=new Track(name);
        int[][] points={{0,0},{127,127},{255,-1},{256,-129},{257,-258}};
        for(int[] p:points)t.points.add(new Point(p[0],p[1]));
        t.startIndex=0;t.finishIndex=4;t.startY=15;t.finishY=-258;
        return t;
    }
    static byte[] expected() throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        // Three one-letter names and the empty fourth group: 34-byte header.
        // Records contain two compact deltas and two absolute escapes: 49 bytes each.
        for(int i=0;i<3;i++){out.writeInt(1);out.writeInt(34+i*49);out.writeByte('A'+i);out.writeByte(0);}
        out.writeInt(0);
        for(int i=0;i<3;i++){
            out.writeByte(0x33);out.writeInt(0);out.writeInt(15*8192);
            out.writeInt(257*8192);out.writeInt(-258*8192);out.writeShort(5);
            out.writeInt(0);out.writeInt(0);
            out.writeByte(127);out.writeByte(127);
            out.writeByte(255);out.writeInt(255);out.writeInt(-1);
            out.writeByte(1);out.writeByte(-128);
            out.writeByte(255);out.writeInt(257);out.writeInt(-258);
        }
        out.flush();return bytes.toByteArray();
    }
    public static void main(String[] args)throws Exception{
        Pack pack=new Pack();
        for(int i=0;i<3;i++)pack.groups[i].add(fixture(String.valueOf((char)('A'+i))));
        Sink sink=new Sink();
        LevelPackEditor.write(pack,sink);
        byte[] actual=sink.toByteArray();
        yes(!sink.closed&&Arrays.equals(actual,expected()));
        MrgValidator.validate(actual);
        Pack read=LevelPackEditor.read(new ByteArrayInputStream(actual));
        Sink roundTrip=new Sink();
        LevelPackEditor.write(read,roundTrip);
        yes(Arrays.equals(actual,roundTrip.toByteArray()));
        // Reuse a large geometry solely to exercise the exact size limit without
        // allocating sixty separate mutable point arrays in the test.
        Track huge=new Track("large");
        for(int i=0;i<32767;i++)huge.points.add(new Point(i,(i&1)==0?-32767:32767));
        huge.finishIndex=huge.points.size()-1;
        Pack tooLarge=new Pack();
        for(int i=0;i<3;i++)for(int j=0;j<20;j++)tooLarge.groups[i].add(huge);
        Sink rejected=new Sink();
        try {LevelPackEditor.write(tooLarge,rejected);throw new AssertionError("oversized pack accepted");}
        catch(IOException expected){yes(expected.getMessage().contains("size limit"));}
        yes(rejected.size()==0&&!rejected.closed);
        System.out.println("EditorMrgWriteTest PASS");
    }
}
