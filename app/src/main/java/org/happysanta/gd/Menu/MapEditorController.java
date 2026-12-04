package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.widget.EditText;

import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Levels.LevelPackEditor;
import org.happysanta.gd.Levels.EditorGeometry;
import org.happysanta.gd.Levels.LevelPackEditor.Pack;
import org.happysanta.gd.Levels.LevelPackEditor.Track;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Level;
import org.happysanta.gd.Storage.LevelsManager;

import java.util.ArrayList;
import java.util.Locale;

import static org.happysanta.gd.Helpers.getGDActivity;
import static org.happysanta.gd.Helpers.getGameMenu;
import static org.happysanta.gd.Helpers.getStringArray;
import static org.happysanta.gd.Helpers.getString;
import static org.happysanta.gd.Helpers.showAlert;
import static org.happysanta.gd.Helpers.showConfirm;

public class MapEditorController {

    public final MenuScreen home;

    private final GDActivity ownerActivity;
    private final MenuScreen mainMenu;
    private final MenuScreen packListScreen;
    private final MenuScreen packScreen;
    private final MenuScreen trackScreen;
    private final MenuScreen libraryScreen;
    private final MenuScreen trackEditorScreen;
    private final LevelsManager levelsManager;

    private Pack workingPack;
    private long workingLevelId;
    private int workingGroup;
    private int workingTrack;
    private MapEditorView editorView;
    private int[] rangeClipboard;
    private String lastSearch = "";
    private static final int LIBRARY_LIMIT=100;
    private int packPage;
    private final java.util.concurrent.atomic.AtomicLong readGeneration=new java.util.concurrent.atomic.AtomicLong();

    public MapEditorController(MenuScreen mainMenu) {
        this.mainMenu = mainMenu;
        this.ownerActivity = mainMenu.ownerActivity;
        this.levelsManager = ownerActivity.levelsManager;

        home = new MenuScreen(getString(R.string.map_editor), mainMenu);
        packListScreen = new MenuScreen(getString(R.string.editor_packs), home);
        packScreen = new MenuScreen(getString(R.string.editor_pack), packListScreen);
        trackScreen = new MenuScreen(getString(R.string.editor_track), packScreen);
        libraryScreen = new MenuScreen(getString(R.string.editor_track_library), packScreen);
        trackEditorScreen = new MenuScreen(getString(R.string.editor_track_editor), trackScreen);

        buildHome();
    }

    private GDActivity getGDActivity(){return ownerActivity;}
    private Menu getGameMenu(){return ownerActivity.menu;}
    private String getString(int resource){return ownerActivity.getString(resource);}
    private String[] getStringArray(int resource){return ownerActivity.getResources().getStringArray(resource);}
    private boolean ownerLive(){
        return ownerActivity.ownsLiveUi()&&ownerActivity.menu!=null
                &&ownerActivity.menu.mapEditorController==this&&ownerActivity.levelsManager==levelsManager;
    }
    private void showAlert(String title,String message,Runnable listener){
        org.happysanta.gd.Helpers.showAlert(ownerActivity,this::ownerLive,title,message,listener);
    }
    private org.happysanta.gd.Helpers.UiGuard dialogGuard(){
        final Menu menu=ownerActivity.menu;
        final MenuScreen screen=menu==null?null:menu.getCurrentMenu();
        final long navigation=menu==null?-1:menu.replayNavigationGeneration();
        final long revision=screen==null?-1:screen.contentRevision();
        final Pack pack=workingPack;
        final int group=workingGroup,track=workingTrack;
        return ()->ownerLive()&&screen!=null&&ownerActivity.menu==menu&&menu.getCurrentMenu()==screen
                &&menu.replayNavigationGeneration()==navigation&&screen.contentRevision()==revision
                &&workingPack==pack&&workingGroup==group&&workingTrack==track;
    }
    private void showConfirm(String title,String message,Runnable ok,Runnable cancel){
        org.happysanta.gd.Helpers.showConfirm(ownerActivity,dialogGuard(),title,message,ok,cancel);
    }

    /** Preserve any in-memory draft model across a presentation-only rebuild. */
    void retainDraftFrom(MapEditorController previous){
        if(previous==null)return;
        workingPack=previous.workingPack;
        workingLevelId=previous.workingLevelId;
        workingGroup=previous.workingGroup;
        workingTrack=previous.workingTrack;
        rangeClipboard=previous.rangeClipboard;
        lastSearch=previous.lastSearch;
        packPage=previous.packPage;
    }

    private void buildHome() {
        home.clear();
        home.setTitle(getString(R.string.map_editor));
        home.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_edit_pack), this::showPackList));
        home.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_edit_current), this::editCurrentPack));
        home.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_new_pack), this::newPack));
        home.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_download_mods), this::openMods));
        home.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.install_mrg), this::importMrg));
        home.addItem(new ActionMenuElement(ownerActivity,getString(R.string.back), ActionMenuElement.BACK, getGameMenu()));
    }

    private interface EditorRead<T>{
        T load(java.util.function.BooleanSupplier current)throws Exception;
    }

    /** Latest read wins. Only immutable request data crosses to the bounded worker;
     * the draft and views remain owned by the UI. */
    private <T> void requestRead(EditorRead<T> read,java.util.function.Consumer<T> result,Runnable failure){
        if(!ownerLive())return;
        final Menu menu=getGameMenu();
        if(menu.isPackSwitchInFlight())return;
        final long navigation=menu.replayNavigationGeneration(),generation=readGeneration.incrementAndGet();
        final org.happysanta.gd.Helpers.UiGuard guard=dialogGuard();
        final java.util.function.BooleanSupplier current=()->ownerActivity.ownsLiveUi()
                &&ownerActivity.menu==menu&&ownerActivity.levelsManager==levelsManager
                &&menu.replayNavigationGeneration()==navigation&&readGeneration.get()==generation
                &&!menu.isPackSwitchInFlight();
        if(!guard.isValid())return;
        boolean accepted=menu.submitEditorRead(navigation,()->{
            if(!current.getAsBoolean())return;
            T loaded;
            try{loaded=read.load(current);}
            catch(Exception ex){
                ownerActivity.runOnUiThread(()->{
                    if(current.getAsBoolean()&&guard.isValid())failure.run();
                });
                return;
            }
            final T value=loaded;
            ownerActivity.runOnUiThread(()->{
                if(current.getAsBoolean()&&guard.isValid())result.accept(value);
            });
        });
        if(!accepted&&current.getAsBoolean()&&guard.isValid())failure.run();
    }

    private void showPackList() {
        renderPackList(null,R.string.please_wait);
        show(packListScreen);
        if(getGameMenu().getCurrentMenu()!=packListScreen)return;
        requestRead(current->levelsManager.getAllInstalledLevels(),
                installed->renderPackList(installed,0),()->renderPackList(null,R.string.error));
    }

    private void renderPackList(Level[] installed,int status){
        renderPackList(installed,status,0);
    }

    private void renderPackList(Level[] installed,int status,int requestedPage) {
        packListScreen.clear();
        packListScreen.setTitle(getString(R.string.editor_packs));
        if(status!=0)packListScreen.addItem(new TextMenuElement(ownerActivity,getString(status)));
        if(installed!=null){
            EditorPage page=new EditorPage(installed.length,requestedPage);
            addPageControls(packListScreen,page,index->renderPackList(installed,status,index));
            for(int i=page.start;i<page.end;i++){
            final Level level=installed[i];
            String text = level.getName() + "  [" + counts(level) + "]";
            packListScreen.addItem(new EditorActionMenuElement(ownerActivity,text, () -> editPack(level)));
            }
        }
        if(status==R.string.error)packListScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_packs),this::showPackList));
        packListScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_new_pack), this::newPack));
        packListScreen.addItem(new ActionMenuElement(ownerActivity,getString(R.string.back), ActionMenuElement.BACK, getGameMenu()));
        if(getGameMenu().getCurrentMenu()==packListScreen)packListScreen.highlightElement();
    }

    private void editCurrentPack() {
        openPack(levelsManager.getCurrentLevel());
    }

    private void editPack(Level level) {
        openPack(level);
    }

    private void openPack(Level level) {
        if (level == null) {
            showAlert(getString(R.string.error), getString(R.string.editor_no_pack), null);
            return;
        }
        final long id=level.getId();
        android.widget.Toast.makeText(ownerActivity,R.string.please_wait,android.widget.Toast.LENGTH_SHORT).show();
        requestRead(current->{
            Level stored=levelsManager.getLeveL(id);
            if(stored==null)throw new java.io.IOException("Pack unavailable");
            Pack loaded=levelsManager.readPack(stored);
            if(loaded.name==null||loaded.name.isEmpty())loaded.name=stored.getName();
            if(loaded.author==null||loaded.author.isEmpty())loaded.author=stored.getAuthor();
            return loaded;
        },loaded->{
            workingPack=loaded;
            workingLevelId=id;
            packPage=0;
            showPack();
        },()->showAlert(getString(R.string.error),getString(R.string.editor_no_pack),null));
    }

    private void newPack() {
        workingPack = LevelPackEditor.createDefaultEditablePack();
        workingLevelId = 0;
        packPage=0;
        showPack();
    }

    private void showPack() {
        if (workingPack == null) {
            showPackList();
            return;
        }

        renderPackPage();
        show(packScreen);
    }

    private void addPageControls(MenuScreen screen,EditorPage page,java.util.function.IntConsumer select){
        if(page.pages<=1)return;
        final long revision=screen.contentRevision();
        screen.addItem(new TextMenuElement(ownerActivity,ownerActivity.getString(R.string.editor_page,page.index+1,page.pages)));
        if(page.index>0)screen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_previous_page),()->{
            if(ownerLive()&&getGameMenu().getCurrentMenu()==screen&&screen.contentRevision()==revision)select.accept(page.index-1);
        }));
        if(page.index+1<page.pages)screen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_next_page),()->{
            if(ownerLive()&&getGameMenu().getCurrentMenu()==screen&&screen.contentRevision()==revision)select.accept(page.index+1);
        }));
    }

    private void renderPackPage(){
        packScreen.clear();
        packScreen.setTitle(safe(workingPack.name));
        packScreen.addItem(new BigTextMenuElement(ownerActivity,
                getString(R.string.editor_pack_info) + ": " + safe(workingPack.name) + "\n" +
                getString(R.string.editor_author) + ": " + safe(workingPack.author) + "\n" +
                getString(R.string.editor_tracks) + ": " + counts(workingPack)
        ));
        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_rename_pack), this::renamePack));
        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_edit_author), this::renameAuthor));
        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_add_track), this::addTrack));

        String[] groups = getStringArray(R.array.difficulty);
        EditorPage page=new EditorPage(workingPack.totalTracks(),packPage);
        packPage=page.index;
        addPageControls(packScreen,page,index->{packPage=index;renderPackPage();packScreen.highlightElement();});
        int offset=0;
        for(int group=0;group<LevelPackEditor.GROUPS;group++){
            int size=workingPack.groups[group].size();
            int first=Math.max(0,page.start-offset),last=Math.min(size,page.end-offset);
            if(first<last){
                packScreen.addItem(new TextMenuElement(ownerActivity,groups[group]));
                final int groupIndex=group;
                for(int i=first;i<last;i++){
                    final int trackIndex=i;
                    Track track=workingPack.groups[group].get(i);
                    packScreen.addItem(new EditorActionMenuElement(ownerActivity,
                            (trackIndex+1)+". "+safe(track.name),()->showTrack(groupIndex,trackIndex)));
                }
            }
            offset+=size;
        }

        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_track_library), this::openLibrary));
        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_export_draft), () -> getGDActivity().openMrgDraftExportPicker(workingPack.copy())));
        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_save_copy), () -> savePack(false, true)));
        if(workingLevelId>0)packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_overwrite), this::confirmOverwrite));
        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_use_pack), this::usePack));
        packScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.back), () -> show(home)));
    }

    private void showTrack(int group, int trackIndex) {
        if (workingPack == null ||
                group < 0 || group >= LevelPackEditor.GROUPS ||
                trackIndex < 0 || trackIndex >= workingPack.groups[group].size()) {
            showPack();
            return;
        }

        workingGroup = group;
        workingTrack = trackIndex;
        int ordinal=trackIndex;
        for(int g=0;g<group;g++)ordinal+=workingPack.groups[g].size();
        packPage=EditorPage.forItem(ordinal);
        // Keep the bounded parent page current for both touch and hardware Back,
        // including additions, renames, moves and duplicates.
        renderPackPage();
        Track track = workingPack.groups[group].get(trackIndex);

        trackScreen.clear();
        trackScreen.setTitle(safe(track.name));
        trackScreen.addItem(new BigTextMenuElement(ownerActivity,
                getString(R.string.editor_track_points) + ": " + track.points.size() + "\n" +
                getString(R.string.editor_start_finish) + ": " +
                (track.startIndex + 1) + " / " + (track.finishIndex + 1)
        ));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_edit_track), this::openTrackEditor));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_rename_track), this::renameTrack));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_move_track), this::moveTrack));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_move_up), () -> moveTrackOrder(-1)));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_move_down), () -> moveTrackOrder(1)));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_duplicate_track), this::duplicateTrack));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_delete_track), this::deleteTrack));
        trackScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.back), () -> show(packScreen)));
        show(trackScreen);
    }

    private void openTrackEditor() {
        final Track track = workingPack.groups[workingGroup].get(workingTrack);
        editorView = new MapEditorView(getGDActivity(), track);
        editorView.setClipboard(rangeClipboard);
        editorView.setMinimumHeight(dp(480));

        trackEditorScreen.clear();
        trackEditorScreen.setTitle(safe(track.name));
        trackEditorScreen.addItem(new TextMenuElement(ownerActivity,getString(R.string.editor_canvas_hint)));
        trackEditorScreen.addItem(new EditorViewMenuElement(editorView));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_undo), () -> {
            if (!editorView.undo()) showAlert(getString(R.string.editor_undo), getString(R.string.editor_history_empty), null);
        }));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_redo), () -> {
            if (!editorView.redo()) showAlert(getString(R.string.editor_redo), getString(R.string.editor_history_empty), null);
        }));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_select_mode), () -> setEditorMode(MapEditorView.MODE_SELECT)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_add_mode), () -> setEditorMode(MapEditorView.MODE_ADD)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_delete_mode), () -> setEditorMode(MapEditorView.MODE_DELETE)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_range_start), () -> editResult(editorView.markRange())));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_range_clear), editorView::clearRange));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_copy_range), () -> {if(editorView.copyRange())rangeClipboard=editorView.getClipboard();else editResult(false);}));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_paste_range), () -> editResult(editorView.pasteRange())));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_mirror_x), () -> editResult(editorView.transformRange(true,true,0,0))));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_mirror_y), () -> editResult(editorView.transformRange(true,false,0,0))));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_translate), () -> askPair(R.string.editor_translate, "0,0", (x,y) -> editResult(editorView.transformRange(false,false,x,y)))));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_grid), this::chooseGrid));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_marker_heights), () -> askPair(R.string.editor_marker_heights, track.startY+","+track.finishY, (x,y) -> editResult(editorView.setMarkerHeights(x,y)))));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_validate), () -> validateTrack(track,false)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_test), () -> validateTrack(track,true)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_generate), this::generateTrack));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_set_start), this::setStartMarker));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_set_finish), this::setFinishMarker));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_zoom_in), () -> editorView.zoomBy(1.35f)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_zoom_out), () -> editorView.zoomBy(0.74f)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_fit), editorView::fitTrack));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_save_track), () -> showTrack(workingGroup, workingTrack)));
        trackEditorScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.back), () -> show(trackScreen)));
        show(trackEditorScreen);
    }

    private void editResult(boolean ok) {
        if(!ok) showAlert(getString(R.string.error),getString(R.string.editor_operation_invalid),null);
    }
    private interface PairCallback {void apply(int x,int y);}
    private void askPair(int title,String value,PairCallback callback){
        askText(getString(title),value,text -> {
            try {
                String[] parts=text.split(",",-1);
                if(parts.length!=2)throw new NumberFormatException();
                callback.apply(Integer.parseInt(parts[0].trim()),Integer.parseInt(parts[1].trim()));
            }catch(NumberFormatException e){editResult(false);}
        });
    }
    private void chooseGrid(){
        GDActivity gd=getGDActivity();
        final MapEditorView view=editorView;
        final org.happysanta.gd.Helpers.UiGuard guard=dialogGuard();
        gd.runOnUiThread(() -> {
            if(!guard.isValid()||view!=editorView)return;
            new AlertDialog.Builder(gd).setTitle(R.string.editor_grid)
                .setItems(new String[]{"0","1","5","10","20"},(d,i)->{if(guard.isValid()&&view==editorView)view.setGrid(new int[]{0,1,5,10,20}[i]);})
                .setNegativeButton(android.R.string.cancel,null).show();
        });
    }
    private void generateTrack(){
        askText(getString(R.string.editor_seed),"42",value -> {
            try {
                long seed=Long.parseLong(value.trim());
                showConfirm(getString(R.string.editor_generate),getString(R.string.editor_generate_confirm),()->editorView.generate(seed),null);
            }catch(NumberFormatException e){editResult(false);}
        });
    }
    private boolean duplicateGeometry(Track track){
        for(int group=0;group<LevelPackEditor.GROUPS;group++)for(Track other:workingPack.groups[group]){
            if(other==track||other.points.size()!=track.points.size()||other.startIndex!=track.startIndex
                    ||other.finishIndex!=track.finishIndex||other.startY!=track.startY||other.finishY!=track.finishY)continue;
            boolean same=true;
            for(int i=0;i<track.points.size();i++)if(other.points.get(i).x!=track.points.get(i).x||other.points.get(i).y!=track.points.get(i).y){same=false;break;}
            if(same)return true;
        }
        return false;
    }
    private void validateTrack(Track track,boolean test){
        int[] xy=editorView.geometry();
        if(!EditorGeometry.markers(xy,track.startIndex,track.finishIndex,track.startY,track.finishY)){
            showAlert(getString(R.string.error),getString(R.string.editor_validation_failed),null);return;
        }
        String report=getString(R.string.editor_validation_ok);
        boolean warning=EditorGeometry.warning(xy,track.startIndex,track.startY);
        if(warning)report+="\n"+getString(R.string.editor_validation_warning);
        if(duplicateGeometry(track))report+="\n"+getString(R.string.editor_duplicate_warning);
        if(test){
            Track copy=track.copy();
            showConfirm(getString(R.string.editor_test),report,()->getGameMenu().requestEditorTest(copy,trackEditorScreen),null);
        }else showAlert(getString(R.string.editor_validate),report,null);
    }

    private void setEditorMode(int mode) {
        if (editorView != null) {
            editorView.setMode(mode);
        }
    }

    private void setStartMarker() {
        if (editorView == null || editorView.getSelectedIndex() < 0) {
            showAlert(getString(R.string.editor_set_start), getString(R.string.editor_select_point_first), null);
            return;
        }
        Track track = workingPack.groups[workingGroup].get(workingTrack);
        int selected = editorView.getSelectedIndex();
        if (selected >= track.finishIndex) {
            showAlert(getString(R.string.editor_set_start), getString(R.string.editor_start_before_finish), null);
            return;
        }
        editorView.setSelectedMarker(true);
    }

    private void setFinishMarker() {
        if (editorView == null || editorView.getSelectedIndex() < 0) {
            showAlert(getString(R.string.editor_set_finish), getString(R.string.editor_select_point_first), null);
            return;
        }
        Track track = workingPack.groups[workingGroup].get(workingTrack);
        int selected = editorView.getSelectedIndex();
        if (selected <= track.startIndex) {
            showAlert(getString(R.string.editor_set_finish), getString(R.string.editor_finish_after_start), null);
            return;
        }
        editorView.setSelectedMarker(false);
    }

    private void renamePack() {
        askText(getString(R.string.editor_rename_pack), workingPack.name, value -> {
            workingPack.name = value;
            showPack();
        });
    }

    private void renameAuthor() {
        askText(getString(R.string.editor_edit_author), workingPack.author, value -> {
            workingPack.author = value;
            showPack();
        });
    }

    private void renameTrack() {
        Track track = workingPack.groups[workingGroup].get(workingTrack);
        askText(getString(R.string.editor_rename_track), track.name, value -> {
            track.name = value;
            showTrack(workingGroup, workingTrack);
        });
    }

    private void addTrack() {
        chooseGroup(group -> {
            if (workingPack.groups[group].size() >= 16384) {
                showAlert(getString(R.string.error), getString(R.string.editor_too_many_tracks), null);
                return;
            }
            Track track = LevelPackEditor.createDefaultTrack(uniqueTrackName(getString(R.string.editor_new_track)));
            workingPack.groups[group].add(track);
            showTrack(group, workingPack.groups[group].size() - 1);
        });
    }

    private void moveTrack() {
        chooseGroup(group -> {
            if (group == workingGroup) {
                return;
            }

            if (workingPack.groups[group].size() >= 16384) {
                showAlert(getString(R.string.error), getString(R.string.editor_too_many_tracks), null);
                return;
            }

            if (workingGroup < 3 && workingPack.groups[workingGroup].size() <= 1) {
                showAlert(getString(R.string.error), getString(R.string.editor_cannot_delete_last), null);
                return;
            }

            Track track = workingPack.groups[workingGroup].remove(workingTrack);
            workingPack.groups[group].add(track);
            showTrack(group, workingPack.groups[group].size() - 1);
        });
    }

    private void moveTrackOrder(int direction) {
        ArrayList<Track> tracks = workingPack.groups[workingGroup];
        int target = workingTrack + direction;
        if (target < 0 || target >= tracks.size()) {
            return;
        }

        Track temp = tracks.get(workingTrack);
        tracks.set(workingTrack, tracks.get(target));
        tracks.set(target, temp);
        workingTrack = target;
        showTrack(workingGroup, workingTrack);
    }

    private void duplicateTrack() {
        ArrayList<Track> tracks = workingPack.groups[workingGroup];
        if (tracks.size() >= 16384) {
            showAlert(getString(R.string.error), getString(R.string.editor_too_many_tracks), null);
            return;
        }

        Track copy = tracks.get(workingTrack).copy();
        copy.name = uniqueTrackName(copy.name + " " + getString(R.string.editor_copy_suffix));
        tracks.add(workingTrack + 1, copy);
        showTrack(workingGroup, workingTrack + 1);
    }

    private void deleteTrack() {
        if (workingPack.groups[workingGroup].size() <= (workingGroup < 3 ? 1 : 0)) {
            showAlert(getString(R.string.error), getString(R.string.editor_cannot_delete_last), null);
            return;
        }

        showConfirm(
                getString(R.string.editor_delete_track),
                getString(R.string.editor_delete_confirmation),
                () -> {
                    workingPack.groups[workingGroup].remove(workingTrack);
                    showPack();
                },
                null
        );
    }

    private void openLibrary() {
        renderLibraryRows(null,0);
        show(libraryScreen);
        searchTracks();
    }

    private void searchTracks() {
        // Do not allow an older search result to rebuild the screen beneath a new dialog.
        readGeneration.incrementAndGet();
        askText(getString(R.string.editor_search_title), lastSearch, value -> {
            lastSearch = value.trim();
            renderLibrary();
        });
    }

    private void renderLibrary() {
        final String query=lastSearch,needle=query.toLowerCase(Locale.ROOT);
        final long draftId=workingLevelId;
        final String[] difficulty=getStringArray(R.array.difficulty);
        // Inspect only the UI-owned draft here. The worker never traverses its mutable lists.
        final ArrayList<TrackRef> local=new ArrayList<>();
        if(workingPack!=null)collectTracks(local,workingPack.name,workingPack,needle,difficulty);
        renderLibraryRows(null,R.string.please_wait);
        requestRead(current->findTracks(needle,draftId,difficulty,local,current),
                rows->renderLibraryRows(rows,0),()->renderLibraryRows(null,R.string.error));
    }

    private void renderLibraryRows(ArrayList<TrackRef> results,int status){
        renderLibraryRows(results,status,0);
    }

    private void renderLibraryRows(ArrayList<TrackRef> results,int status,int requestedPage) {
        libraryScreen.clear();
        libraryScreen.setTitle(getString(R.string.editor_track_library));
        libraryScreen.addItem(new BigTextMenuElement(ownerActivity,
                getString(R.string.editor_library_hint) + "\n" +
                getString(R.string.editor_search_for) + ": " + safe(lastSearch)
        ));
        if(status!=0)libraryScreen.addItem(new TextMenuElement(ownerActivity,getString(status)));
        if(results!=null){
            if(results.isEmpty())libraryScreen.addItem(new TextMenuElement(ownerActivity,getString(R.string.editor_no_tracks_found)));
            else{
                EditorPage page=new EditorPage(results.size(),requestedPage);
                addPageControls(libraryScreen,page,index->renderLibraryRows(results,status,index));
                for(int i=page.start;i<page.end;i++){
                    final TrackRef result=results.get(i);
                    libraryScreen.addItem(new EditorActionMenuElement(ownerActivity,
                            result.packName+" / "+result.difficulty+" / "+result.track.name,
                            ()->addLibraryTrack(result)));
                }
            }
        }
        libraryScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_new_search), this::searchTracks));
        libraryScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.editor_download_mods), this::openModsFromLibrary));
        libraryScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.install_mrg), this::importMrg));
        libraryScreen.addItem(new EditorActionMenuElement(ownerActivity,getString(R.string.back), () -> show(packScreen)));
        if(getGameMenu().getCurrentMenu()==libraryScreen)libraryScreen.highlightElement();
    }

    private static void collectTracks(ArrayList<TrackRef> result,String packName,Pack source,String needle,String[] difficulty){
        for(int group=0;group<LevelPackEditor.GROUPS;group++){
            for(int i=0;i<source.groups[group].size();i++){
                if(result.size()>=LIBRARY_LIMIT)return;
                Track track=source.groups[group].get(i);
                if(needle.isEmpty()||track.name.toLowerCase(Locale.ROOT).contains(needle))
                    result.add(new TrackRef(packName,difficulty[group],track,group,i));
            }
        }
    }

    private ArrayList<TrackRef> findTracks(String needle,long draftId,String[] difficulty,
                                          ArrayList<TrackRef> local,java.util.function.BooleanSupplier current){
        ArrayList<TrackRef> result=new ArrayList<>(local);
        if(result.size()>=LIBRARY_LIMIT||!current.getAsBoolean())return result;
        Level[] packs=levelsManager.getAllInstalledLevels();
        for(Level pack:packs){
            if(!current.getAsBoolean()||result.size()>=LIBRARY_LIMIT)break;
            if(pack.getId()==draftId)continue;
            try{
                Pack source=levelsManager.readPack(pack);
                if(!current.getAsBoolean())break;
                collectTracks(result,pack.getName(),source,needle,difficulty);
            }catch(Exception ignored){
                // One unavailable pack must not hide matches from the remaining packs.
            }
        }
        return result;
    }

    private void addLibraryTrack(TrackRef ref) {
        if (ref == null || ref.track == null || workingPack == null) {
            return;
        }

        chooseGroup(group -> {
            if (workingPack.groups[group].size() >= 16384) {
                showAlert(getString(R.string.error), getString(R.string.editor_too_many_tracks), null);
                return;
            }
            Track copy = ref.track.copy();
            copy.name = uniqueTrackName(copy.name);
            workingPack.groups[group].add(copy);
            showTrack(group, workingPack.groups[group].size() - 1);
        });
    }

    private String uniqueTrackName(String name) {
        String base = name == null || name.isEmpty() ? getString(R.string.editor_new_track) : name;
        String candidate = base;
        int counter = 2;

        while (containsTrackName(candidate)) {
            candidate = base + " (" + counter + ")";
            counter++;
        }
        return candidate;
    }

    private boolean containsTrackName(String name) {
        for (int group = 0; group < LevelPackEditor.GROUPS; group++) {
            for (Track track : workingPack.groups[group]) {
                if (track.name.equalsIgnoreCase(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void openMods() {
        getGameMenu().openModCatalog();
    }

    private void openModsFromLibrary() {
        getGameMenu().openModCatalog();
    }

    private void importMrg() {
        getGDActivity().openMrgFilePicker();
    }

    private void confirmOverwrite(){
        showConfirm(getString(R.string.editor_overwrite),getString(R.string.editor_overwrite_warning),()->savePack(false,false),null);
    }

    private void savePack(boolean thenLoad, boolean asCopy) {
        if (!ownerLive() || workingPack == null) return;
        getGameMenu().requestEditorSave(this,dialogGuard(),workingPack,asCopy?0:workingLevelId,thenLoad);
    }

    void onPackSaved(Pack draft,long savedId){
        if(ownerLive()&&workingPack==draft)workingLevelId=savedId;
    }

    void showSavedPack(Pack draft){
        if(ownerLive()&&workingPack==draft)
            showAlert(getString(R.string.editor_saved),getString(R.string.editor_saved_text),()->{
                if(ownerLive()&&workingPack==draft&&getGameMenu().getCurrentMenu()==packScreen)showPack();
            });
    }

    private void usePack() {
        showConfirm(getString(R.string.editor_use_pack), getString(R.string.editor_use_copy_notice), () -> savePack(true,true), null);
    }

    private void askText(String title, String value, final TextCallback callback) {
        GDActivity activity = getGDActivity();
        final org.happysanta.gd.Helpers.UiGuard guard=dialogGuard();
        activity.runOnUiThread(() -> {
            if(!guard.isValid())return;
            final EditText input = new EditText(activity);
            input.setSingleLine(true);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            input.setText(value == null ? "" : value);
            input.setSelection(input.length());

            new AlertDialog.Builder(activity)
                    .setTitle(title)
                    .setView(input)
                    .setPositiveButton(getString(R.string.ok), (dialog, which) -> {
                        if(!guard.isValid())return;
                        String text = input.getText().toString().trim();
                        if (text.isEmpty()) {
                            text = getString(R.string.editor_new_track);
                        }
                        callback.onText(text);
                    })
                    .setNegativeButton(getString(R.string.cancel), null)
                    .show();

            input.requestFocus();
        });
    }

    private void chooseGroup(final GroupCallback callback) {
        final org.happysanta.gd.Helpers.UiGuard guard=dialogGuard();
        if(!guard.isValid())return;
        final String[] groups = getStringArray(R.array.difficulty);
        new AlertDialog.Builder(getGDActivity())
                .setTitle(getString(R.string.editor_choose_difficulty))
                .setSingleChoiceItems(groups, -1, (dialog, which) -> {
                    dialog.dismiss();
                    if(guard.isValid())callback.onGroup(which);
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void show(MenuScreen screen) {
        if(ownerLive())getGameMenu().setCurrentMenu(screen, false);
    }

    private String counts(Level level) {
        return level.getCountEasy() + " / " + level.getCountMedium() + " / " +
                level.getCountHard() + " / " + level.getCountEndless();
    }

    private String counts(Pack pack) {
        return pack.groups[0].size() + " / " + pack.groups[1].size() + " / " +
                pack.groups[2].size() + " / " + pack.groups[3].size();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private int dp(int value) {
        return Math.round(value * getGDActivity().getResources().getDisplayMetrics().density);
    }

    String message(Throwable throwable) {
        return throwable == null || throwable.getMessage() == null
                ? getString(R.string.error)
                : throwable.getMessage();
    }

    private interface TextCallback {
        void onText(String value);
    }

    private interface GroupCallback {
        void onGroup(int group);
    }

    private static final class TrackRef {
        final String packName;
        final String difficulty;
        final Track track;
        final int group;
        final int trackIndex;

        TrackRef(String packName, String difficulty, Track track, int group, int trackIndex) {
            this.packName = packName;
            this.difficulty = difficulty;
            this.track = track;
            this.group = group;
            this.trackIndex = trackIndex;
        }
    }
}
