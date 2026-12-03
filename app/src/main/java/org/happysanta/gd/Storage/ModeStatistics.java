package org.happysanta.gd.Storage;

import android.content.Context;
import android.content.SharedPreferences;
import org.happysanta.gd.Game.SpeedrunSession;

/** Separate local statistics. Never writes classic records, unlocks, achievements or history. */
public final class ModeStatistics {
    private static final Object LOCK=new Object();
    private final SharedPreferences preferences;
    public ModeStatistics(Context context){
        preferences=context.getApplicationContext().getSharedPreferences("GDModeStatistics_v1",Context.MODE_PRIVATE);
    }
    private long get(String key){return preferences.getLong(key,0);}
    private void add(SharedPreferences.Editor editor,String key,long value){
        long old=Math.max(0,get(key)),delta=Math.max(0,value);
        editor.putLong(key,delta>Long.MAX_VALUE-old?Long.MAX_VALUE:old+delta);
    }
    public void startTraining(){
        synchronized(LOCK){SharedPreferences.Editor e=preferences.edit();add(e,"training_attempts",1);e.apply();}
    }
    public void endTraining(PlayerStatistics.Outcome outcome,long elapsed){
        synchronized(LOCK){
            SharedPreferences.Editor e=preferences.edit();
            add(e,outcome==PlayerStatistics.Outcome.FINISH?"training_finishes":
                outcome==PlayerStatistics.Outcome.CRASH?"training_crashes":"training_abandoned",1);
            add(e,"training_millis",elapsed);e.apply();
        }
    }
    public void checkpoint(boolean restore){
        synchronized(LOCK){
            SharedPreferences.Editor e=preferences.edit();
            add(e,restore?"training_restores":"training_checkpoints",1);e.apply();
        }
    }
    public void startSpeedrun(){
        synchronized(LOCK){SharedPreferences.Editor e=preferences.edit();add(e,"speedrun_started",1);e.apply();}
    }
    public void endSpeedrun(SpeedrunSession session){
        synchronized(LOCK){
            SpeedrunSession.Summary summary=session.takeSummary();
            if(summary==null)return;
            SharedPreferences.Editor e=preferences.edit();
            add(e,summary.finished?"speedrun_finished":"speedrun_aborted",1);
            add(e,"speedrun_tracks",summary.tracks);
            add(e,"speedrun_crashes",summary.crashes);
            add(e,"speedrun_millis",summary.elapsedMillis);e.apply();
        }
    }
    public Snapshot snapshot(){
        synchronized(LOCK){return new Snapshot(this);}
    }
    public static final class Snapshot{
        public final long trainingAttempts,trainingFinishes,trainingCrashes,trainingAbandoned,trainingMillis,checkpoints,restores;
        public final long speedrunStarted,speedrunFinished,speedrunAborted,speedrunTracks,speedrunCrashes,speedrunMillis;
        private Snapshot(ModeStatistics s){
            trainingAttempts=s.get("training_attempts");trainingFinishes=s.get("training_finishes");
            trainingCrashes=s.get("training_crashes");trainingAbandoned=s.get("training_abandoned");
            trainingMillis=s.get("training_millis");checkpoints=s.get("training_checkpoints");restores=s.get("training_restores");
            speedrunStarted=s.get("speedrun_started");speedrunFinished=s.get("speedrun_finished");speedrunAborted=s.get("speedrun_aborted");
            speedrunTracks=s.get("speedrun_tracks");speedrunCrashes=s.get("speedrun_crashes");speedrunMillis=s.get("speedrun_millis");
        }
    }
}
