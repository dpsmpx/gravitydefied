package org.happysanta.gd.Menu;

import android.app.AlertDialog;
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

/** Virtualized list for the active pack; browsing never loads or changes tracks. */
final class TrackBrowserDialog {
    interface Selection { boolean select(long packId, TrackCatalog.Entry entry); }
    private final GDActivity activity;
    private final long packId;
    private final String[][] names;
    private final String[] difficulties;
    private final int unlockedGroup;
    private final int[] unlockedTracks;
    private final Selection selection;
    private final TrackCatalogStore store;
    private final Map<String, ?> progress;
    private final List<TrackCatalog.Entry> entries = new ArrayList<>();
    private List<TrackCatalog.Entry> visible = new ArrayList<>();
    private EditText search;
    private Spinner group, filter, sort;
    private TextView count;
    private ArrayAdapter<String> rows;
    private AlertDialog dialog;

    TrackBrowserDialog(GDActivity activity, long packId, String[][] names, String[] difficulties,
                       int unlockedGroup, int[] unlockedTracks, Selection selection) {
        this.activity = activity; this.packId = packId; this.names = names;
        this.difficulties = difficulties; this.unlockedGroup = unlockedGroup;
        this.unlockedTracks = unlockedTracks; this.selection = selection;
        store = new TrackCatalogStore(activity);
        progress = new PlayerStatistics(activity).catalogSnapshot();
        rebuild();
    }

    private static long number(Map<String, ?> map, String key) {
        Object value = map.get(key);
        return value instanceof Number ? ((Number)value).longValue() : 0L;
    }

    private void rebuild() {
        Map<String, ?> local = store.snapshot();
        entries.clear();
        for (int g = 0; g < names.length && g < difficulties.length && g < unlockedTracks.length; g++) {
            if (names[g] == null) continue;
            for (int t = 0; t < names[g].length; t++) {
                String name = names[g][t] == null ? "" : names[g][t];
                String key = TrackCatalog.key(packId, g, t, name);
                String stats = PlayerStatistics.trackKey(packId, g, t);
                entries.add(new TrackCatalog.Entry(g, t, name, difficulties[g], key,
                        g <= unlockedGroup && t <= unlockedTracks[g],
                        Boolean.TRUE.equals(local.get("favorite:" + key)),
                        number(progress, stats + "finishes") > 0,
                        number(local, "recent:" + key), number(progress, stats + "bestMillis")));
            }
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
        group = spinner(groups);
        filter = spinner(new String[]{s(R.string.catalog_all), s(R.string.catalog_unlocked),
                s(R.string.catalog_favorites), s(R.string.catalog_recent),
                s(R.string.catalog_completed), s(R.string.catalog_not_completed)});
        sort = spinner(new String[]{s(R.string.catalog_order), s(R.string.catalog_name),
                s(R.string.catalog_recent), s(R.string.catalog_best)});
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
        if (rows == null || group.getSelectedItemPosition() < 0 ||
                filter.getSelectedItemPosition() < 0 || sort.getSelectedItemPosition() < 0) return;
        visible = TrackCatalog.query(entries, search.getText().toString(), group.getSelectedItemPosition() - 1,
                TrackCatalog.Filter.values()[filter.getSelectedItemPosition()],
                TrackCatalog.Sort.values()[sort.getSelectedItemPosition()]);
        rows.setNotifyOnChange(false);
        rows.clear();
        for (TrackCatalog.Entry e : visible) rows.add((e.favorite ? "★ " : "") +
                (e.unlocked ? "" : "[ " + s(R.string.catalog_locked) + " ] ") +
                (e.completed ? "✓ " : "") + e.name + " · " + e.difficulty +
                (e.bestMillis > 0 ? " · " + formatTime(e.bestMillis) : ""));
        rows.notifyDataSetChanged();
        count.setText(activity.getString(R.string.catalog_count, visible.size(), entries.size()));
    }

    private static String formatTime(long ms) {
        return String.format(java.util.Locale.ROOT, "%d:%02d.%02d", ms / 60000,
                (ms / 1000) % 60, (ms / 10) % 100);
    }

    private void showEntry(TrackCatalog.Entry e) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity).setTitle(e.name)
                .setMessage(e.difficulty + "\n" + s(e.unlocked ? R.string.catalog_unlocked : R.string.catalog_locked))
                .setNegativeButton(R.string.back, null)
                .setNeutralButton(e.favorite ? R.string.catalog_remove_favorite : R.string.catalog_add_favorite,
                        (d, w) -> { store.setFavorite(e.key, !e.favorite); rebuild(); refresh(); });
        if (e.unlocked) builder.setPositiveButton(R.string.catalog_select, (d, w) -> select(e));
        builder.show();
    }

    private void select(TrackCatalog.Entry e) {
        if (selection.select(packId, e)) dialog.dismiss();
        else new AlertDialog.Builder(activity).setMessage(R.string.catalog_selection_failed)
                .setPositiveButton(android.R.string.ok, null).show();
    }
}
