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
        m.axes(1,(1<<1)|(1<<3));expect(events,"+1","+3");
        m.touch(1,true);m.hardware(1,19,1,true);m.axes(2,1<<3);expect(events);
        m.releaseDevice(1);expect(events);
        m.releaseDevice(2);expect(events,"-3");
        m.touch(1,false);expect(events,"-1");
        m.axes(1,1<<5);expect(events,"+5");
        m.clearHardware();expect(events,"-5");
        m.tilt(1<<3);m.touch(3,true);m.axes(5,1<<3);expect(events,"+3");
        m.tilt(0);m.releaseDevice(5);expect(events);
        m.touch(3,false);expect(events,"-3");
        m.tilt(1<<4);m.hardware(5,21,4,true);expect(events,"+4");
        m.clearHardware();expect(events);m.tilt(0);expect(events,"-4");
        m.tilt(1<<1);expect(events); // Never emit throttle from sensor.
        System.out.println("InputKeyMixerTest PASS");
    }
}
