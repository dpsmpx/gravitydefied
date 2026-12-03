package org.happysanta.gd;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Surface;

/** UI-thread sensor subscription. Only active in focused foreground gameplay. */
final class TiltInput {
    private final GDActivity activity;
    private final SensorManager sensors;
    private final Handler handler;
    private Session session;
    TiltInput(GDActivity activity) {
        this.activity=activity;
        sensors=(SensorManager)activity.getSystemService(Context.SENSOR_SERVICE);
        handler=new Handler(activity.getMainLooper());
    }
    boolean available() {
        return sensors!=null&&(sensors.getDefaultSensor(Sensor.TYPE_GRAVITY)!=null||
            sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)!=null);
    }
    void start() {
        if(session!=null||!available()||!activity.canUseTilt())return;
        Session next=new Session();
        session=next;
        if(!register(next,Sensor.TYPE_GRAVITY)&&!register(next,Sensor.TYPE_ACCELEROMETER)){
            stop();return;
        }
        handler.postDelayed(next,250);
    }
    private boolean register(Session listener,int type) {
        Sensor sensor=sensors.getDefaultSensor(type);
        return sensor!=null&&sensors.registerListener(listener,sensor,33333,handler);
    }
    void stop() {
        Session previous=session;
        session=null;
        if(previous!=null){
            sensors.unregisterListener(previous);
            handler.removeCallbacks(previous);
        }
        activity.publishTilt(0);
    }
    private final class Session implements SensorEventListener,Runnable {
        private final TiltSteering steering=new TiltSteering();
        private long last=SystemClock.elapsedRealtime();
        private int rotation=-1;
        private int mask;
        private void publish(int next) {
            if(mask!=next){mask=next;activity.publishTilt(next);}
        }
        @Override public void onSensorChanged(SensorEvent event) {
            if(session!=this)return;
            if(!activity.canUseTilt()){stop();return;}
            if(event.values.length<3){steering.reset();publish(0);return;}
            long now=SystemClock.elapsedRealtime();
            if(now-last>600){steering.reset();publish(0);}
            last=now;
            int current=activity.getWindowManager().getDefaultDisplay().getRotation();
            if(current!=rotation){rotation=current;steering.reset();publish(0);}
            float x=event.values[0],y=event.values[1],z=event.values[2];
            // Android acceleration points opposite physical tilt; remap for natural landscape devices.
            float horizontal=current==Surface.ROTATION_90?-y:current==Surface.ROTATION_180?x:
                current==Surface.ROTATION_270?y:-x;
            float other=(current==Surface.ROTATION_90||current==Surface.ROTATION_270)?x:y;
            publish(steering.sample(horizontal,other,z,Settings.getInputOption()));
        }
        @Override public void onAccuracyChanged(Sensor sensor,int accuracy) {
            // Gravity and accelerometer drivers may report unreliable accuracy indefinitely.
            // Sample magnitude and stability provide the validity gate instead.
        }
        @Override public void run() {
            if(session!=this)return;
            if(!activity.canUseTilt()){stop();return;}
            if(SystemClock.elapsedRealtime()-last>600){steering.reset();publish(0);}
            handler.postDelayed(this,250);
        }
    }
}
