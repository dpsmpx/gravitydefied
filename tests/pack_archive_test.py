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
menu=root.parent/"Menu"
listing=(menu/"LevelsMenuScreen.java").read_text()
task=listing.split("protected class AsyncAddElements",1)[1]
background=task.split("protected Void doInBackground(",1)[1].split("private boolean current()",1)[0]
for forbidden in ("new LevelMenuElement","addListItem(","clearList()","highlightElementAt(","levels.add("):
    assert forbidden not in background
render=task.split("private void renderBatch()",1)[1]
assert render.index("if(!current())return;")<render.index("new LevelMenuElement")
assert "Math.min(rows.length,cursor+BATCH_SIZE)" in render
assert "main.postDelayed(this::renderBatch,16L)" in render
assert "addElements==this&&!isCancelled()" in task
assert "addElements=null;" in render and "onRendered(true)" in render
installed=(menu/"InstalledLevelsMenuScreen.java").read_text()
assert "asyncLoadLevels!=this||isCancelled()" in installed
assert "newMenu.getNavTarget()!=this)cancelRead();" in installed
assert "old.cancel(true)" in installed
assert "if(isLoading||!isLiveList())return;" in installed
assert "onRendered(boolean success)" in installed
download=(menu/"DownloadLevelsMenuScreen.java").read_text()
assert "onRendered(boolean success)" in download
assert "if(!success){offset=0;fullLoaded=false;isLoading=false;return;}" in download
assert "if(isLoading||fullLoaded||!isLiveList())return;" in download
assert "generation==requestGeneration&&isLiveList()" in download
assert "requestGeneration++;" in download and "main.removeCallbacks(networkRetry)" in download
assert "WaitForNetworkConnection" not in download
assert "main.postDelayed(this,1000L)" in download
assert download.index("final int pageOffset=offset;")<download.index("onRendered(boolean success)")<download.index("offset=pageOffset+rows.length;")
assert "offset += API_LIMIT" not in download
assert "catch(Exception e)" in download
delete_remote=download.split("public void deleteElement(",1)[1]
assert "offset" not in delete_remote
delete_local=listing.split("public void deleteElement(",1)[1].split("public void performAction(",1)[0]
assert "if(index<0)return;" in delete_local
assert "lastHighlighted=null;" in delete_local and "selectedIndex=-1;" in delete_local
assert "if(!elements.isEmpty())highlightElementAt(" in delete_local
assert "else if(index<selectedIndex)" in delete_local and "selectedIndex--;" in delete_local
assert "rows.length==0&&pageOffset<page.getTotalCount()" in download
assert "if(!current(generation))return;" in download
assert "owner.managerInstalledScreen!=this&&owner.managerDownloadScreen!=this" in listing
assert "screen.getNavTarget()==this" in listing and "retired=true;" in listing
assert "isLiveList()&&activity.levelsManager==manager" in task
response=(root.parent/"API/LevelsResponse.java").read_text()
assert "finally" not in response and "this.levels = levels.toArray(new Level[0]);" in response
archive=(menu/"ArchivedPacksDialog.java").read_text()
read=archive.split("public static void open(",1)[1].split("private static void showList(",1)[0]
assert read.index("doInBackground(")<read.index("manager.getArchivedPacks()")<read.index("onPostExecute(")<read.index("showList(gd,packs)")
assert "progress.setOnCancelListener(d->read.cancel(true))" in read
assert "isCancelled()||!progress.isShowing()" in read
restore=archive.split("private static void restore(",1)[1]
assert restore.index("doInBackground(")<restore.index("manager.restoreArchivedPack(id)")<restore.index("onPostExecute(")
assert "true,false" in restore and "if(gd.levelsManager!=manager)return;" in restore
metadata=(menu/"LevelMenuElement.java").read_text().split("private void editMetadata()",1)[1].split("private void findDuplicates()",1)[0]
assert metadata.index("setEnabled(false)")<metadata.index("doInBackground(")<metadata.index("manager.renameInstalledPack(id,labels)")<metadata.index("onPostExecute(")<metadata.index("level.setName(labels.name)")
assert "dialog.setCancelable(false)" in metadata and "dialog.setCancelable(true)" in metadata
assert "gd.levelsManager!=manager" in metadata and "!dialog.isShowing()" in metadata
assert "name.setError(gd.getString(R.string.pack_metadata_failed))" in metadata
manager=(root/"LevelsManager.java").read_text()
prepare=manager.split("public synchronized PreparedPack prepareLivePack(",1)[1].split("public synchronized boolean activatePreparedPack(",1)[0]
assert prepare.index("MrgValidator.matchesTrack(")<prepare.index("candidate.commitSelection(")<prepare.index("dataSource.selectTrack(")
assert "Settings.setLevelId(" not in prepare and "currentLevel=" not in prepare
activate=manager.split("public synchronized boolean activatePreparedPack(",1)[1].split("public boolean isApiIdInstalled(",1)[0]
assert "currentLevel!=prepared.previous" in activate
assert "Settings.setLevelId(prepared.level.getId())" in activate and "currentLevel=prepared.level" in activate
assert "dataSource." not in activate
browser=(menu/"TrackBrowserDialog.java").read_text().split("private void commitSelection(",1)[1]
assert "if(selecting||!dialog.isShowing()" in browser
assert "selection.select(e.packId,e,success->" in browser
assert "if(success){dialog.dismiss();return;}" in browser
assert "dialog.setCancelable(true)" in browser
menu_source=(menu/"Menu.java").read_text()
assert "case 4:\n\t\t\t\tretirePackLists();" in menu_source
shutdown=menu_source.split("public synchronized void destroy()",1)[1].split("public void saveShutdownProgress(",1)[0]
assert shutdown.index("stopWorkers();")<shutdown.index("retirePackLists();")<shutdown.index("currentMenu = null;")
stop=menu_source.split("public void stopWorkers()",1)[1].split("public void awaitReadShutdown()",1)[0]
assert "menuReads.close();" in stop and "menuLoop.close();" in stop
assert "currentMenu.getNavTarget().onHide(newMenu);" in menu_source
select=menu_source.split("private void selectCatalogTrack(",1)[1].split("private boolean currentTrackStats(",1)[0]
assert "switchPackAsync(gd,packId,entry,completion)" in select
assert "restartApp()" not in select
assert "completion.accept(true)" in select
switch=menu_source.split("public void requestPackSwitch(",1)[1].split("private boolean canRefreshPresentation(",1)[0]
assert switch.index("packSwitchInFlight=true")<switch.index("menuLoop.submitRequired(")<switch.index("manager.prepareLivePack(")<switch.index("gd.runOnUiThread(")<switch.index("manager.activatePreparedPack(")<switch.index("gd.installLivePack(")
assert "if(id!=manager.getCurrentId()&&!packRecoveryRequired)saveProgressOrThrow();" in switch
assert "if(reset){packRecoveryRequired=true;gd.fullResetting=true;}" in switch
assert switch.index("gd.abandonStatisticsAttempt()")<switch.index("manager.prepareResetPack()")
assert "setCurrentMenu(reset?mainMenu:playMenu,false)" in switch
assert "if(reset)gd.fullResetting=false;" in switch
assert "requestPackTransition(gd,manager.getCurrentId(),null,reset,completion)" in switch
assert "restartApp(" not in switch and "for(int step=1;step<=4;step++)load(step)" in switch
assert "packRecoveryRequired=!success&&(packRecoveryRequired||activated||level!=manager.getCurrentLevel())" in switch
assert "catch(RuntimeException ex)" in switch and "if(packRecoveryRequired)" in switch
assert "return packSwitchInFlight||packRecoveryRequired||scoreClearInFlight||finishReadInFlight||finishProgressInFlight||editorSaveInFlight;" in menu_source
assert "level!=manager.getCurrentLevel()" in menu_source.split("private synchronized void saveProgressOrThrow(",1)[1].split("public boolean isPackSwitchInFlight",1)[0]
editor=(menu/"MapEditorController.java").read_text().split("private void savePack(",1)[1].split("private void usePack(",1)[0]
assert "requestEditorSave(this,dialogGuard(),workingPack" in editor and "saveEditedPack(" not in editor and "restartApp(" not in editor
save=menu_source.split("void requestEditorSave(",1)[1].split("/** Confirmed transition:",1)[0]
assert save.index("!guard.isValid()")<save.index("editorSaveInFlight=true")<save.index("LevelPackEditor.snapshot(draft)")<save.index("menuLoop.submitRequired(")<save.index("manager.saveEditedPack(target,snapshot)")
assert "LevelPackEditor.Snapshot snapshot;" in save and "draft.copy()" not in save
assert save.index("manager.saveEditedPack(target,snapshot)")<save.index("final long savedId=saved;")<save.index("gd.runOnUiThread(",save.index("final long savedId=saved;"))
assert save.index("if(overwriteActive)packRecoveryRequired=true")<save.index("editorSaveInFlight=false;",save.index("if(overwriteActive)packRecoveryRequired=true"))<save.index("manager.switchPackAsync(gd,reloadId,null")
assert "if(!accepted){editorSaveInFlight=false;progress.dismiss();wakeLoop();" in save
assert "if(overwriteActive||savedId>0&&thenLoad)" in save
assert "manager==null||editorSaveInFlight||packSwitchInFlight" in menu_source
assert "currentMenu==null||editorSaveInFlight||packSwitchInFlight" in menu_source
reset=manager.split("public synchronized void completeFullReset()",1)[1].split("public synchronized PreparedPack prepareResetPack()",1)[0]
assert reset.index("Settings.setFullResetPending(true)")<reset.index("edited.delete()")<reset.index("ReplayStore.deleteForLevelChecked(1)")<reset.index("dataSource.resetClassicProgress()")<reset.index("Settings.finishFullReset()")
assert "ReplayStore.deleteAll()" not in reset
transaction=source.split("public synchronized void resetClassicProgress()",1)[1].split("public synchronized boolean updatePackLabels",1)[0]
assert transaction.index("db.beginTransaction()")<transaction.index("resetAllLevelsSettings()")<transaction.index("clearHighScores(0)")<transaction.index("updateLevelMetadata(original)")<transaction.index("db.setTransactionSuccessful()")<transaction.index("db.endTransaction()")
assert "finally{db.endTransaction();}" in transaction
settings=(root.parent/"Settings.java").read_text()
assert "preferences.edit().putBoolean(RESET_PENDING,pending).commit()" in settings
defaults=settings.split("public static void finishFullReset()",1)[1].split("public static String getLanguage()",1)[0]
assert defaults.index("preferences.edit()")<defaults.index(".putString(LANGUAGE,LANGUAGE_DEFAULT)")<defaults.index(".putBoolean(RESET_PENDING,false)")<defaults.index(".commit()")
assert defaults.count(".commit()")==1
assert "if(!committed)" in defaults and "setFullResetPending(true)" in defaults
assert ".clear()" not in defaults and ".putLong(LEVEL_ID" not in defaults
for key in ("PERSPECTIVE_ENABLED","SHADOWS_ENABLED","DRIVER_SPRITE_ENABLED","BIKE_SPRITE_ENABLED","LOOK_AHEAD_ENABLED","VIBRATE_ENABLED","KEYBOARD_IN_MENU_ENABLED","INPUT_OPTION","LEVELS_SORT","NAME","camera_viewport","analog_stick","tilt_steering","touch_layout_v1","ghost_mode","GamePalette.PREFERENCE"):
    assert key in defaults
assert switch.index("success=true;")<switch.index("if(reset)gd.fullResetting=false;")
assert "if(Settings.isKeyboardInMenuEnabled())gd.showKeyboardLayout();" in switch
activity=(root.parent/"GDActivity.java").read_text()
assert activity.index("if(Settings.isFullResetPending())")<activity.index("levelLoader = new Loader(levelsManager.getCurrentLevelsFile(),getApplicationContext().getAssets()::open)")
assert "levelsManager.completeFullReset()" in activity
startup=activity.split("if(Settings.isFullResetPending())",1)[1].split("levelLoader = new Loader",1)[0]
assert startup.index("applyLivePresentation(true)")<startup.index("presentationReady.set(true)")
assert "catch(RuntimeException failure)" in startup
assert "!presentationReady.get()" in startup
full=menu_source.split("private void resetAll()",1)[1].split("public void removeCommands()",1)[0]
assert "requestPackTransition(" in full and "destroyApp(" not in full
# SQLite rollback must preserve archived progress and scores when a later reset step fails.
db.commit()
db.execute("BEGIN")
db.execute("UPDATE levels SET unlocked_easy=0")
db.execute("DELETE FROM highscores")
db.rollback()
assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=2").fetchone()==(9,)
assert db.execute("SELECT time FROM highscores WHERE level_id=2").fetchone()==(1234,)
db.execute("BEGIN")
db.execute("UPDATE levels SET unlocked_easy=0")
db.execute("DELETE FROM highscores")
db.commit()
assert db.execute("SELECT COUNT(*) FROM levels").fetchone()==(3,)
assert db.execute("SELECT COUNT(*) FROM highscores").fetchone()==(0,)
assert db.execute("SELECT unlocked_easy FROM levels WHERE _id=2").fetchone()==(0,)
assert "new LevelsManager(this)" in activity
assert "public boolean ownsLiveUi(){return shared==this&&alive&&!destroyRequested.get()" in activity
owned=manager.split("private static final String LEVELS_DIRECTORY_NAME",1)[0]
assert "getGDActivity()" not in owned and "getGameMenu()" not in owned
assert "storageContext=owner.getApplicationContext()" in owned
assert "new LevelsDataSource(storageContext)" in owned
assert "storageContext.getContentResolver().openInputStream(uri)" in owned
assert "private boolean ownerLive(){return !closed&&owner.ownsLiveUi()&&owner.levelsManager==this;}" in owned
assert "if(deleteSource)file.delete();" in owned
legacy=owned.split("private void downloadLevelFrom(",1)[1].split("private void showDownloadFallback(",1)[0]
assert "if(!ownerLive()){outputFile.delete();return;}" in legacy
assert "downloadFile.setOwnerCancelled(()->!ownerLive());" in legacy
assert "installFileAsync(outputFile," in legacy and "},true);" in legacy
verified=owned.split("public void downloadVerifiedCatalog(",1)[1].split("public void downloadLevel(",1)[0]
assert "()->cancelled.get()||!ownerLive()" in verified and "finally{if(temp!=null)temp.delete();}" in verified
bundled=owned.split("private synchronized long installBundledCatalog(",1)[1].split("public void downloadVerifiedCatalog(",1)[0]
assert bundled.count("installedGeometry(")==1
assert bundled.index("installedGeometry(")<bundled.index("if(found>0)return -found;")<bundled.index("storageContext.getAssets().open(pack.bundledAsset())")<bundled.index("pack.verifyBundled(bytes)")<bundled.index("return install(temp,")
assert "finally{temp.delete();}" in bundled
assert "if(bundled)result=installBundledCatalog(" in verified and "byte[] bytes=MrgDownload.fetchVerified(" in verified
assert "if(bundled&&cancelled.get())return;" in verified
lookup=owned.split("private long installedGeometry(",1)[1].split("private synchronized long installCatalogFile(",1)[0]
assert "MrgValidator.matchesPackGeometry(" in lookup and "current.getAsBoolean()" in lookup
assert "level.getCount(" not in lookup
assert "switchPackAsync(gd,id,null,ok->" in verified
download_file=(root.parent/"API/DownloadFile.java").read_text()
assert "()->isCancelled()||ownerCancelled.getAsBoolean()" in download_file
assert "if(isCancelled()||ownerCancelled.getAsBoolean())" in download_file
export=activity.split("private void handleMrgExport(",1)[1].split("protected void onActivityResult(",1)[0]
assert "final LevelsManager manager=levelsManager;" in export and "manager.openPackBytes(id)" in export
assert "if(!ownsLiveUi())" in export and "finally{removeDraftSnapshot(token);}" in export
print("Pack archive, activity ownership and transfer lifecycle contracts PASS")

assert 'MrgValidator.readBounded(in,current)' in lookup
assert 'catch(java.io.InterruptedIOException cancelled){throw cancelled;}' in lookup
assert 'MrgValidator.readBounded(in,current)' in bundled
