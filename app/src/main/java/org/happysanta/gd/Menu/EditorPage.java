package org.happysanta.gd.Menu;

/** Pure bounded editor pagination; no Android dependencies. */
public final class EditorPage {
    public static final int SIZE=32;
    public final int index,pages,start,end;
    public EditorPage(int total,int requested){
        if(total<0)throw new IllegalArgumentException("Negative row count");
        pages=total==0?1:1+(total-1)/SIZE;
        index=Math.max(0,Math.min(requested,pages-1));
        start=index*SIZE;
        end=start+Math.min(SIZE,total-start);
    }
    public static int forItem(int ordinal){
        if(ordinal<0)throw new IllegalArgumentException("Negative row index");
        return ordinal/SIZE;
    }
}
