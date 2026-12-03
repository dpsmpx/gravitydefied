import org.happysanta.gd.Levels.*;
import org.happysanta.gd.Game.*;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
public final class SpeedrunPrefetchTest{
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static final class CountingLoader extends Loader{
        AtomicInteger reads=new AtomicInteger();
        CountingLoader(File file)throws IOException{super(file);}
        @Override public InputStream getLevelsInputStream(String name)throws IOException{
            if(reads!=null)reads.incrementAndGet();
            return super.getLevelsInputStream(name);
        }
    }
    static final class BlockedLoader extends Loader{
        volatile boolean armed;
        final CountDownLatch reading=new CountDownLatch(1),release=new CountDownLatch(1);
        BlockedLoader(File file)throws IOException{super(file);}
        @Override public InputStream getLevelsInputStream(String name)throws IOException{
            if(armed){
                reading.countDown();
                boolean interrupted=false;
                try{
                    for(;;)try{release.await();break;}catch(InterruptedException e){interrupted=true;}
                }finally{if(interrupted)Thread.currentThread().interrupt();}
            }
            return super.getLevelsInputStream(name);
        }
    }
    static void stale(SpeedrunPrefetch p,Loader l,SpeedrunSession s,int index,long rev)throws Exception{
        try{p.poll(l,s,index,rev);throw new AssertionError("Expected stale ticket");}
        catch(IllegalStateException expected){}
    }
    static Loader.Selection await(SpeedrunPrefetch p,Loader l,SpeedrunSession s,int index,long rev)throws Exception{
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        for(;;){
            Loader.Selection ticket=p.poll(l,s,index,rev);
            if(ticket!=null)return ticket;
            if(System.nanoTime()>=deadline)throw new AssertionError("Timed out");
            Thread.sleep(2);
        }
    }
    static void cancelBlocked(Path file)throws Exception{
        BlockedLoader l=new BlockedLoader(file.toFile());l.armed=true;
        SpeedrunSession.Route route=SpeedrunSession.Route.create(new int[]{1,1,1},0,true,2);
        SpeedrunSession session=new SpeedrunSession(route,0,false,"cancel",0,null);
        ExecutorService waiter=Executors.newSingleThreadExecutor();
        SpeedrunPrefetch prefetch=new SpeedrunPrefetch();
        try{
            prefetch.schedule(l,session);
            yes(l.reading.await(5,TimeUnit.SECONDS));
            session.resume(100);yes(session.finishTrack(200));
            long rev=prefetch.beginTransition(l,session,1);
            Future<Loader.Selection> result=waiter.submit(()->prefetch.poll(l,session,1,rev));
            yes(result.get(1,TimeUnit.SECONDS)==null); // read is still blocked
            prefetch.close();
            stale(prefetch,l,session,1,rev);
        }finally{
            l.release.countDown();prefetch.close();waiter.shutdownNow();
            yes(waiter.awaitTermination(5,TimeUnit.SECONDS));
        }
    }
    public static void main(String[] args)throws Exception{
        Path file=Files.createTempFile("gd-prefetch",".mrg");
        try{
            try(DataOutputStream d=new DataOutputStream(Files.newOutputStream(file))){
                for(int i=0;i<3;i++){d.writeInt(1);d.writeInt(30);d.writeByte('A'+i);d.writeByte(0);}
                TrackLoadTest.record(d,false);
            }
            cancelBlocked(file);
            CountingLoader loader=new CountingLoader(file.toFile());
            SpeedrunSession.Route route=SpeedrunSession.Route.create(new int[]{1,1,1},0,true,2);
            SpeedrunSession session=new SpeedrunSession(route,0,false,"test",0,null);
            try(SpeedrunPrefetch prefetch=new SpeedrunPrefetch()){
                Level original=loader.levels;
                prefetch.schedule(loader,session);
                prefetch.schedule(loader,session); // retry must not duplicate preparation
                session.resume(100);yes(session.finishTrack(200));
                long rev=prefetch.beginTransition(loader,session,1);
                Loader.Selection next=await(prefetch,loader,session,1,rev);
                yes(loader.levels==original&&loader.reads.get()==1);
                stale(prefetch,loader,session,1,rev); // one-use ticket
                yes(loader.commitSelection(next)&&loader.m_nullI==1);
                // No speculative schedule: beginTransition must queue the missing read.
                yes(session.finishTrack(300));
                rev=prefetch.beginTransition(loader,session,2);
                next=await(prefetch,loader,session,2,rev);
                yes(loader.commitSelection(next)&&loader.m_nullI==2&&loader.reads.get()==2);
                prefetch.schedule(loader,session); // no next track
                stale(prefetch,loader,session,3,rev);
                SpeedrunSession replacement=new SpeedrunSession(route,0,false,"replacement",0,null);
                replacement.resume(100);yes(replacement.finishTrack(200));
                rev=prefetch.beginTransition(loader,replacement,1);
                stale(prefetch,loader,session,1,rev);
                prefetch.cancel();
                stale(prefetch,loader,replacement,1,rev);
                rev=prefetch.beginTransition(loader,replacement,1);
                loader._doIII(0,0); // publication invalidates any queued ticket
                stale(prefetch,loader,replacement,1,rev);
            }
        }finally{Files.deleteIfExists(file);}
        System.out.println("SpeedrunPrefetchTest PASS");
    }
}
