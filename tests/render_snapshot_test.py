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
menu=(root.parent/"Menu/Menu.java").read_text()
rebuild=menu.split("private void rebuildPresentation(",1)[1].split("public void handleAction(",1)[0]
assert "load(4)" in rebuild and "if(!rebuildingPresentation&&!installingPackPresentation)setCurrentMenu(mainMenu, false)" in menu
assert "optionsMenu.setNavTarget(ingameScreen)" in rebuild
assert "mapEditorController.retainDraftFrom(previousEditor)" in rebuild
assert "selectedTrack[group]=selected" in rebuild and "selectedLeague=leagueSelector.getSelectedOption()" in rebuild
assert "removeCommands()" in rebuild and "addCommands()" in rebuild
assert "gd.applyLivePresentation(languageChanged)" in rebuild
for forbidden in ("restartApp(", "destroyApp(", "saveAll(", "menuToGame(", "new Menu(", "load(1)", "load(2)", "load(3)"):
    assert forbidden not in rebuild
visual=menu.split("if (item == visualPresetAction)",1)[1].split("if (item == touchLayoutAction)",1)[0]
language=menu.split("if (item == languageOptionItem)",1)[1].split("if (item == vibrateOnTouchOptionItem)",1)[0]
assert "rebuildPresentation(gd,false)" in visual and "rebuildPresentation(gd,true)" in language
assert "languageOptionItem._charvZ()" in language
assert "restartApp(" not in visual+language
activity=(root.parent/"GDActivity.java").read_text()
apply=activity.split("public void applyLivePresentation(",1)[1].split("private void applyTouchLayout()",1)[0]
assert "LanguageManager.applyTo(this,Settings.getLanguage())" in apply
assert "palette=GamePalette.of(Settings.getVisualPreset())" in apply
assert "gameView.refreshPresentationPalette()" in apply
assert "setBackgroundResource(" in apply and "menuBtn.clearColorFilter()" in apply
assert "restartApp(" not in apply and "recreate(" not in apply
assert "private final GDActivity activity;" in v and "activity=micro;" in v
assert "getGDActivity()" not in v and "getLevelLoader()" not in v and "GDActivity.shared" not in v
assert "private static int m_VI" not in v and "private static int m_vcI" not in v
assert "private volatile int m_VI" in v and "private void advanceFlagAnimation()" in v
assert "b1.setFlagAnimation(this::advanceFlagAnimation);" in v
assert "GameView._dovV()" not in p and "flagAnimation.run();" in p
assert "m_VI=next>0x38000?0:next;" in v
for method in ("drawStartFlag","drawFinishFlag"):
    flag=v.split("public void "+method+"(",1)[1].split("\n\tpublic ",1)[0]
    assert "m_VI >> 16" in flag and "m_VI =" not in flag
assert "if(!activity.ownsLiveUi())return;" in v
assert "gameView.isMenuShown()" in p and "j.isMenuShown()" in p
assert "getGDActivity()" not in p
assert not re.search(r"^\s*public static int m_\w+(?:\s*;|\s*=)",p,re.M)
assert "private volatile int m_hI" in p and "public int getLeague()" in p
assert "private static final int[] m_foraI" in p and "Physics.bodyRadius(0)" in v
assert "checkpoint.owner!=this" in p and "checkpoint.league!=m_hI" in p
collision=p.split("private int _uII(",1)[1].split("private void _copyState(",1)[0]
assert "if(++substeps>MAX_COLLISION_SUBSTEPS)return abortCollisionStep();" in collision
assert "if(++contacts>MAX_CONTACT_PASSES)return abortCollisionStep();" in collision
assert "if(midpoint<=i1)return abortCollisionStep();" in collision
assert "collisionBudgetAborts++;m_mZ=true;return 5;" in p
assert "Physics.m_hI" not in activity+menu and "Physics.m_foraI" not in v
level=(root.parent/"Levels/Level.java").read_text()
assert "view.isTrackShadowsEnabled()" in level and "getLevelLoader()" not in level
bitmap=(root/"Bitmap.java").read_text()
assert "public final android.graphics.Bitmap bitmap;" in bitmap
assert "private static final GDBitmapHolder[] holders;" in bitmap
assert "index>=0&&index<holders.length" in bitmap
assert "arrayIndex>=0&&arrayIndex<holder.bitmaps.length" in bitmap
helpers=(root.parent/"Helpers.java").read_text()
decode=helpers.split("public static Bitmap loadBitmapFromDrawable(",1)[1].split("public static void logDebug(",1)[0]
assert "getGDActivity()" not in decode and "GDApplication.resourcesContext()" in decode
assert "try(InputStream source=" in decode
global_resources=(root.parent/"Global.java").read_text()
assert "getGDActivity()" not in global_resources and "GDApplication.resourcesContext()" in global_resources
helmet=(root.parent/"Menu/Views/MenuHelmetView.java").read_text()
assert "private final HelmetSelection<MenuHelmetView> selection;" in helmet
assert "getHelmetSelection()" in helmet and "getHelmetSelection()" in activity
assert "lastActive" not in helmet and "clearStaticFields" not in helmet+activity
assert "private int angle = 0;" in helmet and "private long angleLastMs = 0;" in helmet
assert "SystemClock.elapsedRealtime()" in helmet
assert "if(show&&isAttachedToWindow()&&isShown()&&getWindowVisibility()==VISIBLE)" in helmet
assert "postInvalidateDelayed(angleInterval)" in helmet and "helmetDestination.set(" in helmet
assert "selection.set(this,show,checkLast,MenuHelmetView::setHelmetVisible)" in helmet
selection=(root.parent/"Menu/Views/HelmetSelection.java").read_text()
assert "WeakReference<T> active" in selection and "public synchronized void set(" in selection
menu_ui=(root.parent/"Menu/Views/MenuUi.java").read_text()
assert "owner(view.getContext())" in menu_ui and "owner.canPublishUi()" in menu_ui
assert "Looper.myLooper()==Looper.getMainLooper()" in menu_ui
for name in ("MenuTextView","MenuImageView","MenuLinearLayout","MenuRelativeLayout"):
    source=(root.parent/("Menu/Views/"+name+".java")).read_text()
    assert "MenuUi.dispatch(this," in source and "Helpers.runOnUiThread" not in source
screen=(root.parent/"Menu/MenuScreen.java").read_text()
assert "protected final GDActivity ownerActivity;" in screen
assert "ownerActivity.menu.getCurrentMenu()==this" in screen
assert "if(!isCurrentScreen())return;" in screen
assert "cancelPendingScroll();" in screen and "scrollRevision.incrementAndGet()" in screen
assert "lastHighlighted==expected" in screen and "removeOnPreDrawListener(scrollListener)" in screen
assert "new org.happysanta.gd.Menu.Menu(this)" in activity
assert "private GDActivity getGDActivity(){return activityOwner;}" in menu
assert "private Loader getLevelLoader(){return activityOwner.levelLoader;}" in menu
assert "menu.getCurrentMenu().getLayout()!=layout" in activity
assert "if(parent!=scrollView)return;" in activity
assert "if(!ownsLiveUi()||menuShown)return;" in activity
print("Render snapshot, owner isolation and live settings presentation contracts PASS")

# Dialog publication and callbacks must retain their originating Activity/manager/menu.
dialog_helpers=helpers.split("public interface UiGuard",1)[1].split("public static boolean isSDK11OrHigher()",1)[0]
assert "owner.ownsLiveUi()" in dialog_helpers and "guard.isValid()" in dialog_helpers
assert dialog_helpers.count("owner.runOnUiThread(() -> {")==2
assert dialog_helpers.count("if (!dialogOwnerLive(owner, guard)) return;")==2
assert dialog_helpers.count("new AlertDialog.Builder(owner)")==2
assert dialog_helpers.count("deliverDialogAction(owner, guard,")==5
assert "if (action != null && dialogOwnerLive(owner, guard)) action.run();" in dialog_helpers
assert "Helpers.showAlert(activityOwner,()->activityOwner.menu==this" in menu
assert "Helpers.showConfirm(activityOwner,()->activityOwner.menu==this" in menu
manager=(root.parent/"Storage/LevelsManager.java").read_text()
assert "Helpers.showAlert(owner,this::ownerLive" in manager
logs=activity.split("public void sendKeyboardLogs()",1)[1].split("private class ButtonCoords",1)[0]
assert logs.count("runOnUiThread(() -> {")==2
assert logs.index("if (!ownsLiveUi()) return;")<logs.index("progressDialog.dismiss()")<logs.index("keyboardController.clearLogBuffer()")
assert "Helpers.showAlert(this, null," in logs
print("Dialog owner publication and callback contracts PASS")

# Direct replay-library and recovery dialog actions must revalidate their captured context.
assert "import org.happysanta.gd.Helpers;" in menu
library=activity.split("private boolean replayLibraryLive(",1)[1].split("private void launchReplayPicker(",1)[0]
for guard in ("ownsLiveUi()", "menu == ownerMenu", "ownerMenu.getCurrentMenu() == screen", "levelLoader == loader", "levelsManager == manager", "loader.getSelectionRevision() == revision", "libraryGeneration.get() == generation"):
    assert guard in library
assert library.index("libraryGeneration.incrementAndGet()")<library.index("loader.readReplayTrack(")
assert library.count("replayLibraryLive(ownerMenu,screen,loader,manager,revision,opening,navigation,group,track,league)")>=3
assert library.count("replayLibraryLive(ownerMenu,screen,loader,manager,revision,generation,navigation,group,track,league)")>=2
assert "ownerMenu.isReplayLibraryContext(screen,navigation,group,track,league)" in library
prepare=library.split("public void showReplayLibrary(",1)[1].split("private void showPreparedReplayLibrary(",1)[0]
assert prepare.index("ownerMenu.submitReplayLibraryRead(navigation")<prepare.index("loader.readReplayTrack(")<prepare.index("ReplayIdentity.hashGeometry(")<prepare.index("runOnUiThread(")<prepare.index("showPreparedReplayLibrary(")
assert "new AlertDialog.Builder" not in prepare
assert "return menuReads.submit(navigation,read);" in menu
assert "trackStatsGeneration.get()==navigation" in menu
assert "getSelectedLevel()==group&&getSelectedTrack()==track&&leagueSelector.getSelectedOption()==league" in menu
assert "final long navigation=replayNavigationGeneration();" in menu
picker=activity.split("private void launchReplayPicker(",1)[1].split("private void showReplayResult(",1)[0]
assert "if (!ownsLiveUi() || pendingReplayIdentity != null) return;" in picker
assert "if(gd.ownsLiveUi()&&currentFinishRead(gd,manager))requestClassicFinishScores" in menu
assert "gd.levelsManager==manager&&packRecoveryRequired&&!packSwitchInFlight" in menu
assert "if(ownerLive())gd.openMrgFilePicker();" in manager
assert "if(ownerLive())downloadLevelFrom(level,callback,fallback);" in manager
print("Direct dialog and replay library owner contracts PASS")

# Viewer uses the already differential-tested caller-owned interpolation buffer.
viewer=(root.parent/"Menu/ReplayViewerDialog.java").read_text()
assert "private final Replay.Pose pose = new Replay.Pose();" in viewer
assert "if (!replay.samplePoseAt(position, pose)) return;" in viewer
assert "replay.getFrameAt(" not in viewer and "Replay.Frame f" not in viewer
assert "if (!activity.ownsLiveUi() || saved == null || saved.replay.isEmpty()) return;" in viewer
assert "if (!activity.ownsLiveUi()) { dialog.dismiss(); return; }" in viewer
print("Replay viewer scratch pose and lifecycle contracts PASS")

# Main menu text and score rows retain their construction owner; pack-list callbacks use the list owner.
text_element=(root.parent/"Menu/TextMenuElement.java").read_text()
score_element=(root.parent/"Menu/HighScoreTextMenuElement.java").read_text()
assert "protected final GDActivity elementOwner;" in text_element
assert "elementOwner = java.util.Objects.requireNonNull(owner);" in text_element
assert "Context activity = elementOwner;" in text_element and "elementOwner.palette()" in text_element
assert "Context context = elementOwner;" in score_element and "super(owner, text);" in score_element
assert "static Typeface defaultTypeface" not in score_element
import re
for element in ("TextMenuElement","HighScoreTextMenuElement"):
    assert not re.search(r"new "+element+r"\((?!activityOwner,)",menu)
lists=(root.parent/"Menu/LevelsMenuScreen.java").read_text()
installed=(root.parent/"Menu/InstalledLevelsMenuScreen.java").read_text()
download=(root.parent/"Menu/DownloadLevelsMenuScreen.java").read_text()
assert "new TextMenuElement(listActivity," in lists and "listActivity.ownsLiveUi()" in lists
assert "listActivity.gameView.postInvalidate()" in lists
assert "levelsManager=listActivity.levelsManager;" in installed and "activity=listActivity;" in installed
assert "getGDActivity()" not in installed and "getGameMenu()" not in installed
assert "new AlertDialog.Builder(listActivity)" in download and "isOnline(listActivity)" in download
assert "getGDActivity()" not in download
assert "listActivity.menu.getCurrentMenu()!=DownloadLevelsMenuScreen.this" in download
print("Text rows and pack list owner construction contracts PASS")

# Interactive rows inherit a stable owner; editor dialog actions cannot retarget a replacement controller.
clickable=(root.parent/"Menu/ClickableMenuElement.java").read_text()
action=(root.parent/"Menu/ActionMenuElement.java").read_text()
option=(root.parent/"Menu/OptionsMenuElement.java").read_text()
simple=(root.parent/"Menu/SimpleMenuElementNew.java").read_text()
level_row=(root.parent/"Menu/LevelMenuElement.java").read_text()
editor_action=(root.parent/"Menu/EditorActionMenuElement.java").read_text()
editor=(root.parent/"Menu/MapEditorController.java").read_text()
assert "elementOwner=java.util.Objects.requireNonNull(owner);" in clickable
assert "return elementOwner.ownsLiveUi();" in clickable
assert "super(owner);" in action and "!actionOwnerLive()" in action
assert "super(owner);" in option and "new MenuScreen(elementOwner,text,screen)" in option
assert "new ActionMenuElement(elementOwner,options[k],this)" in option
assert "protected volatile int selectedIndex;" in option
assert "super(screen.ownerActivity);" in simple and "super(screen.ownerActivity);" in level_row
assert "getGDActivity()" not in level_row and "getGameMenu()" not in level_row
assert "super(owner,text);" in editor_action and "actionOwnerLive() && !disabled" in editor_action
for element in ("ActionMenuElement","OptionsMenuElement","EditorActionMenuElement","BigTextMenuElement"):
    assert not re.search(r"new "+element+r"\((?!activityOwner,)",menu)
assert "this.ownerActivity = mainMenu.ownerActivity;" in editor
assert "ownerActivity.menu.mapEditorController==this" in editor
assert "Helpers.showConfirm(ownerActivity,dialogGuard()" in editor
assert "if(guard.isValid()&&view==editorView)" in editor
print("Interactive menu element and editor owner contracts PASS")

# A shared detail screen can represent several packs in succession; owner identity alone is insufficient.
assert "volatile Object levelDetailToken;" in menu and "if(newMenu!=levelScreen)levelDetailToken=null;" in menu
assert "final Object token=new Object();" in level_row and "menu.levelDetailToken=token;" in level_row
assert "menu.levelDetailToken==token" in level_row and "token==detailToken" in level_row
assert "!menu.levelScreen.menuItems.contains(item)" in level_row
assert level_row.count("currentDetail(menu,manager,token)")>=8
assert "matches=manager.findIdenticalPacks(id)" in level_row
assert "contentRevision.incrementAndGet();" in screen
assert "screen.contentRevision()==revision" in editor and "menu.replayNavigationGeneration()==navigation" in editor
assert "workingPack==pack&&workingGroup==group&&workingTrack==track" in editor
assert "if(guard.isValid())callback.onGroup(which);" in editor
print("Pack detail instance and editor dialog context contracts PASS")

# Editor reads must be coalesced, guarded, and never decode installed packs on the UI.
editor_read=editor.split("private <T> void requestRead(",1)[1].split("private void showPackList()",1)[0]
assert "menu.submitEditorRead(navigation," in editor_read
assert "readGeneration.get()==generation" in editor_read and "menu.replayNavigationGeneration()==navigation" in editor_read
assert editor_read.count("current.getAsBoolean()&&guard.isValid()")>=2
assert "if(!current.getAsBoolean())return;" in editor_read
assert editor_read.index("menu.submitEditorRead(navigation,")<editor_read.index("read.load(current)")<editor_read.index("ownerActivity.runOnUiThread(")
open_pack=editor.split("private void openPack(Level level)",1)[1].split("private void newPack()",1)[0]
assert open_pack.index("requestRead(current->")<open_pack.index("levelsManager.readPack(stored,current)")<open_pack.index("},loaded->")<open_pack.index("workingPack=loaded;")
library_read=editor.split("private ArrayList<TrackRef> findTracks(",1)[1].split("private void addLibraryTrack(",1)[0]
assert "workingPack" not in library_read and "workingLevelId" not in library_read
assert "if(!current.getAsBoolean()||result.size()>=LIBRARY_LIMIT)break;" in library_read
assert "levelsManager.findEditorTracks(" in library_read and "LIBRARY_LIMIT-result.size(),current" in library_read
assert "levelsManager.readPack(" not in library_read
assert "EditorPackQueries.hasDuplicate(workingPack,track)" in editor
assert "EditorPackQueries.uniqueName(workingPack,base)" in editor
assert "openMrgDraftExportPicker(workingPack)" in editor
export=activity.split("public void openMrgDraftExportPicker(",1)[1].split("private void launchMrgExportPicker(",1)[0]
assert export.index("pendingMrgExport!=0")<export.index("LevelPackEditor.snapshot(draft)")<export.index("new Thread(")
assert "private static final int LIBRARY_LIMIT=100;" in editor and "if(result.size()>=LIBRARY_LIMIT)return;" in editor
assert "requestRead(current->levelsManager.getAllInstalledLevels()" in editor
assert "boolean submitEditorRead(long navigation,Runnable read)" in menu
assert "LevelPackEditor.Snapshot snapshot;" in export and "draft.copy()" not in export
print("Bounded editor read and library search contracts PASS")

# Editor lists have bounded live rows, not just deferred unbounded creation.
assert "EditorPage page=new EditorPage(installed.length,requestedPage);" in editor
assert "EditorPage page=new EditorPage(workingPack.totalTracks(),packPage);" in editor
assert "EditorPage page=new EditorPage(results.size(),requestedPage);" in editor
assert "for(int i=page.start;i<page.end;i++)" in editor
assert "int first=Math.max(0,page.start-offset),last=Math.min(size,page.end-offset);" in editor
assert "packPage=EditorPage.forItem(ordinal);" in editor
assert "screen.contentRevision()==revision" in editor and "select.accept(page.index+1)" in editor
print("Bounded editor page view construction contracts PASS")

# Editor rendering and hit tests use monotonic X bounds with a legacy full-scan fallback.
editor_view=(root.parent/"Menu/MapEditorView.java").read_text()
assert "EditorGeometry.strictlyIncreasingX(track.points.size(),pointX)" in editor_view
assert "orderedX?EditorGeometry.lowerBoundX" in editor_view and "orderedX?EditorGeometry.upperBoundX" in editor_view
assert "firstVisible-1" in editor_view and "endVisible+1" in editor_view
assert "for(int i=firstVisible;i<endVisible;i++)" in editor_view
assert "bestDistanceSquared" in editor_view and "firstAt(worldX(x-27f))" in editor_view
assert "GDActivity.shared" not in editor_view and "palette=context.palette();" in editor_view
assert "if(point.x==newX&&point.y==newY)return;" in editor_view
assert editor_view.index("if(point.x==newX&&point.y==newY)return;")<editor_view.index("if(dragBefore==null)dragBefore=snapshot();")
assert "if (movingPoint) dragBefore = snapshot();" not in editor_view
assert "if(!history.canUndo())return false;" in editor_view and "if(!history.canRedo())return false;" in editor_view
print("Editor viewport and history allocation contracts PASS")

# Preserve every visible handle but submit bounded batches in original paint order.
assert "private final float[] pointBatch=new float[512];" in editor_view
assert "pointPaint.setStrokeCap(Paint.Cap.ROUND);" in editor_view
assert "selectedPaint.setStrokeCap(Paint.Cap.ROUND);" in editor_view
assert "batchPaint!=paint||used==pointBatch.length" in editor_view
assert "canvas.drawPoints(pointBatch,0,used,batchPaint);" in editor_view
assert "drawPointHandles(canvas,firstVisible,endVisible);" in editor_view
assert "canvas.drawCircle(x,y,selected?9f:6f" not in editor_view
history_source=(root.parent/"Levels/EditorHistory.java").read_text()
assert "value<Short.MIN_VALUE||value>Short.MAX_VALUE" in history_source
assert "compact=new short[source.length];" in history_source and "wide=source.clone();" in history_source
assert "return undo.removeLast().unpack();" in history_source
print("Editor compact history and point batching contracts PASS")

# Direct owner-thread validation and comparison avoid full temporary arrays.
assert 'EditorGeometry.inspect(track.points.size(),pointX,pointY,' in editor_view
assert 'EditorGeometry.copy(track.points.size(),pointX,pointY,lo(),hi())' in editor_view
assert 'history.record(before,8+2*track.points.size(),this::stateValue)' in editor_view
assert 'history.record(before,snapshot())' not in editor_view
assert 'editorView.validateGeometry()' in editor
assert 'int[] xy=editorView.geometry();' not in editor
replacement=editor_view.split('private void replaceGeometry(int[] xy)',1)[1].split('public EditorGeometry.Validation validateGeometry()',1)[0]
assert 'track.points.clear()' not in replacement and 'track.points.ensureCapacity(count)' in replacement

pack_editor=(root.parent/'Levels/LevelPackEditor.java').read_text()
assert pack_editor.count('MrgValidator.readBounded(input,current)')==2
