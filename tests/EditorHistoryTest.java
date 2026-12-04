import org.happysanta.gd.Levels.EditorHistory;
import java.util.Arrays;
public class EditorHistoryTest {
    private static void eq(int[] a, int... b) {
        if (!Arrays.equals(a,b)) throw new AssertionError(Arrays.toString(a)+" != "+Arrays.toString(b));
    }
    private static void yes(boolean value) { if (!value) throw new AssertionError(); }
    private static void compactHistory(){
        EditorHistory h=new EditorHistory(32);
        int[] before=new int[8+32767*2],after=before.clone();
        before[0]=Short.MIN_VALUE;before[1]=Short.MAX_VALUE;before[6]=-1;
        after=before.clone();after[100]=123;
        yes(h.record(before,after));
        yes(h.retainedBytes()==2L*before.length);
        before[0]=0;
        int[] restored=h.undo(after);
        yes(restored[0]==Short.MIN_VALUE&&restored[1]==Short.MAX_VALUE&&restored[6]==-1&&restored[100]==0);
        yes(h.retainedBytes()==2L*before.length);
        int[] replay=h.redo(restored);
        eq(replay,after);
        restored[1]=0;
        yes(h.undo(replay)[1]==Short.MAX_VALUE);
        EditorHistory wide=new EditorHistory(2);
        int[] a={Integer.MIN_VALUE,32768,-32769,Integer.MAX_VALUE},b={0,0,0,0};
        yes(wide.record(a,b));yes(wide.retainedBytes()==16);
        a[0]=0;
        eq(wide.undo(b),Integer.MIN_VALUE,32768,-32769,Integer.MAX_VALUE);
        yes(wide.retainedBytes()==8);
        eq(wide.redo(new int[]{Integer.MIN_VALUE,32768,-32769,Integer.MAX_VALUE}),b);
        yes(wide.retainedBytes()==16);
        EditorHistory many=new EditorHistory(32);
        for(int i=0;i<40;i++){before[0]=i;after[0]=i+1;yes(many.record(before,after));}
        yes(many.retainedBytes()==32L*2*before.length);
        for(int i=39;i>=8;i--)yes(many.undo(after)[0]==i);
        yes(!many.canUndo());
        yes(many.retainedBytes()==32L*2*before.length);
    }
    private static void directRecord(){
        EditorHistory h=new EditorHistory(3);
        int[] before={0,1,2,3},after={0,1,2,4};
        int[] calls={0};
        yes(h.record(before,after.length,i->{calls[0]++;return after[i];}));
        yes(calls[0]==4);
        before[0]=99;
        eq(h.undo(after),0,1,2,3);
        int[] current={0,1,2,3};
        yes(!h.record(current,current.length,i->current[i]));
        yes(h.canRedo());
        eq(h.redo(current),after);
        yes(h.record(after,after.length+2,i->{throw new AssertionError("length mismatch should not read state");}));
        eq(h.undo(new int[6]),after);
        yes(h.record(after,after.length,i->i==0?-1:after[i]));
        yes(!h.canRedo());
    }
    public static void main(String[] args) {
        directRecord();
        compactHistory();
        EditorHistory h = new EditorHistory(2);
        int[] a={0,4,0,10,20}, b={1,4,0,12,20}, c={1,3,0,15,20}, d={1,3,0,17,20};
        yes(!h.canUndo()&&!h.canRedo());
        yes(!h.record(a,a)); yes(h.undo(a)==null);
        yes(!h.canUndo()&&!h.canRedo());
        yes(h.record(a,b)); yes(h.canUndo()&&!h.canRedo()); a[0]=99;
        eq(h.undo(b),0,4,0,10,20); yes(!h.canUndo()&&h.canRedo()); eq(h.redo(new int[]{0,4,0,10,20}),b); yes(h.canUndo()&&!h.canRedo());
        yes(h.record(b,c)); yes(h.record(c,d));
        eq(h.undo(d),c); eq(h.undo(c),b); yes(h.undo(b)==null);
        yes(!h.record(b,b)); eq(h.redo(b),c);
        yes(h.record(c,new int[]{2,3,0,15,20})); yes(h.redo(c)==null);
        eq(h.undo(new int[]{2,3,0,15,20}),c);
        System.out.println("EditorHistoryTest PASS");
    }
}
