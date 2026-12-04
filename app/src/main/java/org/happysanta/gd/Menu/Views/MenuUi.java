package org.happysanta.gd.Menu.Views;

import android.content.Context;
import android.content.ContextWrapper;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import org.happysanta.gd.GDActivity;

/** Route mutations to the main looper with the view's original owner, including unattached views. */
public final class MenuUi {
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private MenuUi(){}
    public static GDActivity owner(Context context){
        while(context!=null){
            if(context instanceof GDActivity)return (GDActivity)context;
            if(!(context instanceof ContextWrapper))break;
            Context base=((ContextWrapper)context).getBaseContext();
            if(base==context)break;
            context=base;
        }
        return null;
    }
    public static void dispatch(View view,Runnable mutation){
        GDActivity owner=owner(view.getContext());
        Runnable guarded=()->{if(owner==null||owner.canPublishUi())mutation.run();};
        if(Looper.myLooper()==Looper.getMainLooper())guarded.run();
        else MAIN.post(guarded);
    }
}
