package org.happysanta.gd.API;

import android.os.AsyncTask;
import java.io.FileOutputStream;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;

/** One callback and one output owner, including cancellation. */
public class DownloadFile {
    private final String urlString;
    private DownloadHandler handler;
    private final FileOutputStream output;
    private final MrgDownload.Expected mirror;
    private AsyncDownloadTask task;
    private java.util.function.BooleanSupplier ownerCancelled=()->false;
    public void setOwnerCancelled(java.util.function.BooleanSupplier cancelled){ownerCancelled=java.util.Objects.requireNonNull(cancelled);}
    public DownloadFile(String url,FileOutputStream output){this(url,output,(MrgDownload.Expected)null);}
    public DownloadFile(String url,FileOutputStream output,DownloadHandler handler){this(url,output);this.handler=handler;}
    public DownloadFile(String url,FileOutputStream output,MrgDownload.Expected mirror){
        this.urlString=url;this.output=output;this.mirror=mirror;
    }
    public void setDownloadHandler(DownloadHandler handler){this.handler=handler;}
    public void start(){task=new AsyncDownloadTask();task.execute();}
    public void cancel(){if(task!=null)task.cancel(true);}
    private class AsyncDownloadTask extends AsyncTask<Void,Integer,Throwable>{
        @Override protected Throwable doInBackground(Void... params){
            try(FileOutputStream file=output){
                byte[] bytes=MrgDownload.fetch(urlString,mirror,url->(HttpURLConnection)url.openConnection(),
                        percent->publishProgress(percent),()->isCancelled()||ownerCancelled.getAsBoolean());
                if(isCancelled()||ownerCancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");
                file.write(bytes);file.flush();return null;
            }catch(Exception e){return e;}
        }
        @Override protected void onPreExecute(){if(handler!=null)handler.onStart();}
        @Override protected void onProgressUpdate(Integer... progress){if(handler!=null&&!isCancelled())handler.onProgress(progress[0]);}
        @Override protected void onPostExecute(Throwable error){if(handler!=null)handler.onFinish(error);}
        @Override protected void onCancelled(Throwable error){
            try{output.close();}catch(Exception ignored){}
            if(handler!=null)handler.onFinish(new InterruptedIOException("Cancelled"));
        }
    }
}
