#!/usr/bin/env python3
"""Source contract for track identity handoff; not a device concurrency stress test."""
from pathlib import Path
r=Path("app/src/main/java/org/happysanta/gd")
p=(r/"Game/Physics.java").read_text()
reset=p.split("public synchronized void _doZV(",1)[1].split("public synchronized void _aZV",1)[0]
assert reset.index("synchronized(m_lf)")<reset.index("synchronized(m_Hak)")<reset.index("simulationTrack=m_lf.levels;")
assert "publishedTrack=simulationTrack;" in p
assert "frameTrack=publishedTrack;" in p
step=p.split("public synchronized int _dovI()",1)[1].split("private int stepCurrentTrack()",1)[0]
assert "synchronized(m_lf)" in step and "if(simulationTrack!=m_lf.levels)return 4;" in step
draw=p.split("public void _ifiV(GameView j)",1)[1]
assert "m_lf.levels" not in draw and "getLevelLoader()" not in draw
assert "frameTrack._aiIV(j,eyeX>>1,eyeY>>1);" in draw
assert "frameTrack._aiV(j);" in draw
assert "frameTrack.drawPerspectiveShadow(" in draw
assert "frameTrack._doII((frameCrash?m_aaan[0].x:j)>>1)" in p
assert "frameTrack._ifIIV(j,i1)" in p
v=(r/"Game/GameView.java").read_text()
assert "binding.track==physEngine.renderTrack()" in v
a=(r/"GDActivity.java").read_text()
assert "levelLoader.levels==ghostTrack" in a
assert "view.setGhosts(ghosts,ghostTrack);" in a
l=(r/"Levels/Loader.java").read_text()
assert "public volatile Level levels;" in l
assert "public void load(Level l1)" in l
assert "synchronized(this){publish(prepared);}" in l
select=l.split("public Selection prepareSelection(",1)[1].split("public synchronized boolean commitSelection(",1)[0]
assert select.index("synchronized(selectionLock)")<select.index("readTrackAt(group,track)")<select.index("prepare(candidate)")
commit=l.split("public synchronized boolean commitSelection(",1)[1].split("private void addImpossibleBoundaryPlatforms",1)[0]
assert "selection.revision!=selectionRevision" in commit
assert "publish(selection.prepared)" in commit
assert "readTrackAt(" not in commit and "selectionLock" not in commit
assert "private static PreparedTrack prepare(" in l
assert "private void publish(PreparedTrack prepared)" in l
print("Track frame consistency contract PASS")
