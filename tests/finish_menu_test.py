#!/usr/bin/env python3
"""Check integration contracts without an Android runtime; Java test covers ranking."""
import pathlib
import re
source=pathlib.Path("app/src/main/java/org/happysanta/gd/Menu/Menu.java").read_text()
finish=source.split("private void saveCompletedTrack(String scoreName,int scoreLeague)",1)[1].split("private synchronized Level captureFinishProgress(",1)[0]
assert not re.search(r"(?m)^\s*(System\.gc|Runtime\.getRuntime\(\)\.gc)\(",finish)
assert "recordHighScore(" not in finish and "saveAll();" not in finish
confirm=source.split("private void requestFinishScore(",1)[1].split("private void saveCompletedTrack(",1)[0]
assert "confirmed!=finishConfirmAction" in confirm and "displayed.getPlace(league,time)>=3" in confirm
assert "displayed.getLevelId()!=manager.getCurrentId()" in confirm
assert confirm.index("finishConfirmAction=null;")<confirm.index("saveCompletedTrack(name,league);")
assert "recordHighScore(" not in confirm and "menuLoop.submit(" not in confirm
assert "requestFinishScore(gd,(ActionMenuElement)item);" in source
case=source.split("case 2: // Finished",1)[1].split("case 3: // Training finish",1)[0]
assert "finishReadInFlight=true;" in case and "finishConfirmAction=null;" in case
assert "getHighScores(" not in case and "finishedMenu.clear()" not in case
assert "saveCompletedTrack(" not in case and "recordHighScore(" not in case
show=source.split("public void showMenu(int k)",1)[1].split("public synchronized void draw(",1)[0]
assert show.index("gd.gameToMenu();")<show.index("if(k==2)beginClassicFinish(gd);")<show.index("while(true)")
begin=source.split("private void beginClassicFinish(",1)[1].split("private boolean currentFinishRead(",1)[0]
assert begin.index("gd.runOnUiThread(")<begin.index("finishedMenu.clear()")<begin.index("setCurrentMenuInternal(finishedMenu,false,true)")<begin.index("requestClassicFinishScores(")
read=source.split("private void requestClassicFinishScores(",1)[1].split("private void requestFinishScore(",1)[0]
assert read.index("menuLoop.submitRequired(")<read.index("manager.getHighScoresForPack(packId,group,index)")<read.index("gd.runOnUiThread(")
assert "expected!=manager.getCurrentLevel()" in read and "scores.getLevelId()!=packId" in read
assert "scores.getLevel()!=group" in read and "scores.getTrack()!=index" in read
assert "finish_read_failed" in read and "requestClassicFinishScores(gd,manager,expected,packId,group,index,league,time)" in read
assert read.index("if(scores==null")<read.index("currentScores=scores;")<read.index("finishConfirmAction=createAction(ActionMenuElement.OK);")
assert read.index("finishProgressInFlight=true;")<read.rindex("finishReadInFlight=false;")<read.index("saveCompletedTrack(null,league);")
assert "menuReads.submit(" not in read and "recordHighScore(" not in read
assert "level.setUnlocked(" in finish and finish.count("captureFinishProgress()")==1
assert finish.index("finishProgressInFlight=true;")<finish.index("level.setUnlocked(")<finish.index("setCurrentMenuInternal(finishedMenu,false,true);")<finish.index("captureFinishProgress()")<finish.index("gd.runOnUiThread(")
persist=source.split("private void persistClassicFinish(",1)[1].split("//public void _hvV()",1)[0]
assert persist.index("menuLoop.submitRequired(")<persist.index("manager.persistClassicFinish(expected,snapshot,displayed,scoreLeague,scoreName,scoreTime)")<persist.index("final HighScores result=saved")<persist.index("gd.runOnUiThread(")
assert "saveCompletedTrack(" not in persist and "recordHighScore(" not in persist
assert "if(result==null)" in persist and "finish_transaction_failed" in persist
assert "persistClassicFinish(gd,manager,expected,snapshot,displayed,scoreLeague,scoreName,scoreTime,playerName,unlockedLeague,resultItems)" in persist
assert persist.index("if(result==null)")<persist.index("currentScores=result;")<persist.index("finishProgressInFlight=false;")<persist.index("showAlert(")
assert persist.index("final HighScores result=saved")<persist.index("Settings.setName(playerName)")
assert "catch(RuntimeException e){logDebug(\"Finish name preference failed\");}" in persist
assert "finishPublication&&(finishReadInFlight||finishProgressInFlight)&&newMenu==finishedMenu" in source
assert "packSwitchInFlight||packRecoveryRequired||finishProgressInFlight||getGDActivity().isEditorTest()" in source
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
