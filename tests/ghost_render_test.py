#!/usr/bin/env python3
"""Check that the legacy renderer no longer replaces live pose, crash or sprite flags."""
import pathlib
import re
root=pathlib.Path("app/src/main/java/org/happysanta/gd")
p=(root/"Game/Physics.java").read_text()
assert "final SimpleMenuElement m_aaan[];" in p
ghost=p.split("public void drawReplayGhost(GameView j, int[]",1)[1]
assert "drawBike(j,ghostState,false,false);" in ghost
assert not re.search(r"\bm_(aaan|IZ|UZ)\b",ghost)
assert "drawBike(j,m_aaan,frameCrash,frameBikeSprite);" in p
helpers=p.split("private void _aiIV(GameView view,",1)[1].split("public void _ifiV(GameView j)",1)[0]
assert not re.search(r"\bm_(aaan|IZ|UZ)\b",helpers)
assert "leftWheelParams" not in p
view=(root/"Game/GameView.java").read_text()
assert "replay.samplePoseAt(elapsed,ghostPose)" in view
assert "physEngine.drawReplayGhost(this,frame.x,frame.y,frame.angle);" in view
store=(root/"Storage/ReplayStore.java").read_text()
assert "return saved;" in store
assert "slot == Slot.BEST && saved.outcome" not in store
attempt=store.split("private static void saveAttempt(",1)[1].split("public static synchronized void importReplay",1)[0]
assert attempt.index("write(file(dir,id, Slot.LAST), saved);")<attempt.index("ReplayBest.improves(saved,best)")
assert "write(file(dir,id, Slot.BEST), saved)" in attempt
assert "outcome == ReplayCodec.Outcome.FINISH" not in attempt
print("Ghost render isolation and best-slot source contracts PASS")
