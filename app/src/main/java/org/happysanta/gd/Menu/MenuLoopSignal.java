package org.happysanta.gd.Menu;

/** Latest-request mailbox and versioned wakeup. Never run callbacks while holding its monitor. */
public final class MenuLoopSignal {
    private Runnable pending;
    private long version;
    private boolean closed;
    public synchronized long version(){return version;}
    public synchronized void signal(){version++;notifyAll();}
    public synchronized void submit(Runnable request){
        if(request==null)throw new IllegalArgumentException("Missing request");
        if(closed)return;
        pending=request;
        signal();
    }
    public synchronized Runnable take(){
        Runnable request=pending;
        pending=null;
        return request;
    }
    public synchronized void clear(){pending=null;signal();}
    public synchronized void close(){closed=true;clear();}
    /** Version is sampled before checking external lifecycle predicates. A signal in the
     * gap before wait therefore cannot be lost. Bounded timeout is a defensive fallback.
     */
    public synchronized void awaitChange(long observed,long timeoutNanos){
        if(timeoutNanos<=0||closed||version!=observed)return;
        long start=System.nanoTime(),remaining=timeoutNanos;
        while(!closed&&version==observed&&remaining>0){
            try{wait(remaining/1_000_000L,(int)(remaining%1_000_000L));}
            catch(InterruptedException ignored){return;} // Match legacy menu interruption semantics.
            remaining=timeoutNanos-(System.nanoTime()-start);
        }
    }
}
