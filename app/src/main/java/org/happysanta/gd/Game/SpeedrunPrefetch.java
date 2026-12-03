package org.happysanta.gd.Game;

import org.happysanta.gd.Levels.Loader;
import java.util.concurrent.*;

/** One upcoming track only. Worker prepares but never commits live geometry. */
public final class SpeedrunPrefetch implements AutoCloseable {
    private final ThreadPoolExecutor worker=new ThreadPoolExecutor(0,1,10,TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(1),r->{Thread t=new Thread(r,"GD-speedrun-prefetch");t.setDaemon(true);return t;});
    private static final class Pending {
        final Loader loader;
        final SpeedrunSession session;
        final int index;
        final long revision;
        final FutureTask<Loader.Selection> task;
        Pending(Loader loader,SpeedrunSession session,int index,long revision){
            this.loader=loader;this.session=session;this.index=index;this.revision=revision;
            task=new FutureTask<>(()->loader.prepareSelection(session.route.groupAt(index),session.route.trackAt(index)));
        }
        boolean matches(Loader l,SpeedrunSession s,int i,long r){
            return loader==l&&session==s&&index==i&&revision==r;
        }
    }
    private Pending pending,consuming;
    private boolean closed;
    public synchronized void schedule(Loader loader,SpeedrunSession session){
        if(closed)return;
        if(loader==null||session==null||session.isFinished()||session.isAborted()){cancel();return;}
        int next=session.completed()+1;
        if(next>=session.trackCount){cancel();return;}
        long revision=loader.getSelectionRevision();
        if(pending!=null&&pending.matches(loader,session,next,revision))return;
        cancel();
        Pending p=new Pending(loader,session,next,revision);
        pending=p;
        try{worker.execute(p.task);}catch(RejectedExecutionException e){pending=null;p.task.cancel(false);}
    }
    public static final class Result {
        public final Loader.Selection selection;
        public final boolean ready;
        private Result(Loader.Selection selection,boolean ready){this.selection=selection;this.ready=ready;}
    }
    /** Consume the matching task outside the monitor. If it is still running, wait only
     * for that read rather than perform a duplicate synchronous decode.
     */
    public Result take(Loader loader,SpeedrunSession session,int index)throws Exception{
        Pending p;
        synchronized(this){
            if(pending==null||!pending.matches(loader,session,index,loader.getSelectionRevision())){cancel();return null;}
            p=pending;pending=null;consuming=p;
        }
        boolean ready=p.task.isDone();
        try{return new Result(p.task.get(),ready);}
        catch(CancellationException e){return null;}
        catch(InterruptedException e){p.task.cancel(true);Thread.currentThread().interrupt();throw e;}
        catch(ExecutionException e){
            Throwable cause=e.getCause();
            if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;
            throw new IllegalStateException(cause);
        }finally{
            synchronized(this){if(consuming==p)consuming=null;}
        }
    }
    public synchronized void cancel(){
        if(pending!=null){pending.task.cancel(true);worker.remove(pending.task);pending=null;}
        if(consuming!=null){consuming.task.cancel(true);consuming=null;}
    }
    @Override public synchronized void close(){closed=true;cancel();worker.shutdownNow();}
}
