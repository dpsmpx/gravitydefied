package org.happysanta.gd.Menu.Views;

import java.lang.ref.WeakReference;
import java.util.function.BiConsumer;

/** Selection belongs to one Activity. Never retain a detached menu row strongly. */
public final class HelmetSelection<T> {
    private WeakReference<T> active=new WeakReference<>(null);

    public synchronized void set(T target,boolean show,boolean exclusive,BiConsumer<T,Boolean> display){
        T previous=active.get();
        if(show){
            if(exclusive&&previous!=null&&previous!=target)display.accept(previous,false);
            if(previous!=target)active=new WeakReference<>(target);
            display.accept(target,true);
        }else{
            if(previous==target)active.clear();
            display.accept(target,false);
        }
    }
}
