import org.happysanta.gd.Levels.*;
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
            lockRegression(file);
            Level selected=l.levels;
            Path missing=file.resolveSibling(file.getFileName()+".missing");
            try{l.setLevelsFile(missing.toFile());throw new AssertionError("missing pack accepted");}catch(IOException expected){}
            yes(l.levels==selected&&l.m_nullI==1);
            l.setLevelsFile(file.toFile());
            yes(l.levels!=selected&&l.m_nullI==0&&l.m_fI==0);
        }finally{Files.deleteIfExists(file);}
        System.out.println("TrackLoadTest PASS");
    }
}
