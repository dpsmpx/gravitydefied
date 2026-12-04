package org.happysanta.gd.Levels;

import java.io.*;
import java.nio.charset.Charset;
import java.util.TreeSet;
import java.util.HashMap;
import java.util.Locale;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;

/** Bounded, Android-independent parser for the legacy three/four-group MRG format. */
public final class MrgValidator {
    public static final int MAX_BYTES=16*1024*1024;
    private static final int MAX_TRACKS=16384;
    private static final Charset CP1251=Charset.forName("windows-1251");
    private MrgValidator(){}
    private static final java.util.function.BooleanSupplier ALWAYS_CURRENT=()->true;
    private static void requireCurrent(java.util.function.BooleanSupplier current)throws InterruptedIOException{
        if(!current.getAsBoolean())throw new InterruptedIOException("MRG operation cancelled");
    }
    public static long copyBounded(InputStream in,OutputStream out)throws IOException{
        return copyBounded(in,out,ALWAYS_CURRENT);
    }
    public static long copyBounded(InputStream in,OutputStream out,java.util.function.BooleanSupplier current)throws IOException{
        byte[] buffer=new byte[8192];long total=0;
        while(true){
            requireCurrent(current);
            int n=in.read(buffer);
            requireCurrent(current);
            if(n==-1)break;
            if(n==0){
                int b=in.read();requireCurrent(current);
                if(b==-1)break;
                if(++total>MAX_BYTES)throw invalid("file too large");out.write(b);continue;
            }
            total+=n;if(total>MAX_BYTES)throw invalid("file too large");out.write(buffer,0,n);
        }
        return total;
    }
    public static byte[] readBounded(InputStream in)throws IOException{
        return readBounded(in,ALWAYS_CURRENT);
    }
    public static byte[] readBounded(InputStream in,java.util.function.BooleanSupplier current)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();copyBounded(in,out,current);return out.toByteArray();
    }
    private static IOException invalid(String detail){return new IOException("Invalid MRG: "+detail);}
    private static final class Cursor{
        final byte[] data;int p;final int end;
        Cursor(byte[] data,int p,int end){this.data=data;this.p=p;this.end=end;}
        int u8()throws IOException{if(p>=end)throw invalid("truncated record");return data[p++]&255;}
        int i32()throws IOException{return (u8()<<24)|(u8()<<16)|(u8()<<8)|u8();}
        int u16()throws IOException{return (u8()<<8)|u8();}
        String name()throws IOException{
            int start=p;
            for(int i=0;i<40;i++)if(u8()==0)return new String(data,start,p-start-1,CP1251).replace('_',' ');
            throw invalid("unterminated track name");
        }
    }
    private static final class Header{
        final LevelHeader value=new LevelHeader();
        final TreeSet<Integer> offsets=new TreeSet<>();
        int first(int fallback){return offsets.isEmpty()?fallback:offsets.first();}
    }
    private static void group(Cursor c,Header h,int group)throws IOException{
        int count=c.i32();
        if(count<0||count>MAX_TRACKS)throw invalid("track count");
        h.value.setCount(group,count);
        for(int i=0;i<count;i++){
            int pointer=c.i32();
            if(pointer<0||pointer>=c.data.length)throw invalid("track offset");
            h.offsets.add(pointer);
            h.value.setPointer(group,i,pointer);
            h.value.setName(group,i,c.name());
            if(c.p>h.first(c.end))throw invalid("header overlaps track");
        }
    }
    private static Header parse(byte[] data)throws IOException{
        if(data==null||data.length<12||data.length>MAX_BYTES)throw invalid("file size");
        Cursor c=new Cursor(data,0,data.length);Header h=new Header();
        for(int g=0;g<3;g++)group(c,h,g);
        if(c.p<h.first(c.end)){
            if(h.first(c.end)-c.p<4)throw invalid("partial fourth group");
            group(c,h,3);
        }else h.value.setCount(3,0);
        if(c.p>h.first(c.end))throw invalid("header overlaps track");
        return h;
    }
    public static LevelHeader readHeader(byte[] data)throws IOException{return parse(data).value;}
    public static LevelHeader validate(byte[] data)throws IOException{
        Header h=parse(data);
        if(!h.value.isCountsOk())throw invalid("empty required group");
        for(int offset:h.offsets){
            Integer next=h.offsets.higher(offset);
            validateTrack(new Cursor(data,offset,next==null?data.length:next),false);
        }
        return h.value;
    }
    private static MessageDigest sha256(){
        try{return MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    private static void number(MessageDigest digest,int value){
        digest.update((byte)(value>>>24));digest.update((byte)(value>>>16));
        digest.update((byte)(value>>>8));digest.update((byte)value);
    }
    private static String hex(byte[] value){
        StringBuilder out=new StringBuilder(value.length*2);
        for(byte b:value)out.append(String.format(Locale.ROOT,"%02x",b&255));
        return out.toString();
    }
    public static String sha256Hex(byte[] data){return hex(sha256().digest(data));}
    /** Loaded pre-extension terrain is stored in 13-bit scaled raw coordinates.
     * Match the canonical MRG fingerprint without hashing synthetic boundary extensions.
     */
    public static String loadedGeometryHash(int sx,int sy,int fx,int fy,int[][] points,int count){
        if(fx<=sx||points==null||count<2||count>32767||count>points.length)return null;
        MessageDigest d=sha256();number(d,sx);number(d,sy);number(d,fx);number(d,fy);number(d,count);
        for(int i=0;i<count;i++){
            if(points[i]==null||points[i].length<2)return null;
            int x=points[i][0],y=points[i][1];
            if((x&8191)!=0||(y&8191)!=0||x/8192<-32768||x/8192>32767||y/8192<-32768||y/8192>32767||
                i>0&&x<=points[i-1][0])return null;
            number(d,x/8192);number(d,y/8192);
        }
        return hex(d.digest());
    }
    /** Stable geometry identity, excluding names/record encodings; includes group/track order and markers. */
    public static String geometryHash(byte[] data)throws IOException{
        return geometryHash(data,parse(data),ALWAYS_CURRENT);
    }
    /** Fresh header counts are a necessary condition, never a proof of equality.
     * Do not consult stored database metadata: a file may have changed. */
    public static boolean matchesPackGeometry(byte[] data,int[] counts,String expected)throws IOException{
        return matchesPackGeometry(data,counts,expected,ALWAYS_CURRENT);
    }
    public static boolean matchesPackGeometry(byte[] data,int[] counts,String expected,
            java.util.function.BooleanSupplier current)throws IOException{
        requireCurrent(current);
        if(counts==null||counts.length!=4||expected==null)return false;
        Header h=parse(data);
        if(!h.value.isCountsOk())throw invalid("empty required group");
        for(int g=0;g<4;g++)if(h.value.getCount(g)!=counts[g])return false;
        return expected.equals(geometryHash(data,h,current));
    }
    private static String geometryHash(byte[] data,Header h,java.util.function.BooleanSupplier current)throws IOException{
        if(!h.value.isCountsOk())throw invalid("empty required group");
        HashMap<Integer,byte[]> tracks=new HashMap<>();
        for(int offset:h.offsets){
            requireCurrent(current);
            Integer next=h.offsets.higher(offset);
            tracks.put(offset,validateTrack(new Cursor(data,offset,next==null?data.length:next),true));
        }
        requireCurrent(current);
        MessageDigest digest=sha256();
        digest.update("GD-MRG-GEOMETRY-v1".getBytes(StandardCharsets.US_ASCII));
        for(int g=0;g<4;g++){
            int count=h.value.getCount(g);number(digest,count);
            for(int i=0;i<count;i++)digest.update(tracks.get(h.value.getPointers()[g][i]));
        }
        return hex(digest.digest());
    }
    public static final class TrackInfo {
        public final String geometry;
        public final double length;
        TrackInfo(String geometry,double length){this.geometry=geometry;this.length=length;}
    }
    /** Recheck a single record at selection time without rehashing the entire pack. */
    public static boolean matchesTrack(byte[] data,int group,int track,String name,String geometry)throws IOException{
        Header h=parse(data);
        if(group<0||group>=4||track<0||track>=h.value.getCount(group)||name==null||geometry==null||
                !name.equals(h.value.getNames()[group][track]))return false;
        int offset=h.value.getPointers()[group][track];
        Integer next=h.offsets.higher(offset);
        return geometry.equals(hex(validateTrack(new Cursor(data,offset,next==null?data.length:next),true)));
    }
    /** Individual records are independently bounded; malformed legacy records have unknown metrics. */
    public static final class Inspection {
        public final LevelHeader header;
        public final TrackInfo[][] tracks;
        Inspection(LevelHeader header,TrackInfo[][] tracks){this.header=header;this.tracks=tracks;}
    }
    public static Inspection inspect(byte[] data)throws IOException{
        Header h=parse(data);
        TrackInfo[][] result=new TrackInfo[4][];
        HashMap<Integer,TrackInfo> byOffset=new HashMap<>();
        for(int offset:h.offsets){
            Integer next=h.offsets.higher(offset);
            try{
                double[] length={0};
                byte[] hash=validateTrack(new Cursor(data,offset,next==null?data.length:next),true,length);
                byOffset.put(offset,new TrackInfo(hex(hash),length[0]));
            }catch(IOException ignored){}
        }
        for(int g=0;g<4;g++){
            result[g]=new TrackInfo[h.value.getCount(g)];
            for(int t=0;t<result[g].length;t++)result[g][t]=byOffset.get(h.value.getPointers()[g][t]);
        }
        return new Inspection(h.value,result);
    }
    private static byte[] validateTrack(Cursor c,boolean fingerprint)throws IOException{
        return validateTrack(c,fingerprint,null);
    }
    private static byte[] validateTrack(Cursor c,boolean fingerprint,double[] length)throws IOException{
        // The classic reader uses marker 50 for an extra 20-byte prefix.
        if(c.u8()==50)for(int i=0;i<20;i++)c.u8();
        int start=c.i32(),startY=c.i32(),finish=c.i32(),finishY=c.i32();
        if(finish<=start)throw invalid("start/finish order");
        int count=c.u16();
        if(count<2||count>32767)throw invalid("point count");
        int x=c.i32(),y=c.i32();
        coordinate(x);coordinate(y);
        int last=x,usable=1;
        // Every point has already passed the signed-16-bit range check.
        // Sign-extension when hashing preserves the canonical 32-bit digest.
        short[] points=fingerprint?new short[count*2]:null;
        if(points!=null){points[0]=(short)x;points[1]=(short)y;}
        for(int i=1;i<count;i++){
            int marker=c.u8();
            if(marker==255){x=c.i32();y=c.i32();}
            else{x+=(byte)marker;y+=(byte)c.u8();}
            coordinate(x);coordinate(y);
            // Match Level.addPoint: legacy non-increasing points are ignored.
            if(x>last){if(points!=null){points[usable*2]=(short)x;points[usable*2+1]=(short)y;}usable++;last=x;}
        }
        if(usable<2)throw invalid("insufficient increasing points");
        if(!fingerprint)return null;
        MessageDigest digest=sha256();number(digest,start);number(digest,startY);number(digest,finish);number(digest,finishY);number(digest,usable);
        for(int i=0;i<usable*2;i++)number(digest,points[i]);
        if(length!=null)for(int i=2;i<usable*2;i+=2)length[0]+=Math.hypot((double)points[i]-points[i-2],(double)points[i+1]-points[i-1]);
        return digest.digest();
    }
    private static void coordinate(int value)throws IOException{
        if(value<-32768||value>32767)throw invalid("raw coordinate overflow");
    }
}
