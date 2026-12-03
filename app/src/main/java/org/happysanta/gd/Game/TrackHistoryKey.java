package org.happysanta.gd.Game;

/** v2 keys bind history to content, scoped to the installed pack and difficulty. */
public final class TrackHistoryKey {
    private TrackHistoryKey(){}
    public static String of(long packId,int group,String geometry){
        if(packId<=0||group<0||group>=4||geometry==null||geometry.length()!=64)return null;
        for(int i=0;i<64;i++){
            char c=geometry.charAt(i);
            if(!(c>='0'&&c<='9'||c>='a'&&c<='f'))return null;
        }
        return "geom2_"+packId+"_"+group+"_"+geometry+"_";
    }
    /** Old position identities and new content identities can overlap; never add their counts. */
    public static long uniqueLowerBound(long legacy,long verified){
        return Math.max(Math.max(0,legacy),Math.max(0,verified));
    }
}
