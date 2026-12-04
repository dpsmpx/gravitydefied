from pathlib import Path
root=Path("app/src/main/java/org/happysanta/gd")
menu=(root/"Menu/Menu.java").read_text()
activity=(root/"GDActivity.java").read_text()
loop=menu.split("long nextTick=System.nanoTime();",1)[1].split('logDebug("[Menu.showMenu] out loop");',1)[0]
assert "Thread.sleep" not in loop and "new Object()" not in loop
assert loop.index("menuLoop.version()")<loop.index("if(!gd.isMenuShown()")<loop.index("if(gd.m_cZ)")<loop.index("menuLoop.take(!isPackSwitchInFlight())")
assert "pending.run();" in loop and "continue;" in loop
assert loop.index("pending.run();")<loop.index("if(isPackSwitchInFlight())")<loop.index("gd.physEngine._gotovZ()")
assert "if(menu!=null&&menu.isPackSwitchInFlight())return;" in activity
assert "nextTick=now+50_000_000L;" in loop
assert "menuLoop.clear();" in loop
# Procedural arcade start and restoration submissions were removed together.
# Retain the exact counts for the remaining ordinary, mandatory and read paths.
assert "editorRequest" not in menu and menu.count("menuLoop.submit(")==8 and menu.count("menuLoop.submitRequired(")==5 and menu.count("menuReads.submit(")==5
assert "return menuReads.submit(navigation,read);" in menu
assert "menuLoop.close();" in menu
valid=menu.split("private boolean validModeStart(",1)[1].split("private boolean validTrackStart(",1)[0]
assert "gd.menu==this&&!isPackSwitchInFlight()" in valid
for method in ("restartArcade","restartEditorTest"):
    restart=menu.split("private void "+method+"()",1)[1].split("\n\tprivate ",1)[0]
    assert "trackStartGeneration.incrementAndGet()" in restart
    assert restart.index("gd.runOnUiThread(")<restart.index("validModeStart(gd,loader,screen,generation)")<restart.index("gd.menuToGame()")
for marker in ("wasPaused = true;","wasDestroyed = true;","menuShown = true;","menuShown = false;"):
    assert "menu.wakeLoop();" in activity.split(marker)[-1][:300] or marker=="menuShown = false;"
assert "menuShown = false;\n\t\tif(menu!=null)menu.wakeLoop();" in activity
assert "m_cZ = false;\n\t\t\tif(menu!=null)menu.wakeLoop();" in activity
stats=menu.split("private boolean currentTrackStats(",1)[1].split("private void renderAchievements(",1)[0]
assert stats.index("menuReads.submit(generation,")<stats.index("gd.getTrackStatistics(")<stats.index("gd.runOnUiThread(")<stats.index("renderTrackStatistics(name,stats,legacy)")
assert stats.count("currentTrackStats(")==2
for guard in ("currentMenu==trackStatisticsMenu","trackStatsGeneration.get()==generation","getLevelLoader()==loader","getCurrentId()==packId","getSelectionRevision()==revision","getSelectedLevel()==group","getSelectedTrack()==track"):
    assert guard in stats
assert "currentMenu = newMenu;" in menu and "requestTrackStatistics(statsGeneration)" in menu
assert menu.index("currentMenu = newMenu;")<menu.index("requestTrackStatistics(statsGeneration)")
assert "getSelectedTrackStatistics()" not in menu and "getLegacySelectedTrackStatistics()" not in menu
assert "if(stats==null)" in stats and "e_level_damaged" in stats
assert "catch(RuntimeException e)" in stats and "if(legacy==null)" in stats
assert "menuReads.invalidate(generation);" in menu and "menuReads.close();" in menu
assert "final long statsGeneration=invalidateMenuReads();" in menu
read=activity.split("public PlayerStatistics.Snapshot getTrackStatistics(",1)[1].split("public PlayerStatistics.Snapshot getLegacyTrackStatistics(",1)[0]
assert "loader.readReplayTrack(group,track)" in read and "geometryKey(packId,group," in read
assert "menu." not in read and "levelsManager." not in read
scores=menu.split("private boolean currentHighScores(",1)[1].split("public synchronized void destroy()",1)[0]
assert scores.index("menuReads.submit(generation,")<scores.index("getHighScoresForPack(packId,group,track,multiplier)")<scores.index("gd.runOnUiThread(")<scores.index("browsingScores=result")
assert scores.count("currentHighScores(")==2
assert scores.index("multiplier=Settings.simulationMultiplier()")<scores.index("menuReads.submit(generation,")
assert "browsingScores.getSimulationMultiplier()" in scores
for guard in ("currentMenu==highScoreMenu","trackStatsGeneration.get()==generation","getLevelLoader()==loader","getCurrentId()==packId","getSelectionRevision()==revision","getSelectedLevel()==group","getSelectedTrack()==track"):
    assert guard in scores
render=scores.split("private void renderHighScoreMenu(",1)[1]
assert "browsingScores.getScores(league)" in render
assert "getHighScores" not in render and "menuLoop.submit(" not in render
assert "browsingScoreFailed?R.string.error:R.string.please_wait" in render
assert "renderHighScoreMenu(selectedLeague)" in scores
assert "else if(newMenu==highScoreMenu)requestHighScores(statsGeneration)" in menu
assert "if(newMenu!=highScoreMenu){browsingScores=null;" in menu
assert "currentScores" not in scores
summary=menu.split("private boolean currentSummary(",1)[1].split("private void renderStatistics(",1)[0]
assert "currentMenu==screen&&trackStatsGeneration.get()==generation" in summary
assert summary.count("currentSummary(")==2
assert summary.index("menuReads.submit(generation,")<summary.index("gd.getModeStatistics()")<summary.index("gd.runOnUiThread(")
assert summary.index("gd.getPlayerStatistics()")<summary.index("gd.runOnUiThread(")
assert "renderReadStatus(screen,R.string.error)" in summary
assert "createAction(ActionMenuElement.BACK)" in summary
assert "else if(isSummaryScreen(newMenu))requestSummary(newMenu,statsGeneration)" in menu
for method in ("renderStatistics","renderModeStatistics","renderAchievements"):
    block=menu.split("private void "+method+"(",1)[1].split("\n\tprivate ",1)[0]
    assert "getPlayerStatistics()" not in block and "getModeStatistics()" not in block
    assert "createAction(ActionMenuElement.BACK)" in block
teardown=activity.split("public void destroyApp(final boolean restart)",1)[1].split("/** Refresh only presentation",1)[0]
assert "destroyRequested.compareAndSet(false,true)" in teardown
assert "synchronized (gameView)" not in teardown and "menu.saveAll()" not in teardown
assert teardown.index("alive = false;")<teardown.index("menu.stopWorkers()")<teardown.index("new Thread(")<teardown.index("awaitGameThread(gameThread)")<teardown.index("destroyResources(saveProgress)")<teardown.index("menu.destroy()")<teardown.index("doRestartApp()")
cleanup=teardown.split("private void destroyResources(boolean saveProgress)",1)[1]
assert cleanup.index("oldMenu.awaitReadShutdown()")<cleanup.index("oldMenu.saveShutdownProgress(this,manager)")<cleanup.index("manager.closeDataSource()")
assert "shared==this&&!fullResetting" in cleanup
shutdown=menu.split("public void saveShutdownProgress(",1)[1].split("public synchronized void saveAll()",1)[0]
assert "getGDActivity()" not in shutdown and "getLevelsManager()" not in shutdown
assert "finishReadInFlight||finishProgressInFlight" in shutdown and "level!=manager.getCurrentLevel()" in shutdown
assert "manager.persistShutdownProgress(expected,snapshot)" in shutdown
assert "if(destroyRequested.get()||isFinishing()||isDestroyed())return;" in activity
assert "while (alive&&m_longI < 10)" in activity
print("Menu loop, asynchronous reads and shutdown contracts PASS")
