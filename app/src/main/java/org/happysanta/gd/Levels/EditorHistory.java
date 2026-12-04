package org.happysanta.gd.Levels;

import java.util.ArrayDeque;
import java.util.Arrays;

/** Bounded undo/redo of immutable geometry snapshots, one entry per committed edit. */
public final class EditorHistory {
    private final int limit;
    private final ArrayDeque<int[]> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    public EditorHistory(int limit) {
        if (limit < 1) throw new IllegalArgumentException("limit");
        this.limit = limit;
    }
    public boolean record(int[] before, int[] after) {
        if (Arrays.equals(before, after)) return false;
        push(undo, before);
        redo.clear();
        return true;
    }
    public boolean canUndo(){return !undo.isEmpty();}
    public boolean canRedo(){return !redo.isEmpty();}
    public int[] undo(int[] current) {
        if (undo.isEmpty()) return null;
        push(redo, current);
        return undo.removeLast();
    }
    public int[] redo(int[] current) {
        if (redo.isEmpty()) return null;
        push(undo, current);
        return redo.removeLast();
    }
    private void push(ArrayDeque<int[]> stack, int[] state) {
        if (stack.size() == limit) stack.removeFirst();
        stack.addLast(state.clone());
    }
}
