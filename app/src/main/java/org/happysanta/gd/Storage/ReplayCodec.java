package org.happysanta.gd.Storage;

import java.io.*;
import java.util.ArrayList;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Bounded, versioned binary pose replay. No Java object deserialization. */
public final class ReplayCodec {
    private static final int MAGIC = 0x47445250;
    private static final int VERSION = 2;
    public static final int MAX_FRAMES = 120000;
    private static final int MAX_MS = 24 * 60 * 60 * 1000;
    private static final int MAX_COORD = 1 << 29;
    private ReplayCodec() {}

    public enum Outcome { FINISH, CRASH, ABANDONED }

    public static final class Saved {
        public final ReplayIdentity identity;
        public final Outcome outcome;
        public final Replay replay;
        public Saved(ReplayIdentity identity, Outcome outcome, Replay replay) {
            this.identity = identity; this.outcome = outcome; this.replay = replay;
        }
    }

    // The caller owns the stream. Finish gzip but do not close its underlying stream.
    public static void write(OutputStream destination, Saved saved) throws IOException {
        validate(saved);
        GZIPOutputStream zip = new GZIPOutputStream(new FilterOutputStream(destination) {
            @Override public void close() throws IOException { flush(); }
        });
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(zip))) {
            ReplayIdentity id = saved.identity;
            out.writeInt(MAGIC); out.writeInt(VERSION); out.writeInt(id.rules);
            out.writeLong(id.packId); out.writeInt(id.group); out.writeInt(id.track);
            out.writeInt(id.league); out.write(id.geometry()); out.writeByte(saved.outcome.ordinal());
            out.writeLong(saved.replay.timeCs); out.writeInt(saved.replay.frames.size());
            for (Replay.Frame f : saved.replay.frames) {
                out.writeInt(f.timeMs); out.writeInt(f.inputX); out.writeInt(f.inputY);
                for (int p = 0; p < Replay.STATE_PARTS; p++) {
                    out.writeInt(f.x[p]); out.writeInt(f.y[p]); out.writeInt(f.angle[p]);
                }
            }
        }
    }

    public static Saved read(InputStream source, ReplayIdentity expected) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(source)))) {
            if (in.readInt() != MAGIC || in.readInt() != VERSION)
                throw new IOException("Unsupported replay version/rules");
            int rules=in.readInt();
            if(!ReplayIdentity.supportedRules(rules))
                throw new IOException("Unsupported replay version/rules");
            long pack = in.readLong();
            int group = in.readInt(), track = in.readInt(), league = in.readInt();
            byte[] geometry = new byte[32]; in.readFully(geometry);
            ReplayIdentity identity = new ReplayIdentity(pack, group, track, league, geometry,rules);
            if (expected != null && !expected.matches(identity)) throw new IOException("Incompatible track or league");
            int outcome = in.readUnsignedByte();
            long timeCs = in.readLong();
            int count = in.readInt();
            if (outcome >= Outcome.values().length || count < 1 || count > MAX_FRAMES ||
                    timeCs <= 0 || timeCs > MAX_MS / 10) throw new IOException("Invalid replay header");
            ArrayList<Replay.Frame> frames = new ArrayList<>(count);
            int previous = -1;
            for (int i = 0; i < count; i++) {
                int time = in.readInt();
                if (time < 0 || time < previous || time > MAX_MS) throw new IOException("Invalid timestamp");
                Replay.Frame f = new Replay.Frame(time);
                f.inputX = in.readInt(); f.inputY = in.readInt();
                for (int p = 0; p < Replay.STATE_PARTS; p++) {
                    f.x[p] = in.readInt(); f.y[p] = in.readInt(); f.angle[p] = in.readInt();
                }
                checkFrame(f, previous);
                frames.add(f); previous = time;
            }
            if (in.read() != -1) throw new IOException("Unexpected replay data");
            Saved saved = new Saved(identity, Outcome.values()[outcome], new Replay(pack, group, track, timeCs, frames));
            validate(saved);
            return saved;
        } catch (IllegalArgumentException e) { throw new IOException("Invalid replay", e); }
    }

    /** Rebind a portable recording to the explicitly selected local track, never to a best slot. */
    public static Saved rebindImported(Saved source, ReplayIdentity target) throws IOException {
        validate(source);
        if (target == null || !target.sameGeometryAndLeague(source.identity))
            throw new IOException("Incompatible track or league");
        return new Saved(target, source.outcome,
                new Replay(target.packId, target.group, target.track, source.replay.timeCs, source.replay.frames));
    }

    private static void validate(Saved saved) throws IOException {
        if (saved == null || saved.identity == null || saved.replay == null || saved.outcome == null)
            throw new IOException("Missing replay metadata");
        Replay r = saved.replay; ReplayIdentity id = saved.identity;
        if (r.levelId != id.packId || r.level != id.group || r.track != id.track ||
                r.frames.isEmpty() || r.frames.size() > MAX_FRAMES || r.timeCs <= 0 || r.timeCs > MAX_MS / 10)
            throw new IOException("Invalid replay");
        int previous = -1;
        for (Replay.Frame f : r.frames) { checkFrame(f, previous); previous = f.timeMs; }
        if (previous > r.timeCs * 10 + 1000) throw new IOException("Replay exceeds attempt duration");
    }

    private static void checkFrame(Replay.Frame f, int previous) throws IOException {
        if (f == null || f.timeMs < previous || f.timeMs < 0 || f.timeMs > MAX_MS)
            throw new IOException("Invalid frame timestamp");
        for (int p = 0; p < Replay.STATE_PARTS; p++) {
            if (Math.abs((long)f.x[p]) > MAX_COORD || Math.abs((long)f.y[p]) > MAX_COORD)
                throw new IOException("Coordinate outside replay limits");
        }
    }
}
