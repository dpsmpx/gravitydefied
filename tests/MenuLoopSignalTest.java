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
        // Required work cannot be replaced by delayed navigation, even under pressure.
        signal.submit(()->n.addAndGet(1000));
        yes(signal.submitRequired(()->n.addAndGet(20)));
        yes(!signal.submitRequired(()->n.addAndGet(1000)));
        for(int i=0;i<1000;i++)signal.submit(()->n.addAndGet(1000));
        Runnable required=signal.take(false);
        yes(required!=null);
        signal.submit(()->n.addAndGet(1000)); // late navigation while required is executing
        required.run();
        yes(signal.take(false)==null&&signal.take()==null&&n.get()==31);
        yes(signal.submitRequired(()->n.addAndGet(30)));
        signal.take(false).run();
        yes(n.get()==61);
        signal.submit(()->n.addAndGet(1000));
        yes(signal.submitRequired(()->n.addAndGet(1000)));
        signal.clear();yes(signal.take()==null);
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
            yes(!signal.submitRequired(n::incrementAndGet));
        }finally{worker.shutdownNow();yes(worker.awaitTermination(3,TimeUnit.SECONDS));}
        System.out.println("MenuLoopSignalTest PASS");
    }
}
