package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import org.happysanta.gd.Levels.MrgValidator;
import org.happysanta.gd.Levels.TrackIndexCache;
import java.io.File;
import org.happysanta.gd.Storage.Level;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Game.TrackCatalog;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.PlayerStatistics;
import org.happysanta.gd.Storage.TrackCatalogStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Virtualized list for installed packs; inspection is read-only and off the UI thread. */
final class TrackBrowserDialog {
    interface Selection { void select(long packId, TrackCatalog.Entry entry, java.util.function.Consumer<Boolean> completion); }
    private boolean selecting;
    private final GDActivity activity;
    private final long packId;
    private final String[] difficulties;
    private final List<TrackCatalog.Entry> indexed;
    private final long[] packIds;
    private final String[] packLabels;
    private final int skipped;
    private final boolean truncated;
    private final Selection selection;
    private final TrackCatalogStore store;
    private final Map<String, ?> progress;
    private final List<TrackCatalog.Entry> entries = new ArrayList<>();
    private List<TrackCatalog.Entry> visible = new ArrayList<>();
    private EditText search;
    private Spinner group, filter, sort, pack;
    private TextView count;
    private ArrayAdapter<String> rows;
    private AlertDialog dialog;

    private TrackBrowserDialog(GDActivity activity,long packId,String[] difficulties,List<TrackCatalog.Entry> indexed,
                               LinkedHashMap<Long,String> packs,int skipped,boolean truncated,Selection selection) {
        this.activity=activity;this.packId=packId;this.difficulties=difficulties;this.indexed=indexed;
        this.skipped=skipped;this.truncated=truncated;this.selection=selection;
        packIds=new long[packs.size()+1];packLabels=new String[packIds.length];
        packLabels[0]=activity.getString(R.string.catalog_all_packs);
        int i=1;for(Map.Entry<Long,String> p:packs.entrySet()){
            packIds[i]=p.getKey();packLabels[i++]=p.getValue()+" (#"+p.getKey()+")";
        }
        store=new TrackCatalogStore(activity);
        progress=new PlayerStatistics(activity).catalogSnapshot();
        rebuild();
    }

    /** Active pack is indexed first and keeps its classic unlock and name semantics. */
    static void open(GDActivity activity,long packId,String[][] names,String[] difficulties,
                     int unlockedGroup,int[] unlockedTracks,Selection selection){
        AtomicBoolean cancelled=new AtomicBoolean(false);
        ProgressDialog loading=new ProgressDialog(activity);
        loading.setMessage(activity.getString(R.string.catalog_indexing));loading.setIndeterminate(true);
        loading.setCancelable(true);loading.setOnCancelListener(d->cancelled.set(true));loading.show();
        final String[][] activeNames=new String[names.length][];
        for(int g=0;g<names.length;g++)activeNames[g]=names[g]==null?null:names[g].clone();
        new Thread(()->{
            TrackIndexCache cache=new TrackIndexCache(new File(activity.getCacheDir(),"track-index-v1"));
            List<TrackCatalog.Entry> indexed=new ArrayList<>();
            LinkedHashMap<Long,String> packs=new LinkedHashMap<>();
            int skipped=0;boolean truncated=false;
            try{
                Level current=activity.levelsManager.getCurrentLevel();
                String activeLabel=current.getName();
                MrgValidator.Inspection currentInfo=inspect(activity,packId,cache);
                packs.put(packId,activeLabel);
                append(indexed,packId,activeLabel,activeNames,difficulties,unlockedGroup,unlockedTracks,currentInfo,true);
                for(Level level:activity.levelsManager.getAllInstalledLevels()){
                    if(cancelled.get())return;
                    if(level.getId()==packId)continue;
                    MrgValidator.Inspection info=inspect(activity,level.getId(),cache);
                    if(info==null){skipped++;continue;}
                    int total=0;for(int g=0;g<4;g++)total+=info.header.getCount(g);
                    if(indexed.size()+total>100000){truncated=true;break;}
                    packs.put(level.getId(),level.getName());
                    append(indexed,level.getId(),level.getName(),info.header.getNames(),difficulties,
                            level.getUnlockedLevels(),level.getUnlockedAll().clone(),info,false);
                }
            }catch(Exception e){skipped++;}
            final int missing=skipped;final boolean limited=truncated;
            activity.runOnUiThread(()->{
                if(activity.isFinishing()||activity.isDestroyed()||cancelled.get())return;
                loading.dismiss();
                if(indexed.isEmpty()){
                    new AlertDialog.Builder(activity).setMessage(R.string.catalog_selection_failed).setPositiveButton(android.R.string.ok,null).show();
                    return;
                }
                new TrackBrowserDialog(activity,packId,difficulties,indexed,packs,missing,limited,selection).show();
            });
        },"InstalledTrackIndex").start();
    }
    private static MrgValidator.Inspection inspect(GDActivity activity,long id,TrackIndexCache cache){
        try(InputStream input=activity.levelsManager.openPackBytes(id)){
            return cache.inspect(MrgValidator.readBounded(input));
        }catch(Exception e){return null;}
    }
    private static void append(List<TrackCatalog.Entry> entries,long packId,String packName,String[][] names,
                               String[] difficulties,int unlockedGroup,int[] unlockedTracks,MrgValidator.Inspection info,boolean active){
        for(int g=0;g<names.length&&g<difficulties.length&&g<unlockedTracks.length;g++){
            if(names[g]==null)continue;
            for(int t=0;t<names[g].length;t++){
                String name=names[g][t]==null?"":names[g][t];
                MrgValidator.TrackInfo metrics=info!=null&&g<info.tracks.length&&t<info.tracks[g].length?info.tracks[g][t]:null;
                entries.add(new TrackCatalog.Entry(packId,packName,g,t,name,difficulties[g],PlayerStatistics.geometryKey(packId,g,metrics==null?null:metrics.geometry),
                    g<=unlockedGroup&&t<=unlockedTracks[g]&&(active||metrics!=null),false,false,0,0,
                    metrics==null?null:metrics.geometry,metrics==null?-1:metrics.length));
            }
        }
    }

    private static long number(Map<String, ?> map, String key) {
        Object value = map.get(key);
        return value instanceof Number ? ((Number)value).longValue() : 0L;
    }

    private void rebuild() {
        Map<String, ?> local = store.snapshot();
        entries.clear();
        for(TrackCatalog.Entry e:indexed){
            String stats=e.key==null?"unverified_empty_":e.key;
            entries.add(new TrackCatalog.Entry(e.packId,e.packName,e.group,e.track,e.name,e.difficulty,e.key,e.unlocked,
                e.key!=null&&Boolean.TRUE.equals(local.get("favorite:"+e.key)),number(progress,stats+"finishes")>0,
                e.key==null?0:number(local,"recent:"+e.key),number(progress,stats+"bestMillis"),e.geometry,e.length));
        }
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private Spinner spinner(String[] labels) {
        Spinner spinner = new Spinner(activity);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
    }

    void show() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(4), dp(16), 0);
        search = new EditText(activity);
        search.setSingleLine(true);
        search.setHint(R.string.catalog_search);
        root.addView(search);
        String[] groups = new String[difficulties.length + 1];
        groups[0] = activity.getString(R.string.catalog_all_groups);
        System.arraycopy(difficulties, 0, groups, 1, difficulties.length);
        pack=spinner(packLabels);
        pack.setContentDescription(s(R.string.catalog_all_packs));
        root.addView(pack);
        group = spinner(groups);
        filter = spinner(new String[]{s(R.string.catalog_all), s(R.string.catalog_unlocked),
                s(R.string.catalog_favorites), s(R.string.catalog_recent),
                s(R.string.catalog_completed), s(R.string.catalog_not_completed)});
        sort = spinner(new String[]{s(R.string.catalog_order), s(R.string.catalog_name),
                s(R.string.catalog_recent), s(R.string.catalog_best),s(R.string.catalog_length)});
        group.setContentDescription(s(R.string.catalog_all_groups));
        filter.setContentDescription(s(R.string.catalog_filter));
        sort.setContentDescription(s(R.string.catalog_sort));
        root.addView(group);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(filter, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(sort, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(row);
        count = new TextView(activity);
        root.addView(count);
        ListView list = new ListView(activity);
        rows = new ArrayAdapter<>(activity, android.R.layout.simple_list_item_1, new ArrayList<>());
        list.setAdapter(rows);
        int height = Math.max(dp(100), Math.min(dp(320), activity.getResources().getDisplayMetrics().heightPixels / 3));
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
        root.setFocusableInTouchMode(true);
        root.requestFocus();
        AdapterView.OnItemSelectedListener changed = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { refresh(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        pack.setOnItemSelectedListener(changed);
        group.setOnItemSelectedListener(changed);
        filter.setOnItemSelectedListener(changed);
        sort.setOnItemSelectedListener(changed);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < visible.size()) showEntry(visible.get(position));
        });
        dialog = new AlertDialog.Builder(activity).setTitle(R.string.catalog_title)
                .setView(root).setNegativeButton(R.string.back, null)
                .setNeutralButton(R.string.catalog_random, null).create();
        dialog.show();
        if (dialog.getWindow() != null)
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            TrackCatalog.Entry entry = TrackCatalog.randomUnlocked(visible, new Random());
            if (entry == null) new AlertDialog.Builder(activity).setMessage(R.string.catalog_no_unlocked)
                    .setPositiveButton(android.R.string.ok, null).show();
            else select(entry);
        });
        refresh();
    }

    private String s(int id) { return activity.getString(id); }
    private void refresh() {
        if (rows == null || pack.getSelectedItemPosition()<0 || group.getSelectedItemPosition() < 0 ||
                filter.getSelectedItemPosition() < 0 || sort.getSelectedItemPosition() < 0) return;
        visible = TrackCatalog.query(entries, search.getText().toString(), group.getSelectedItemPosition() - 1,
                TrackCatalog.Filter.values()[filter.getSelectedItemPosition()],
                TrackCatalog.Sort.values()[sort.getSelectedItemPosition()],packIds[pack.getSelectedItemPosition()]);
        rows.setNotifyOnChange(false);
        rows.clear();
        for (TrackCatalog.Entry e : visible) rows.add((e.favorite ? "★ " : "") +
                (e.unlocked ? "" : "[ " + s(R.string.catalog_locked) + " ] ") +
                (e.completed ? "✓ " : "") + e.name + " · " + e.difficulty +
                (e.bestMillis > 0 ? " · " + formatTime(e.bestMillis) : "")+"\n"+e.packName+
                (e.length>=0?" · "+activity.getString(R.string.catalog_length_value,Math.round(e.length)):""));
        rows.notifyDataSetChanged();
        count.setText(activity.getString(R.string.catalog_count, visible.size(), entries.size())+
                (skipped>0?" · "+activity.getString(R.string.catalog_skipped_packs,skipped):"")+
                (truncated?" · "+s(R.string.catalog_index_limit):""));
    }

    private static String formatTime(long ms) {
        return String.format(java.util.Locale.ROOT, "%d:%02d.%02d", ms / 60000,
                (ms / 1000) % 60, (ms / 10) % 100);
    }

    private void showEntry(TrackCatalog.Entry e) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity).setTitle(e.name)
                .setMessage(e.packName+"\n"+e.difficulty + "\n" + s(e.unlocked ? R.string.catalog_unlocked : R.string.catalog_locked)+
                        (e.length>=0?"\n"+activity.getString(R.string.catalog_length_value,Math.round(e.length)):""))
                .setNegativeButton(R.string.back, null);
        String legacy=TrackCatalog.key(e.packId,e.group,e.track,e.name);
        Map<String,?> local=store.snapshot();
        if(Boolean.TRUE.equals(local.get("favorite:"+legacy))||number(local,"recent:"+legacy)>0||
                number(progress,PlayerStatistics.trackKey(e.packId,e.group,e.track)+"attempts")>0)
            builder.setMessage(e.packName+"\n"+e.difficulty+"\n"+s(e.unlocked?R.string.catalog_unlocked:R.string.catalog_locked)+
                (e.length>=0?"\n"+activity.getString(R.string.catalog_length_value,Math.round(e.length)):"")+
                "\n"+s(R.string.catalog_legacy_history));
        if(e.key!=null)builder.setNeutralButton(e.favorite?R.string.catalog_remove_favorite:R.string.catalog_add_favorite,
                (d,w)->{store.setFavorite(e.key,!e.favorite);rebuild();refresh();});
        if (e.unlocked) builder.setPositiveButton(R.string.catalog_select, (d, w) -> select(e));
        builder.show();
    }

    private void select(TrackCatalog.Entry e) {
        if(e.packId!=packId){
            new AlertDialog.Builder(activity).setTitle(e.packName).setMessage(R.string.catalog_switch_pack_notice)
                    .setPositiveButton(android.R.string.ok,(d,w)->commitSelection(e)).setNegativeButton(android.R.string.cancel,null).show();
        }else commitSelection(e);
    }
    private void commitSelection(TrackCatalog.Entry e){
        if(selecting||!dialog.isShowing()||!activity.alive||activity.isFinishing()||activity.isDestroyed())return;
        selecting=true;
        dialog.setCancelable(false);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
        selection.select(e.packId,e,success->{
            selecting=false;
            if(!activity.alive||activity.isFinishing()||activity.isDestroyed()||!dialog.isShowing())return;
            if(success){dialog.dismiss();return;}
            dialog.setCancelable(true);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(true);
            new AlertDialog.Builder(activity).setMessage(R.string.catalog_selection_failed)
                .setPositiveButton(android.R.string.ok,null).show();
        });
    }
}
