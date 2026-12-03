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
assert "editorRequest" not in menu and menu.count("menuLoop.submit(")==10
assert "menuLoop.close();" in menu
for marker in ("wasPaused = true;","wasDestroyed = true;","menuShown = true;","menuShown = false;"):
    assert "menu.wakeLoop();" in activity.split(marker)[-1][:300] or marker=="menuShown = false;"
assert "menuShown = false;\n\t\tif(menu!=null)menu.wakeLoop();" in activity
assert "m_cZ = false;\n\t\t\tif(menu!=null)menu.wakeLoop();" in activity
print("Menu loop integration contract PASS")
