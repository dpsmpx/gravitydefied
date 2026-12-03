package org.happysanta.gd.Storage;

import android.util.AtomicFile;
import java.io.*;

/** Version 2 uses separate best/last slots per geometry and league. */
public final class ReplayStore {
    private ReplayStore() {}
    public enum Slot { BEST, LAST, IMPORTED }
    private static File directory() { return new File(LevelsManager.getLevelsDirectory(), "replays"); }
    private static File file(ReplayIdentity id, Slot slot) {
        return new File(directory(), id.fileStem() + (slot == Slot.BEST ? "_best.rpl" : slot == Slot.LAST ? "_last.rpl" : "_imported.rpl"));
    }

    public static synchronized ReplayCodec.Saved load(ReplayIdentity id, Slot slot) {
        if (id == null) return null;
        AtomicFile target = new AtomicFile(file(id, slot));
        try (InputStream input = target.openRead()) {
            ReplayCodec.Saved saved = ReplayCodec.read(input, id);
            return slot == Slot.BEST && saved.outcome != ReplayCodec.Outcome.FINISH ? null : saved;
        } catch (IOException | RuntimeException e) { return null; }
    }

    public static synchronized void saveAttempt(ReplayIdentity id, Replay replay,
                                                 ReplayCodec.Outcome outcome) throws IOException {
        if (id == null || replay == null || replay.isEmpty()) return;
        File dir = directory();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Unable to create replay directory");
        ReplayCodec.Saved saved = new ReplayCodec.Saved(id, outcome, replay);
        write(file(id, Slot.LAST), saved);
        if (outcome == ReplayCodec.Outcome.FINISH) {
            ReplayCodec.Saved best = load(id, Slot.BEST);
            if (best == null || replay.timeCs < best.replay.timeCs) write(file(id, Slot.BEST), saved);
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
        write(file(target, Slot.IMPORTED), saved);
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
        File[] files = directory().listFiles();
        if (files == null) return;
        for (File f : files) if (f.isFile() && f.getName().startsWith(levelId + "_")) f.delete();
    }
    public static synchronized void deleteAll() {
        File[] files = directory().listFiles();
        if (files != null) for (File f : files) if (f.isFile()) f.delete();
    }
}
