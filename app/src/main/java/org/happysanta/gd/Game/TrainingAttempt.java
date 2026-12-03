package org.happysanta.gd.Game;

/** One training attempt; editor/arcade and speedrun are not training attempts. */
public final class TrainingAttempt {
    private boolean active;
    public synchronized boolean begin(boolean training,boolean arcade,boolean editor,boolean speedrun){
        if(active||!training||arcade||editor||speedrun)return false;
        active=true;return true;
    }
    public synchronized boolean end(){
        if(!active)return false;
        active=false;return true;
    }
}
