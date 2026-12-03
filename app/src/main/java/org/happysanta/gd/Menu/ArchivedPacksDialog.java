package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.R;
import org.happysanta.gd.Storage.Level;

/** Archived packages retain their original DB identity, tracks and replay files. */
public final class ArchivedPacksDialog {
    private ArchivedPacksDialog(){}
    public static void open(GDActivity gd){
        gd.runOnUiThread(()->{
            if(gd.isFinishing()||gd.isDestroyed())return;
            Level[] packs=gd.levelsManager.getArchivedPacks();
            AlertDialog.Builder dialog=new AlertDialog.Builder(gd).setTitle(R.string.pack_archive_list)
                .setNegativeButton(android.R.string.cancel,null);
            if(packs.length==0)dialog.setMessage(R.string.pack_archive_empty);
            else{
                String[] labels=new String[packs.length];
                for(int i=0;i<packs.length;i++)labels[i]=packs[i].getName()+"  (#"+packs[i].getId()+")";
                dialog.setItems(labels,(d,w)->choose(gd,packs[w]));
            }
            dialog.show();
        });
    }
    private static void choose(GDActivity gd,Level pack){
        new AlertDialog.Builder(gd).setTitle(pack.getName())
            .setMessage(R.string.pack_archive_retained)
            .setPositiveButton(R.string.pack_restore,(d,w)->{
                try{
                    gd.levelsManager.restoreArchivedPack(pack.getId());
                    new AlertDialog.Builder(gd).setMessage(R.string.pack_restored)
                        .setPositiveButton(android.R.string.ok,(result,button)->open(gd)).show();
                }catch(Exception e){
                    new AlertDialog.Builder(gd).setMessage(R.string.pack_restore_failed)
                        .setPositiveButton(android.R.string.ok,(result,button)->open(gd)).show();
                }
            })
            .setNeutralButton(R.string.mrg_export,(d,w)->gd.openMrgExportPicker(pack.getId(),pack.getName()))
            .setNegativeButton(android.R.string.cancel,(d,w)->open(gd)).show();
    }
}
