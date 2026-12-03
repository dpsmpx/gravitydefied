package org.happysanta.gd.Storage;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/** Geometry, league and simulation rules identify a compatible replay. */
public final class ReplayIdentity {
    // Increment whenever physics, integration speed or timer semantics change.
    public static final int RULES = 1;
    public final long packId;
    public final int group, track, league;
    private final byte[] geometry;

    public ReplayIdentity(long packId, int group, int track, int league, byte[] geometry) {
        if (packId <= 0 || group < 0 || track < 0 || league < 0 || league > 3
                || geometry == null || geometry.length != 32)
            throw new IllegalArgumentException("Invalid replay identity");
        this.packId = packId; this.group = group; this.track = track; this.league = league;
        this.geometry = geometry.clone();
    }

    public byte[] geometry() { return geometry.clone(); }

    public boolean matches(ReplayIdentity other) {
        return other != null && packId == other.packId && group == other.group &&
                track == other.track && league == other.league && Arrays.equals(geometry, other.geometry);
    }

    /** Portable import ignores installation-local pack ID and slot indices. */
    public boolean sameGeometryAndLeague(ReplayIdentity other) {
        return other != null && league == other.league && Arrays.equals(geometry, other.geometry);
    }

    public String fileStem() {
        StringBuilder hex = new StringBuilder();
        for (byte b : geometry) {
            hex.append(Character.forDigit((b & 255) >>> 4, 16));
            hex.append(Character.forDigit(b & 15, 16));
        }
        return packId + "_" + group + "_" + track + "_" + league + "_" + RULES + "_" + hex;
    }

    public static byte[] hashGeometry(int startX, int startY, int finishX, int finishY,
                                      int startIndex, int finishIndex, int[][] points, int count) {
        if (points == null || count < 2 || count > points.length)
            throw new IllegalArgumentException("Invalid geometry");
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            update(d, startX); update(d, startY); update(d, finishX); update(d, finishY);
            update(d, startIndex); update(d, finishIndex); update(d, count);
            for (int i = 0; i < count; i++) { update(d, points[i][0]); update(d, points[i][1]); }
            return d.digest();
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private static void update(MessageDigest d, int n) {
        d.update((byte)(n >>> 24)); d.update((byte)(n >>> 16)); d.update((byte)(n >>> 8)); d.update((byte)n);
    }
}
