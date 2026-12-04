import org.happysanta.gd.Levels.PerspectiveProjection;
import org.happysanta.gd.Game.SlowFrameProbe;
import java.util.*;
public class PerspectiveProjectionTest{
    static void yes(boolean value){if(!value)throw new AssertionError();}
    // Independent midpoint reference built from the visible front/back endpoints,
    // with no free vertical or horizontal translation.
    static int[] middle(int[] a,int[] b,double t,int eyeX,int eyeY){
        double ax=(PerspectiveProjection.screen(a[0])+PerspectiveProjection.backX(a[0],a[1],eyeX,eyeY))/2.0;
        double ay=(PerspectiveProjection.screen(a[1])+PerspectiveProjection.backY(a[0],a[1],eyeX,eyeY))/2.0;
        double bx=(PerspectiveProjection.screen(b[0])+PerspectiveProjection.backX(b[0],b[1],eyeX,eyeY))/2.0;
        double by=(PerspectiveProjection.screen(b[1])+PerspectiveProjection.backY(b[0],b[1],eyeX,eyeY))/2.0;
        return new int[]{(int)Math.round(ax+(bx-ax)*t),(int)Math.round(ay+(by-ay)*t)};
    }
    static void endpoint(int[] line,int at,int[] expected){
        yes(line[at]==expected[0]&&line[at+1]==expected[1]);
    }
    public static void main(String[] args){
        int u=8192;
        int[][] p={{0,0},{10*u,5*u},{20*u,0},{30*u,0}};
        yes(PerspectiveProjection.segment(p,4,0)==0);
        yes(PerspectiveProjection.segment(p,4,30*u)==2);
        yes(PerspectiveProjection.segment(p,4,-1)==-1);
        yes(PerspectiveProjection.surfaceY(p,0,5*u)==(5*u)/2);
        yes(PerspectiveProjection.offsetY(0,0,0,-PerspectiveProjection.EYE_HEIGHT)==0);
        yes(Math.abs(PerspectiveProjection.offsetX(Integer.MIN_VALUE,0,Integer.MAX_VALUE,0))<400000);
        List<int[]> lines=new ArrayList<>();
        PerspectiveProjection.Line draw=(x,y,x2,y2)->lines.add(new int[]{x,y,x2,y2});
        PerspectiveProjection.shadow(p,4,-10*u,40*u,0,30*u,0,0,draw);
        yes(lines.size()==3);
        endpoint(lines.get(0),0,middle(p[0],p[1],0,0,0));
        endpoint(lines.get(2),2,middle(p[2],p[3],1,0,0));
        for(int i=0;i<lines.size()-1;i++){yes(lines.get(i)[2]==lines.get(i+1)[0]);yes(lines.get(i)[3]==lines.get(i+1)[1]);}
        lines.clear();
        PerspectiveProjection.shadow(p,4,26*u,24*u,0,30*u,0,0,draw);
        yes(lines.size()==1);
        endpoint(lines.get(0),0,middle(p[2],p[3],0.4,0,0));
        endpoint(lines.get(0),2,middle(p[2],p[3],0.6,0,0));
        lines.clear();
        PerspectiveProjection.shadow(p,4,-20*u,-10*u,0,30*u,0,0,draw);
        yes(lines.isEmpty());
        PerspectiveProjection.shadow(p,4,0,30*u,12*u,18*u,0,0,draw);
        yes(lines.size()==1);
        endpoint(lines.get(0),0,middle(p[1],p[2],0.2,0,0));
        endpoint(lines.get(0),2,middle(p[1],p[2],0.8,0,0));
        // Flat terrain, both slope directions, negative coordinates, moving eye
        // and clipped endpoints. Every segment is on the drawn strip centreline.
        int[][] terrain={{-40*u,0},{-20*u,0},{0,30*u},{20*u,-10*u},{40*u,-10*u}};
        for(int eyeX:new int[]{-100*u,0,100*u})for(int eyeY:new int[]{-50*u,0,150*u}){
            lines.clear();
            PerspectiveProjection.shadow(terrain,5,-30*u,30*u,-40*u,40*u,eyeX,eyeY,draw);
            yes(lines.size()==4);
            for(int i=0;i<4;i++){
                endpoint(lines.get(i),0,middle(terrain[i],terrain[i+1],i==0?0.5:0,eyeX,eyeY));
                endpoint(lines.get(i),2,middle(terrain[i],terrain[i+1],i==3?0.5:1,eyeX,eyeY));
            }
        }
        // On a flat track with the eye directly above the origin, the old +8px
        // bias is caught even when X projection is zero.
        int[][] flat={{0,0},{10*u,0}};
        lines.clear();
        PerspectiveProjection.shadow(flat,2,0,10*u,0,10*u,0,0,draw);
        yes(lines.size()==1);
        yes(lines.get(0)[1]==Math.round(PerspectiveProjection.backY(0,0,0,0)/2.0));
        // Compare the binary entry point with the original linear front scan.
        Random random=new Random(42);
        for(int n:new int[]{2,3,20,2000,16384}){
            int[][] points=new int[n][2];
            int x=-1000000;
            for(int i=0;i<n;i++){points[i][0]=x;x+=1+random.nextInt(8192);}
            for(int i=0;i<1000;i++){
                int edge=i==0?Integer.MIN_VALUE:i==1?Integer.MAX_VALUE:
                    i<20?points[random.nextInt(n)][0]:-1100000+random.nextInt(x+1200000);
                int old=0;
                while(old<n-1&&points[old][0]<=edge)old++;
                if(old>0)old--;
                yes(PerspectiveProjection.firstVisibleSegment(points,n,edge)==old);
            }
        }
        yes(PerspectiveProjection.firstVisibleSegment(null,0,0)==-1);
        yes(PerspectiveProjection.firstVisibleSegment(new int[1][2],1,0)==-1);
        SlowFrameProbe probe=new SlowFrameProbe(30,100);
        yes(!probe.shouldReport(1,29));yes(probe.shouldReport(2,30));
        yes(!probe.shouldReport(50,100));yes(probe.shouldReport(102,100));
        System.out.println("PerspectiveProjectionTest PASS");
    }
}
