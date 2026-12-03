package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Map;

/** Private, offline favorites and last-played timestamps. Added 2026-12-03. */
public final class TrackCatalogStore {
    private final SharedPreferences preferences;
    public TrackCatalogStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences("GDTrackCatalog_v1", Context.MODE_PRIVATE);
    }
    public void markPlayed(long packId,int group,String geometry) {
        String key=org.happysanta.gd.Game.TrackHistoryKey.of(packId,group,geometry);
        markPlayedKey(key);
    }
    /** Reuse the validated content key already captured for the attempt's statistics. */
    public void markPlayedKey(String key){
        if(key!=null&&key.startsWith("geom2_"))preferences.edit().putLong("recent:"+key,System.currentTimeMillis()).apply();
    }
    public void setFavorite(String key, boolean favorite) {
        if(key==null||!key.startsWith("geom2_"))return;
        SharedPreferences.Editor editor = preferences.edit();
        if (favorite) editor.putBoolean("favorite:" + key, true);
        else editor.remove("favorite:" + key);
        editor.apply();
    }
    public Map<String, ?> snapshot() { return preferences.getAll(); }
}
