package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.*;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Helpers;
import org.happysanta.gd.R;
import org.happysanta.gd.Settings;
import org.happysanta.gd.TouchLayoutProfile;

/** Transactional settings: Cancel leaves the persistent profile untouched. */
public final class TouchLayoutDialog {
    private final GDActivity activity;
    private TouchLayoutProfile draft;
    private SeekBar size, opacity, width;
    private Spinner alignment;
    private TextView sizeLabel, opacityLabel, widthLabel;
    private Preview preview;
    private boolean binding;
    public TouchLayoutDialog(GDActivity activity) {
        this.activity = activity;
        draft = Settings.getTouchLayout();
    }
    public void show() {
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        int padding = Helpers.getDp(16);
        body.setPadding(padding, padding, padding, padding);
        TextView info = new TextView(activity);
        info.setText(R.string.touch_layout_hint);
        body.addView(info);
        preview = new Preview();
        body.addView(preview, new LinearLayout.LayoutParams(-1, Helpers.getDp(160)));
        sizeLabel = label(body);
        size = slider(body, 65);
        opacityLabel = label(body);
        opacity = slider(body, 80);
        widthLabel = label(body);
        width = slider(body, 35);
        TextView positionLabel = label(body);
        positionLabel.setText(R.string.touch_alignment);
        alignment = new Spinner(activity);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item,
                new String[]{activity.getString(R.string.touch_left), activity.getString(R.string.touch_center),
                        activity.getString(R.string.touch_right)});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        alignment.setAdapter(adapter);
        body.addView(alignment);
        alignment.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View v, int position, long id) { updateDraft(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        preset(body, R.string.touch_classic, TouchLayoutProfile.CLASSIC);
        preset(body, R.string.touch_compact, TouchLayoutProfile.COMPACT);
        preset(body, R.string.touch_left_handed, TouchLayoutProfile.LEFT_HANDED);
        bind();
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(body);
        new AlertDialog.Builder(activity).setTitle(R.string.touch_layout)
                .setView(scroll).setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, which) -> {
                    updateDraft();
                    Settings.setTouchLayout(draft);
                }).show();
    }
    private TextView label(LinearLayout body) {
        TextView label = new TextView(activity);
        body.addView(label);
        return label;
    }
    private SeekBar slider(LinearLayout body, int max) {
        SeekBar bar = new SeekBar(activity);
        bar.setMax(max);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) updateDraft();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        body.addView(bar);
        return bar;
    }
    private void preset(LinearLayout body, int title, TouchLayoutProfile profile) {
        Button button = new Button(activity);
        button.setText(title);
        button.setOnClickListener(v -> { draft = profile; bind(); });
        body.addView(button);
    }
    private void bind() {
        binding = true;
        size.setProgress(draft.size - 60);
        opacity.setProgress(draft.opacity - 20);
        width.setProgress(draft.width - 65);
        alignment.setSelection(draft.alignment);
        binding = false;
        refresh();
    }
    private void updateDraft() {
        if (binding || alignment == null || width == null || preview == null) return;
        draft = new TouchLayoutProfile(60 + size.getProgress(), 20 + opacity.getProgress(),
                65 + width.getProgress(), alignment.getSelectedItemPosition());
        refresh();
    }
    private void refresh() {
        sizeLabel.setText(activity.getString(R.string.touch_size, draft.size));
        opacityLabel.setText(activity.getString(R.string.touch_opacity, draft.opacity));
        widthLabel.setText(activity.getString(R.string.touch_width, draft.width));
        preview.invalidate();
    }
    private final class Preview extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Preview() {
            super(activity);
            setContentDescription(activity.getString(R.string.touch_preview));
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawColor(0xffdce6ee);
            int w = draft.layoutWidth(getWidth());
            float x = draft.alignment == TouchLayoutProfile.LEFT ? 0 :
                    draft.alignment == TouchLayoutProfile.RIGHT ? getWidth() - w : (getWidth() - w) / 2f;
            float h = getHeight() * .65f * draft.size / 100f;
            float y = getHeight() - h;
            float gap = Helpers.getDp(3);
            int alpha = Math.round(draft.alpha() * 255);
            for (int i = 0; i < 9; i++) {
                float l = x + w * (i % 3) / 3f, t = y + h * (i / 3) / 3f;
                paint.setColor(0xfffafafa);
                paint.setAlpha(alpha);
                canvas.drawRect(l + gap, t + gap, l + w / 3f - gap, t + h / 3f - gap, paint);
                paint.setColor(0xff202020);
                paint.setAlpha(alpha);
                paint.setTextSize(Helpers.getDp(14));
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(String.valueOf(i + 1), l + w / 6f, t + h / 6f - (paint.ascent() + paint.descent()) / 2f, paint);
            }
        }
    }
}
