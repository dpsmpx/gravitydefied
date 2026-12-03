package org.happysanta.gd.Levels;

import java.io.*;

/** Private, bounded snapshot used by the SAF draft-export picker. */
public final class MrgExportFiles {
    private static final String PREFIX="mrg-draft-";
    private MrgExportFiles(){}
    public interface Writer {void write(OutputStream out)throws IOException;}
    public static String filename(String name){
        String safe=(name==null?"":name).replaceAll("[^\\p{L}\\p{N}._ -]","_").trim()
                .replaceFirst("(?i)[.]mrg$","").replaceAll("^[. ]+|[. ]+$","");
        if(safe.length()>100){
            int end=100;
            if(Character.isHighSurrogate(safe.charAt(end-1)))end--;
            safe=safe.substring(0,end).trim().replaceAll("[. ]+$","");
        }
        return (safe.isEmpty()?"gravity-defied":safe)+".mrg";
    }
    /** The token is only a generated file name, never a path supplied by another app. */
    public static File resolve(File cache,String token)throws IOException{
        if(token==null||!token.matches("mrg-draft-[A-Za-z0-9_-]+[.]mrg"))throw new IOException("Invalid draft token");
        File parent=cache.getCanonicalFile(),file=new File(parent,token);
        if(!file.getCanonicalFile().equals(file)||!file.isFile())throw new IOException("Draft snapshot unavailable");
        return file;
    }
    public static File stage(File cache,Writer writer)throws IOException{
        File file=File.createTempFile(PREFIX,".mrg",cache);
        boolean success=false;
        try{
            try(FileOutputStream raw=new FileOutputStream(file)){
                OutputStream bounded=new OutputStream(){
                    private long total;
                    private void reserve(int n)throws IOException{
                        if(n<0||total+n>MrgValidator.MAX_BYTES)throw new IOException("MRG exceeds export size limit");
                        total+=n;
                    }
                    @Override public void write(int b)throws IOException{reserve(1);raw.write(b);}
                    @Override public void write(byte[] b,int off,int len)throws IOException{reserve(len);raw.write(b,off,len);}
                    @Override public void flush()throws IOException{raw.flush();}
                };
                writer.write(bounded);bounded.flush();
            }
            try(InputStream in=new FileInputStream(file)){MrgValidator.validate(MrgValidator.readBounded(in));}
            success=true;return file;
        }finally{if(!success)file.delete();}
    }
}
