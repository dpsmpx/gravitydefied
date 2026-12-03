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
    public enum Sort { TRACK_ORDER, NAME, RECENT, BEST_TIME, LENGTH }

    public static final class Entry {
        public final int group, track;
        public final String name, difficulty, key;
        public final boolean unlocked, favorite, completed;
        public final long lastPlayed, bestMillis;
        public final long packId;
        public final String packName, geometry;
        private final String searchText;
        public final double length;

        public Entry(int group, int track, String name, String difficulty, String key,
                     boolean unlocked, boolean favorite, boolean completed, long lastPlayed, long bestMillis) {
            this(0,"",group,track,name,difficulty,key,unlocked,favorite,completed,lastPlayed,bestMillis,null,-1);
        }

        public Entry(long packId,String packName,int group,int track,String name,String difficulty,String key,
                     boolean unlocked,boolean favorite,boolean completed,long lastPlayed,long bestMillis,String geometry,double length) {
            this.packId=packId;this.packName=packName;this.geometry=geometry;this.length=length;
            this.group = group; this.track = track; this.name = name;
            this.difficulty = difficulty; this.key = key; this.unlocked = unlocked;
            this.favorite = favorite; this.completed = completed;
            this.lastPlayed = lastPlayed; this.bestMillis = bestMillis;
            this.searchText=normalize(name+" "+difficulty+" "+packName);
        }
    }

    public static List<Entry> query(List<Entry> entries, String search, int group, Filter filter, Sort sort) {
        return query(entries,search,group,filter,sort,0);
    }
    private static String normalize(String s){
        return java.text.Normalizer.normalize(s==null?"":s.trim(),java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }
    public static List<Entry> query(List<Entry> entries,String search,int group,Filter filter,Sort sort,long packId) {
        String q = normalize(search);
        List<Entry> result = new ArrayList<>();
        for (Entry e : entries) {
            if (packId>0&&e.packId!=packId) continue;
            if (group >= 0 && e.group != group) continue;
            if (!e.searchText.contains(q)) continue;
            if (filter == Filter.UNLOCKED && !e.unlocked) continue;
            if (filter == Filter.FAVORITES && !e.favorite) continue;
            if (filter == Filter.RECENT && e.lastPlayed <= 0) continue;
            if (filter == Filter.COMPLETED && !e.completed) continue;
            if (filter == Filter.NOT_COMPLETED && e.completed) continue;
            result.add(e);
        }
        Comparator<Entry> order = (a, b) -> {
            int c=Long.compare(a.packId,b.packId);
            if(c!=0)return c;
            c = Integer.compare(a.group, b.group);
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
                case LENGTH:
                    c=Double.compare(a.length>=0?a.length:Double.POSITIVE_INFINITY,b.length>=0?b.length:Double.POSITIVE_INFINITY);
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
