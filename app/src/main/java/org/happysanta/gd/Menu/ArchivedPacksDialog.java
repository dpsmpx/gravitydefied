package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.os.AsyncTask;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Level;
import org.happysanta.gd.Storage.LevelsManager;

/** Archived packages retain their original DB identity, tracks and replay files. */
public final class ArchivedPacksDialog {
    private ArchivedPacksDialog(){}
    private static boolean alive(GDActivity gd){
        return gd.alive&&!gd.isFinishing()&&!gd.isDestroyed();
    }
    public static void open(GDActivity gd){
        gd.runOnUiThread(()->{
            if(!alive(gd))return;
            final LevelsManager manager=gd.levelsManager;
            final ProgressDialog progress=ProgressDialog.show(gd,gd.getString(R.string.pack_archive_list),
                gd.getString(R.string.please_wait),true,true);
            AsyncTask<Void,Void,Level[]> read=new AsyncTask<Void,Void,Level[]>(){
                @Override protected Level[] doInBackground(Void... unused){
                    try{return manager.getArchivedPacks();}catch(RuntimeException e){return null;}
                }
                @Override protected void onPostExecute(Level[] packs){
                    if(!alive(gd)||isCancelled()||!progress.isShowing())return;
                    progress.dismiss();
                    if(gd.levelsManager!=manager)return;
                    showList(gd,packs);
                }
            };
            progress.setOnCancelListener(d->read.cancel(true));
            read.execute();
        });
    }
    private static void showList(GDActivity gd,Level[] packs){
        AlertDialog.Builder dialog=new AlertDialog.Builder(gd).setTitle(R.string.pack_archive_list)
            .setNegativeButton(android.R.string.cancel,null);
        if(packs==null)dialog.setMessage(R.string.error);
        else if(packs.length==0)dialog.setMessage(R.string.pack_archive_empty);
        else{
            String[] labels=new String[packs.length];
            for(int i=0;i<packs.length;i++)labels[i]=packs[i].getName()+"  (#"+packs[i].getId()+")";
            dialog.setItems(labels,(d,w)->choose(gd,packs[w]));
        }
        dialog.show();
    }
    private static void choose(GDActivity gd,Level pack){
        if(!alive(gd))return;
        new AlertDialog.Builder(gd).setTitle(pack.getName())
            .setMessage(R.string.pack_archive_retained)
            .setPositiveButton(R.string.pack_restore,(d,w)->restore(gd,pack.getId()))
            .setNeutralButton(R.string.mrg_export,(d,w)->gd.openMrgExportPicker(pack.getId(),pack.getName()))
            .setNegativeButton(android.R.string.cancel,(d,w)->open(gd)).show();
    }
    private static void restore(GDActivity gd,long id){
        if(!alive(gd))return;
        final LevelsManager manager=gd.levelsManager;
        final ProgressDialog progress=ProgressDialog.show(gd,gd.getString(R.string.pack_restore),
            gd.getString(R.string.please_wait),true,false);
        new AsyncTask<Void,Void,Boolean>(){
            @Override protected Boolean doInBackground(Void... unused){
                try{manager.restoreArchivedPack(id);return true;}catch(Exception e){return false;}
            }
            @Override protected void onPostExecute(Boolean success){
                if(!alive(gd))return;
                progress.dismiss();
                if(gd.levelsManager!=manager)return;
                new AlertDialog.Builder(gd).setMessage(success?R.string.pack_restored:R.string.pack_restore_failed)
                    .setPositiveButton(android.R.string.ok,(result,button)->open(gd)).show();
            }
        }.execute();
    }
}
