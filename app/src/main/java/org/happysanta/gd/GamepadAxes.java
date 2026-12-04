package org.happysanta.gd;

/** Independent, neutral-armed axis groups; digital output matches the original integrator. */
public final class GamepadAxes {
    private final StickDirections left=new StickDirections(), right=new StickDirections(), hat=new StickDirections(), triggers=new StickDirections();
    public int sample(float x,float y,float fx,float fy,float rx,float frx,float hx,float hy,float brake,float gas,boolean sticks,boolean menu){
        int l=left.sample(sticks?x:0,sticks?y:0,fx,fy);
        int r=right.sample(sticks?rx:0,0,frx,0);
        int h=hat.sample(hx,hy,0,0);
        // Keep throttle and brake independent even when simultaneously held.
        int t=triggers.sample(gas,brake,0,0);
        int drive=(t&(1<<5))!=0?1<<1:0;
        if((t&(1<<7))!=0)drive|=1<<7;
        return l|r|h|(menu?0:drive);
    }
    public static float trigger(float value,float min,float max){
        if(Float.isNaN(value)||Float.isInfinite(value)||Float.isNaN(min)||Float.isInfinite(min)||Float.isNaN(max)||Float.isInfinite(max)||max<=min)return 0;
        return Math.max(0,Math.min(1,(value-min)/(max-min)));
    }
}
