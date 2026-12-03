import org.happysanta.gd.TouchKeyState;
import java.util.*;

public class TouchKeyStateTest {
    private static void expect(List<String> events, String... expected) {
        if (!events.equals(Arrays.asList(expected))) throw new AssertionError(events + " != " + Arrays.toString(expected));
        events.clear();
    }
    private static void eq(int actual, int expected) {
        if (actual != expected) throw new AssertionError(actual + " != " + expected);
    }
    public static void main(String[] args) {
        List<String> events = new ArrayList<>();
        TouchKeyState state = new TouchKeyState((key, pressed) -> events.add((pressed ? "+" : "-") + key));
        state.down(31, 2); state.down(7, 2); state.up(31);
        expect(events, "+2");
        state.up(7); state.up(99); expect(events, "-2");
        state.down(31, 0); state.down(7, 8); expect(events, "+0", "+8");
        Map<Integer, Integer> move = new HashMap<>();
        move.put(31, 8); move.put(7, 0); state.replace(move); expect(events);
        move.put(31, 4); state.replace(move); expect(events, "-8", "+4");
        state.up(31); expect(events, "-4");
        state.clear(); state.clear(); expect(events, "-0");
        eq(state.keyOf(7), -1);
        state.down(7, 1); state.down(7, 3); expect(events, "+1", "-1", "+3");
        state.clear(); expect(events, "-3");
        eq(TouchKeyState.hit(15, 15, 330, 330, 15, 15), 0);
        eq(TouchKeyState.hit(115, 115, 330, 330, 15, 15), 4);
        eq(TouchKeyState.hit(215, 215, 330, 390, 15, 75), 8);
        eq(TouchKeyState.hit(329, 389, 330, 390, 15, 75), 8);
        System.out.println("TouchKeyStateTest PASS");
    }
}
