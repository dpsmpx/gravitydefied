#!/usr/bin/env python3
"""Check integration contracts without an Android runtime; Java test covers ranking."""
import pathlib
import re
source=pathlib.Path("app/src/main/java/org/happysanta/gd/Menu/Menu.java").read_text()
finish=source.split("private void saveCompletedTrack() {",1)[1].split("\n\t}",1)[0]
assert not re.search(r"(?m)^\s*(System\.gc|Runtime\.getRuntime\(\)\.gc)\(",finish)
assert re.search(r"if\(currentScores\.saveHighScore\([^\n]+\)\)\{\s*long begin=System\.nanoTime\(\);\s*try\{levelsManager\.saveHighScores\(currentScores\);\}",finish)
assert finish.count("levelsManager.saveHighScores(currentScores)")==1
assert "saveAll();" in finish and "level.setUnlocked(" in finish
assert "setCurrentMenu(finishedMenu, false);" in finish
for label in ("score read","score write","progress write"):
    assert f'"{label}"' in source
print("Finish menu source contract PASS")
