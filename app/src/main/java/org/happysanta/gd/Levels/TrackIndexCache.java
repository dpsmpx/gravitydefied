package org.happysanta.gd.Levels;

import java.io.*;
import java.util.Arrays;
import java.util.Comparator;

/** Derived metadata only. MRG bytes remain authoritative; cache failures never block inspection. */
public final class TrackIndexCache {
    private static final int MAGIC=0x47444958, VERSION=1;
    private static final long MAX_ENTRY=16L*1024*1024, MAX_TOTAL=32L*1024*1024;
    private static final int MAX_FILES=1024, MAX_TRACKS=16384;
    private final File directory;
    public TrackIndexCache(File directory){this.directory=directory;}

    public synchronized MrgValidator.Inspection inspect(byte[] data)throws IOException{
        String digest=MrgValidator.sha256Hex(data);
        File target=new File(directory,digest+".idx");
        try{
            MrgValidator.Inspection cached=read(target,digest);
            if(cached!=null){target.setLastModified(System.currentTimeMillis());return cached;}
        }catch(IOException|RuntimeException ignored){}
        MrgValidator.Inspection computed=MrgValidator.inspect(data);
        try{write(target,digest,computed);prune();}catch(IOException|RuntimeException ignored){}
        return computed;
    }
    private static MrgValidator.Inspection read(File file,String digest)throws IOException{
        if(!file.isFile()||file.length()>MAX_ENTRY)return null;
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
            if(in.readInt()!=MAGIC||in.readInt()!=VERSION||!digest.equals(in.readUTF()))return null;
            LevelHeader header=new LevelHeader();
            MrgValidator.TrackInfo[][] tracks=new MrgValidator.TrackInfo[4][];
            for(int g=0;g<4;g++){
                int count=in.readInt();
                if(count<0||count>MAX_TRACKS)throw new IOException("Invalid cache count");
                header.setCount(g,count);tracks[g]=new MrgValidator.TrackInfo[count];
                for(int t=0;t<count;t++){
                    String name=in.readUTF();
                    if(name.length()>40)throw new IOException("Invalid cache name");
                    int pointer=in.readInt();
                    if(pointer<0||pointer>=MrgValidator.MAX_BYTES)throw new IOException("Invalid cache pointer");
                    header.setName(g,t,name);header.setPointer(g,t,pointer);
                    if(in.readBoolean()){
                        String geometry=in.readUTF();double length=in.readDouble();
                        if(!geometry.matches("[0-9a-f]{64}")||Double.isNaN(length)||Double.isInfinite(length)||length<=0)
                            throw new IOException("Invalid cache metric");
                        tracks[g][t]=new MrgValidator.TrackInfo(geometry,length);
                    }
                }
            }
            if(in.read()!=-1)throw new IOException("Trailing cache data");
            return new MrgValidator.Inspection(header,tracks);
        }
    }
    private void write(File target,String digest,MrgValidator.Inspection value)throws IOException{
        if(!directory.isDirectory()&&!directory.mkdirs())return;
        File temp=File.createTempFile("index-",".tmp",directory);
        try{
            try(FileOutputStream file=new FileOutputStream(temp);DataOutputStream out=new DataOutputStream(new BufferedOutputStream(file))){
                out.writeInt(MAGIC);out.writeInt(VERSION);out.writeUTF(digest);
                for(int g=0;g<4;g++){
                    int count=value.header.getCount(g);out.writeInt(count);
                    for(int t=0;t<count;t++){
                        out.writeUTF(value.header.getNames()[g][t]);
                        out.writeInt(value.header.getPointers()[g][t]);
                        MrgValidator.TrackInfo info=value.tracks[g][t];
                        out.writeBoolean(info!=null);
                        if(info!=null){out.writeUTF(info.geometry);out.writeDouble(info.length);}
                    }
                }
                out.flush();
            }
            if(temp.length()<=MAX_ENTRY&&!temp.renameTo(target))throw new IOException("Cache publish failed");
        }finally{temp.delete();}
    }
    private void prune(){
        File[] files=directory.listFiles((dir,name)->name.matches("[0-9a-f]{64}[.]idx"));
        if(files==null)return;
        long bytes=0;for(File f:files)bytes+=f.length();
        Arrays.sort(files,new Comparator<File>(){
            @Override public int compare(File a,File b){return Long.compare(a.lastModified(),b.lastModified());}
        });
        int count=files.length;
        for(File f:files){
            if(count<=MAX_FILES&&bytes<=MAX_TOTAL)break;
            long length=f.length();if(f.delete()){count--;bytes-=length;}
        }
    }
}
