package org.happysanta.gd;

import android.app.Application;

public class GDApplication extends Application {
    private static volatile GDApplication application;
    public static GDApplication resourcesContext(){
        GDApplication current=application;
        if(current==null)throw new IllegalStateException("Application not initialized");
        return current;
    }
    @Override
    public void onCreate() {
        super.onCreate();
        application=this;
    }
}
