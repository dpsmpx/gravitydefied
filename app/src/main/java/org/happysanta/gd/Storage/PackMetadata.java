package org.happysanta.gd.Storage;

/** Local display metadata, not part of MRG geometry or competitive identity. */
public final class PackMetadata {
    public static final int MAX_LENGTH=128;
    public final String name,author;
    private PackMetadata(String name,String author){this.name=name;this.author=author;}
    public static PackMetadata of(String name,String author){
        return new PackMetadata(clean(name,true),clean(author,false));
    }
    private static String clean(String value,boolean required){
        String text=value==null?"":value.trim();
        if(text.length()>MAX_LENGTH||required&&text.isEmpty())throw new IllegalArgumentException("Invalid pack metadata");
        for(int i=0;i<text.length();i++)if(Character.isISOControl(text.charAt(i)))throw new IllegalArgumentException("Invalid pack metadata");
        return text;
    }
}
