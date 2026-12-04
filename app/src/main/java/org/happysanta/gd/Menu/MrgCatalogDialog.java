package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.R;
import org.happysanta.gd.API.MrgCatalog;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import org.happysanta.gd.Levels.MrgValidator;
import java.util.ArrayList;
import java.util.List;

/** Offline searchable catalog; downloaded bytes are verified by the shared transport. */
public final class MrgCatalogDialog {
    private final GDActivity gd;
    private final MrgCatalog catalog;
    private List<MrgCatalog.Pack> rows=new ArrayList<>();
    private AlertDialog window;
    private final boolean bundled;
    private MrgCatalogDialog(GDActivity gd,MrgCatalog catalog,boolean bundled){
        this.gd=gd;this.catalog=catalog;this.bundled=bundled;
    }
    public static void open(GDActivity gd,Runnable fallback){
        gd.runOnUiThread(()->{
            if(gd.isFinishing()||gd.isDestroyed())return;
            ProgressDialog loading=ProgressDialog.show(gd,gd.getString(R.string.download_mods),gd.getString(R.string.mrg_catalog_loading),true,false);
            new Thread(()->{
                MrgCatalog loaded=null;boolean complete=false;
                try(InputStream input=gd.getAssets().open(MrgCatalog.ASSET)){
                    byte[] bytes=MrgValidator.readBounded(input);
                    loaded=MrgCatalog.read(new ByteArrayInputStream(bytes));
                    // The generated expansion is never offered as a network catalog.
                    // Publish it only if its own completion marker matches exactly.
                    try(InputStream expanded=gd.getAssets().open(MrgCatalog.EXPANDED_ASSET)){
                        byte[] all=MrgValidator.readBounded(expanded);
                        try(InputStream marker=gd.getAssets().open(MrgCatalog.BUNDLE_MARKER)){
                            if(MrgCatalog.completeBundle(all,marker)){
                                loaded=MrgCatalog.read(new ByteArrayInputStream(all));
                                complete=true;
                            }
                        }
                    }catch(java.io.IOException ignored){}
                    if(!complete)try(InputStream marker=gd.getAssets().open(MrgCatalog.BUNDLE_MARKER)){
                        complete=MrgCatalog.completeBundle(bytes,marker);
                    }catch(java.io.IOException ignored){}
                }catch(Exception ignored){}
                final MrgCatalog data=loaded;final boolean offline=complete;
                gd.runOnUiThread(()->{
                    if(gd.isFinishing()||gd.isDestroyed())return;
                    loading.dismiss();
                    if(data==null){
                        new AlertDialog.Builder(gd).setMessage(R.string.mrg_catalog_unavailable)
                            .setPositiveButton(R.string.mrg_catalog_legacy,(d,w)->fallback.run())
                            .setNegativeButton(android.R.string.cancel,null).show();
                    }else new MrgCatalogDialog(gd,data,offline).show();
                });
            },"ReadMrgCatalog").start();
        });
    }
    private void show(){
        LinearLayout layout=new LinearLayout(gd);layout.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(16*gd.getResources().getDisplayMetrics().density);layout.setPadding(pad,pad/2,pad,0);
        EditText search=new EditText(gd);search.setSingleLine(true);search.setHint(R.string.mrg_catalog_search);layout.addView(search);
        Spinner filter=new Spinner(gd);
        MrgCatalog.Source[] sources=bundled?MrgCatalog.Source.values():
                new MrgCatalog.Source[]{MrgCatalog.Source.GDTR,MrgCatalog.Source.WHEELIE,MrgCatalog.Source.GDMOD};
        String[] labels=new String[sources.length+1];labels[0]=gd.getString(R.string.mrg_catalog_all);
        for(int i=0;i<sources.length;i++)labels[i+1]=sources[i].label;
        ArrayAdapter<String> filters=new ArrayAdapter<>(gd,android.R.layout.simple_spinner_item,labels);
        filters.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);filter.setAdapter(filters);layout.addView(filter);
        TextView count=new TextView(gd);layout.addView(count);
        ListView list=new ListView(gd);
        int height=Math.max(pad*8,Math.min(pad*28,(int)(gd.getResources().getDisplayMetrics().heightPixels*.48)));
        layout.addView(list,new LinearLayout.LayoutParams(-1,height));
        ArrayAdapter<String> adapter=new ArrayAdapter<>(gd,android.R.layout.simple_list_item_1,new ArrayList<String>());
        list.setAdapter(adapter);
        Runnable refresh=()->{
            int i=filter.getSelectedItemPosition();
            rows=catalog.search(search.getText().toString(),i<=0?null:sources[i-1]);
            ArrayList<String> items=new ArrayList<>();
            for(MrgCatalog.Pack p:rows)items.add(p.name+"  ["+p.counts()+"]\n"+p.author+" · "+p.sources());
            adapter.setNotifyOnChange(false);adapter.clear();adapter.addAll(items);adapter.notifyDataSetChanged();
            count.setText(gd.getString(R.string.mrg_catalog_count,rows.size(),catalog.size()));
        };
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}
            public void afterTextChanged(Editable s){}
        });
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int position,long id){refresh.run();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        list.setOnItemClickListener((p,v,position,id)->{if(position>=0&&position<rows.size()){
            MrgCatalog.Pack pack=rows.get(position);
            if(bundled){
                // Close the catalog before switching through the normal guarded menu path.
                if(window!=null)window.dismiss();
                gd.levelsManager.openBundledCatalog(pack);
            }else chooseSource(pack);
        }});
        refresh.run();
        window=new AlertDialog.Builder(gd).setTitle(bundled?R.string.mrg_bundle_title:R.string.download_mods).setView(layout)
            .setNegativeButton(android.R.string.cancel,null).create();
        window.show();
        if(window.getWindow()!=null)window.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }
    private void chooseSource(MrgCatalog.Pack pack){
        String[] options=new String[pack.files.size()];
        for(int i=0;i<options.length;i++){
            MrgCatalog.FileRef f=pack.files.get(i);
            options[i]=f.source.label+" — "+f.name+" ("+f.size+" B)";
        }
        new AlertDialog.Builder(gd).setTitle(pack.name).setItems(options,(dialog,index)->gd.levelsManager.downloadVerifiedCatalog(pack,pack.files.get(index)))
            .setNegativeButton(android.R.string.cancel,null).show();
    }
}
