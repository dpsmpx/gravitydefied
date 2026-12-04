package org.happysanta.gd.Levels;

import org.happysanta.gd.Levels.LevelPackEditor.Pack;
import org.happysanta.gd.Levels.LevelPackEditor.Track;
import org.happysanta.gd.Levels.LevelPackEditor.Point;
import java.util.TreeSet;

/** Fresh queries over the UI-owned mutable draft; never retain an index across calls. */
public final class EditorPackQueries {
    private EditorPackQueries(){}
    private static boolean samePoint(Track a,Track b,int i){
        Point x=a.points.get(i),y=b.points.get(i);
        return x.x==y.x&&x.y==y.y;
    }
    public static boolean sameGeometry(Track a,Track b){
        int n=a.points.size();
        if(n!=b.points.size()||a.startIndex!=b.startIndex||a.finishIndex!=b.finishIndex
                ||a.startY!=b.startY||a.finishY!=b.finishY)return false;
        // Exact cheap probes reject long common prefixes or suffixes. They cannot establish equality.
        if(n>0&&(!samePoint(a,b,0)||!samePoint(a,b,n-1)||!samePoint(a,b,n/2)
                ||!samePoint(a,b,n/4)||!samePoint(a,b,n*3/4)))return false;
        for(int i=0;i<n;i++)if(!samePoint(a,b,i))return false;
        return true;
    }
    public static boolean hasDuplicate(Pack pack,Track target){
        for(int g=0;g<LevelPackEditor.GROUPS;g++)
            for(Track other:pack.groups[g])if(other!=target&&sameGeometry(target,other))return true;
        return false;
    }
    public static String uniqueName(Pack pack,String base){
        TreeSet<String> names=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for(int g=0;g<LevelPackEditor.GROUPS;g++)
            for(Track track:pack.groups[g])if(track.name!=null)names.add(track.name);
        String candidate=base;int counter=2;
        while(names.contains(candidate))candidate=base+" ("+(counter++)+")";
        return candidate;
    }
}
