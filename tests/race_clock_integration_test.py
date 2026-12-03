#!/usr/bin/env python3
"""Verify the runtime uses a single monotonic time domain for attempts and splits."""
import pathlib
import re
p=pathlib.Path("app/src/main/java/org/happysanta/gd/GDActivity.java").read_text()
assert not re.search(r"\b(startedTime|finishedTime|pausedTime|pausedTimeStarted|frozenRaceElapsed|stepWallTime|freezeRaceClock)\b",p)
assert "public static long speedrunNow() { return android.os.SystemClock.elapsedRealtime(); }" in p
assert "long stepTime=speedrunNow();" in p
assert "raceClock.startIfIdle(stepTime)" in p
assert "if(k==1||k==2||k==5)raceClock.freeze(stepTime);" in p
assert p.index("if(k==1||k==2||k==5)raceClock.freeze(stepTime);")<p.index("replayRecorder.record(physEngine, getRaceElapsedMillis());")
assert "long crossing=stepTime;" in p
assert p.index("stepSession.beginPhysicsStep()")<p.index("int k = physEngine._dovI();")
assert p.index("long crossing=stepTime;")<p.index("stepSession.completePhysicsStep(k,countCrash,crossing)")<p.index("endStatisticsAttempt(PlayerStatistics.Outcome.FINISH);",p.index("stepSession.completePhysicsStep"))
assert "stepSession!=speedrun" in p
assert "showSpeedrunResult(stepSession)" in p
assert "session.finishTrack(crossing)" not in p
assert "raceClock.pause(speedrunNow());" in p and "raceClock.resume(speedrunNow());" in p
assert "raceClock.restartAt(speedrunNow(),menuShown);" in p
assert "raceClock.unfreeze();" in p
assert "return raceClock.elapsed(speedrunNow());" in p
assert p.count("raceClock.reset(menuShown);")==2
print("Race clock integration contract PASS")
