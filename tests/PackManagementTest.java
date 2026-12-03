import org.happysanta.gd.Storage.PackMetadata;
import org.happysanta.gd.Levels.MrgExportFiles;
import org.happysanta.gd.Levels.MrgValidator;
import java.io.*;
import java.util.Arrays;
import java.nio.file.Files;
public class PackManagementTest {
    interface Work{void run()throws Exception;}
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static void bad(Work w)throws Exception{try{w.run();throw new AssertionError("accepted invalid data");}catch(IOException|IllegalArgumentException expected){}}
    public static void main(String[] args)throws Exception{
        PackMetadata p=PackMetadata.of("  Трассы  "," Автор ");
        yes(p.name.equals("Трассы")&&p.author.equals("Автор"));
        yes(PackMetadata.of("name",null).author.isEmpty());
        bad(()->PackMetadata.of("  ",""));
        bad(()->PackMetadata.of("bad\nname",""));
        bad(()->PackMetadata.of("x".repeat(129),""));
        yes(MrgExportFiles.filename("Трассы.mrg").equals("Трассы.mrg"));
        yes(MrgExportFiles.filename("..").equals("gravity-defied.mrg"));
        yes(!MrgExportFiles.filename("../foo/bar").contains("/"));
        yes(MrgExportFiles.filename("x".repeat(500)).length()<=104);
        File cache=Files.createTempDirectory("gd-export-test").toFile();
        try{
            byte[] data=MrgValidatorTest.pack(true,false);
            File file=MrgExportFiles.stage(cache,out->out.write(data));
            yes(file.equals(MrgExportFiles.resolve(cache,file.getName())));
            yes(Arrays.equals(data,Files.readAllBytes(file.toPath())));
            bad(()->MrgExportFiles.resolve(cache,"../"+file.getName()));
            bad(()->MrgExportFiles.resolve(cache,"other.mrg"));
            bad(()->MrgExportFiles.stage(cache,out->out.write(new byte[]{1,2})));
            bad(()->MrgExportFiles.stage(cache,out->{
                byte[] block=new byte[8192];
                for(int n=0;n<=MrgValidator.MAX_BYTES/block.length;n++)out.write(block);
            }));
            yes(cache.listFiles().length==1);
            yes(file.delete());
            bad(()->MrgExportFiles.resolve(cache,file.getName()));
        }finally{
            File[] files=cache.listFiles();if(files!=null)for(File file:files)file.delete();
            cache.delete();
        }
        System.out.println("PackManagementTest PASS");
    }
}
