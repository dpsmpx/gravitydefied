package org.happysanta.gd.Storage;

import java.util.ArrayDeque;
import java.util.Iterator;

/** Ordered, bounded replay I/O. No disk work or caller callbacks under the queue monitor. */
public final class ReplayIoQueue {
    public interface Work {void run(Job job);}
    public static final class Job {
        final String scope;
        final long packId;
        final int frames;
        final Object owner;
        final Work work;
        private volatile boolean cancelled;
        Job(String scope,long packId,int frames,Object owner,Work work){
            this.scope=scope;this.packId=packId;this.frames=frames;this.owner=owner;this.work=work;
        }
        public boolean cancelled(){return cancelled;}
    }
    private final int maxFrames,maxJobs;
    private final ArrayDeque<Job> pending=new ArrayDeque<>();
    private Job running;
    private int frames;
    private boolean worker;
    public ReplayIoQueue(int maxFrames,int maxJobs){
        if(maxFrames<=0||maxJobs<=0)throw new IllegalArgumentException();
        this.maxFrames=maxFrames;this.maxJobs=maxJobs;
    }
    public synchronized boolean write(String scope,long packId,int frameCount,Work work){
        if(frameCount<=0||frameCount>maxFrames-frames||size()>=maxJobs)return false;
        add(new Job(scope,packId,frameCount,null,work));return true;
    }
    public synchronized boolean read(String scope,long packId,Object owner,Work work){
        if(owner==null)throw new IllegalArgumentException("Read owner required");
        cancelReads(owner);
        if(size()>=maxJobs)return false;
        add(new Job(scope,packId,0,owner,work));return true;
    }
    private int size(){return pending.size()+(running==null?0:1);}
    private void add(Job job){
        pending.addLast(job);frames+=job.frames;
        if(!worker){
            worker=true;
            Thread thread=new Thread(this::drain,"ReplayIO");
            thread.setDaemon(true);
            try{thread.setPriority(Thread.NORM_PRIORITY-1);}catch(SecurityException ignored){}
            thread.start();
        }
    }
    public synchronized void cancelReads(Object owner){
        if(owner==null)return;
        if(running!=null&&running.owner==owner)running.cancelled=true;
        for(Iterator<Job> it=pending.iterator();it.hasNext();){
            Job j=it.next();if(j.owner==owner){j.cancelled=true;it.remove();}
        }
    }
    /** Called under the store's disk lock before deleting files. A running job rechecks its flag under that lock. */
    public synchronized void cancelPack(String scope,long packId){
        if(running!=null&&matches(running,scope,packId))running.cancelled=true;
        for(Iterator<Job> it=pending.iterator();it.hasNext();){
            Job j=it.next();
            if(matches(j,scope,packId)){j.cancelled=true;frames-=j.frames;it.remove();}
        }
    }
    private static boolean matches(Job j,String scope,long packId){
        return j.scope.equals(scope)&&(packId==0||j.packId==packId);
    }
    private void drain(){
        while(true){
            Job job;
            synchronized(this){
                job=pending.pollFirst();
                if(job==null){worker=false;return;}
                running=job;
            }
            try{if(!job.cancelled())job.work.run(job);}
            catch(RuntimeException e){System.err.println("Replay I/O task failed: "+e);}
            finally{synchronized(this){frames-=job.frames;running=null;}}
        }
    }
}
