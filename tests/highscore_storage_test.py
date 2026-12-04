#!/usr/bin/env python3
"""Source contract plus SQLite model of lazy first-write and legacy rows."""
import pathlib
import sqlite3

root=pathlib.Path("app/src/main/java/org/happysanta/gd/Storage")
source=(root/"LevelsDataSource.java").read_text()
read=source.split("public synchronized HighScores getHighScores(",1)[1].split("public synchronized HighScores recordHighScore(",1)[0]
assert "try(Cursor cursor=db.query(" in read
assert "cursor.moveToFirst()" in read
assert "db.insert" not in read and "db.update" not in read
assert "createEmptyHighScore" not in source
write=source.split("public synchronized HighScores recordHighScore(",1)[1].split("public synchronized void clearHighScores(",1)[0]
assert "HighScores scores=getHighScores(packId,group,track,multiplier);" in write
assert "if(!scores.saveHighScore(league,name,time))return scores;" in write
assert "if(scores.getId()==0)" in write
assert write.count("db.insertOrThrow(")==1 and write.count("db.update(")==1
assert "updated!=1" in write
schema=(root/"LevelsSQLiteOpenHelper.java").read_text()
assert "DATABASE_VERSION = 4" in schema
assert "CREATE INDEX level_id_level_track_index" in schema

# The ranking algorithm is covered by HighScoresTest; this model exercises
# the SQL storage contract and an existing empty row without Android bindings.
db=sqlite3.connect(":memory:")
columns=[(f"l{l}_p{p}_time",f"l{l}_p{p}_name") for l in range(4) for p in range(3)]
defs=", ".join(f"{t} INTEGER NOT NULL, {n} TEXT" for t,n in columns)
db.execute(f"CREATE TABLE highscores(_id INTEGER PRIMARY KEY AUTOINCREMENT,level_id INTEGER NOT NULL,level INTEGER NOT NULL,track INTEGER NOT NULL,{defs})")
db.execute("CREATE INDEX level_id_level_track_index ON highscores(level_id,level,track)")
def read_row(key):
    return db.execute("SELECT * FROM highscores WHERE level_id=? AND level=? AND track=?",key).fetchone()
def count():
    return db.execute("SELECT count(*) FROM highscores").fetchone()[0]
def store(key,league,time,name):
    old=read_row(key)
    vals=list(old[4:]) if old else [v for _ in columns for v in (0,None)]
    offset=league*6
    scores=[tuple(vals[p:p+2]) for p in range(offset,offset+6,2)]
    rank=next((i for i,(t,n) in enumerate(scores) if t==0 or t>time),3)
    if rank==3:return
    scores.insert(rank,(time,name))
    vals[offset:offset+6]=[v for pair in scores[:3] for v in pair]
    names=[v for pair in columns for v in pair]
    if old:
        db.execute("UPDATE highscores SET "+",".join(n+"=?" for n in names)+" WHERE _id=?",vals+[old[0]])
    else:
        db.execute("INSERT INTO highscores(level_id,level,track,"+",".join(names)+") VALUES ("+",".join("?" for _ in range(27))+")",list(key)+vals)
key=(2,0,9)
for i in range(50): assert read_row((2,0,i)) is None
assert count()==0
store(key,0,300,"AAA")
first=read_row(key)
assert count()==1 and first[4:6]==(300,"AAA")
store(key,1,700,"BBB")
store(key,0,100,"CCC")
store(key,0,200,"DDD")
before=db.total_changes
store(key,0,400,"EEE")
assert db.total_changes==before and count()==1
row=read_row(key)
assert row[0]==first[0] and row[4:10]==(100,"CCC",200,"DDD",300,"AAA") and row[10:12]==(700,"BBB")
legacy=(3,1,2)
db.execute("INSERT INTO highscores(level_id,level,track,"+",".join(v for pair in columns for v in pair)+") VALUES ("+",".join("?" for _ in range(27))+")",list(legacy)+[v for _ in columns for v in (0,"0")])
legacy_id=read_row(legacy)[0]
store(legacy,2,123,"OLD")
assert count()==2 and read_row(legacy)[0]==legacy_id and read_row(legacy)[16:18]==(123,"OLD")
assert read_row(key)==row
manager=(root/"LevelsManager.java").read_text()
captured=manager.split("public HighScores getHighScoresForPack(",1)[1].split("public HighScores recordHighScore(",1)[0]
assert "dataSource.getHighScores(packId,level,track)" in captured
assert "currentLevel" not in captured
scoped=manager.split("public synchronized void clearHighScoresForPack(",1)[1].split("public void clearAllHighScores(",1)[0]
assert "packId<=0" in scoped and "currentLevel.getId()!=packId" in scoped
assert "dataSource.clearHighScores(packId)" in scoped
assert "clearHighScores(0)" not in scoped
menu=(root.parent/"Menu/Menu.java").read_text()
clear=menu.split("private void requestClearHighScores(",1)[1].split("private void resetAll(",1)[0]
assert clear.index("scoreClearInFlight=true")<clear.index("menuLoop.submitRequired(")<clear.index("manager.clearHighScoresForPack(packId)")<clear.index("final boolean cleared=success")
assert "menuReads.submit(" not in clear and "packId<=0" in clear
assert "currentMenu!=eraseScreen||isPackSwitchInFlight()" in clear
assert "currentMenu==confirmed" in clear and "gd.levelsManager==manager" in clear
assert clear.index("final boolean cleared=success")<clear.index("gd.runOnUiThread(",clear.index("final boolean cleared=success"))<clear.index("scoreClearInFlight=false")
assert "if(cleared)" in clear and "setCurrentMenu(target,false)" in clear
assert "scoreClearInFlight||finishReadInFlight||finishProgressInFlight||rebuildingPresentation" in menu
# The scoped delete is idempotent and preserves the other pack's entire row.
db.execute("DELETE FROM highscores WHERE level_id=?", (key[0],))
assert count()==1 and read_row(key) is None and read_row(legacy)[0]==legacy_id
db.execute("DELETE FROM highscores WHERE level_id=?", (key[0],))
assert count()==1 and read_row(legacy)[16:18]==(123,"OLD")
# Exercise v3 -> v4 migration on the populated legacy table, preserving old 2x scores.
assert 'HIGHSCORES_COLUMN_SPEED = "simulation_speed"' in schema
assert "if(oldVersion<4)" in schema
assert 'HIGHSCORES_COLUMN_SPEED+" = ?"' in read
assert "values.put(LevelsSQLiteOpenHelper.HIGHSCORES_COLUMN_SPEED,multiplier)" in write
assert "displayed.getSimulationMultiplier()" in source
db.execute("ALTER TABLE highscores ADD COLUMN simulation_speed INTEGER NOT NULL DEFAULT 2")
db.execute("DROP INDEX level_id_level_track_index")
db.execute("CREATE INDEX level_id_level_track_index ON highscores(level_id,level,track,simulation_speed)")
assert db.execute("SELECT simulation_speed FROM highscores WHERE _id=?",(legacy_id,)).fetchone()==(2,)
db.execute("INSERT INTO highscores(level_id,level,track,simulation_speed,"+",".join(v for pair in columns for v in pair)+") VALUES ("+",".join("?" for _ in range(28))+")",list(legacy)+[1]+[v for _ in columns for v in (0,None)])
assert db.execute("SELECT l2_p0_time FROM highscores WHERE level_id=? AND level=? AND track=? AND simulation_speed=2",legacy).fetchone()==(123,)
assert db.execute("SELECT l2_p0_time FROM highscores WHERE level_id=? AND level=? AND track=? AND simulation_speed=1",legacy).fetchone()==(0,)
print("High score storage contract PASS")
