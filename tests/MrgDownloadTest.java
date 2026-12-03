import org.happysanta.gd.API.MrgDownload;
import java.io.*;
import java.net.*;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
public class MrgDownloadTest {
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static class Fake extends HttpURLConnection{
        int code;String location,type;byte[] data;boolean disconnected;
        Fake(URL u,int c,String l,String t,byte[] b){super(u);code=c;location=l;type=t;data=b;}
        public void connect(){}public boolean usingProxy(){return false;}public void disconnect(){disconnected=true;}
        public int getResponseCode(){return code;}public String getHeaderField(String name){return "Location".equals(name)?location:null;}
        public String getContentType(){return type;}public int getContentLength(){return data.length;}
        public InputStream getInputStream(){return new ByteArrayInputStream(data);}
    }
    interface Work{void run()throws Exception;}
    static void reject(Work w)throws Exception{try{w.run();throw new AssertionError("accepted bad download");}catch(IOException expected){}}
    public static void main(String[] args)throws Exception{
        byte[] valid=MrgValidatorTest.pack(true,false);
        List<Fake> opened=new ArrayList<>();
        byte[] data=MrgDownload.fetch("https://gdtr.net/mrg/78.mrg",null,u->{
            Fake f=opened.isEmpty()?new Fake(u,302,"https://www.gdtr.net/mrg/78.mrg",null,new byte[0]):new Fake(u,200,null,"application/octet-stream",valid);
            opened.add(f);return f;
        },p->{},()->false);
        yes(Arrays.equals(valid,data)&&opened.size()==2&&opened.get(0).disconnected&&opened.get(1).disconnected);
        for(int code:new int[]{301,302,303,307,308}){
            final int[] calls={0};
            yes(Arrays.equals(valid,MrgDownload.fetch("https://gdtr.net/old",null,u->
                calls[0]++==0?new Fake(u,code,"/mrg/78.mrg",null,new byte[0]):new Fake(u,200,null,null,valid),
                p->{},()->false)));
            yes(calls[0]==2);
        }
        reject(()->MrgDownload.fetch("https://gdtr.net/x",null,u->new Fake(u,302,u.getPath()+"/next",null,new byte[0]),p->{},()->false));
        reject(()->MrgDownload.fetch("https://gdtr.net/x",null,u->new Fake(u,404,null,null,new byte[0]),p->{},()->false));
        for(String target:new String[]{"http://gdtr.net/mrg/78.mrg","https://evil.example/x","https://gdtr.net:444/x","https://user@gdtr.net/x","/mrg/78.mrg"}){
            reject(()->MrgDownload.fetch("https://gdtr.net/mrg/78.mrg",null,u->new Fake(u,302,target,null,new byte[0]),p->{},()->false));
        }
        reject(()->MrgDownload.fetch("https://gdtr.net/x",null,u->new Fake(u,302,null,null,new byte[0]),p->{},()->false));
        reject(()->MrgDownload.fetch("https://gdtr.net/x",null,u->new Fake(u,200,null,"text/html",valid),p->{},()->false));
        reject(()->MrgDownload.fetch("https://gdtr.net/x",null,u->new Fake(u,200,null,null,new byte[]{1,2}),p->{},()->false));
        reject(()->MrgDownload.fetch("https://gdtr.net/x",null,u->new Fake(u,200,null,null,valid),p->{},()->true));
        MessageDigest sha=MessageDigest.getInstance("SHA-1");
        sha.update(("blob "+valid.length+"\0").getBytes(StandardCharsets.US_ASCII));
        StringBuilder h=new StringBuilder();for(byte b:sha.digest(valid))h.append(String.format(Locale.ROOT,"%02x",b&255));
        MrgDownload.Expected expected=new MrgDownload.Expected(78,valid.length,h.toString());
        yes(Arrays.equals(valid,MrgDownload.fetch(expected.url(),expected,u->new Fake(u,200,null,null,valid),p->{},()->false)));
        byte[] wrong=valid.clone();wrong[wrong.length-1]^=1;reject(()->expected.verify(wrong));
        if(args.length>0){
            MrgDownload.Expected entry=MrgDownload.lookup(new FileInputStream(args[0]),78);
            yes(entry!=null&&entry.size==31373&&entry.sha.equals("097b471573448dd423ecfd77f78f1af0ed85ca90"));
            yes(MrgDownload.lookup(new FileInputStream(args[0]),Long.MAX_VALUE)==null);
        }
        System.out.println("MrgDownloadTest PASS");
    }
}
