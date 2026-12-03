package org.happysanta.gd.Game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Offline catalog query model; independent of Android UI and storage. Added 2026-12-03. */
public final class TrackCatalog {
    private TrackCatalog() {}
    public enum Filter { ALL, UNLOCKED, FAVORITES, RECENT, COMPLETED, NOT_COMPLETED }
    public enum Sort { TRACK_ORDER, NAME, RECENT, BEST_TIME }

    public static final class Entry {
        public final int group, track;
        public final String name, difficulty, key;
        public final boolean unlocked, favorite, completed;
        public final long lastPlayed, bestMillis;

        public Entry(int group, int track, String name, String difficulty, String key,
                     boolean unlocked, boolean favorite, boolean completed, long lastPlayed, long bestMillis) {
            this.group = group; this.track = track; this.name = name;
            this.difficulty = difficulty; this.key = key; this.unlocked = unlocked;
            this.favorite = favorite; this.completed = completed;
            this.lastPlayed = lastPlayed; this.bestMillis = bestMillis;
        }
    }

    public static List<Entry> query(List<Entry> entries, String search, int group, Filter filter, Sort sort) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        List<Entry> result = new ArrayList<>();
        for (Entry e : entries) {
            if (group >= 0 && e.group != group) continue;
            if (!(e.name + " " + e.difficulty).toLowerCase(Locale.ROOT).contains(q)) continue;
            if (filter == Filter.UNLOCKED && !e.unlocked) continue;
            if (filter == Filter.FAVORITES && !e.favorite) continue;
            if (filter == Filter.RECENT && e.lastPlayed <= 0) continue;
            if (filter == Filter.COMPLETED && !e.completed) continue;
            if (filter == Filter.NOT_COMPLETED && e.completed) continue;
            result.add(e);
        }
        Comparator<Entry> order = (a, b) -> {
            int c = Integer.compare(a.group, b.group);
            return c != 0 ? c : Integer.compare(a.track, b.track);
        };
        // Do not call Java 8 Comparator factory/default methods on Android API 21–23.
        Collections.sort(result, (a, b) -> {
            int c;
            switch (sort) {
                case NAME:
                    c = a.name.toLowerCase(Locale.ROOT).compareTo(b.name.toLowerCase(Locale.ROOT));
                    break;
                case RECENT:
                    c = Long.compare(b.lastPlayed, a.lastPlayed);
                    break;
                case BEST_TIME:
                    c = Long.compare(a.bestMillis > 0 ? a.bestMillis : Long.MAX_VALUE,
                            b.bestMillis > 0 ? b.bestMillis : Long.MAX_VALUE);
                    break;
                default:
                    c = 0;
            }
            return c != 0 ? c : order.compare(a, b);
        });
        return result;
    }

    /** Uniform random selection within the visible, unlocked entries. */
    public static Entry randomUnlocked(List<Entry> entries, Random random) {
        Entry selected = null;
        int seen = 0;
        for (Entry e : entries) if (e.unlocked && random.nextInt(++seen) == 0) selected = e;
        return selected;
    }

    public static String key(long packId, int group, int track, String name) {
        return packId + ":" + group + ":" + track + ":" + name;
    }
}
