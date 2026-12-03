import org.happysanta.gd.InputKeyMixer;
import java.util.*;

public class InputKeyMixerTest {
    private static void expect(List<String> events, String... expected) {
        if (!events.equals(Arrays.asList(expected))) throw new AssertionError(events + " != " + Arrays.toString(expected));
        events.clear();
    }
    public static void main(String[] args) {
        List<String> events = new ArrayList<>();
        InputKeyMixer m = new InputKeyMixer((key, pressed) -> events.add((pressed ? "+" : "-") + key));
        m.touch(1, true); m.hardware(10, 19, 1, true);
        m.hardware(10, 19, 1, true); m.touch(1, false); expect(events, "+1");
        m.hardware(10, 19, 1, false); expect(events, "-1");
        m.hardware(10, 19, 1, true); m.hardware(11, 19, 1, true);
        m.hardware(10, 51, 1, true); m.releaseDevice(10); expect(events, "+1");
        m.releaseDevice(11); expect(events, "-1");
        m.touch(3, true); m.hardware(10, 21, 3, true); m.hardware(10, 22, 5, true);
        expect(events, "+3", "+5");
        m.clearHardware(); expect(events, "-5");
        m.touch(3, false); expect(events, "-3");
        m.hardware(-1, 21, 3, true); m.hardware(0, 21, 3, true);
        m.releaseDevice(-1); expect(events, "+3");
        m.releaseDevice(0); expect(events, "-3");
        m.hardware(1, 0, -1, true); m.hardware(1, 0, -1, false);
        m.clearHardware(); expect(events);
        System.out.println("InputKeyMixerTest PASS");
    }
}
