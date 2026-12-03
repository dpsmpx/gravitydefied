#!/usr/bin/env python3
"""Check integration contracts without an Android runtime; Java test covers ranking."""
import pathlib
import re
source=pathlib.Path("app/src/main/java/org/happysanta/gd/Menu/Menu.java").read_text()
finish=source.split("private void saveCompletedTrack() {",1)[1].split("\n\t}",1)[0]
assert not re.search(r"(?m)^\s*(System\.gc|Runtime\.getRuntime\(\)\.gc)\(",finish)
assert "recordHighScore(" not in finish
confirm=source.split("private void requestFinishScore(",1)[1].split("private void saveCompletedTrack(",1)[0]
assert confirm.count("manager.recordHighScore(")==1
assert "confirmed!=finishConfirmAction" in confirm and "displayed.getPlace(league,time)>=3" in confirm
assert "displayed.getLevelId()!=manager.getCurrentId()" in confirm
assert confirm.index("scoreSaveInFlight=true")<confirm.index("menuLoop.submit(")<confirm.index("manager.recordHighScore(displayed,league,name,time)")<confirm.index("final HighScores result=saved")
assert confirm.index("if(result==null)")<confirm.index("finishConfirmAction=null;")<confirm.index("currentScores=result;")<confirm.index("saveCompletedTrack();")
assert "score_save_failed" in confirm and "currentScores!=displayed" in confirm
assert "requestFinishScore(gd,(ActionMenuElement)item);" in source
case=source.split("case 2: // Finished",1)[1].split("case 3: // Training finish",1)[0]
assert "finishConfirmAction=null;" in case and "finishConfirmAction=createAction(ActionMenuElement.OK);" in case
assert "else {\n\t\t\t\t\tsaveCompletedTrack();" in case
assert "recordHighScore(" not in case
assert "saveAll();" not in finish and "level.setUnlocked(" in finish
assert finish.count("captureFinishProgress()")==1
assert finish.index("finishProgressInFlight=true;")<finish.index("setCurrentMenuInternal(finishedMenu,false,true);")<finish.index("captureFinishProgress()")<finish.index("gd.runOnUiThread(")
persist=source.split("private void persistFinishProgress(",1)[1].split("//public void _hvV()",1)[0]
assert persist.index("menuLoop.submit(")<persist.index("manager.persistFinishProgress(expected,snapshot)")<persist.index("final boolean saved=success")<persist.index("gd.runOnUiThread(")
assert "saveCompletedTrack(" not in persist and "recordHighScore(" not in persist
assert "if(!saved)" in persist and "finish_progress_failed" in persist
assert "persistFinishProgress(gd,manager,expected,snapshot,playerName,unlockedLeague)" in persist
assert persist.index("if(!saved)")<persist.index("finishProgressInFlight=false;")<persist.index("showAlert(")
assert "finishPublication&&finishProgressInFlight&&newMenu==finishedMenu" in source
for label in ("score read","score write","progress write"):
    assert f'"{label}"' in source
for label in ("reset prepare","pack prepare","reset publish","pack publish","language publish","palette publish"):
    assert f'"{label}"' in source
view=pathlib.Path("app/src/main/java/org/happysanta/gd/Game/GameView.java").read_text()
assert "previousMenuFrame==menuFrame" in view
assert "activity.inited&&!activity.m_cZ&&hasWindowFocus()" in view
assert "menu frame gap ms=" in view and "menu draw ms=" in view
# A different operation must not consume another stage's rate-limit slot.
for call in (
    'reportFinishStage(arcadeRestoreProbe,"arcade restore"',
    'reportFinishStage(editorRestoreProbe,"editor restore"',
    'reportFinishStage(reset?resetPrepareProbe:packPrepareProbe,',
    'reportFinishStage(reset?resetPublishProbe:packPublishProbe,',
    'reportFinishStage(languageChanged?languagePublishProbe:palettePublishProbe,',
    'k>=0&&k<menuProbes.length&&menuProbes[k].shouldReport(',
):
    assert call in source
probes=source.split('[] menuProbes={',1)[1].split('};',1)[0]
assert probes.count('new org.happysanta.gd.Game.SlowFrameProbe(')==5
activity=pathlib.Path("app/src/main/java/org/happysanta/gd/GDActivity.java").read_text()
assert 'outcome==PlayerStatistics.Outcome.FINISH?finishOutcomeProbe:' in activity
assert 'outcome==PlayerStatistics.Outcome.CRASH?crashOutcomeProbe:abandonOutcomeProbe;' in activity
print("Finish menu and live transition diagnostics source contract PASS")
