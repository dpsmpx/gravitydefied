package org.happysanta.gd.API;

import org.happysanta.gd.Levels.MrgValidator;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

/** Verified, versioned offline catalog. One pack per geometry identity, with source aliases. */
public final class MrgCatalog {
    public static final String ASSET="mrg-catalog-v1.tsv";
    public static final String EXPANDED_ASSET="mrg-catalog-expanded-v1.tsv";
    public static final String BUNDLE_DIR="bundled-mrg/";
    public static final String BUNDLE_MARKER=BUNDLE_DIR+"complete.tsv";
    public static final String HEADER="# GD-MRG-CATALOG-v1";
    public enum Source {
        GDTR("GDTR.net"), WHEELIE("Wheelie / GitHub"), GDMOD("GDmod.ru"), ARCHIVE("All GD Levels");
        public final String label;
        Source(String label){this.label=label;}
    }
    public static final class FileRef {
        public final Source source;
        public final long id;
        public final int size;
        public final String sha256,geometry,name,author;
        public final int[] counts;
        FileRef(String[] f){
            source=Source.valueOf(f[0]);id=Long.parseLong(f[1]);size=Integer.parseInt(f[2]);
            sha256=f[3];geometry=f[4];counts=new int[4];
            for(int i=0;i<4;i++){counts[i]=Integer.parseInt(f[5+i]);if(counts[i]<0||counts[i]>16384||i<3&&counts[i]==0)throw new IllegalArgumentException("Invalid count");}
            name=f[9];author=f[10];
            if(id<=0||size<=0||size>MrgValidator.MAX_BYTES||!sha256.matches("[0-9a-f]{64}")||!geometry.matches("[0-9a-f]{64}")||name.isEmpty()||name.length()>512||author.length()>512)
                throw new IllegalArgumentException("Invalid catalog row");
        }
        public String url(){
            switch(source){
                case GDTR:return "https://gdtr.net/mrg/"+id+".mrg";
                case WHEELIE:return "https://raw.githubusercontent.com/MihailPreis/Wheelie/"+MrgDownload.MIRROR_COMMIT+"/mods-src/packs/"+id+".mrg";
                case GDMOD:return "https://gdmod.ru/?get=levels.mrg&id="+id;
                case ARCHIVE:throw new IllegalStateException("Local archive pack has no network URL");
                default:throw new AssertionError();
            }
        }
        public void verify(byte[] bytes)throws IOException{
            if(bytes.length!=size||!sha256.equals(MrgValidator.sha256Hex(bytes)))throw new IOException("Catalog file checksum or size changed");
            if(!geometry.equals(MrgValidator.geometryHash(bytes)))throw new IOException("Catalog geometry changed");
        }
        String key(){return source.name()+":"+id;}
    }
    public static final class Pack {
        public final String geometry,name,author;
        public final List<FileRef> files;
        Pack(List<FileRef> refs){
            Collections.sort(refs,(a,b)->{int cmp=a.source.compareTo(b.source);return cmp!=0?cmp:Long.compare(a.id,b.id);});
            FileRef first=refs.get(0);
            geometry=first.geometry;name=first.name;author=first.author;
            files=Collections.unmodifiableList(new ArrayList<>(refs));
        }
        public String bundledAsset(){return BUNDLE_DIR+geometry+".mrg";}
        /** Check exact catalog bytes and geometry. Aliases may have different encodings. */
        public FileRef verifyBundled(byte[] bytes)throws IOException{
            String hash=MrgValidator.sha256Hex(bytes);
            for(FileRef f:files)if(f.size==bytes.length&&f.sha256.equals(hash)){
                f.verify(bytes);return f;
            }
            throw new IOException("Bundled MRG does not match catalog");
        }
        public boolean has(Source source){
            for(FileRef f:files)if(f.source==source)return true;
            return false;
        }
        public boolean matches(String normalized){
            if(normalized.isEmpty())return true;
            for(FileRef f:files)if(normalize(f.name).contains(normalized))return true;
            return false;
        }
        public String sources(){
            StringBuilder b=new StringBuilder();
            for(Source s:Source.values())if(has(s)){if(b.length()>0)b.append(" · ");b.append(s.label);}
            return b.toString();
        }
        public String counts(){
            int[] n=files.get(0).counts;
            return n[0]+"/"+n[1]+"/"+n[2]+(n[3]>0?"/"+n[3]:"");
        }
        public long originalApiId(){
            for(FileRef f:files)if(f.source==Source.GDTR)return f.id;
            for(FileRef f:files)if(f.source==Source.WHEELIE)return f.id;
            return 0L; // GDmod IDs must never collide with GDTR IDs.
        }
    }
    private final List<Pack> packs;
    private MrgCatalog(List<Pack> packs){this.packs=Collections.unmodifiableList(packs);}
    public int size(){return packs.size();}
    /** Generated only after every geometry was verified; match the exact current catalog. */
    public static boolean completeBundle(byte[] catalogBytes,InputStream marker)throws IOException{
        if(marker==null)return false;
        try(BufferedReader in=new BufferedReader(new InputStreamReader(marker,StandardCharsets.US_ASCII))){
            String line=in.readLine();
            return ("GD-MRG-BUNDLE-v1\t"+MrgValidator.sha256Hex(catalogBytes)).equals(line)&&in.readLine()==null;
        }
    }
    public List<Pack> search(String query,Source source){
        String normalized=normalize(query);List<Pack> out=new ArrayList<>();
        for(Pack p:packs)if((source==null||p.has(source))&&p.matches(normalized))out.add(p);
        return out;
    }
    private static String normalize(String s){return Normalizer.normalize(s==null?"":s.trim(),Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);}
    public static MrgCatalog read(InputStream input)throws IOException{
        Map<String,List<FileRef>> groups=new LinkedHashMap<>();
        Set<String> seen=new HashSet<>();int rows=0;
        try(BufferedReader in=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8))){
            if(!HEADER.equals(in.readLine()))throw new IOException("Unsupported catalog version");
            for(String line;(line=in.readLine())!=null;){
                if(line.isEmpty())continue;
                if(++rows>20000||line.length()>4096)throw new IOException("Catalog limits exceeded");
                String[] fields=line.split("\t",-1);
                if(fields.length!=11)throw new IOException("Invalid catalog columns");
                FileRef f=new FileRef(fields);
                if(!seen.add(f.key()))throw new IOException("Duplicate source ID");
                List<FileRef> list=groups.get(f.geometry);
                if(list==null){list=new ArrayList<>();groups.put(f.geometry,list);}
                if(!list.isEmpty()&&!Arrays.equals(list.get(0).counts,f.counts))throw new IOException("Geometry count mismatch");
                list.add(f);
            }
        }catch(IllegalArgumentException e){throw new IOException("Invalid catalog data",e);}
        if(groups.isEmpty())throw new IOException("No verified packages");
        List<Pack> result=new ArrayList<>();
        for(List<FileRef> refs:groups.values())result.add(new Pack(refs));
        Collections.sort(result,(a,b)->{int cmp=normalize(a.name).compareTo(normalize(b.name));return cmp!=0?cmp:a.geometry.compareTo(b.geometry);});
        return new MrgCatalog(result);
    }
}
