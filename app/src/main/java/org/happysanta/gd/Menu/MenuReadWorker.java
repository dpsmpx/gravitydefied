package org.happysanta.gd.Menu;

/** One running read and at most one pending read, separate from gameplay.
 * Navigation invalidates obsolete queued reads. Running reads may finish, but
 * callers must still validate their generation before publishing UI results.
 * No disk work or callbacks under this monitor.
 */
public final class MenuReadWorker {
    private long generation=Long.MIN_VALUE;
    private Runnable pending;
    private boolean running,closed;

    public synchronized void invalidate(long nextGeneration){
        if(nextGeneration>generation){
            generation=nextGeneration;
            pending=null;
        }
    }

    public synchronized boolean submit(long requestGeneration,Runnable read){
        if(read==null)throw new IllegalArgumentException("Missing read");
        if(closed||requestGeneration<generation)return false;
        invalidate(requestGeneration);
        pending=read;
        if(!running){
            running=true;
            Thread thread=new Thread(this::drain,"GDMenuRead");
            thread.setDaemon(true);
            thread.start();
        }
        return true;
    }

    public synchronized void close(){
        closed=true;
        pending=null;
    }

    /** Cleanup worker only: await the already accepted running read, never the UI. */
    public synchronized void awaitClosed(){
        if(!closed)throw new IllegalStateException("Close first");
        boolean interrupted=false;
        while(running){
            try{wait();}
            catch(InterruptedException e){interrupted=true;}
        }
        if(interrupted)Thread.currentThread().interrupt();
    }

    private void drain(){
        while(true){
            Runnable read;
            synchronized(this){
                read=pending;
                pending=null;
                if(read==null){running=false;notifyAll();return;}
            }
            try{read.run();}
            catch(RuntimeException e){
                // Keep later reads available without logging private exception contents.
                System.err.println("GD menu read failed");
            }
        }
    }
}
