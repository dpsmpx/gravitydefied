import org.happysanta.gd.Menu.Views.HelmetSelection;
import java.util.IdentityHashMap;

public final class HelmetSelectionTest {
    private static void yes(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        HelmetSelection<Object> first=new HelmetSelection<>(),second=new HelmetSelection<>();
        Object a=new Object(),b=new Object(),c=new Object();
        IdentityHashMap<Object,Boolean> shown=new IdentityHashMap<>();
        first.set(a,true,true,shown::put);
        second.set(c,true,true,shown::put);
        first.set(b,true,true,shown::put);
        yes(!shown.get(a)&&shown.get(b)&&shown.get(c));
        first.set(a,false,true,shown::put);
        yes(shown.get(b)&&shown.get(c));
        first.set(b,false,true,shown::put);
        yes(!shown.get(b)&&shown.get(c));
        first.set(a,true,true,shown::put);
        first.set(a,true,true,shown::put);
        yes(shown.get(a)&&shown.get(c));
        second.set(c,false,true,shown::put);
        yes(shown.get(a)&&!shown.get(c));
        System.out.println("HelmetSelectionTest PASS");
    }
}
