import org.happysanta.gd.Levels.EditorGeometry;
import java.util.Arrays;
public class EditorGeometryTest {
    static void yes(boolean x){if(!x)throw new AssertionError();}
    static void eq(int[] x,int... y){if(!Arrays.equals(x,y))throw new AssertionError(Arrays.toString(x)+" != "+Arrays.toString(y));}
    static void bounds(){
        int[] xs={-30,-10,0,9,100};
        yes(EditorGeometry.strictlyIncreasingX(xs.length,i->xs[i]));
        yes(!EditorGeometry.strictlyIncreasingX(3,i->new int[]{0,2,1}[i]));
        yes(!EditorGeometry.strictlyIncreasingX(2,i->0));
        for(float q=-40;q<=110;q+=0.5f){
            int lo=0,hi=0;
            while(lo<xs.length&&xs[lo]<q)lo++;
            while(hi<xs.length&&xs[hi]<=q)hi++;
            yes(EditorGeometry.lowerBoundX(xs.length,i->xs[i],q)==lo);
            yes(EditorGeometry.upperBoundX(xs.length,i->xs[i],q)==hi);
        }
        yes(EditorGeometry.lowerBoundX(0,i->0,0)==0);
        yes(EditorGeometry.upperBoundX(0,i->0,0)==0);
        int[] calls={0};
        java.util.function.IntUnaryOperator x=i->{calls[0]++;return i*2-32767;};
        int first=EditorGeometry.lowerBoundX(32767,x,0),end=EditorGeometry.upperBoundX(32767,x,100);
        yes(first==16384&&end==16434&&calls[0]<=32);
        // No endpoint inside the viewport: retain the segment that crosses it.
        first=EditorGeometry.lowerBoundX(2,i->i*100,30);
        end=EditorGeometry.upperBoundX(2,i->i*100,50);
        yes(first==1&&end==1&&Math.max(0,first-1)==0&&Math.min(2,end+1)==2);
    }
    public static void main(String[] args) {
        bounds();
        int[] a={0,0,10,4,30,9,50,0};
        yes(EditorGeometry.valid(a));yes(!EditorGeometry.valid(new int[]{0,0,0,1}));
        yes(!EditorGeometry.valid(new int[]{0,0,32768,1}));
        eq(EditorGeometry.copy(a,1,2),10,4,30,9);
        eq(EditorGeometry.paste(a,1,new int[]{10,4,30,9}),0,0,10,4,20,4,40,9,50,9,70,0);
        eq(EditorGeometry.mirror(a,0,2,true),0,9,20,4,30,0,50,0);
        eq(EditorGeometry.mirror(a,0,2,false),0,9,10,5,30,0,50,0);
        eq(EditorGeometry.translate(a,1,2,2,-3),0,0,12,1,32,6,50,0);
        yes(EditorGeometry.translate(a,1,2,-11,0)==null);
        yes(EditorGeometry.paste(new int[]{0,0,32765,0},1,new int[]{0,0})==null);
        yes(EditorGeometry.markers(a,0,3,15,0));yes(!EditorGeometry.markers(a,3,0,15,0));
        yes(EditorGeometry.snap(12,5)==10);yes(EditorGeometry.snap(40000,10)==32767);
        int[] g=EditorGeometry.generate(77);yes(EditorGeometry.valid(g));
        eq(g,EditorGeometry.generate(77));yes(!Arrays.equals(g,EditorGeometry.generate(78)));
        for(long seed=-128;seed<=128;seed++){
            int[] generated=EditorGeometry.generate(seed);
            int start=4,finish=generated.length/2-5;
            yes(EditorGeometry.markers(generated,start,finish,generated[2*start+1]+15,generated[2*finish+1]));
            yes(generated[2*start+1]==0);
            for(int i=2;i<generated.length;i+=2){
                yes(generated[i]-generated[i-2]==16);
                yes(Math.abs(generated[i+1]-generated[i-1])<=5);
            }
            eq(generated,EditorGeometry.generate(seed));
        }
        // Each profile is deterministic, bounded, and has a flat launch/finish area.
        for(int profile=0;profile<3;profile++){
            int count=new int[]{64,80,100}[profile];
            int step=new int[]{20,16,14}[profile];
            int slope=new int[]{3,5,10}[profile];
            for(long seed=-128;seed<=128;seed++){
                int[] generated=EditorGeometry.generate(seed,profile);
                yes(generated.length==count*2);
                yes(EditorGeometry.markers(generated,4,count-5,15,generated[2*(count-5)+1]));
                eq(generated,EditorGeometry.generate(seed,profile));
                if(profile==1)eq(generated,EditorGeometry.generate(seed));
                for(int i=1;i<count;i++){
                    yes(generated[2*i]-generated[2*i-2]==step);
                    int dy=generated[2*i+1]-generated[2*i-1];
                    yes(Math.abs(dy)<=slope);
                    if(i<=4||i>=count-5)yes(dy==0);
                }
            }
            for(long seed:new long[]{Long.MIN_VALUE,Long.MAX_VALUE}){
                yes(EditorGeometry.valid(EditorGeometry.generate(seed,profile)));
            }
        }
        eq(EditorGeometry.generate(42,-1),EditorGeometry.generate(42));
        eq(a,0,0,10,4,30,9,50,0);
        System.out.println("EditorGeometryTest PASS");
    }
}
