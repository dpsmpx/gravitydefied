import org.happysanta.gd.Levels.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Exercise the production MRG reader and track-preparation path for every new entry. */
public class MrgArchiveLoadTest {
    static byte[] read(ZipFile zip,String name)throws IOException{
        ZipEntry entry=zip.getEntry(name);
        if(entry==null)throw new IOException("Missing "+name);
        try(InputStream in=zip.getInputStream(entry)){return MrgValidator.readBounded(in);}
    }
    public static void main(String[] args)throws Exception{
        int packs=0,tracks=0;
        Set<String> unique=new HashSet<>();
        try(ZipFile apk=new ZipFile(args[0])){
            byte[] catalog=read(apk,"assets/mrg-catalog-expanded-v1.tsv");
            for(String line:new String(catalog,StandardCharsets.UTF_8).split("\n")){
                if(!line.startsWith("ARCHIVE\t"))continue;
                String[] row=line.split("\t",-1);
                if(row.length!=11)throw new AssertionError("Invalid archive catalog");
                byte[] data=read(apk,"assets/bundled-mrg/"+row[4]+".mrg");
                LevelHeader header=MrgValidator.validate(data);
                if(!row[3].equals(MrgValidator.sha256Hex(data))||!row[4].equals(MrgValidator.geometryHash(data)))
                    throw new AssertionError("Pack identity "+row[1]);
                MrgValidator.Inspection inspection=MrgValidator.inspect(data);
                Loader loader=new Loader(null,name->new ByteArrayInputStream(data));
                for(int g=0;g<4;g++){
                    if(header.getCount(g)!=Integer.parseInt(row[5+g]))throw new AssertionError("Count mismatch");
                    for(int t=0;t<header.getCount(g);t++){
                        MrgValidator.TrackInfo info=inspection.tracks[g][t];
                        if(info==null||!unique.add(info.geometry))throw new AssertionError("Invalid/duplicate track "+row[1]+":"+g+":"+t);
                        try{
                            Loader.Selection prepared=loader.prepareSelection(g,t);
                            if(!loader.commitSelection(prepared))throw new AssertionError("Commit failed");
                        }catch(Exception e){throw new AssertionError("Loader rejected "+row[1]+":"+g+":"+t+" "+info.geometry,e);}
                        if(loader.levels==null||!info.geometry.equals(loader.levels.getSourceGeometry()))
                            throw new AssertionError("Loader geometry mismatch "+row[1]+":"+g+":"+t);
                        tracks++;
                    }
                }
                packs++;
                if(packs%100==0)System.out.println("Loaded "+packs+" packs / "+tracks+" tracks");
            }
        }
        if(packs!=1811||tracks!=69230||unique.size()!=69230)throw new AssertionError("Incomplete loader coverage "+packs+"/"+tracks);
        System.out.println("MRG archive actual game loader PASS: "+packs+" packs / "+tracks+" tracks");
    }
}
