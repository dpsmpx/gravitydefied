#!/usr/bin/env python3
"""Source contract for paired pose/metadata publication and UI-only consumption."""
import pathlib
import re
root=pathlib.Path("app/src/main/java/org/happysanta/gd/Game")
p=(root/"Physics.java").read_text()
publish=p.split("public synchronized void _charvV()",1)[1].split("private void publishRenderMetadata()",1)[0]
assert "synchronized (m_Hak)" in publish and "publishRenderMetadata();" in publish
reset=p.split("public synchronized void _doZV(",1)[1].split("public synchronized void _aZV(",1)[0]
assert "synchronized(m_Hak)" in reset and "publishRenderMetadata();" in reset
read=p.split("public void _voidvV()",1)[1].split("private void _aiIV(",1)[0]
assert "synchronized (m_Hak)" in read
for field in ("Crash","Lean","League","Radius","Track"):
    assert f"frame{field}=published{field};" in read
draw=p.split("private void _aiIV(GameView view,",1)[1]
assert not re.search(r"\bm_(IZ|TI|UZ|elseZ|hI)\b",draw)
assert "m_Hak[" not in draw
v=(root/"GameView.java").read_text()
assert "long time = Math.max(0,ghostElapsed) / 10;" in v
assert "frameKeyboardOffset=viewport.toWorld(gd.getButtonsLayoutHeight()/2);" in v
assert "canvas.drawText(hudTimer.buffer(),hudTimer.start(),hudTimer.length()" in v
print("Render snapshot source contract PASS")
