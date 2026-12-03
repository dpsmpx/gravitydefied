package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;
import org.happysanta.gd.Game.TrackCatalog;
import java.util.Map;

/** Private, offline favorites and last-played timestamps. Added 2026-12-03. */
public final class TrackCatalogStore {
    private final SharedPreferences preferences;
    public TrackCatalogStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences("GDTrackCatalog_v1", Context.MODE_PRIVATE);
    }
    public void markPlayed(long packId, int group, int track, String name) {
        preferences.edit().putLong("recent:" + TrackCatalog.key(packId, group, track, name),
                System.currentTimeMillis()).apply();
    }
    public void setFavorite(String key, boolean favorite) {
        SharedPreferences.Editor editor = preferences.edit();
        if (favorite) editor.putBoolean("favorite:" + key, true);
        else editor.remove("favorite:" + key);
        editor.apply();
    }
    public Map<String, ?> snapshot() { return preferences.getAll(); }
}
