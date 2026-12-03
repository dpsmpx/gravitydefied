#!/usr/bin/env python3
"""Compile the real legacy loader against minimal UI stubs and check failure atomicity."""
from pathlib import Path
import tempfile, subprocess
root=Path("app/src/main/java/org/happysanta/gd")
with tempfile.TemporaryDirectory() as tmp:
    t=Path(tmp)
    stubs={
        "GDActivity":'package org.happysanta.gd; public class GDActivity { public static GDActivity shared; public Assets getAssets(){return new Assets();} public static class Assets {public java.io.InputStream open(String s)throws java.io.IOException{throw new java.io.IOException();}}}',
        "Helpers":'package org.happysanta.gd; public class Helpers {public static org.happysanta.gd.Levels.Loader getLevelLoader(){return null;} public static void logDebug(String s){}}',
        "Game/GameView":'package org.happysanta.gd.Game; public class GameView {public void setColor(int a,int b,int c){} public void _aIIIV(int a,int b,int c,int d){} public void drawStartFlag(int a,int b){} public void drawFinishFlag(int a,int b){}}',
        "Game/Physics":'package org.happysanta.gd.Game; public class Physics {public static int[] m_foraI={0x1c000,0x10000,32768}; public static int _doIII(int x,int y){int a=Math.abs(x),b=Math.abs(y);return (int)(64448L*Math.max(a,b)>>16)+(int)(28224L*Math.min(a,b)>>16);}}',
        "Menu/SimpleMenuElement":'package org.happysanta.gd.Menu; public class SimpleMenuElement {public int x,y,m_eI,m_dI;}',
    }
    sources=[]
    for name,src in stubs.items():
        p=t/(name+".java");p.parent.mkdir(parents=True,exist_ok=True);p.write_text(src);sources.append(str(p))
    sources += [str(root/"Levels"/(name+".java")) for name in ("Loader","Level","Reader","LevelHeader","MrgValidator","InvalidTrackException","PerspectiveProjection")]
    subprocess.run(["javac","-d",str(t),*sources,"tests/TrackLoadTest.java"],check=True)
    subprocess.run(["java","-cp",str(t),"TrackLoadTest"],check=True)
menu=(root/"Menu/Menu.java").read_text()
assert menu.count("if(!startTrack(levelSelector.getSelectedOption(), trackSelector.getSelectedOption()))return;")==2
assert "protected boolean startTrack(" in menu
print("Track load menu contract PASS")
