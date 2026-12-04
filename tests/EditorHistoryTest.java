import org.happysanta.gd.Levels.EditorHistory;
import java.util.Arrays;
public class EditorHistoryTest {
    private static void eq(int[] a, int... b) {
        if (!Arrays.equals(a,b)) throw new AssertionError(Arrays.toString(a)+" != "+Arrays.toString(b));
    }
    private static void yes(boolean value) { if (!value) throw new AssertionError(); }
    public static void main(String[] args) {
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
