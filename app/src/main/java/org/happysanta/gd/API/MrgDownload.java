package org.happysanta.gd.API;

import org.happysanta.gd.Levels.MrgValidator;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** HTTPS-only bounded MRG transport. Redirects never escape the selected origin allowlist. */
public final class MrgDownload {
    public static final String MIRROR_COMMIT="a11ab72e4e83fcd97031145a4bcb4a8985af9e24";
    private MrgDownload(){}
    public interface Opener {HttpURLConnection open(URL url)throws IOException;}
    public interface Progress {void update(int percent);}
    public interface Cancel {boolean cancelled();}
    public static final class Expected {
        public final long id;
        public final int size;
        public final String sha;
        public Expected(long id,int size,String sha){
            if(id<=0||size<=0||size>MrgValidator.MAX_BYTES||sha==null||!sha.matches("[0-9a-f]{40}"))throw new IllegalArgumentException("Invalid mirror entry");
            this.id=id;this.size=size;this.sha=sha;
        }
        public String url(){return "https://raw.githubusercontent.com/MihailPreis/Wheelie/"+MIRROR_COMMIT+"/mods-src/packs/"+id+".mrg";}
        public void verify(byte[] bytes)throws IOException{
            if(bytes.length!=size)throw new IOException("Mirror size mismatch");
            try{
                MessageDigest digest=MessageDigest.getInstance("SHA-1");
                digest.update(("blob "+bytes.length+"\0").getBytes(StandardCharsets.US_ASCII));
                byte[] hash=digest.digest(bytes);
                StringBuilder hex=new StringBuilder(40);
                for(byte b:hash)hex.append(String.format(Locale.ROOT,"%02x",b&255));
                if(!sha.equals(hex.toString()))throw new IOException("Mirror checksum mismatch");
            }catch(java.security.NoSuchAlgorithmException e){throw new IOException(e);}
        }
    }
    public static Expected lookup(InputStream input,long id)throws IOException{
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(input,StandardCharsets.US_ASCII))){
            for(String line;(line=reader.readLine())!=null;){
                String[] fields=line.split("\t",-1);
                if(fields.length!=3)throw new IOException("Invalid mirror index");
                if(fields[0].equals(Long.toString(id)))return new Expected(id,Integer.parseInt(fields[1]),fields[2]);
            }
        }
        return null;
    }
    private static void validateUrl(URL url,Expected mirror,MrgCatalog.FileRef verified)throws IOException{
        String host=url.getHost().toLowerCase(Locale.ROOT);
        if(!"https".equalsIgnoreCase(url.getProtocol())||url.getUserInfo()!=null||(url.getPort()!=-1&&url.getPort()!=443)
                ||url.getRef()!=null)throw new IOException("Unsafe download URL");
        if(verified!=null&&verified.source==MrgCatalog.Source.GDMOD){
            boolean initial="/".equals(url.getPath())&&("get=levels.mrg&id="+verified.id).equals(url.getQuery());
            boolean file=("/parts/tracks/"+verified.id+"/levels.mrg").equals(url.getPath())&&url.getQuery()==null;
            if((!host.equals("gdmod.ru")&&!host.equals("www.gdmod.ru"))||!initial&&!file)throw new IOException("Unexpected GDmod URL");
        }else if(verified!=null&&verified.source==MrgCatalog.Source.WHEELIE){
            if(!host.equals("raw.githubusercontent.com")||!url.getPath().equals(new URL(verified.url()).getPath())||url.getQuery()!=null)throw new IOException("Unexpected Wheelie URL");
        }else if(mirror==null){
            boolean staticHost=host.equals("static.gdtr.net")&&url.getPath().matches("/tracks/[0-9]+[.]mrg")&&url.getQuery()==null;
            if(!host.equals("gdtr.net")&&!host.equals("www.gdtr.net")&&!staticHost)throw new IOException("Redirect to untrusted host: "+host);
            if(verified!=null&&!(staticHost?url.getPath().equals("/tracks/"+verified.id+".mrg"):url.getPath().equals("/mrg/"+verified.id+".mrg"))||verified!=null&&url.getQuery()!=null)
                throw new IOException("Unexpected GDTR package ID");
        }else if(!host.equals("raw.githubusercontent.com")||!url.getPath().equals(new URL(mirror.url()).getPath())||url.getQuery()!=null){
            throw new IOException("Unexpected mirror URL");
        }
    }
    public static byte[] fetch(String address,Expected mirror,Opener opener,Progress progress,Cancel cancel)throws IOException{
        return fetchInternal(address,mirror,null,opener,progress,cancel);
    }
    public static byte[] fetchVerified(MrgCatalog.FileRef file,Opener opener,Progress progress,Cancel cancel)throws IOException{
        if(file.source==MrgCatalog.Source.ARCHIVE)throw new IOException("Archive packs are available only in the complete offline bundle");
        return fetchInternal(file.url(),null,file,opener,progress,cancel);
    }
    private static byte[] fetchInternal(String address,Expected mirror,MrgCatalog.FileRef verified,Opener opener,Progress progress,Cancel cancel)throws IOException{
        URL url=new URL(address);Set<String> seen=new HashSet<>();
        for(int hops=0;hops<=5;hops++){
            if(cancel.cancelled())throw new InterruptedIOException("Cancelled");
            validateUrl(url,mirror,verified);
            if(!seen.add(url.toExternalForm()))throw new IOException("Redirect loop");
            HttpURLConnection connection=opener.open(url);
            try{
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(12000);connection.setReadTimeout(20000);
                connection.setRequestMethod("GET");
                connection.setRequestProperty("Accept","application/octet-stream, */*;q=0.1");
                connection.setRequestProperty("Accept-Encoding","identity");
                int code=connection.getResponseCode();
                if(code==301||code==302||code==303||code==307||code==308){
                    String location=connection.getHeaderField("Location");
                    if(location==null||location.trim().isEmpty())throw new IOException("HTTP "+code+" without Location");
                    if(hops==5)throw new IOException("Too many redirects");
                    URL next=new URL(url,location);
                    // GDTR currently redirects to its HTTP static host. Only this known exact path is upgraded; TLS remains mandatory.
                    if(mirror==null&&(verified==null||verified.source==MrgCatalog.Source.GDTR)
                            &&(url.getHost().equalsIgnoreCase("gdtr.net")||url.getHost().equalsIgnoreCase("www.gdtr.net"))
                            &&"http".equalsIgnoreCase(next.getProtocol())&&next.getHost().equalsIgnoreCase("static.gdtr.net")
                            &&next.getUserInfo()==null&&next.getRef()==null&&next.getQuery()==null&&(next.getPort()==-1||next.getPort()==80)
                            &&next.getPath().matches("/tracks/[0-9]+[.]mrg")
                            &&url.getPath().equals(next.getPath().replace("/tracks/","/mrg/")))
                        next=new URL("https","static.gdtr.net",next.getPath());
                    if(next.getHost().equalsIgnoreCase("static.gdtr.net")&&verified==null
                            &&!url.getHost().equalsIgnoreCase("static.gdtr.net")
                            &&!url.getPath().equals(next.getPath().replace("/tracks/","/mrg/")))
                        throw new IOException("Unexpected static package ID");
                    url=next;continue;
                }
                if(code!=200)throw new IOException("HTTP "+code);
                String type=connection.getContentType();
                if(type!=null&&type.toLowerCase(Locale.ROOT).contains("text/html"))throw new IOException("Server returned HTML instead of MRG");
                // getContentLengthLong is unavailable on some minSdk 21 devices.
                long length=connection.getContentLength();
                if(verified!=null&&length>=0&&length!=verified.size)throw new IOException("Catalog file size changed");
                if(length>MrgValidator.MAX_BYTES||mirror!=null&&length>=0&&length!=mirror.size)throw new IOException("Unexpected download size");
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                try(InputStream in=connection.getInputStream()){
                    byte[] buffer=new byte[8192];
                    for(int n;(n=in.read(buffer))!=-1;){
                        if(cancel.cancelled())throw new InterruptedIOException("Cancelled");
                        if(n==0){int b=in.read();if(b==-1)break;buffer[0]=(byte)b;n=1;}
                        if(out.size()+n>MrgValidator.MAX_BYTES||mirror!=null&&out.size()+n>mirror.size||verified!=null&&out.size()+n>verified.size)throw new IOException("MRG too large");
                        out.write(buffer,0,n);
                        if(length>0)progress.update((int)Math.min(100,out.size()*100L/length));
                    }
                }
                if(cancel.cancelled())throw new InterruptedIOException("Cancelled");
                byte[] bytes=out.toByteArray();
                if(length>=0&&length!=bytes.length)throw new IOException("Incomplete download");
                if(mirror!=null)mirror.verify(bytes);
                if(verified!=null)verified.verify(bytes);else MrgValidator.validate(bytes);
                return bytes;
            }finally{connection.disconnect();}
        }
        throw new IOException("Too many redirects");
    }
}
