package org.happysanta.gd.Levels;

import java.util.Arrays;
import java.util.Random;

/** Raw MRG geometry operations. Results are new arrays; failed edits never mutate the source. */
public final class EditorGeometry {
    // Level.unpackInt shifts raw coordinates by 16 before dividing by 8.
    public static final int LIMIT=32767, MAX_POINTS=32767;
    private EditorGeometry() {}
    /** Bounds over sorted point X values without materializing another coordinate array. */
    public static boolean strictlyIncreasingX(int count,java.util.function.IntUnaryOperator x){
        for(int i=1;i<count;i++)if(x.applyAsInt(i)<=x.applyAsInt(i-1))return false;
        return true;
    }
    public static int lowerBoundX(int count,java.util.function.IntUnaryOperator x,float value){
        int lo=0,hi=count;
        while(lo<hi){
            int mid=lo+(hi-lo)/2;
            if(x.applyAsInt(mid)<value)lo=mid+1;else hi=mid;
        }
        return lo;
    }
    public static int upperBoundX(int count,java.util.function.IntUnaryOperator x,float value){
        int lo=0,hi=count;
        while(lo<hi){
            int mid=lo+(hi-lo)/2;
            if(x.applyAsInt(mid)<=value)lo=mid+1;else hi=mid;
        }
        return lo;
    }
    public static int snap(float value,int grid) {
        long v=grid>0 ? Math.round(value/grid)*(long)grid : Math.round(value);
        return (int)Math.max(-LIMIT,Math.min(LIMIT,v));
    }
    public static boolean valid(int[] xy) {
        if(xy==null || xy.length<4 || (xy.length&1)!=0 || xy.length/2>MAX_POINTS) return false;
        for(int i=0;i<xy.length;i++) if(Math.abs((long)xy[i])>LIMIT) return false;
        for(int i=2;i<xy.length;i+=2) if(xy[i]<=xy[i-2]) return false;
        return true;
    }
    public static boolean markers(int[] xy,int start,int finish,int startY,int finishY) {
        return valid(xy)&&start>=0&&finish>start&&finish<xy.length/2
                &&Math.abs((long)startY)<=LIMIT&&Math.abs((long)finishY)<=LIMIT;
    }
    private static boolean range(int[] xy,int lo,int hi) {return valid(xy)&&lo>=0&&hi>=lo&&hi<xy.length/2;}
    public static int[] copy(int[] xy,int lo,int hi) {
        if(!range(xy,lo,hi)) return null;
        return Arrays.copyOfRange(xy,lo*2,(hi+1)*2);
    }
    /** Insert after anchor, translating copied points and moving the suffix right as needed. */
    public static int[] paste(int[] xy,int anchor,int[] clip) {
        if(!range(xy,anchor,anchor)||clip==null||clip.length<2||(clip.length&1)!=0
                ||(long)xy.length+clip.length>2L*MAX_POINTS) return null;
        int n=clip.length/2, at=2*(anchor+1);
        long dx=(long)xy[anchor*2]+10-clip[0], dy=(long)xy[anchor*2+1]-clip[1];
        long last=(long)clip[clip.length-2]+dx;
        long shift=at<xy.length?Math.max(0,last+10-xy[at]):0;
        int[] out=Arrays.copyOf(xy,xy.length+clip.length);
        for(int i=0;i<n;i++) {
            long x=clip[2*i]+dx,y=clip[2*i+1]+dy;
            if(Math.abs(x)>LIMIT||Math.abs(y)>LIMIT) return null;
            out[at+2*i]=(int)x;out[at+2*i+1]=(int)y;
        }
        for(int i=at;i<xy.length;i+=2) {
            long x=xy[i]+shift;
            if(Math.abs(x)>LIMIT) return null;
            out[i+clip.length]=(int)x;out[i+clip.length+1]=xy[i+1];
        }
        return valid(out)?out:null;
    }
    /** Mirror within bounding box; horizontal mirror reverses order to retain increasing X. */
    public static int[] mirror(int[] xy,int lo,int hi,boolean horizontal) {
        if(!range(xy,lo,hi)) return null;
        int[] out=xy.clone();
        int min=xy[2*lo+1],max=min;
        for(int i=lo;i<=hi;i++){min=Math.min(min,xy[2*i+1]);max=Math.max(max,xy[2*i+1]);}
        for(int i=lo;i<=hi;i++) {
            int from=horizontal?hi-(i-lo):i;
            out[2*i]=horizontal?xy[2*lo]+xy[2*hi]-xy[2*from]:xy[2*i];
            out[2*i+1]=horizontal?xy[2*from+1]:min+max-xy[2*i+1];
        }
        return valid(out)?out:null;
    }
    public static int[] translate(int[] xy,int lo,int hi,int dx,int dy) {
        if(!range(xy,lo,hi)) return null;
        int[] out=xy.clone();
        for(int i=lo;i<=hi;i++) {
            long x=(long)xy[2*i]+dx,y=(long)xy[2*i+1]+dy;
            if(Math.abs(x)>LIMIT||Math.abs(y)>LIMIT) return null;
            out[2*i]=(int)x;out[2*i+1]=(int)y;
        }
        return valid(out)?out:null;
    }
    /** Deterministic gentle rolling terrain with flat approach/finish. Not a solvability proof. */
    public static int[] generate(long seed) {
        Random random=new Random(seed);
        int[] out=new int[160];int y=0, slope=0;
        for(int i=0;i<80;i++) {
            if(i>=5&&i<74){slope=Math.max(-5,Math.min(5,slope+random.nextInt(5)-2));y+=slope;}
            out[2*i]=i*16;out[2*i+1]=y;
        }
        return out;
    }
    public static final int EASY=0, MEDIUM=1, HARD=2;
    public static int normalizeDifficulty(int difficulty) {
        return difficulty>=EASY&&difficulty<=HARD?difficulty:MEDIUM;
    }
    /** The medium preset intentionally preserves the v1 seed-to-geometry mapping. */
    public static int[] generate(long seed,int difficulty) {
        difficulty=normalizeDifficulty(difficulty);
        if(difficulty==MEDIUM)return generate(seed);
        Random random=new Random(seed);
        int count=difficulty==EASY?64:100;
        int step=difficulty==EASY?20:14;
        int limit=difficulty==EASY?3:10;
        int change=difficulty==EASY?1:3;
        int[] out=new int[count*2];int y=0,slope=0;
        for(int i=0;i<count;i++){
            if(i>=5&&i<count-6){
                slope=Math.max(-limit,Math.min(limit,slope+random.nextInt(2*change+1)-change));
                y+=slope;
            }
            out[2*i]=i*step;out[2*i+1]=y;
        }
        return out;
    }
    /** Steep segments and low spawn clearance are warnings, not a proof of failure. */
    public static boolean warning(int[] xy,int start,int startY) {
        if(!valid(xy)||start<0||start>=xy.length/2) return true;
        if(startY-xy[start*2+1]<8 || start==0 || start>=xy.length/2-2) return true;
        for(int i=2;i<xy.length;i+=2) if(Math.abs(xy[i+1]-xy[i-1])>2L*(xy[i]-xy[i-2])) return true;
        return false;
    }
}
