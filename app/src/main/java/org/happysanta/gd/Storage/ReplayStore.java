package org.happysanta.gd.Storage;

import android.util.AtomicFile;
import java.io.*;

/** Version 2 uses separate best/last slots per geometry and league. */
public final class ReplayStore {
    private ReplayStore() {}
    private static final ReplayIoQueue QUEUE=new ReplayIoQueue(240000,16);
    public interface Loaded {void accept(ReplayCodec.Saved saved);}
    public enum Slot { BEST, LAST, IMPORTED }
    private static File directory() { return new File(LevelsManager.getLevelsDirectory(), "replays"); }
    private static File file(File dir,ReplayIdentity id, Slot slot) {
        return new File(dir, id.fileStem() + (slot == Slot.BEST ? "_best.rpl" : slot == Slot.LAST ? "_last.rpl" : "_imported.rpl"));
    }

    public static synchronized ReplayCodec.Saved load(ReplayIdentity id, Slot slot) {
        return load(directory(),id,slot);
    }
    private static ReplayCodec.Saved load(File dir,ReplayIdentity id,Slot slot){
        if (id == null) return null;
        AtomicFile target = new AtomicFile(file(dir,id, slot));
        try (InputStream input = target.openRead()) {
            ReplayCodec.Saved saved = ReplayCodec.read(input, id);
            return slot == Slot.BEST && saved.outcome != ReplayCodec.Outcome.FINISH ? null : saved;
        } catch (IOException | RuntimeException e) { return null; }
    }

    /** Ownership of a completed replay transfers to the queue. No disk lock on the caller. */
    public static boolean enqueueAttempt(ReplayIdentity id,Replay replay,ReplayCodec.Outcome outcome){
        if(id==null||replay==null||replay.isEmpty())return false;
        final File dir=directory();
        return QUEUE.write(dir.getAbsolutePath(),id.packId,replay.frames.size(),job->{
            try{
                synchronized(ReplayStore.class){
                    if(!job.cancelled())saveAttempt(dir,id,replay,outcome);
                }
            }catch(IOException|RuntimeException e){android.util.Log.w("ReplayStore","Replay save failed",e);}
        });
    }
    /** Latest read per owner wins; pending writes precede reads in FIFO order. */
    public static boolean loadAsync(ReplayIdentity id,Slot slot,Object owner,Loaded callback){
        if(id==null)return false;
        final File dir=directory();
        return QUEUE.read(dir.getAbsolutePath(),id.packId,owner,job->{
            ReplayCodec.Saved saved;
            synchronized(ReplayStore.class){
                if(job.cancelled())return;
                saved=load(dir,id,slot);
            }
            if(!job.cancelled())callback.accept(saved);
        });
    }
    public interface GhostsLoaded{void accept(org.happysanta.gd.Game.GhostSet ghosts);}
    /** A single cancellable FIFO request loads all selected slots within the retained frame budget. */
    public static boolean loadGhostsAsync(ReplayIdentity id,int mode,Object owner,GhostsLoaded callback){
        if(id==null||mode<1||mode>4)return false;
        final File dir=directory();
        return QUEUE.read(dir.getAbsolutePath(),id.packId,owner,job->{
            Replay[] candidates=new Replay[3];
            int remaining=org.happysanta.gd.Game.GhostSet.MAX_TOTAL_FRAMES;
            for(int i=0;i<3;i++){
                if(mode!=4&&i!=mode-1)continue;
                if(job.cancelled()||remaining<=0)break;
                ReplayCodec.Saved saved;
                synchronized(ReplayStore.class){
                    if(job.cancelled())return;
                    saved=load(dir,id,Slot.values()[i]);
                }
                if(saved!=null&&saved.replay.frames.size()<=remaining){
                    candidates[i]=saved.replay;remaining-=saved.replay.frames.size();
                }
            }
            if(!job.cancelled()){
                org.happysanta.gd.Game.GhostSet ghosts=new org.happysanta.gd.Game.GhostSet(candidates);
                if(!job.cancelled())callback.accept(ghosts);
            }
        });
    }
    public static void cancelReads(Object owner){QUEUE.cancelReads(owner);}
    private static void saveAttempt(File dir,ReplayIdentity id, Replay replay,
                                                 ReplayCodec.Outcome outcome) throws IOException {
        if (id == null || replay == null || replay.isEmpty()) return;
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Unable to create replay directory");
        ReplayCodec.Saved saved = new ReplayCodec.Saved(id, outcome, replay);
        write(file(dir,id, Slot.LAST), saved);
        if (outcome == ReplayCodec.Outcome.FINISH) {
            ReplayCodec.Saved best = load(dir,id, Slot.BEST);
            if (best == null || replay.timeCs < best.replay.timeCs) write(file(dir,id, Slot.BEST), saved);
        }
    }

    public static synchronized void importReplay(ReplayIdentity target, InputStream input) throws IOException {
        // A v2 record contains at most 120000 fixed-width frames (~10 MB uncompressed).
        // Also bound the compressed source to prevent unbounded empty gzip members.
        InputStream bounded = new FilterInputStream(input) {
            private long remaining = 16L * 1024 * 1024;
            @Override public int read() throws IOException {
                if (remaining <= 0) throw new IOException("Replay input limit");
                int value = super.read();
                if (value >= 0) remaining--;
                return value;
            }
            @Override public int read(byte[] b, int off, int len) throws IOException {
                if (len == 0) return 0;
                if (remaining <= 0) throw new IOException("Replay input limit");
                int n = super.read(b, off, (int)Math.min(remaining, len));
                if (n > 0) remaining -= n;
                return n;
            }
        };
        ReplayCodec.Saved saved = ReplayCodec.rebindImported(ReplayCodec.read(bounded, null), target);
        File dir = directory();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Unable to create replay directory");
        write(file(dir,target, Slot.IMPORTED), saved);
    }

    public static synchronized void exportReplay(ReplayIdentity identity, Slot slot, OutputStream output) throws IOException {
        ReplayCodec.Saved saved = load(identity, slot);
        if (saved == null) throw new IOException("Replay unavailable");
        ReplayCodec.write(output, saved);
    }

    private static void write(File file, ReplayCodec.Saved saved) throws IOException {
        AtomicFile target = new AtomicFile(file);
        FileOutputStream output = target.startWrite();
        try {
            ReplayCodec.write(output, saved);
            target.finishWrite(output);
        } catch (IOException | RuntimeException e) {
            target.failWrite(output);
            throw e;
        }
    }

    public static synchronized void deleteForLevel(long levelId) {
        if (levelId <= 0) return;
        File dir=directory();
        QUEUE.cancelPack(dir.getAbsolutePath(),levelId);
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) if (f.isFile() && f.getName().startsWith(levelId + "_")) f.delete();
    }
    /** Reset must not silently report successful deletion when storage fails. */
    public static synchronized void deleteForLevelChecked(long levelId)throws IOException{
        if(levelId<=0)throw new IOException("Invalid pack ID");
        File dir=directory();
        QUEUE.cancelPack(dir.getAbsolutePath(),levelId);
        if(!dir.exists())return;
        File[] files=dir.listFiles();
        if(files==null)throw new IOException("Unable to list replay files");
        for(File f:files)
            if(f.isFile()&&f.getName().startsWith(levelId+"_")&&!f.delete())
                throw new IOException("Unable to delete pack replay");
    }
    public static synchronized void deleteAll() {
        File dir=directory();
        QUEUE.cancelPack(dir.getAbsolutePath(),0);
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) if (f.isFile()) f.delete();
    }
}
