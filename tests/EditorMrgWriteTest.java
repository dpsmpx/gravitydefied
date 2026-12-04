import org.happysanta.gd.Levels.LevelPackEditor;
import org.happysanta.gd.Levels.LevelPackEditor.*;
import org.happysanta.gd.Levels.MrgValidator;
import org.happysanta.gd.Levels.Level;
import org.happysanta.gd.Levels.EditorPackQueries;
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
    static void denseGeometry()throws Exception{
        int count=32767;
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        out.writeByte(0x33);out.writeInt(0);out.writeInt(15*8192);
        out.writeInt((count-1)*8192);out.writeInt(0);out.writeShort(count);
        out.writeInt(0);out.writeInt(0);
        for(int i=1;i<count;i++){out.writeByte(1);out.writeByte((i&1)==0?-1:1);}
        out.flush();
        Level level=new Level();
        level.readTrackData(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        yes(level.pointsCount==count&&level.points.length==count);
        for(int i=0;i<count;i++){
            yes(level.points[i][0]==i*8192&&level.points[i][1]==((i&1)==0?0:8192));
        }
        yes(level.getSourceGeometry().equals(MrgValidator.loadedGeometryHash(
                level.startX,level.startY,level.finishX,level.finishY,level.points,count)));
        int[][] original=level.points;int[] first=original[0],last=original[count-1];
        level.addPoint((count-1)*8192,123);
        yes(level.points==original&&level.pointsCount==count);
        level.addPoint(count*8192,0);
        yes(level.pointsCount==count+1&&level.points[0]==first&&level.points[count-1]==last);
        yes(level.points.length>=count+1);
        // Growth from an initially empty synthetic level is geometric, not linear.
        Level generated=new Level();int growths=0;int[][] previous=null;
        for(int i=0;i<count;i++){
            generated.addPoint(i*8192,0);
            if(generated.points!=previous){growths++;previous=generated.points;}
        }
        yes(growths<20&&generated.pointsCount==count);
        // Re-decoding a smaller valid track can reuse the existing capacity.
        int[][] grown=level.points;
        byte[] small=expected();
        level.readTrackData(new DataInputStream(new ByteArrayInputStream(small,34,49)));
        yes(level.points==grown&&level.pointsCount==5&&level.points[4][0]==257*8192);
    }
    static void draftQueries(){
        Pack pack=new Pack();
        Track target=fixture("Track"),other=target.copy();
        pack.groups[0].add(target);pack.groups[1].add(other);
        yes(EditorPackQueries.hasDuplicate(pack,target));
        other.points.get(1).y++;
        yes(!EditorPackQueries.hasDuplicate(pack,target));
        other.points.get(1).y--;
        yes(EditorPackQueries.hasDuplicate(pack,target));
        // Change a point outside the five probes: exact comparison must reject it.
        Track a=new Track("Long");
        for(int i=0;i<40;i++)a.points.add(new Point(i,i));
        a.finishIndex=39;Track b=a.copy();b.points.get(17).y++;
        yes(!EditorPackQueries.sameGeometry(a,b));
        b.points.get(17).y--;yes(EditorPackQueries.sameGeometry(a,b));
        b.finishY++;yes(!EditorPackQueries.sameGeometry(a,b));
        pack.groups[1].clear();yes(!EditorPackQueries.hasDuplicate(pack,target));
        for(int i=2;i<=2000;i++)pack.groups[2].add(new Track("tRACK ("+i+")"));
        yes(EditorPackQueries.uniqueName(pack,"Track").equals("Track (2001)"));
        pack.groups[2].remove(0);
        yes(EditorPackQueries.uniqueName(pack,"Track").equals("Track (2)"));
    }
    static void selectiveRead()throws Exception{
        byte[] bytes=expected();
        // Corrupt a NON-matching record; header-first search must not decode it.
        bytes[34+17]=0;bytes[34+18]=0;
        java.util.ArrayList<Match> matches=LevelPackEditor.readMatching(
                new ByteArrayInputStream(bytes),"b",100,()->true);
        yes(matches.size()==1&&matches.get(0).group==1&&matches.get(0).index==0
                &&matches.get(0).track.name.equals("B")&&matches.get(0).track.points.size()==5);
        matches=LevelPackEditor.readMatching(new ByteArrayInputStream(bytes),"",1,()->true);
        yes(matches.size()==1&&matches.get(0).group==1);
        yes(LevelPackEditor.readMatching(new ByteArrayInputStream(bytes),"missing",100,()->true).isEmpty());
        int[] checks={0};
        try{
            LevelPackEditor.readMatching(new ByteArrayInputStream(expected()),"",100,()->++checks[0]<=3);
            throw new AssertionError("obsolete search completed");
        }catch(InterruptedIOException expected){}
        checks[0]=0;
        try{
            LevelPackEditor.read(new ByteArrayInputStream(expected()),"name","author",()->++checks[0]<=3);
            throw new AssertionError("obsolete pack read completed");
        }catch(InterruptedIOException expected){}
        Pack pack=LevelPackEditor.read(new ByteArrayInputStream(expected()));
        pack.groups[0].get(0).points.get(0).x=123;
        yes(pack.groups[1].get(0).points.get(0).x==0);
    }
    static void immutableSnapshot()throws Exception{
        Pack draft=new Pack();draft.name="Original";draft.author="Author";
        for(int g=0;g<3;g++)draft.groups[g].add(fixture(String.valueOf((char)('A'+g))));
        Snapshot frozen=LevelPackEditor.snapshot(draft);
        yes(frozen.geometryBytes()==3L*5*4&&frozen.totalTracks()==3&&frozen.count(3)==0);
        // Every mutable source field can change after capture without affecting writer input.
        draft.name="Changed";draft.author=null;
        Track changed=draft.groups[0].get(0);
        changed.name="Different";changed.startY=-99;changed.finishIndex=1;
        changed.points.get(0).x=123;changed.points.get(1).y=555;
        draft.groups[1].clear();
        Sink sink=new Sink();LevelPackEditor.write(frozen,sink);
        yes(Arrays.equals(expected(),sink.toByteArray())&&!sink.closed);
        yes(frozen.name.equals("Original")&&frozen.author.equals("Author"));
        // Marker indices retain the legacy normalized write semantics.
        Pack normalized=new Pack();
        for(int g=0;g<3;g++){
            Track x=fixture(String.valueOf((char)('A'+g)));
            x.startIndex=-1;x.finishIndex=99;normalized.groups[g].add(x);
        }
        Sink markers=new Sink();LevelPackEditor.write(LevelPackEditor.snapshot(normalized),markers);
        yes(Arrays.equals(expected(),markers.toByteArray()));
        // Wide invalid input must be rejected, never wrap into a valid signed short.
        normalized.groups[0].get(0).points.get(2).y=65536;
        Snapshot invalid=LevelPackEditor.snapshot(normalized);
        yes(invalid.geometryBytes()==(5L*8+2L*5*4));
        Sink rejected=new Sink();
        try{LevelPackEditor.write(invalid,rejected);throw new AssertionError();}
        catch(IOException expected){yes(expected.getMessage().contains("coordinate range"));}
        yes(rejected.size()==0&&!rejected.closed);
        normalized.groups[0].get(0).points.get(2).y=-1;
        normalized.groups[0].get(0).points.get(2).x=127;
        try{LevelPackEditor.write(LevelPackEditor.snapshot(normalized),rejected);throw new AssertionError();}
        catch(IOException expected){yes(expected.getMessage().contains("increasing X"));}
        yes(rejected.size()==0);
    }
    public static void main(String[] args)throws Exception{
        immutableSnapshot();
        draftQueries();selectiveRead();
        denseGeometry();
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
        Sink frozenRejected=new Sink();
        try{LevelPackEditor.write(LevelPackEditor.snapshot(tooLarge),frozenRejected);throw new AssertionError();}
        catch(IOException expected){yes(expected.getMessage().contains("size limit"));}
        yes(frozenRejected.size()==0&&!frozenRejected.closed);
        System.out.println("EditorMrgWriteTest PASS");
    }
}
