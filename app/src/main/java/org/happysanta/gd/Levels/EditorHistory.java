package org.happysanta.gd.Levels;

import java.util.ArrayDeque;
import java.util.Arrays;

/** Bounded undo/redo of immutable geometry snapshots, one entry per committed edit. */
public final class EditorHistory {
    private final int limit;
    private final ArrayDeque<State> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    public EditorHistory(int limit) {
        if (limit < 1) throw new IllegalArgumentException("limit");
        this.limit = limit;
    }
    public boolean record(int[] before, int[] after) {
        if (Arrays.equals(before, after)) return false;
        return recordChanged(before);
    }
    /** Compare against a live owner-thread state without allocating an after array.
     * The accessor is synchronous and never retained by history. */
    public boolean record(int[] before,int currentLength,java.util.function.IntUnaryOperator current){
        if(before.length!=currentLength)return recordChanged(before);
        for(int i=0;i<currentLength;i++)if(before[i]!=current.applyAsInt(i))return recordChanged(before);
        return false;
    }
    private boolean recordChanged(int[] before){
        push(undo,before);
        redo.clear();
        return true;
    }
    public boolean canUndo(){return !undo.isEmpty();}
    public boolean canRedo(){return !redo.isEmpty();}
    public int[] undo(int[] current) {
        if (undo.isEmpty()) return null;
        push(redo, current);
        return undo.removeLast().unpack();
    }
    public int[] redo(int[] current) {
        if (redo.isEmpty()) return null;
        push(undo, current);
        return redo.removeLast().unpack();
    }
    /** Retained array payload only, excluding small object/array headers. */
    public long retainedBytes(){
        long bytes=0;
        for(State state:undo)bytes+=state.bytes();
        for(State state:redo)bytes+=state.bytes();
        return bytes;
    }
    private void push(ArrayDeque<State> stack,int[] state){
        if(stack.size()==limit)stack.removeFirst();
        stack.addLast(new State(state));
    }
    /** MRG coordinates, marker fields and selection indices normally fit in
     * signed 16 bits. Keep an exact wide fallback for arbitrary legacy states. */
    private static final class State{
        private final short[] compact;
        private final int[] wide;
        State(int[] source){
            boolean fits=true;
            for(int value:source)if(value<Short.MIN_VALUE||value>Short.MAX_VALUE){fits=false;break;}
            if(fits){
                compact=new short[source.length];
                for(int i=0;i<source.length;i++)compact[i]=(short)source[i];
                wide=null;
            }else{
                compact=null;wide=source.clone();
            }
        }
        long bytes(){return compact!=null?2L*compact.length:4L*wide.length;}
        int[] unpack(){
            // This State has already left the stack, so the wide array is
            // exclusively owned by the caller and cannot alter stored history.
            if(wide!=null)return wide;
            int[] out=new int[compact.length];
            for(int i=0;i<out.length;i++)out[i]=compact[i];
            return out;
        }
    }
}
