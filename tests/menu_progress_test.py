#!/usr/bin/env python3
"""Source contracts plus SQLite no-op progress model."""
import pathlib
import sqlite3

root=pathlib.Path("app/src/main/java/org/happysanta/gd")
opt=(root/"Menu/OptionsMenuElement.java").read_text()
ctor=opt.split("public OptionsMenuElement(",1)[1].split("@Override",1)[0]
assert "update();" not in ctor
assert "builtOptions=options.clone();" in opt
assert "Arrays.equals(builtOptions,as)" in opt
assert "optionsScreen=null;optionsScreenItems=null;builtOptions=null;" in opt
assert "if(!isOnOffToggle)update();" in opt
assert "optionsScreen.setSelected(selectedIndex);" in opt
assert "int first=Math.max(0,Math.min(previous,unlockedCount)+1);" in opt
assert "int last=Math.min(optionsScreenItems.length-1,Math.max(previous,unlockedCount));" in opt
assert "if(!actionOwnerLive()||optionsScreenItems==null)return;" in opt
assert "optionsScreen.setNavTarget(screen);" in opt
assert "trackSelector.update();" not in (root/"Menu/Menu.java").read_text().replace("// trackSelector.update();","")
# Validate changed lock range against complete recomputation.
for n in (1,10,2000):
    for old in (-1,0,n//2,n-1):
        for new in (-1,0,n//2,n-1):
            locks=[i>old for i in range(n)]
            for i in range(max(0,min(old,new)+1),min(n-1,max(old,new))+1):
                locks[i]=i>new
            assert locks==[i>new for i in range(n)]
src=(root/"Storage/LevelsDataSource.java").read_text()
method=src.split("public synchronized void updateLevel(Level level)",1)[1].split("public synchronized",1)[0]
assert 'append(" IS NOT ?")' in method
assert "values.valueSet()" in method
assert "where.toString(),args.toArray(new String[0])" in method
assert method.count("values.put(")==9
db=sqlite3.connect(":memory:")
cols=("unlocked_easy","unlocked_medium","unlocked_hard","unlocked_endless","selected_league","selected_level","selected_track","unlocked_leagues","unlocked_levels")
db.execute("CREATE TABLE levels(_id INTEGER PRIMARY KEY,name TEXT,"+",".join(c+" INTEGER NOT NULL" for c in cols)+")")
db.executemany("INSERT INTO levels VALUES ("+",".join("?" for _ in range(11))+")",[(1,"Original",*([0]*9)),(2,"Other",*([0]*9))])
sql="UPDATE levels SET "+",".join(c+"=?" for c in cols)+" WHERE _id=? AND ("+" OR ".join(c+" IS NOT ?" for c in cols)+")"
def save(id,v):
    return db.execute(sql,[*v,str(id),*(str(x) for x in v)]).rowcount
assert save(1,[0]*9)==0
for i in range(9):
    v=[0]*9
    v[i]=i+1
    assert save(1,v)==1 and save(1,v)==0
    assert save(1,[0]*9)==1
assert save(1,[-1]*9)==1 and save(1,[-1]*9)==0
assert db.execute("SELECT name,unlocked_easy FROM levels ORDER BY _id").fetchall()==[("Original",-1),("Other",0)]
assert save(99,[2]*9)==0
assert "if(value.equals(preferences.getString(key,null)))return;" in (root/"Settings.java").read_text()
manager=(root/"Storage/LevelsManager.java").read_text()
captured=manager.split("public synchronized HighScores persistClassicFinish(",1)[1].split("/**",1)[0]
assert "expected!=currentLevel" in captured and "snapshot.getId()!=expected.getId()" in captured
assert "dataSource.commitClassicFinish(snapshot,displayed,league,name,time)" in captured
assert "displayed.getLevelId()!=snapshot.getId()" in captured
checked=src.split("public synchronized void updateFinishProgress(",1)[1].split("public synchronized",1)[0]
assert checked.index("getLevel(snapshot.getId())==null")<checked.index("updateLevel(snapshot)")
# A retry of the same captured finish is idempotent and affects only its pack.
def finish_save(id,v):
    if not db.execute("SELECT 1 FROM levels WHERE _id=?", (id,)).fetchone():
        raise ValueError("missing pack")
    return save(id,v)
progress=[3,0,-1,0,0,0,3,0,1]
assert finish_save(1,progress)==1 and finish_save(1,progress)==0
assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=2").fetchone()==(0,)
try:
    finish_save(99,progress)
except ValueError:
    pass
else:
    raise AssertionError("missing pack accepted")
transaction=src.split("public synchronized HighScores commitClassicFinish(",1)[1].split("private Level cursorToLevel(",1)[0]
assert transaction.index("db.beginTransaction()")<transaction.index("if(name!=null)result=recordHighScore(")<transaction.index("updateFinishProgress(snapshot)")<transaction.index("db.setTransactionSuccessful()")<transaction.index("db.endTransaction()")
assert "finally{db.endTransaction();}" in transaction
# Model both writes on the same connection, including failure after a score insert.
db.execute("CREATE TABLE scores(pack INTEGER,time INTEGER)")
db.commit()
def atomic_finish(id,v,time=None,fail=False):
    with db:
        if time is not None:
            db.execute("INSERT INTO scores VALUES (?,?)",(id,time))
        finish_save(id,v)
        if fail:
            raise RuntimeError("injected post-progress failure")
old=db.execute("SELECT unlocked_easy FROM levels WHERE _id=1").fetchone()
for id in (1,99):
    try:
        atomic_finish(id,[4,0,-1,0,0,0,4,0,1],100,fail=True)
    except (RuntimeError,ValueError):
        pass
    else:
        raise AssertionError("injected transaction failure ignored")
    assert db.execute("SELECT count(*) FROM scores").fetchone()==(0,)
    assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=1").fetchone()==old
atomic_finish(1,[4,0,-1,0,0,0,4,0,1],100)
assert db.execute("SELECT * FROM scores").fetchall()==[(1,100)]
assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=1").fetchone()==(4,)
atomic_finish(1,[5,0,-1,0,0,0,5,0,1])
assert db.execute("SELECT * FROM scores").fetchall()==[(1,100)]
assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=1").fetchone()==(5,)
print("Menu and atomic finish progress contracts PASS")
