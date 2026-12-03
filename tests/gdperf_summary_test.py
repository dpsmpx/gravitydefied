#!/usr/bin/env python3
from pathlib import Path
import sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
from gdperf_summary import summarize

samples=[
    "12-03 22:20:00.001 123 456 W GDPerf : game draw ms=40",
    "W/GDPerf( 123): game draw ms=90",
    "W/GDPerf( 123): menu draw ms=32",
    "GDPerf: outcome FINISH ms=60 replay ms=15 statistics ms=45",
    "GDPerf: menu prepare type=2 ms=100",
    "12-03 22:20:00.002 123 456 W GDPerf : menu prepare type=4 ms=75",
    "GDPerf: menu prepare type=5 ms=999",
    "12-03 22:20:00.003 123 456 W Other : GDPerf: game draw ms=999",
    "Other: W/GDPerf(123): game draw ms=999",
    "GDPerf: reset publish ms=50",
    "GDPerf: score clear ms=37",
    "GDPerf: game draw ms=40 user=private",
    "GDPerf: unexpected private text",
    "Other: game draw ms=999",
    "GDPerf: game draw ms=-1",
]
result=summarize(samples)
assert result=={
    "game draw":(2,65.0,90),"menu draw":(1,32.0,32),
    "outcome FINISH":(1,60.0,60),"outcome FINISH replay":(1,15.0,15),
    "outcome FINISH statistics":(1,45.0,45),
    "menu prepare type=2":(1,100.0,100),"menu prepare type=4":(1,75.0,75),
    "reset publish":(1,50.0,50),"score clear":(1,37.0,37),
}
assert summarize([])=={}
assert summarize(["GDPerf: game draw ms=12 replay ms=1 statistics ms=11"])=={}
assert summarize(("W/GDPerf(123): physics step ms=40" for _ in range(10000)))=={"physics step":(10000,40.0,40)}
print("GDPerf summary parser PASS")
