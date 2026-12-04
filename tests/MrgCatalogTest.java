import org.happysanta.gd.API.*;
import org.happysanta.gd.Levels.MrgValidator;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public class MrgCatalogTest{
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static String row(String source,int id,byte[] data,String name)throws Exception{
        return source+"\t"+id+"\t"+data.length+"\t"+MrgValidator.sha256Hex(data)+"\t"+MrgValidator.geometryHash(data)+"\t1\t1\t1\t0\t"+name+"\tAuthor\n";
    }
    public static void main(String[] args)throws Exception{
        byte[] a=MrgValidatorTest.pack(true,false),b=MrgValidatorTest.pack(false,true);
        yes(MrgValidator.geometryHash(a).equals(MrgValidator.geometryHash(b)));
        byte[] c=a.clone();c[c.length-1]=1;
        yes(!MrgValidator.geometryHash(a).equals(MrgValidator.geometryHash(c)));
        String s=MrgCatalog.HEADER+"\n"+row("GDTR",1,a,"Первый мод")+row("WHEELIE",1,b,"Alias")+row("GDMOD",1,c,"Первый мод");
        MrgCatalog cat=MrgCatalog.read(new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)));
        yes(cat.size()==2&&cat.search("пЕРВЫЙ",null).size()==2&&cat.search("alias",MrgCatalog.Source.WHEELIE).size()==1);
        yes(cat.search("",MrgCatalog.Source.GDMOD).get(0).originalApiId()==0);
        MrgCatalog.Pack p=cat.search("Alias",null).get(0);
        yes(p.files.size()==2&&p.originalApiId()==1);
        MrgCatalog.FileRef original=p.files.get(0);
        original.verify(a);try{original.verify(c);throw new AssertionError();}catch(IOException expected){}
        yes(p.bundledAsset().equals(MrgCatalog.BUNDLE_DIR+p.geometry+".mrg"));
        yes(p.verifyBundled(a)==original);
        yes(p.verifyBundled(b).source==MrgCatalog.Source.WHEELIE);
        try{p.verifyBundled(c);throw new AssertionError();}catch(IOException expected){}
        byte[] catalogBytes=s.getBytes(StandardCharsets.UTF_8);
        byte[] marker=("GD-MRG-BUNDLE-v1\t"+MrgValidator.sha256Hex(catalogBytes)+"\n").getBytes(StandardCharsets.US_ASCII);
        yes(MrgCatalog.completeBundle(catalogBytes,new ByteArrayInputStream(marker)));
        yes(!MrgCatalog.completeBundle(new byte[]{1},new ByteArrayInputStream(marker)));
        List<String> urls=new ArrayList<>();
        byte[] got=MrgDownload.fetchVerified(original,u->{
            urls.add(u.toExternalForm());
            return urls.size()==1?new MrgDownloadTest.Fake(u,302,"http://static.gdtr.net/tracks/1.mrg",null,new byte[0]):new MrgDownloadTest.Fake(u,200,null,null,a);
        },x->{},()->false);
        yes(Arrays.equals(got,a)&&urls.get(1).equals("https://static.gdtr.net/tracks/1.mrg"));
        MrgCatalog.FileRef gdmod=cat.search("",MrgCatalog.Source.GDMOD).get(0).files.get(0);
        urls.clear();
        yes(Arrays.equals(c,MrgDownload.fetchVerified(gdmod,u->{
            urls.add(u.toExternalForm());
            return urls.size()==1?new MrgDownloadTest.Fake(u,302,"/parts/tracks/1/levels.mrg",null,new byte[0]):new MrgDownloadTest.Fake(u,200,null,null,c);
        },x->{},()->false)));
        MrgDownloadTest.reject(()->MrgDownload.fetchVerified(gdmod,u->new MrgDownloadTest.Fake(u,302,"https://gdmod.ru/parts/tracks/2/levels.mrg",null,new byte[0]),x->{},()->false));
        MrgCatalog local=MrgCatalog.read(new ByteArrayInputStream((MrgCatalog.HEADER+"\n"+row("ARCHIVE",1,a,"Archive")).getBytes(StandardCharsets.UTF_8)));
        MrgCatalog.Pack archive=local.search("",MrgCatalog.Source.ARCHIVE).get(0);
        yes(archive.originalApiId()==0&&archive.verifyBundled(a).source==MrgCatalog.Source.ARCHIVE);
        MrgDownloadTest.reject(()->MrgDownload.fetchVerified(archive.files.get(0),u->{throw new AssertionError("Archive network access");},x->{},()->false));
        if(args.length>0&&new File(args[0]).isFile()){
            MrgCatalog real=MrgCatalog.read(new FileInputStream(args[0]));
            for(MrgCatalog.Source source:MrgCatalog.Source.values())
                if(source!=MrgCatalog.Source.ARCHIVE)yes(!real.search("",source).isEmpty());
            System.out.println("Verified catalog: "+real.size()+" unique geometries");
        }
        System.out.println("MrgCatalogTest PASS");
    }
}
