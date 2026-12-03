package org.happysanta.gd;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** UI-thread logical key aggregation across touch and any number of hardware devices. */
public final class InputKeyMixer {
    public interface Listener { void changed(int key, boolean pressed); }
    private final Listener listener;
    private final boolean[] touch = new boolean[9], emitted = new boolean[9];
    private final Map<Long, Integer> hardware = new HashMap<>();
    public InputKeyMixer(Listener listener) { this.listener = listener; }
    private static long token(int device, int code) { return ((long) device << 32) | (code & 0xffffffffL); }
    public void touch(int key, boolean pressed) {
        if (key < 0 || key >= 9) return;
        touch[key] = pressed;
        publish();
    }
    public void hardware(int device, int code, int key, boolean pressed) {
        long id = token(device, code);
        if (!pressed) hardware.remove(id);
        else if (key >= 0 && key < 9 && !hardware.containsKey(id)) hardware.put(id, key);
        publish();
    }
    public void releaseDevice(int device) {
        Iterator<Long> it = hardware.keySet().iterator();
        while (it.hasNext()) if ((int) (it.next() >> 32) == device) it.remove();
        publish();
    }
    public void clearHardware() {
        hardware.clear();
        publish();
    }
    private void publish() {
        boolean[] next = touch.clone();
        for (int key : hardware.values()) next[key] = true;
        for (int i = 0; i < 9; i++) {
            if (next[i] == emitted[i]) continue;
            emitted[i] = next[i];
            listener.changed(i, next[i]);
        }
    }
}
