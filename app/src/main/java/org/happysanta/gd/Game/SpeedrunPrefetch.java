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
    private Pending pending;
    private boolean closed;
    public synchronized void schedule(Loader loader,SpeedrunSession session){
        if(closed)return;
        if(loader==null||session==null||session.isFinished()||session.isAborted()){cancel();return;}
        int next=session.completed()+1;
        if(next>=session.trackCount){cancel();return;}
        scheduleIndex(loader,session,next,loader.getSelectionRevision());
    }
    private void scheduleIndex(Loader loader,SpeedrunSession session,int index,long revision){
        if(pending!=null&&pending.matches(loader,session,index,revision))return;
        cancel();
        Pending p=new Pending(loader,session,index,revision);
        pending=p;
        try{worker.execute(p.task);}catch(RejectedExecutionException e){pending=null;p.task.cancel(false);}
    }
    /** Called once at the crossing. Missing speculative work is queued, never decoded inline. */
    public synchronized long beginTransition(Loader loader,SpeedrunSession session,int index){
        if(closed||loader==null||session==null||session.isFinished()||session.isAborted()
                ||index!=session.completed()||index<1||index>=session.trackCount)
            throw new IllegalStateException("Invalid speedrun transition");
        long revision=loader.getSelectionRevision();
        scheduleIndex(loader,session,index,revision);
        if(pending==null)throw new IllegalStateException("Speedrun worker unavailable");
        return revision;
    }
    /** Nonblocking poll: null means still preparing. A cancelled or stale request is an error,
     * not permission to load another track synchronously. A completed ticket is consumed once. */
    public synchronized Loader.Selection poll(Loader loader,SpeedrunSession session,int index,long revision)throws Exception{
        Pending p=pending;
        if(closed||p==null||!p.matches(loader,session,index,revision)||loader.getSelectionRevision()!=revision)
            throw new IllegalStateException("Stale speedrun transition");
        if(!p.task.isDone())return null;
        pending=null;
        try{return p.task.get();}
        catch(InterruptedException e){Thread.currentThread().interrupt();throw e;}
        catch(ExecutionException e){
            Throwable cause=e.getCause();
            if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;
            throw new IllegalStateException(cause);
        }
    }
    public synchronized void cancel(){
        if(pending!=null){pending.task.cancel(true);worker.remove(pending.task);pending=null;}
    }
    @Override public synchronized void close(){closed=true;cancel();worker.shutdownNow();}
}
