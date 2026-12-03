package org.happysanta.gd;

import java.util.HashMap;
import java.util.Map;

/** UI-thread pointer ownership; only the first/last owner changes a logical key. */
public final class TouchKeyState {
    public interface Listener { void changed(int key, boolean pressed); }
    private final Map<Integer, Integer> pointers = new HashMap<>();
    private final Listener listener;
    public TouchKeyState(Listener listener) { this.listener = listener; }

    public void down(int pointer, int key) {
        Map<Integer, Integer> next = new HashMap<>(pointers);
        if (key >= 0 && key < 9) next.put(pointer, key);
        else next.remove(pointer);
        replace(next);
    }
    public void up(int pointer) {
        Map<Integer, Integer> next = new HashMap<>(pointers);
        next.remove(pointer);
        replace(next);
    }
    public int keyOf(int pointer) {
        Integer key = pointers.get(pointer);
        return key == null ? -1 : key;
    }
    public void clear() { replace(new HashMap<Integer, Integer>()); }

    /** Apply a complete gesture snapshot, avoiding false releases when fingers swap keys. */
    public void replace(Map<Integer, Integer> next) {
        boolean[] before = held(pointers), after = held(next);
        pointers.clear();
        for (Map.Entry<Integer, Integer> entry : next.entrySet()) {
            int key = entry.getValue();
            if (key >= 0 && key < 9) pointers.put(entry.getKey(), key);
        }
        for (int i = 0; i < 9; i++) if (before[i] && !after[i]) listener.changed(i, false);
        for (int i = 0; i < 9; i++) if (!before[i] && after[i]) listener.changed(i, true);
    }
    private static boolean[] held(Map<Integer, Integer> entries) {
        boolean[] result = new boolean[9];
        for (int key : entries.values()) if (key >= 0 && key < 9) result[key] = true;
        return result;
    }

    /** Classic 3x3 hit grid, including outer padding, excluding inset from row heights. */
    public static int hit(int x, int y, int width, int height, int padding, int bottomPadding) {
        int cellW = Math.max(1, (width - 2 * padding) / 3);
        int cellH = Math.max(1, (height - padding - bottomPadding) / 3);
        int col = x < padding + cellW ? 0 : x < padding + 2 * cellW ? 1 : 2;
        int row = y < padding + cellH ? 0 : y < padding + 2 * cellH ? 1 : 2;
        return row * 3 + col;
    }
}
