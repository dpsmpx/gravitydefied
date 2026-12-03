from pathlib import Path
root=Path("app/src/main/java/org/happysanta/gd")
menu=(root/"Menu/Menu.java").read_text()
activity=(root/"GDActivity.java").read_text()
loop=menu.split("long nextTick=System.nanoTime();",1)[1].split('logDebug("[Menu.showMenu] out loop");',1)[0]
assert "Thread.sleep" not in loop and "new Object()" not in loop
assert loop.index("menuLoop.version()")<loop.index("if(!gd.isMenuShown()")<loop.index("if(gd.m_cZ)")<loop.index("menuLoop.take()")
assert "pending.run();" in loop and "continue;" in loop
assert "nextTick=now+50_000_000L;" in loop
assert "menuLoop.clear();" in loop
assert "editorRequest" not in menu and menu.count("menuLoop.submit(")==11
assert "menuLoop.close();" in menu
for marker in ("wasPaused = true;","wasDestroyed = true;","menuShown = true;","menuShown = false;"):
    assert "menu.wakeLoop();" in activity.split(marker)[-1][:300] or marker=="menuShown = false;"
assert "menuShown = false;\n\t\tif(menu!=null)menu.wakeLoop();" in activity
assert "m_cZ = false;\n\t\t\tif(menu!=null)menu.wakeLoop();" in activity
stats=menu.split("private boolean currentTrackStats(",1)[1].split("private void refreshAchievements()",1)[0]
assert stats.index("menuLoop.submit(")<stats.index("gd.getTrackStatistics(")<stats.index("gd.runOnUiThread(")<stats.index("renderTrackStatistics(name,stats,legacy)")
assert stats.count("currentTrackStats(")==2
for guard in ("currentMenu==trackStatisticsMenu","trackStatsGeneration.get()==generation","getLevelLoader()==loader","getCurrentId()==packId","getSelectionRevision()==revision","getSelectedLevel()==group","getSelectedTrack()==track"):
    assert guard in stats
assert "currentMenu = newMenu;" in menu and "requestTrackStatistics(statsGeneration)" in menu
assert menu.index("currentMenu = newMenu;")<menu.index("requestTrackStatistics(statsGeneration)")
assert "getSelectedTrackStatistics()" not in menu and "getLegacySelectedTrackStatistics()" not in menu
assert "if(stats==null)" in stats and "e_level_damaged" in stats
read=activity.split("public PlayerStatistics.Snapshot getTrackStatistics(",1)[1].split("public PlayerStatistics.Snapshot getLegacyTrackStatistics(",1)[0]
assert "loader.readReplayTrack(group,track)" in read and "geometryKey(packId,group," in read
assert "menu." not in read and "levelsManager." not in read
print("Menu loop and asynchronous track statistics integration contracts PASS")
