import org.happysanta.gd.Menu.MenuLoopSignal;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
public final class MenuLoopSignalTest {
    static void yes(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        MenuLoopSignal signal=new MenuLoopSignal();
        AtomicInteger n=new AtomicInteger();
        signal.submit(()->n.addAndGet(100));
        signal.submit(n::incrementAndGet);
        Runnable first=signal.take();
        // Submit after taking, before running: new request must survive.
        signal.submit(()->n.addAndGet(10));
        first.run();signal.take().run();
        yes(n.get()==11&&signal.take()==null);
        ExecutorService worker=Executors.newSingleThreadExecutor();
        try{
            long old=signal.version();
            signal.signal();
            worker.submit(()->signal.awaitChange(old,TimeUnit.SECONDS.toNanos(30))).get(3,TimeUnit.SECONDS);
            long observed=signal.version();
            CountDownLatch entering=new CountDownLatch(1);
            Future<?> wait=worker.submit(()->{entering.countDown();signal.awaitChange(observed,TimeUnit.SECONDS.toNanos(30));});
            yes(entering.await(3,TimeUnit.SECONDS));
            signal.submit(n::incrementAndGet);
            wait.get(3,TimeUnit.SECONDS);
            yes(signal.take()!=null);
            signal.submit(n::incrementAndGet);signal.clear();yes(signal.take()==null);
            long closeVersion=signal.version();
            Future<?> closing=worker.submit(()->signal.awaitChange(closeVersion,TimeUnit.SECONDS.toNanos(30)));
            signal.close();closing.get(3,TimeUnit.SECONDS);
            signal.submit(n::incrementAndGet);yes(signal.take()==null);
        }finally{worker.shutdownNow();yes(worker.awaitTermination(3,TimeUnit.SECONDS));}
        System.out.println("MenuLoopSignalTest PASS");
    }
}
