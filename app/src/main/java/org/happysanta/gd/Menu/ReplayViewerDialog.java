package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Game.ReplayPlayback;
import org.happysanta.gd.Levels.Level;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Replay;
import org.happysanta.gd.Storage.ReplayCodec;

import java.util.Locale;

/** Read-only 2D replay viewer. Draws recorded poses, not a resimulation. */
public final class ReplayViewerDialog {
    private ReplayViewerDialog() {}

    public static void show(GDActivity activity, Level track, ReplayCodec.Saved saved) {
        Replay replay = saved.replay;
        int duration = replay.frames.get(replay.frames.size()-1).timeMs;
        ReplayPlayback clock = new ReplayPlayback(duration);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int height = Math.max(100, activity.getResources().getDisplayMetrics().heightPixels / 3);
        Preview preview = new Preview(activity, track, replay);
        root.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
        TextView time = new TextView(activity);
        time.setGravity(android.view.Gravity.CENTER);
        root.addView(time);
        SeekBar seek = new SeekBar(activity);
        seek.setMax(Math.max(1, duration));
        root.addView(seek);
        LinearLayout buttons = new LinearLayout(activity);
        Button play = new Button(activity);
        play.setText(R.string.replay_play);
        buttons.addView(play, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Spinner speed = new Spinner(activity);
        ArrayAdapter<String> speedAdapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item,
                new String[]{"0.5×", "1×", "2×"});
        speedAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        speed.setAdapter(speedAdapter);
        speed.setSelection(1);
        speed.setContentDescription(activity.getString(R.string.replay_speed));
        buttons.addView(speed, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(buttons);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(R.string.replay_view)
                .setView(root).setNegativeButton(R.string.back, null).create();
        Runnable update = new Runnable() {
            @Override public void run() {
                if (!dialog.isShowing()) return;
                int position = (int)clock.position(SystemClock.elapsedRealtime());
                preview.position = position;
                preview.invalidate();
                seek.setProgress(position);
                time.setText(format(position) + " / " + format(duration));
                play.setText(clock.isPlaying() ? R.string.replay_pause : R.string.replay_play);
                if (clock.isPlaying()) preview.postDelayed(this, 33);
            }
        };
        play.setOnClickListener(v -> {
            long now = SystemClock.elapsedRealtime();
            if (clock.isPlaying()) clock.pause(now); else clock.play(now);
            preview.removeCallbacks(update);
            update.run();
        });
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar s) {
                clock.pause(SystemClock.elapsedRealtime());
                preview.removeCallbacks(update);
            }
            @Override public void onStopTrackingTouch(SeekBar s) {}
            @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) { clock.seek(progress, SystemClock.elapsedRealtime()); update.run(); }
            }
        });
        speed.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View v, int index, long id) {
                clock.setSpeed(index == 0 ? .5 : index == 2 ? 2 : 1, SystemClock.elapsedRealtime());
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        dialog.setOnDismissListener(d -> { clock.pause(SystemClock.elapsedRealtime()); preview.removeCallbacks(update); });
        dialog.show();
        update.run();
    }

    private static String format(int ms) {
        return String.format(Locale.ROOT, "%d:%02d.%02d", ms/60000, ms/1000%60, ms/10%100);
    }

    private static final class Preview extends View {
        private final Level track;
        private final Replay replay;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int position;
        private double cx, cy;
        private float scale;
        Preview(Context context, Level track, Replay replay) {
            super(context);
            this.track = track;
            this.replay = replay;
        }
        private float x(double world) { return getWidth()*.5f + (float)((world-cx)*scale); }
        private float y(double world) { return getHeight()*.45f - (float)((world-cy)*scale); }
        private float fx(Replay.Frame f, int i) { return x(f.x[i]/65536.0); }
        private float fy(Replay.Frame f, int i) { return y(f.y[i]/65536.0); }
        private void line(Canvas canvas, Replay.Frame f, int a, int b) {
            canvas.drawLine(fx(f,a),fy(f,a),fx(f,b),fy(f,b),p);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            org.happysanta.gd.GamePalette palette = org.happysanta.gd.GDActivity.shared.palette();
            canvas.drawColor(palette.dark() ? palette.surface : Color.rgb(248,248,248));
            Replay.Frame f = replay.getFrameAt(position);
            if (f == null) return;
            cx = f.x[0]/65536.0;
            cy = f.y[0]/65536.0;
            scale = Math.max(1, Math.min(getWidth()/60f, getHeight()/35f));
            p.setColor(palette.dark() ? palette.terrain : Color.rgb(70,80,85)); p.setStrokeWidth(2);
            p.setStyle(Paint.Style.STROKE);
            double min = cx - getWidth()/scale/2, max = cx + getWidth()/scale/2;
            int lo=0, hi=track.pointsCount;
            while (lo<hi) {
                int mid=(lo+hi)>>>1;
                if (track.points[mid][0]/32768.0 < min) lo=mid+1; else hi=mid;
            }
            for (int i=Math.max(0,lo-1);i+1<track.pointsCount;i++) {
                int[] a=track.points[i], b=track.points[i+1];
                if (a[0]/32768.0>max) break;
                canvas.drawLine(x(a[0]/32768.0),y(a[1]/32768.0),
                        x(b[0]/32768.0),y(b[1]/32768.0),p);
            }
            p.setColor(palette.dark() ? palette.editorTrack : Color.rgb(30,90,160)); p.setStrokeWidth(3);
            line(canvas,f,0,1); line(canvas,f,0,2); line(canvas,f,1,3);
            line(canvas,f,2,4); line(canvas,f,3,4); line(canvas,f,3,5); line(canvas,f,4,5);
            canvas.drawCircle(fx(f,1),fy(f,1),Math.max(3,scale*1.3f),p);
            canvas.drawCircle(fx(f,2),fy(f,2),Math.max(3,scale*1.3f),p);
            p.setStyle(Paint.Style.FILL);
            canvas.drawCircle(fx(f,5),fy(f,5),Math.max(3,scale*.65f),p);
        }
    }
}
