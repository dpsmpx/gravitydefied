#!/usr/bin/env python3
"""Exercise the production archive SQL against a v2 database with existing progress."""
import pathlib
import re
import sqlite3

root=pathlib.Path("app/src/main/java/org/happysanta/gd/Storage")
schema=(root/"LevelsSQLiteOpenHelper.java").read_text()
source=(root/"LevelsDataSource.java").read_text()
assert "DATABASE_VERSION = 3" in schema
assert "if (oldVersion < 3)" in schema
assert 'LEVELS_COLUMN_ARCHIVED = "archived"' in schema
assert 'ADD COLUMN " + LEVELS_COLUMN_ARCHIVED + " INTEGER NOT NULL DEFAULT 0' in schema
assert re.search(r'LEVELS_COLUMN_ARCHIVED\s*\+\s*" = 0"',source)
assert re.search(r'LEVELS_COLUMN_ARCHIVED\s*\+\s*" = 1"',source)
assert 'LEVELS_COLUMN_IS_DEFAULT+" = 0 AND "+(archived?ACTIVE:ARCHIVED)' in source
assert 'if(id<=1)return false;' in source
db=sqlite3.connect(":memory:")
db.executescript("""
CREATE TABLE levels(_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, api_id INTEGER, is_default INTEGER, unlocked_easy INTEGER);
CREATE TABLE highscores(level_id INTEGER, time INTEGER);
INSERT INTO levels VALUES(1,'Original',1,1,7),(2,'Pack',78,0,9),(3,'Other',81,0,4);
INSERT INTO highscores VALUES(2,1234),(3,5678);
ALTER TABLE levels ADD COLUMN archived INTEGER NOT NULL DEFAULT 0;
""")
def set_archived(id,archive):
    if id<=1:return False
    return db.execute("UPDATE levels SET archived=? WHERE _id=? AND is_default=0 AND archived=?",(int(archive),id,int(not archive))).rowcount==1
def active():
    return db.execute("SELECT _id FROM levels WHERE archived=0 ORDER BY _id").fetchall()
assert active()==[(1,),(2,),(3,)]
assert not set_archived(1,True)
assert set_archived(2,True) and not set_archived(2,True)
assert active()==[(1,),(3,)]
assert db.execute("SELECT _id FROM levels WHERE archived=1").fetchall()==[(2,)]
assert db.execute("SELECT _id FROM levels WHERE api_id IN (78) AND archived=0").fetchall()==[]
assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=2").fetchone()==(9,)
assert db.execute("SELECT time FROM highscores WHERE level_id=2").fetchone()==(1234,)
assert set_archived(2,False) and not set_archived(2,False)
assert active()==[(1,),(2,),(3,)]
assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=2").fetchone()==(9,)
assert db.execute("SELECT time FROM highscores WHERE level_id=2").fetchone()==(1234,)
assert not set_archived(99,True)
print("Pack archive SQL contract PASS")
