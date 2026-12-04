import org.happysanta.gd.Levels.*;
import org.happysanta.gd.Storage.ReplayIdentity;
import org.happysanta.gd.Game.Physics;
import org.happysanta.gd.Storage.Replay;
import java.util.Arrays;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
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
    // The superclass reads the first track in its constructor; arm the gate only later.
    static final class SlowLoader extends Loader {
        volatile boolean armed;
        final CountDownLatch reading=new CountDownLatch(1),release=new CountDownLatch(1);
        SlowLoader(File file)throws IOException{super(file);}
        @Override public InputStream getLevelsInputStream(String name)throws IOException{
            if(armed){
                reading.countDown();
                try{if(!release.await(10,TimeUnit.SECONDS))throw new IOException("test read timeout");}
                catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}
            }
            return super.getLevelsInputStream(name);
        }
    }
    static void checkDigest(Level level){
        byte[] expected=ReplayIdentity.hashGeometry(level.startX,level.startY,level.finishX,level.finishY,
                level.m_gotoI,level.m_forI,level.points,level.pointsCount);
        byte[] actual=level.getReplayGeometry();
        yes(Arrays.equals(expected,actual));
        actual[0]^=1;
        yes(Arrays.equals(expected,level.getReplayGeometry()));
    }
    static void lockRegression(Path file)throws Exception{
        SlowLoader l=new SlowLoader(file.toFile());
        Level before=l.levels;
        ExecutorService workers=Executors.newFixedThreadPool(2);
        l.armed=true;
        try{
            Future<Integer> select=workers.submit(()->l._doIII(1,0));
            yes(l.reading.await(5,TimeUnit.SECONDS));
            // The same monitor is used by Physics._dovI and reset. It must not be held
            // by file I/O, and the previous selection must remain intact while reading.
            Future<Boolean> physics=workers.submit(()->{
                synchronized(l){return l.levels==before&&l.m_nullI==0&&l.m_fI==0;}
            });
            yes(physics.get(5,TimeUnit.SECONDS));
            l.release.countDown();
            yes(select.get(5,TimeUnit.SECONDS)==0);
            yes(l.levels!=before&&l.m_nullI==1);
        }finally{
            l.release.countDown();workers.shutdownNow();
            yes(workers.awaitTermination(5,TimeUnit.SECONDS));
        }
    }
    static void physicsIsolation(Path file)throws Exception{
        Physics first=new Physics(new Loader(file.toFile()));
        Physics second=new Physics(new Loader(file.toFile()));
        Physics reference=new Physics(new Loader(file.toFile()));
        first.setLeague(1);reference.setLeague(1);
        second.setLeague(3);
        yes(first.getLeague()==1&&second.getLeague()==3);
        for(int i=0;i<20;i++){
            // Change the other engine's coefficients before every first-engine step.
            second.setLeague(i%4);
            yes(first.getLeague()==1);
            int result=first._dovI();
            yes(result==reference._dovI());
            Replay.Frame a=new Replay.Frame(i),b=new Replay.Frame(i);
            first.copyReplayState(a);reference.copyReplayState(b);
            yes(Arrays.equals(a.x,b.x)&&Arrays.equals(a.y,b.y)&&Arrays.equals(a.angle,b.angle));
            yes(first.getCollisionBudgetAborts()==reference.getCollisionBudgetAborts());
            if(result==5){first._doZV(true);reference._doZV(true);}
        }
        yes(Physics.bodyRadius(0)==0x1c000);
        // No static scalar configuration remains (including mode/timing values).
        for(java.lang.reflect.Field field:Physics.class.getDeclaredFields())
            yes(!(java.lang.reflect.Modifier.isStatic(field.getModifiers())&&
                  field.getType()==int.class&&!java.lang.reflect.Modifier.isFinal(field.getModifiers())));
    }
    public static void main(String[] args)throws Exception{
        Path file=Files.createTempFile("gd-track",".mrg");
        try{
            try(DataOutputStream d=new DataOutputStream(Files.newOutputStream(file))){
                // Three groups, two unique offsets. Group 1 aliases the valid record.
                for(int i=0;i<3;i++){d.writeInt(1);d.writeInt(i==2?61:30);d.writeByte('A'+i);d.writeByte(0);}
                record(d,false);record(d,true);
            }
            // The source is captured once and follows this loader across pack replacements.
            byte[] bundled=Files.readAllBytes(file);
            byte[] distinct=bundled.clone();distinct[8]='Z';
            java.util.concurrent.atomic.AtomicInteger readsA=new java.util.concurrent.atomic.AtomicInteger();
            java.util.concurrent.atomic.AtomicInteger readsB=new java.util.concurrent.atomic.AtomicInteger();
            Loader a=new Loader(null,name->{readsA.incrementAndGet();return new ByteArrayInputStream(bundled);});
            Loader b=new Loader(null,name->{readsB.incrementAndGet();return new ByteArrayInputStream(distinct);});
            yes(a.getLevelName(0,0).equals("A")&&b.getLevelName(0,0).equals("Z"));
            int beforeB=readsB.get();
            a._doIII(1,0);a.setLevelsFile(file.toFile());a.setLevelsFile(null);
            yes(a.getLevelName(0,0).equals("A")&&readsB.get()==beforeB&&readsA.get()>2);
            b.setLevelsFile(null);yes(b.getLevelName(0,0).equals("Z"));
            try{new Loader((File)null);throw new AssertionError("implicit asset source accepted");}
            catch(IOException expected){}
            Loader l=new Loader(file.toFile());
            Level old=l.levels;yes(old!=null&&old.pointsCount==3&&l.m_nullI==0&&l.m_fI==0);
            checkDigest(old);
            int[] state=l.captureCollisionState();int progress=l._aII(8192);
            rejected(l,2,0);rejected(l,-1,0);rejected(l,0,-1);rejected(l,3,0);
            yes(l.levels==old&&l.m_nullI==0&&l.m_fI==0&&java.util.Arrays.equals(state,l.captureCollisionState()));
            yes(l._aII(8192)==progress);
            Level invalid=new Level();invalid.points=new int[][]{{0,0},{0,1}};invalid.pointsCount=2;
            try{l.load(invalid);throw new AssertionError("bad geometry");}catch(InvalidTrackException expected){}
            yes(l.levels==old&&java.util.Arrays.equals(state,l.captureCollisionState()));
            yes(l._doIII(1,99)==0&&l.levels!=old&&l.m_nullI==1);
            yes(l.levels.pointsCount==3&&old.pointsCount==3);
            checkDigest(l.levels);checkDigest(old);
            Level previous=l.levels;
            long revision=l.getSelectionRevision();
            Loader.Selection ticket=l.prepareSelection(0,0);
            yes(l.getSelectionRevision()==revision);
            yes(l.levels==previous&&l.m_nullI==1);
            Loader another=new Loader(file.toFile());
            yes(!another.commitSelection(ticket));
            yes(l.getSelectionRevision()==revision);
            yes(l.commitSelection(ticket)&&l.levels!=previous&&l.m_nullI==0);
            yes(l.getSelectionRevision()!=revision);
            long committedRevision=l.getSelectionRevision();
            yes(!l.commitSelection(ticket));
            yes(l.getSelectionRevision()==committedRevision);
            Loader.Selection stale=l.prepareSelection(1,0);
            l._doIII(1,0);
            Level newer=l.levels;
            yes(!l.commitSelection(stale)&&l.levels==newer&&l.m_nullI==1);
            Loader.Selection beforePack=l.prepareSelection(0,0);
            long beforePackRevision=l.getSelectionRevision();
            l.setLevelsFile(file.toFile());
            yes(l.getSelectionRevision()!=beforePackRevision);
            yes(!l.commitSelection(beforePack));
            l._doIII(1,0);
            lockRegression(file);
            // Exercise both the bundled course and the short synthetic collision fixture.
            physicsIsolation(Paths.get("app/src/main/assets/levels.mrg"));
            physicsIsolation(file);
            Level selected=l.levels;
            Path missing=file.resolveSibling(file.getFileName()+".missing");
            try{l.setLevelsFile(missing.toFile());throw new AssertionError("missing pack accepted");}catch(IOException expected){}
            yes(l.levels==selected&&l.m_nullI==1);
            l.setLevelsFile(file.toFile());
            yes(l.levels!=selected&&l.m_nullI==0&&l.m_fI==0);
            checkDigest(l.levels);
            // Republish a generated track with different markers/geometry, never reuse stale digest.
            Level generated=new Level();
            generated.startX=0;generated.finishX=20*8192;
            generated.addPoint(0,0);generated.addPoint(10*8192,0);generated.addPoint(20*8192,0);
            Level original=l.levels;
            Loader.Selection temporary=l.prepareTemporary(generated);
            yes(l.levels==original&&l.m_nullI==0&&l.m_fI==0);
            yes(generated.getReplayGeometry()==null);
            yes(l.commitTemporary(l.prepareSelection(0,0))==null&&l.levels==original);
            Loader.RestorePoint restore=l.commitTemporary(temporary);
            yes(restore!=null&&l.levels==generated&&l.m_nullI==0&&l.m_fI==0);
            yes(!l.commitSelection(temporary));
            checkDigest(generated);
            yes(!another.restoreTemporary(restore));
            yes(l.restoreTemporary(restore)&&l.levels==original);
            yes(!l.restoreTemporary(restore));
            checkDigest(original);
            Loader.RestorePoint staleRestore=l.commitTemporary(l.prepareTemporary(generated));
            yes(staleRestore!=null);
            l.setLevelsFile(file.toFile());
            yes(!l.restoreTemporary(staleRestore));
            Loader.Selection expired=l.prepareTemporary(generated);
            l._doIII(1,0);
            yes(!l.commitSelection(expired)&&l.levels!=generated&&l.m_nullI==1);
            l.load(generated);checkDigest(generated);
            byte[] first=generated.getReplayGeometry();
            generated.addPoint(30*8192,0);
            yes(generated.getReplayGeometry()==null);
            l.load(generated);checkDigest(generated);
            yes(!Arrays.equals(first,generated.getReplayGeometry()));
        }finally{Files.deleteIfExists(file);}
        System.out.println("TrackLoadTest PASS");
    }
}
