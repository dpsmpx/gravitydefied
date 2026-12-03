import org.happysanta.gd.Levels.MrgValidator;
import org.happysanta.gd.Levels.TrackIndexCache;
import java.io.*;
import java.nio.file.Files;
public class TrackIndexCacheTest {
    static void yes(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        File directory=Files.createTempDirectory("gd-index").toFile();
        try{
            byte[] data=MrgValidatorTest.pack(true,false);
            TrackIndexCache first=new TrackIndexCache(directory);
            MrgValidator.Inspection a=first.inspect(data);
            File file=new File(directory,MrgValidator.sha256Hex(data)+".idx");
            yes(file.isFile());
            byte[] original=Files.readAllBytes(file.toPath());
            MrgValidator.Inspection b=new TrackIndexCache(directory).inspect(data);
            yes(a.tracks[0][0].geometry.equals(b.tracks[0][0].geometry));
            yes(a.tracks[0][0].length==b.tracks[0][0].length);
            yes(a.header.getNames()[0][0].equals(b.header.getNames()[0][0]));
            Files.write(file.toPath(),new byte[]{1,2,3});
            yes(new TrackIndexCache(directory).inspect(data).tracks[0][0].geometry.equals(a.tracks[0][0].geometry));
            yes(java.util.Arrays.equals(original,Files.readAllBytes(file.toPath())));
            byte[] modified=data.clone();modified[modified.length-1]=1;
            yes(!first.inspect(modified).tracks[0][0].geometry.equals(a.tracks[0][0].geometry));
            yes(new File(directory,MrgValidator.sha256Hex(modified)+".idx").isFile());
            byte[] truncated=java.util.Arrays.copyOf(data,data.length-1);
            yes(first.inspect(truncated).tracks[0][0]==null);
            yes(new TrackIndexCache(directory).inspect(truncated).tracks[0][0]==null);
            File blocked=new File(directory,"blocked");Files.write(blocked.toPath(),new byte[]{0});
            yes(new TrackIndexCache(blocked).inspect(data).tracks[0][0]!=null);
        }finally{
            File[] files=directory.listFiles();if(files!=null)for(File f:files)f.delete();
            directory.delete();
        }
        System.out.println("TrackIndexCacheTest PASS");
    }
}
