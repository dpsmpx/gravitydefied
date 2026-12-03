import org.happysanta.gd.Menu.MenuReadWorker;
import org.happysanta.gd.Menu.MenuLoopSignal;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class MenuReadWorkerTest {
    static void yes(boolean value){if(!value)throw new AssertionError();}
    static void await(CountDownLatch latch){
        try{yes(latch.await(5,TimeUnit.SECONDS));}
        catch(InterruptedException e){throw new AssertionError(e);}
    }
    public static void main(String[] args){
        MenuReadWorker worker=new MenuReadWorker();
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1),finished=new CountDownLatch(1);
        AtomicInteger calls=new AtomicInteger();
        try{
            yes(worker.submit(1,()->{started.countDown();await(release);}));
            await(started);
            // The game-thread mailbox can still execute while a read is blocked.
            MenuLoopSignal gameplay=new MenuLoopSignal();
            gameplay.submit(calls::incrementAndGet);gameplay.take().run();
            yes(calls.get()==1);
            yes(worker.submit(2,()->calls.addAndGet(100)));
            worker.invalidate(3);
            yes(!worker.submit(2,()->calls.addAndGet(1000)));
            yes(worker.submit(3,()->calls.addAndGet(10000)));
            yes(worker.submit(4,()->{calls.incrementAndGet();finished.countDown();}));
            worker.invalidate(3); // stale invalidation cannot discard generation 4
            release.countDown();await(finished);
            yes(calls.get()==2);
            CountDownLatch failed=new CountDownLatch(1),afterFailure=new CountDownLatch(1);
            yes(worker.submit(5,()->{failed.countDown();throw new IllegalStateException();}));
            await(failed);
            yes(worker.submit(6,afterFailure::countDown));await(afterFailure);
            CountDownLatch closing=new CountDownLatch(1),closeRelease=new CountDownLatch(1);
            yes(worker.submit(7,()->{closing.countDown();await(closeRelease);}));
            await(closing);
            yes(worker.submit(8,()->calls.addAndGet(100000)));
            worker.close();
            yes(!worker.submit(9,()->calls.addAndGet(1000000)));
            CountDownLatch waiting=new CountDownLatch(1),closed=new CountDownLatch(1);
            Thread cleanup=new Thread(()->{waiting.countDown();worker.awaitClosed();closed.countDown();});
            cleanup.setDaemon(true);cleanup.start();
            await(waiting);
            yes(closed.getCount()==1);
            closeRelease.countDown();
            await(closed);
            yes(calls.get()==2);
            worker.awaitClosed();
        }finally{release.countDown();worker.close();}
        System.out.println("MenuReadWorkerTest PASS");
    }
}
