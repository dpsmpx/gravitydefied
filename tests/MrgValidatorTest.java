import org.happysanta.gd.Levels.MrgValidator;
import org.happysanta.gd.Levels.LevelHeader;
import java.io.*;
import java.util.Arrays;
public class MrgValidatorTest {
    static void yes(boolean v){if(!v)throw new AssertionError();}
    static void reject(byte[] data)throws Exception{try{MrgValidator.validate(data);throw new AssertionError("accepted malformed file");}catch(IOException expected){}}
    static byte[] pack(boolean four,boolean extended)throws Exception{
        ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(b);
        int header=30+(four?4:0);
        for(int i=0;i<3;i++){d.writeInt(1);d.writeInt(header);d.writeByte('A'+i);d.writeByte(0);}
        if(four)d.writeInt(0);
        d.writeByte(extended?50:51);
        if(extended)d.write(new byte[20]);
        d.writeInt(0);d.writeInt(15*8192);d.writeInt(20*8192);d.writeInt(0);
        d.writeShort(3);d.writeInt(0);d.writeInt(0);
        d.writeByte(10);d.writeByte(5);d.writeByte(255);d.writeInt(20);d.writeInt(0);d.flush();
        return b.toByteArray();
    }
    static void put(byte[] a,int i,int value){a[i]=(byte)(value>>>24);a[i+1]=(byte)(value>>>16);a[i+2]=(byte)(value>>>8);a[i+3]=(byte)value;}
    public static void main(String[] args)throws Exception{
        for(boolean fourth:new boolean[]{false,true})for(boolean ext:new boolean[]{false,true}){
            byte[] data=pack(fourth,ext);
            LevelHeader h=MrgValidator.validate(data);
            yes(h.getCount(0)==1&&h.getCount(3)==0&&h.getNames()[3].length==0);
            yes("B".equals(h.getNames()[1][0]));
            String hash=MrgValidator.geometryHash(data);
            int[] counts={1,1,1,0};
            yes(MrgValidator.matchesPackGeometry(data,counts,hash));
            yes(!MrgValidator.matchesPackGeometry(data,new int[]{1,1,1,1},hash));
            byte[] renamed=data.clone();renamed[8]='Z';
            yes(MrgValidator.matchesPackGeometry(renamed,counts,hash));
            byte[] edited=data.clone();edited[edited.length-1]=1;
            yes(!MrgValidator.matchesPackGeometry(edited,counts,hash));
            // The same header is not enough: corruption must be rejected.
            byte[] corrupt=Arrays.copyOf(data,data.length-1);
            yes(!MrgValidator.matchesPackGeometry(corrupt,new int[]{1,1,1,1},hash));
            try{MrgValidator.matchesPackGeometry(corrupt,counts,hash);throw new AssertionError();}
            catch(IOException expected){}
            for(int size=0;size<data.length;size++)reject(Arrays.copyOf(data,size));
            byte[] bad=data.clone();put(bad,0,-1);reject(bad);
            bad=data.clone();put(bad,4,0);reject(bad);
            bad=data.clone();put(bad,4,Integer.MAX_VALUE);reject(bad);
            bad=data.clone();put(bad,data.length-4,32768);reject(bad);
            bad=data.clone();int record=fourth?34:30;if(ext)record+=20;
            put(bad,record+9,-1);reject(bad);
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            yes(MrgValidator.copyBounded(new ByteArrayInputStream(data),out)==data.length);
            yes(Arrays.equals(data,out.toByteArray()));
        }
        try{MrgValidator.copyBounded(new ByteArrayInputStream(new byte[MrgValidator.MAX_BYTES+1]),new OutputStream(){public void write(int v){} public void write(byte[] b,int o,int l){}});throw new AssertionError();}catch(IOException expected){}
        if(args.length>0){
            try(InputStream in=new FileInputStream(args[0])){
                LevelHeader original=MrgValidator.readHeader(MrgValidator.readBounded(in));
                yes(original.getCount(0)==10&&original.getCount(1)==10&&original.getCount(2)==10&&original.getCount(3)==1);
                System.out.println("Bundled MRG header PASS");
            }
        }
        System.out.println("MrgValidatorTest PASS");
    }
}
