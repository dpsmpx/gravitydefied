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
    private SeekBar size, opacity, width, spacing, lift;
    private final CheckBox[] visible = new CheckBox[9];
    private Spinner alignment;
    private TextView sizeLabel, opacityLabel, widthLabel, spacingLabel, liftLabel;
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
        spacingLabel = label(body);
        spacing = slider(body, 12);
        liftLabel = label(body);
        lift = slider(body, 96);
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
        TextView visibilityHint = label(body);
        visibilityHint.setText(R.string.touch_visibility_hint);
        for (int i = 0; i < 3; i++) {
            LinearLayout row = new LinearLayout(activity);
            for (int j = 0; j < 3; j++) {
                int key = i * 3 + j;
                CheckBox box = new CheckBox(activity);
                box.setText(String.valueOf(key + 1));
                box.setContentDescription(activity.getString(R.string.touch_key_visible, key + 1));
                visible[key] = box;
                row.addView(box, new LinearLayout.LayoutParams(0, -2, 1));
                box.setOnCheckedChangeListener((button, checked) -> updateDraft());
            }
            body.addView(row);
        }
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
        spacing.setProgress(draft.spacing);
        lift.setProgress(draft.lift);
        alignment.setSelection(draft.alignment);
        for (int i = 0; i < 9; i++) visible[i].setChecked(draft.visible(i));
        binding = false;
        refresh();
    }
    private void updateDraft() {
        if (binding || alignment == null || visible[8] == null || preview == null) return;
        int mask = 0;
        for (int i = 0; i < 9; i++) if (visible[i].isChecked()) mask |= 1 << i;
        draft = new TouchLayoutProfile(60 + size.getProgress(), 20 + opacity.getProgress(),
                65 + width.getProgress(), alignment.getSelectedItemPosition(), spacing.getProgress(), lift.getProgress(), mask);
        refresh();
    }
    private void refresh() {
        sizeLabel.setText(activity.getString(R.string.touch_size, draft.size));
        opacityLabel.setText(activity.getString(R.string.touch_opacity, draft.opacity));
        widthLabel.setText(activity.getString(R.string.touch_width, draft.width));
        spacingLabel.setText(activity.getString(R.string.touch_spacing, draft.spacing));
        liftLabel.setText(activity.getString(R.string.touch_lift, draft.lift));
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
            canvas.drawColor(activity.palette().dark() ? activity.palette().background : 0xffdce6ee);
            int w = draft.layoutWidth(getWidth());
            float x = draft.alignment == TouchLayoutProfile.LEFT ? 0 :
                    draft.alignment == TouchLayoutProfile.RIGHT ? getWidth() - w : (getWidth() - w) / 2f;
            float h = getHeight() * .65f * draft.size / 100f;
            float y = Math.max(0, getHeight() - h - getHeight() * .18f * draft.lift / 96f);
            float gap = Math.min(h / 12f, Helpers.getDp(draft.spacing) / 2f);
            int alpha = Math.round(draft.alpha() * 255);
            for (int i = 0; i < 9; i++) {
                float l = x + w * (i % 3) / 3f, t = y + h * (i / 3) / 3f;
                if (draft.visible(i)) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(activity.palette().dark() ? activity.palette().surface : 0xfffafafa);
                    paint.setAlpha(alpha);
                    canvas.drawRect(l + gap, t + gap, l + w / 3f - gap, t + h / 3f - gap, paint);
                    paint.setColor(activity.palette().dark() ? activity.palette().text : 0xff202020);
                    paint.setAlpha(alpha);
                } else {
                    // Show invisible hit zones as outlines in the editor only.
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setColor(0xff78909c);
                    paint.setStrokeWidth(Helpers.getDp(1));
                    canvas.drawRect(l + gap, t + gap, l + w / 3f - gap, t + h / 3f - gap, paint);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xff78909c);
                }
                paint.setTextSize(Helpers.getDp(14));
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(String.valueOf(i + 1), l + w / 6f, t + h / 6f - (paint.ascent() + paint.descent()) / 2f, paint);
            }
        }
    }
}
