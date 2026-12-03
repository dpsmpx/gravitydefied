package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;
import org.happysanta.gd.Levels.Loader;
import java.io.InputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Local records isolated by content digest, group, league and rule version. */
public final class SpeedrunRecords {
    private final SharedPreferences preferences;
    public SpeedrunRecords(Context context) {
        preferences = context.getSharedPreferences("GDSpeedrunRecords_v1", Context.MODE_PRIVATE);
    }
    public static String key(Loader loader, int group, int league) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = loader.getLevelsInputStream("levels.mrg")) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = input.read(buffer)) != -1) digest.update(buffer, 0, n);
            }
            StringBuilder hex = new StringBuilder();
            for (byte value : digest.digest()) {
                hex.append(Character.forDigit((value & 255) >>> 4, 16));
                hex.append(Character.forDigit(value & 15, 16));
            }
            return "rules1_" + hex + "_" + group + "_" + league;
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }
    public synchronized long best(String key) { return preferences.getLong(key, 0); }
    public synchronized void save(String key, long millis) {
        long best = best(key);
        if (millis > 0 && (best == 0 || millis < best))
            preferences.edit().putLong(key, millis).apply();
    }
}
