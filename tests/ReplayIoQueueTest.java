import org.happysanta.gd.Storage.ReplayIoQueue;
import java.util.*;
import java.util.concurrent.*;
public class ReplayIoQueueTest {
    static void yes(boolean value){if(!value)throw new AssertionError();}
    static void await(CountDownLatch latch){
        try{yes(latch.await(5,TimeUnit.SECONDS));}catch(InterruptedException e){throw new AssertionError(e);}
    }
    public static void main(String[] args){
        ReplayIoQueue q=new ReplayIoQueue(10,8);
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1),done=new CountDownLatch(1);
        List<String> order=Collections.synchronizedList(new ArrayList<>());
        Object owner=new Object();
        yes(q.write("disk",1,5,j->{started.countDown();await(release);order.add(j.cancelled()?"cancelled":"stale");}));
        await(started);
        yes(q.write("disk",1,4,j->order.add("deleted")));
        yes(!q.write("disk",2,2,j->order.add("overflow")));
        yes(q.read("disk",2,owner,j->order.add("obsolete read")));
        yes(q.read("disk",2,owner,j->order.add("latest read")));
        q.cancelPack("disk",1);
        yes(q.write("disk",2,5,j->order.add("new write")));
        yes(q.read("disk",2,new Object(),j->{order.add("read after write");done.countDown();}));
        release.countDown();await(done);
        yes(order.equals(Arrays.asList("cancelled","latest read","new write","read after write")));
        CountDownLatch end=new CountDownLatch(1);
        yes(q.write("other",1,1,j->{order.add("other scope");end.countDown();}));
        await(end);
        System.out.println("ReplayIoQueueTest PASS");
    }
}
