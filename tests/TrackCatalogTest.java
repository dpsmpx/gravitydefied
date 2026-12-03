import org.happysanta.gd.Game.TrackCatalog;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class TrackCatalogTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("Track catalog regression");
    }
    public static void main(String[] args) {
        TrackCatalog.Entry a = new TrackCatalog.Entry(0, 0, "Alpha", "Easy", "a", true, false, true, 10, 500);
        TrackCatalog.Entry b = new TrackCatalog.Entry(1, 0, "Бета", "Hard", "b", false, true, false, 0, 0);
        TrackCatalog.Entry c = new TrackCatalog.Entry(0, 1, "Gamma", "Easy", "c", true, true, true, 20, 300);
        List<TrackCatalog.Entry> list = Arrays.asList(b, c, a);
        check(TrackCatalog.query(list, "БЕТ", -1, TrackCatalog.Filter.ALL, TrackCatalog.Sort.NAME).get(0) == b);
        check(TrackCatalog.query(list, "easy", 0, TrackCatalog.Filter.COMPLETED, TrackCatalog.Sort.BEST_TIME).get(0) == c);
        check(TrackCatalog.query(list, "", -1, TrackCatalog.Filter.RECENT, TrackCatalog.Sort.RECENT).get(0) == c);
        check(TrackCatalog.query(list, "", -1, TrackCatalog.Filter.FAVORITES, TrackCatalog.Sort.TRACK_ORDER).size() == 2);
        check(TrackCatalog.query(list, "", -1, TrackCatalog.Filter.NOT_COMPLETED, TrackCatalog.Sort.BEST_TIME).get(0) == b);
        check(TrackCatalog.randomUnlocked(Arrays.asList(b), new Random(1)) == null);
        for (int i=0;i<100;i++) check(TrackCatalog.randomUnlocked(list, new Random(i)).unlocked);
        check(!TrackCatalog.key(1,0,0,"a").equals(TrackCatalog.key(2,0,0,"a")));
        System.out.println("TrackCatalogTest PASS");
    }
}
