#!/usr/bin/env python3
"""Exercise real PlayerStatistics with a small SharedPreferences model."""
from pathlib import Path
import tempfile, subprocess
root=Path("app/src/main/java/org/happysanta/gd")
with tempfile.TemporaryDirectory() as tmp:
    t=Path(tmp)
    stubs={
        "Context":"""package android.content;
public abstract class Context {
    public static final int MODE_PRIVATE=0;
    public Context getApplicationContext(){return this;}
    public abstract SharedPreferences getSharedPreferences(String name,int mode);
}""",
        "SharedPreferences":"""package android.content;
public interface SharedPreferences {
    long getLong(String key,long fallback);
    boolean getBoolean(String key,boolean fallback);
    java.util.Map<String,?> getAll();
    Editor edit();
    interface Editor {
        Editor putLong(String key,long value);
        Editor putBoolean(String key,boolean value);
        void apply();
    }
}"""
    }
    sources=[]
    for name,src in stubs.items():
        p=t/"android/content"/(name+".java");p.parent.mkdir(parents=True,exist_ok=True);p.write_text(src);sources.append(str(p))
    sources += [str(root/name) for name in ("Storage/PlayerStatistics.java","Game/AchievementGoal.java","Game/RaceTelemetry.java","Game/TrackHistoryKey.java")]
    subprocess.run(["javac","-d",str(t),*sources,"tests/PlayerStatisticsTest.java"],check=True)
    subprocess.run(["java","-cp",str(t),"PlayerStatisticsTest"],check=True)
