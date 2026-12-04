#!/usr/bin/env python3
"""Compile the real legacy loader against minimal UI stubs and check failure atomicity."""
from pathlib import Path
import tempfile, subprocess, sys
root=Path("app/src/main/java/org/happysanta/gd")
with tempfile.TemporaryDirectory() as tmp:
    t=Path(tmp)
    stubs={
        "android/content/Context":'package android.content; public abstract class Context {public static final int MODE_PRIVATE=0; public abstract SharedPreferences getSharedPreferences(String name,int mode);}',
        "android/content/SharedPreferences":'package android.content; public interface SharedPreferences {long getLong(String key,long fallback); String getString(String key,String fallback); Editor edit(); interface Editor {Editor putLong(String key,long value); Editor putString(String key,String value); void apply();}}',
        "GDActivity":'package org.happysanta.gd; public class GDActivity { public static GDActivity shared; public Assets getAssets(){return new Assets();} public static class Assets {public java.io.InputStream open(String s)throws java.io.IOException{throw new java.io.IOException();}}}',
        "Helpers":'package org.happysanta.gd; public class Helpers {public static org.happysanta.gd.Levels.Loader getLevelLoader(){return null;} public static void logDebug(String s){}}',
        "Game/GameView":'package org.happysanta.gd.Game; public class GameView {public void setColor(int a,int b,int c){} public void _aIIIV(int a,int b,int c,int d){} public void _aIIIV(int a,int b,int c,int d,int e){} public void drawStartFlag(int a,int b){} public void drawFinishFlag(int a,int b){} public void drawFender(float a,float b,int c){} public void drawEngine(float a,float b,int c){} public void drawLine(int a,int b,int c,int d){} public void drawWheel(float a,float b,int c){} public void drawLineWheel(float a,float b,int c){} public void drawBikerPart(int a,int b,int c,int d,int e,int f){} public void drawHelmet(float a,float b,int c){} public void drawSteering(int a,int b){} public void _tryvV(){} public void translateCanvas(float a,float b){} public void restoreCanvas(int a){} public void _ifIIIV(int a,int b,int c,int d){} public int saveCanvas(){return 0;} public boolean isMenuShown(){return false;} public boolean isTrackShadowsEnabled(){return true;}}',
        "Menu/SimpleMenuElement":'package org.happysanta.gd.Menu; public class SimpleMenuElement {public int x,y,m_bI,m_eI,m_dI,m_gotoI,m_nullI,m_longI,m_fI; public void init(){x=y=m_bI=m_eI=m_dI=m_gotoI=m_nullI=m_longI=m_fI=0;}}',
    }
    sources=[]
    for name,src in stubs.items():
        p=t/(name+".java");p.parent.mkdir(parents=True,exist_ok=True);p.write_text(src);sources.append(str(p))
    sources += [str(root/"Levels"/(name+".java")) for name in ("Loader","Level","Reader","LevelHeader","MrgValidator","InvalidTrackException","PerspectiveProjection","LevelPackEditor","EditorPackQueries")]
    sources.append(str(root/"Storage/ReplayIdentity.java"))
    sources.append(str(root/"Storage/Replay.java"))
    sources.append(str(root/"Menu/Views/HelmetSelection.java"))
    sources += [str(root/"Game"/(name+".java")) for name in ("Physics","FPMath","k","RaceTelemetry")]
    sources.append(str(root/"Storage/SpeedrunRecords.java"))
    sources += [str(root/"Game"/(name+".java")) for name in ("SpeedrunSession","SpeedrunPrefetch")]
    subprocess.run(["javac","-d",str(t),*sources,"tests/TrackLoadTest.java","tests/SpeedrunPrefetchTest.java","tests/SpeedrunRecordsTest.java","tests/HelmetSelectionTest.java","tests/EditorMrgWriteTest.java","tests/MrgArchiveLoadTest.java"],check=True)
    if len(sys.argv)==3 and sys.argv[1]=="--archive-apk":
        subprocess.run(["java","-Xmx768m","-cp",str(t),"MrgArchiveLoadTest",sys.argv[2]],check=True,timeout=600)
        sys.exit(0)
    subprocess.run(["java","-cp",str(t),"TrackLoadTest"],check=True,timeout=45)
    subprocess.run(["java","-cp",str(t),"EditorMrgWriteTest"],check=True,timeout=30)
    subprocess.run(["java","-cp",str(t),"HelmetSelectionTest"],check=True,timeout=10)
    subprocess.run(["java","-cp",str(t),"SpeedrunPrefetchTest"],check=True)
    subprocess.run(["java","-cp",str(t),"SpeedrunRecordsTest"],check=True)
menu=(root/"Menu/Menu.java").read_text()
assert "requestTrackStart(item==trainingStart,false);" in menu
assert "requestTrackStart(false,true);" in menu
request=menu.split("private void requestTrackStart(",1)[1].split("private void showDamagedTrack(",1)[0]
assert request.index("menuLoop.submit(")<request.index("loader.prepareSelection(")
assert request.index("if(!loader.commitSelection(prepared))return;")<request.index("gd.menuToGame();")
assert request.count("validTrackStart(")==3
assert "gd.runOnUiThread(" in request
assert "trackStartGeneration.incrementAndGet();" in menu
assert "public void back() {\n\t\tif(isPackSwitchInFlight())return;\n\t\tcancelTrackStart();" in menu
assert "public void handleAction(MenuElement item) {\n\t\tif(isPackSwitchInFlight())return;\n\t\tcancelTrackStart();" in menu
activity=(root/"GDActivity.java").read_text()
assert "menu.cancelTrackStart();menu.wakeLoop();" in activity
identity=activity.split("private ReplayIdentity currentReplayIdentity()",1)[1].split("private void loadBestReplay()",1)[0]
assert "hashGeometry(" not in identity
assert "track.getReplayGeometry()" in identity
assert "trackCatalogStore.markPlayedKey(statisticsTrackKey)" in activity
assert "new TrackCatalogStore(this).markPlayed(" not in activity
loader=(root/"Levels/Loader.java").read_text()
prepare=loader.split("private static PreparedTrack prepare(",1)[1].split("private void publish(",1)[0]
assert "ReplayIdentity.hashGeometry(" in prepare
assert "l1.setPreparedReplayGeometry(prepared.replayGeometry)" in loader
for method,end in (("private void chooseArcade(","public void requestEditorTest("),
                   ("public void requestEditorTest(","private void restartEditorTest(")):
    block=menu.split(method,1)[1].split(end,1)[0]
    assert "gd.runOnUiThread(" in block
    assert "loader.load(temp)" not in block
    if "chooseArcade" in method:
        assert "loader.prepareSelection(group,track)" in block
        assert "loader.commitSelection(prepared)" in block
    else:
        assert "loader.prepareTemporary(temp)" in block
        assert block.index("loader.commitTemporary(prepared)")<block.index("Original=original;")
assert "private boolean validModeStart(" in menu
assert "public Selection prepareTemporary(Level candidate)" in loader
speedrun=menu.split("private boolean validSpeedrunStart(",1)[1].split("private int speedrunCategory(",1)[0]
assert "gd.getSpeedrun()==previous" in speedrun
assert speedrun.count("menuLoop.submit(")==2
assert "loader.getSelectionRevision()" in speedrun
start=speedrun.split("private void startSpeedrunRoute(",1)[1]
assert start.index("SpeedrunRecords.categoryKey(")<start.index("loader.prepareSelection(")
assert start.index("loader.prepareSelection(")<start.index("gd.runOnUiThread(")
assert start.count("loader.getSelectionRevision()!=revision")==2
assert start.index("!loader.commitSelection(prepared)")<start.index("gd.startSpeedrun(session);")
assert "gd.leaveSpeedrun()" not in start and "setCurrentMenu(" not in start
assert "loader._doIII(" not in start
assert "public synchronized long getSelectionRevision()" in loader
assert "private final AssetSource assets;" in loader and "return assets.open(s);" in loader
assert "new Loader(file,assets)" in loader and "GDActivity" not in loader
assert "getApplicationContext().getAssets()::open" in activity
manager=(root/"Storage/LevelsManager.java").read_text()
assert "new Loader(file,storageContext.getAssets()::open)" in manager
assert "restoreTemporary(editorOriginal)" in menu
assert "load(editorOriginal)" not in menu
# Procedural track generation was removed; manual editor tests retain temporary geometry.
editor=(root/"Menu/MapEditorController.java").read_text()
editor_view=(root/"Menu/MapEditorView.java").read_text()
geometry=(root/"Levels/EditorGeometry.java").read_text()
for token in ("arcadeRandomStart","chooseRandomArcade","startRandomArcade","restoreRandomArcade","arcadeOriginal","arcadeRestoreFailed","arcadeSeed","arcadeDifficulty","arcadeRestoreProbe"):
    assert token not in menu
assert "generateTrack(" not in editor and "editor_generate" not in editor
assert "generate(long seed" not in editor_view+geometry
assert "normalizeDifficulty(" not in geometry
assert "new java.util.Random()" not in menu
assert "if(item==arcadeStart){chooseArcade();return;}" in menu
assert "public void requestEditorTest(" in menu
for language in ("values","values-ru"):
    strings=(Path("app/src/main/res")/language/"strings.xml").read_text()
    for name in ("editor_generate","editor_seed","editor_generate_confirm","arcade_random","arcade_seed","arcade_seed_input","arcade_shuffle_seed","arcade_difficulty","arcade_seed_invalid","arcade_difficulties"):
        assert 'name="'+name+'"' not in strings
    assert 'name="catalog_random"' in strings
restore=loader.split("public synchronized boolean restoreTemporary(",1)[1].split("private void addImpossibleBoundaryPlatforms(",1)[0]
assert "point.temporaryRevision!=selectionRevision" in restore and "publish(point.original)" in restore
assert "prepare(" not in restore and "readTrackAt(" not in restore
assert "speedrunPrefetch.schedule(levelLoader,speedrun);" in activity
assert "speedrunPrefetch.close();" in activity
assert "speedrunPrefetch.beginTransition(transitionLoader,session,transitionIndex)" in activity
assert "speedrunPrefetch.poll(transitionLoader,transitioning," in activity
assert "loadNextSpeedrunTrack(" not in activity
transition=activity.split("if(transitioning!=null){",1)[1].split("long nowPhysicsNanos",1)[0]
assert "physicsAccumulatorNanos=0L" in transition and "continue;" in transition
assert "speedrun!=transitioning" in transition and "!menuShown&&!m_cZ&&alive" in transition
assert "prepareSelection(" not in transition
prefetch=(root/"Game/SpeedrunPrefetch.java").read_text()
assert prefetch.index("if(!p.task.isDone())return null;")<prefetch.index("p.task.get()")
view=(root/"Game/GameView.java").read_text()
assert "drawTimer && gd.isSpeedrunTransitionPending()" in view
assert "speedrun_loading_next" in view and "speedrun_loading_next" in menu
assert "transitionIndex=session.pendingTrackIndex();" in activity
assert "session!=null&&session.pendingTrackIndex()>=0" in activity
assert transition.index("transitioning.pendingTrackIndex()!=transitionIndex")<transition.index("transitionLoader.commitSelection(next)")<transition.index("restart(true)")<transition.index("transitioning.markTrackReady(transitionIndex)")
assert "stepOutcome!=SpeedrunSession.StepOutcome.CROSSING && m_byteJ" in activity
assert "speedrunTransition" not in activity
print("Track load and prepared identity contracts PASS")
