package org.happysanta.gd;

/** Converts analog stick to classic digital directions. UI-thread owned, neutral-armed. */
public final class StickDirections {
    private int x,y;
    private boolean armed;
    private static float clean(float v){return Float.isNaN(v)||Float.isInfinite(v)?0:Math.max(-1,Math.min(1,v));}
    private static int axis(float value,float flat,int previous){
        float press=Math.max(.55f,Math.min(.9f,flat+.12f));
        float release=Math.max(.35f,Math.min(press-.05f,flat+.04f));
        if(value>=press)return 1;
        if(value<=-press)return -1;
        if(previous==1&&value>release)return 1;
        if(previous==-1&&value<-release)return -1;
        return 0;
    }
    public int sample(float horizontal,float vertical,float flatX,float flatY){
        horizontal=clean(horizontal);vertical=clean(vertical);
        flatX=Math.max(0,clean(flatX));flatY=Math.max(0,clean(flatY));
        if(!armed){
            if(Math.abs(horizontal)<=Math.max(.35f,flatX)&&Math.abs(vertical)<=Math.max(.35f,flatY))armed=true;
            return 0;
        }
        x=axis(horizontal,flatX,x);y=axis(vertical,flatY,y);
        return (x<0?1<<3:x>0?1<<5:0)|(y<0?1<<1:y>0?1<<7:0);
    }
}
