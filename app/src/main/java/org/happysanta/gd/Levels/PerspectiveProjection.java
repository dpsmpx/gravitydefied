package org.happysanta.gd.Levels;

/** Rendering only. Same classic approximate norm, with wide arithmetic and a zero guard. */
public final class PerspectiveProjection {
    private PerspectiveProjection(){}
    public static final int EYE_HEIGHT=0x320000;
    private static long denominator(long dx,long dy){
        long a=Math.abs(dx),b=Math.abs(dy);
        return ((64448L*Math.max(a,b)>>16)+(28224L*Math.min(a,b)>>16))>>2;
    }
    private static int shift(long delta,long denominator){
        if(denominator==0)return 0;
        return (int)((delta*65536L)/denominator);
    }
    public static int offsetX(int x,int y,int eyeX,int eyeY){
        long dx=(long)eyeX-x,dy=(long)eyeY+EYE_HEIGHT-y;
        return shift(dx,denominator(dx,dy));
    }
    public static int offsetY(int x,int y,int eyeX,int eyeY){
        long dx=(long)eyeX-x,dy=(long)eyeY+EYE_HEIGHT-y;
        return shift(dy,denominator(dx,dy));
    }
    public static int screen(long fixed){return (int)(fixed>>13);}
    public static int backX(int x,int y,int eyeX,int eyeY){return screen((long)x+offsetX(x,y,eyeX,eyeY));}
    public static int backY(int x,int y,int eyeX,int eyeY){return screen((long)y+offsetY(x,y,eyeX,eyeY));}
    public static int bikeOffsetY(int x,int y,int eyeX,int eyeY){
        return (screen(y)-backY(x,y,eyeX,eyeY))/2;
    }
    public static int segment(int[][] points,int count,int x){
        if(points==null||count<2||count>points.length)return -1;
        if(x<points[0][0]||x>points[count-1][0])return -1;
        int lo=0,hi=count-1;
        while(hi-lo>1){int mid=(lo+hi)>>>1;if(points[mid][0]<=x)lo=mid;else hi=mid;}
        return lo;
    }
    /** Match the classic front-terrain scan, including the final segment at/beyond the right edge. */
    public static int firstVisibleSegment(int[][] points,int count,int x){
        if(points==null||count<2||count>points.length)return -1;
        if(x<=points[0][0])return 0;
        if(x>=points[count-1][0])return count-2;
        return segment(points,count,x);
    }
    private static long interpolate(long a,long b,long x,long left,long right){
        if(right<=left)return a;
        return a+Math.round((b-a)*((double)(x-left)/(right-left)));
    }
    public static long surfaceY(int[][] p,int segment,int x){
        return interpolate(p[segment][1],p[segment+1][1],x,p[segment][0],p[segment+1][0]);
    }
    private static int midPixel(long a,long b,long x,long left,long right){
        return (int)Math.round((a+(b-a)*((double)(x-left)/(right-left)))*0.5);
    }
    public interface Line {void draw(int x1,int y1,int x2,int y2);}
    /** Clip to actual terrain and visible range. Interpolate projected vertices to stay on the rendered surface. */
    public static void shadow(int[][] p,int n,int left,int right,int visibleLeft,int visibleRight,int eyeX,int eyeY,Line line){
        if(p==null||n<2||n>p.length)return;
        long from=Math.max(Math.max((long)Math.min(left,right),visibleLeft),p[0][0]);
        long to=Math.min(Math.min((long)Math.max(left,right),visibleRight),p[n-1][0]);
        if(from>=to)return;
        int first=segment(p,n,(int)from),last=segment(p,n,(int)to);
        if(first<0||last<first)return;
        for(int i=first;i<=last;i++){
            int x0=p[i][0],y0=p[i][1],x1=p[i+1][0],y1=p[i+1][1];
            if(x1<=x0)continue;
            long a=Math.max(from,x0),b=Math.min(to,x1);
            if(a>=b)continue;
            // Project the shadow onto the actual middle of the rendered terrain strip.
            // Use the very same quantized front/back vertices as Level's renderer.
            // Doubled pixel coordinates preserve half-pixel midpoints until final rounding.
            long px0=(long)screen(x0)+backX(x0,y0,eyeX,eyeY);
            long px1=(long)screen(x1)+backX(x1,y1,eyeX,eyeY);
            long py0=(long)screen(y0)+backY(x0,y0,eyeX,eyeY);
            long py1=(long)screen(y1)+backY(x1,y1,eyeX,eyeY);
            line.draw(midPixel(px0,px1,a,x0,x1),midPixel(py0,py1,a,x0,x1),
                      midPixel(px0,px1,b,x0,x1),midPixel(py0,py1,b,x0,x1));
        }
    }
}
