package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.graphics.drawable.Drawable;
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
import org.happysanta.gd.Game.ReplayNavigation;
import org.happysanta.gd.Levels.Level;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Replay;
import org.happysanta.gd.Storage.ReplayCodec;

import java.util.Locale;

/** Read-only 2D replay viewer. Draws recorded poses, not a resimulation. */
public final class ReplayViewerDialog {
    private ReplayViewerDialog() {}

    public static void show(GDActivity activity, Level track, ReplayCodec.Saved saved) {
        if (!activity.ownsLiveUi() || saved == null || saved.replay.isEmpty()) return;
        Replay replay = saved.replay;
        int duration = replay.frames.get(replay.frames.size()-1).timeMs;
        ReplayPlayback clock = new ReplayPlayback(duration);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int height = Math.max(100, activity.getResources().getDisplayMetrics().heightPixels / 3);
        Preview preview = new Preview(activity, track, replay,saved.identity.league);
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
                new String[]{"0.25×","0.5×", "1×", "1.5×","2×"});
        speedAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        speed.setAdapter(speedAdapter);
        speed.setSelection(2);
        speed.setContentDescription(activity.getString(R.string.replay_speed));
        buttons.addView(speed, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(buttons);
        LinearLayout navigation=new LinearLayout(activity);
        Button previous=new Button(activity),next=new Button(activity);
        previous.setText(R.string.replay_previous_frame);next.setText(R.string.replay_next_frame);
        navigation.addView(previous,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        navigation.addView(next,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        root.addView(navigation);
        CheckBox sprites=new CheckBox(activity);
        sprites.setText(R.string.replay_sprites);sprites.setChecked(true);
        sprites.setOnCheckedChangeListener((button,checked)->{preview.sprites=checked;preview.invalidate();});
        root.addView(sprites);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(R.string.replay_view)
                .setView(root).setNegativeButton(R.string.back, null).create();
        Runnable update = new Runnable() {
            @Override public void run() {
                preview.removeCallbacks(this);
                if (!dialog.isShowing()) return;
                if (!activity.ownsLiveUi()) { dialog.dismiss(); return; }
                int position = (int)clock.position(SystemClock.elapsedRealtime());
                preview.position = position;
                preview.invalidate();
                seek.setProgress(position);
                time.setText(format(position) + " / " + format(duration));
                play.setText(clock.isPlaying() ? R.string.replay_pause : R.string.replay_play);
                if (clock.isPlaying()) preview.postDelayed(this, 33);
            }
        };
        Runnable pause=()->{
            clock.pause(SystemClock.elapsedRealtime());
            preview.removeCallbacks(update);
            if(dialog.isShowing())update.run();
        };
        preview.onFocusLost=pause;
        previous.setOnClickListener(v->{
            pause.run();
            long now=SystemClock.elapsedRealtime();
            clock.seek(ReplayNavigation.step(replay,(int)clock.position(now),false),now);update.run();
        });
        next.setOnClickListener(v->{
            pause.run();
            long now=SystemClock.elapsedRealtime();
            clock.seek(ReplayNavigation.step(replay,(int)clock.position(now),true),now);update.run();
        });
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
                clock.setSpeed(new double[]{.25,.5,1,1.5,2}[index], SystemClock.elapsedRealtime());
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        Application app=activity.getApplication();
        Application.ActivityLifecycleCallbacks lifecycle=new Application.ActivityLifecycleCallbacks(){
            @Override public void onActivityCreated(Activity a,Bundle b){}
            @Override public void onActivityStarted(Activity a){}
            @Override public void onActivityResumed(Activity a){}
            @Override public void onActivityPaused(Activity a){if(a==activity)pause.run();}
            @Override public void onActivityStopped(Activity a){if(a==activity)pause.run();}
            @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
            @Override public void onActivityDestroyed(Activity a){if(a==activity)dialog.dismiss();}
        };
        dialog.setOnDismissListener(d -> {
            clock.pause(SystemClock.elapsedRealtime());preview.removeCallbacks(update);
            preview.onFocusLost=null;app.unregisterActivityLifecycleCallbacks(lifecycle);
        });
        dialog.show();
        app.registerActivityLifecycleCallbacks(lifecycle);
        update.run();
    }

    private static String format(int ms) {
        return String.format(Locale.ROOT, "%d:%02d.%02d", ms/60000, ms/1000%60, ms/10%100);
    }

    private static final class Preview extends View {
        private final Level track;
        private final Replay replay;
        private final Replay.Pose pose = new Replay.Pose();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int position;
        private double cx, cy;
        private float scale;
        boolean sprites=true;
        Runnable onFocusLost;
        private final Drawable frontWheel,rearWheel,helmet,body,arm,leg;
        Preview(Context context, Level track, Replay replay,int league) {
            super(context);
            this.track = track;
            this.replay = replay;
            frontWheel=context.getDrawable(league>=2?R.drawable.s_wheel1:R.drawable.s_wheel2);
            rearWheel=context.getDrawable(league>=1?R.drawable.s_wheel1:R.drawable.s_wheel2);
            helmet=context.getDrawable(R.drawable.s_helmet);body=context.getDrawable(R.drawable.s_bluebody);
            arm=context.getDrawable(R.drawable.s_bluearm);leg=context.getDrawable(R.drawable.s_blueleg);
        }
        @Override public void onWindowFocusChanged(boolean focused){
            super.onWindowFocusChanged(focused);if(!focused&&onFocusLost!=null)onFocusLost.run();
        }
        @Override protected void onDetachedFromWindow(){
            if(onFocusLost!=null)onFocusLost.run();super.onDetachedFromWindow();
        }
        private void sprite(Canvas canvas,Drawable image,float x,float y,float width,float height,float angle){
            if(image==null)return;
            int save=canvas.save();canvas.translate(x,y);canvas.rotate(angle);
            image.setBounds(Math.round(-width/2),Math.round(-height/2),Math.round(width/2),Math.round(height/2));
            image.draw(canvas);canvas.restoreToCount(save);
        }
        private void limb(Canvas canvas,Drawable image,Replay.Pose f,int a,int b,float width){
            float ax=fx(f,a),ay=fy(f,a),bx=fx(f,b),by=fy(f,b);
            float length=(float)Math.hypot(bx-ax,by-ay);
            sprite(canvas,image,(ax+bx)/2,(ay+by)/2,Math.max(2,length),Math.max(2,width),
                (float)Math.toDegrees(Math.atan2(by-ay,bx-ax)));
        }
        private void drawSprites(Canvas canvas,Replay.Pose f){
            float diameter=Math.max(6,scale*2.6f);
            sprite(canvas,frontWheel,fx(f,1),fy(f,1),diameter,diameter,(float)-Math.toDegrees(f.angle[1]/65536.0));
            sprite(canvas,rearWheel,fx(f,2),fy(f,2),diameter,diameter,(float)-Math.toDegrees(f.angle[2]/65536.0));
            limb(canvas,leg,f,4,0,scale*.8f);limb(canvas,body,f,0,5,scale*1.2f);
            limb(canvas,arm,f,5,3,scale*.7f);
            float head=Math.max(4,scale*1.6f);
            sprite(canvas,helmet,fx(f,5),fy(f,5),head,head,(float)-Math.toDegrees(f.angle[0]/65536.0));
        }
        private float x(double world) { return getWidth()*.5f + (float)((world-cx)*scale); }
        private float y(double world) { return getHeight()*.45f - (float)((world-cy)*scale); }
        private float fx(Replay.Pose f, int i) { return x(f.x[i]/65536.0); }
        private float fy(Replay.Pose f, int i) { return y(f.y[i]/65536.0); }
        private void line(Canvas canvas, Replay.Pose f, int a, int b) {
            canvas.drawLine(fx(f,a),fy(f,a),fx(f,b),fy(f,b),p);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            org.happysanta.gd.GamePalette palette = ((GDActivity)getContext()).palette();
            canvas.drawColor(palette.dark() ? palette.surface : Color.rgb(248,248,248));
            if (!replay.samplePoseAt(position, pose)) return;
            Replay.Pose f = pose;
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
            if(sprites){drawSprites(canvas,f);return;}
            canvas.drawCircle(fx(f,1),fy(f,1),Math.max(3,scale*1.3f),p);
            canvas.drawCircle(fx(f,2),fy(f,2),Math.max(3,scale*1.3f),p);
            p.setStyle(Paint.Style.FILL);
            canvas.drawCircle(fx(f,5),fy(f,5),Math.max(3,scale*.65f),p);
        }
    }
}
