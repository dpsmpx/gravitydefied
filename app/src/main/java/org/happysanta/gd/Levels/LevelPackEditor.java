package org.happysanta.gd.Levels;

import java.io.ByteArrayInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;

public final class LevelPackEditor {

    public static final int GROUPS = 4;
    private static final int MAX_TRACKS = 16384;
    private static final int MAX_POINTS = 32767;
    private static final long COORDINATE_LIMIT = 262143L;
    private static final Charset CP1251 = Charset.forName("windows-1251");

    private LevelPackEditor() {
    }

    public static final class Point {
        public int x;
        public int y;

        public Point(int x, int y) {
            this.x = x;
            this.y = y;
        }

        public Point copy() {
            return new Point(x, y);
        }
    }

    public static final class Track {
        public String name;
        public int startX;
        public int startY;
        public int finishX;
        public int finishY;
        public int startIndex;
        public int finishIndex;
        public final ArrayList<Point> points = new ArrayList<>();

        public Track(String name) {
            this.name = name;
            this.startIndex = 0;
            this.finishIndex = 0;
        }

        public Track copy() {
            Track copy = new Track(name);
            copy.startX = startX;
            copy.startY = startY;
            copy.finishX = finishX;
            copy.finishY = finishY;
            copy.startIndex = startIndex;
            copy.finishIndex = finishIndex;
            copy.points.ensureCapacity(points.size());
            for (Point point : points) {
                copy.points.add(point.copy());
            }
            return copy;
        }
    }

    @SuppressWarnings("unchecked")
    public static final class Pack {
        public String name;
        public String author;
        public final ArrayList<Track>[] groups = (ArrayList<Track>[]) new ArrayList[GROUPS];

        public Pack() {
            for (int i = 0; i < GROUPS; i++) {
                groups[i] = new ArrayList<>();
            }
        }

        public Pack copy() {
            Pack copy = new Pack();
            copy.name = name;
            copy.author = author;
            for (int group = 0; group < GROUPS; group++) {
                copy.groups[group].ensureCapacity(groups[group].size());
                for (Track track : groups[group]) {
                    copy.groups[group].add(track.copy());
                }
            }
            return copy;
        }

        public int totalTracks() {
            int total = 0;
            for (int i = 0; i < GROUPS; i++) {
                total += groups[i].size();
            }
            return total;
        }
    }

    /** Immutable detached writer input. Capture on the UI owner; encode on a worker.
     * Raw MRG points fit in signed shorts. Preserve out-of-range draft values in
     * an int array so validation can reject them rather than truncate them. */
    private static final class FrozenTrack {
        final String name;
        final int startX,startY,finishX,finishY,startIndex,finishIndex,count;
        private final short[] compact;
        private final int[] wide;
        FrozenTrack(Track t){
            name=t.name==null||t.name.trim().isEmpty()?"Untitled":t.name;
            startX=t.startX;startY=t.startY;finishX=t.finishX;finishY=t.finishY;
            count=t.points.size();
            startIndex=t.startIndex<0||t.startIndex>=count?0:t.startIndex;
            finishIndex=t.finishIndex<0||t.finishIndex>=count?count-1:t.finishIndex;
            short[] small=new short[count*2];int[] large=null;
            for(int i=0;i<count;i++){
                Point p=t.points.get(i);
                if(large==null&&(p.x<Short.MIN_VALUE||p.x>Short.MAX_VALUE||p.y<Short.MIN_VALUE||p.y>Short.MAX_VALUE)){
                    large=new int[small.length];
                    for(int j=0;j<i*2;j++)large[j]=small[j];
                }
                if(large==null){small[i*2]=(short)p.x;small[i*2+1]=(short)p.y;}
                else{large[i*2]=p.x;large[i*2+1]=p.y;}
            }
            compact=large==null?small:null;wide=large;
        }
        int x(int i){return compact!=null?compact[2*i]:wide[2*i];}
        int y(int i){return compact!=null?compact[2*i+1]:wide[2*i+1];}
    }

    public static final class Snapshot {
        public final String name,author;
        private final FrozenTrack[][] groups;
        private Snapshot(Pack pack){
            name=pack.name==null?"":pack.name;author=pack.author==null?"":pack.author;
            groups=new FrozenTrack[GROUPS][];
            long minimumBytes=GROUPS*4L;
            for(int g=0;g<GROUPS;g++){
                int count=pack.groups[g].size();
                if(count>MAX_TRACKS)throw new IllegalArgumentException("Too many tracks");
                groups[g]=new FrozenTrack[count];
                for(int i=0;i<count;i++){
                    Track t=pack.groups[g].get(i);
                    int n=t.points.size();
                    if(n<2||n>MAX_POINTS)throw new IllegalArgumentException("Invalid track point count");
                    // Lower bound on encoded size limits UI snapshot allocation even
                    // for a synthetic draft with millions of shared/repeated points.
                    minimumBytes+=5L+27L+2L*(n-1);
                    if(minimumBytes>MrgValidator.MAX_BYTES)throw new IllegalArgumentException("Encoded pack exceeds MRG size limit");
                    groups[g][i]=new FrozenTrack(t);
                }
            }
        }
        public int count(int group){return groups[group].length;}
        public int totalTracks(){int n=0;for(FrozenTrack[] group:groups)n+=group.length;return n;}
        public long geometryBytes(){
            long bytes=0;
            for(FrozenTrack[] group:groups)for(FrozenTrack t:group)
                bytes+=(long)t.count*(t.compact!=null?4:8);
            return bytes;
        }
    }

    public static Snapshot snapshot(Pack pack){return new Snapshot(pack);}

    private static void requireCurrent(java.util.function.BooleanSupplier current)throws IOException{
        if(!current.getAsBoolean())throw new java.io.InterruptedIOException("Editor read cancelled");
    }

    private static Track decode(byte[] data,LevelHeader header,int group,int index,Level scratch)throws IOException{
        int pointer=header.getPointers()[group][index];
        if(pointer<0||pointer>=data.length)throw new IOException("Invalid track pointer");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(data,pointer,data.length-pointer));
        scratch.readTrackData(in,false);
        if(scratch.pointsCount<2||scratch.points==null)
            throw new IOException("Invalid track: "+header.getNames()[group][index]);
        Track track=new Track(header.getNames()[group][index]);
        track.startX=fixedToRaw(scratch.startX);track.startY=fixedToRaw(scratch.startY);
        track.finishX=fixedToRaw(scratch.finishX);track.finishY=fixedToRaw(scratch.finishY);
        track.points.ensureCapacity(scratch.pointsCount);
        for(int i=0;i<scratch.pointsCount;i++)
            track.points.add(new Point(scratch.points[i][0]>>13,scratch.points[i][1]>>13));
        normalizeMarkers(track);
        return track;
    }

    public static Pack read(InputStream input)throws IOException{
        Pack pack=read(input,"","",()->true);
        pack.name=null;pack.author=null;
        return pack;
    }

    public static Pack read(InputStream input,String name,String author)throws IOException{
        return read(input,name,author,()->true);
    }

    public static Pack read(InputStream input,String name,String author,
                            java.util.function.BooleanSupplier current)throws IOException{
        if(input==null)throw new IOException("No level data");
        requireCurrent(current);
        byte[] data=MrgValidator.readBounded(input,current);
        requireCurrent(current);
        LevelHeader header=MrgValidator.readHeader(data);
        Pack pack=new Pack();
        pack.name=name==null?"":name;pack.author=author==null?"":author;
        Level scratch=new Level();
        for(int group=0;group<GROUPS;group++){
            if(header.getCount(group)>MAX_TRACKS)throw new IOException("Too many tracks");
            pack.groups[group].ensureCapacity(header.getCount(group));
            for(int i=0;i<header.getCount(group);i++){
                requireCurrent(current);
                pack.groups[group].add(decode(data,header,group,i,scratch));
            }
        }
        requireCurrent(current);
        return pack;
    }

    public static final class Match{
        public final int group,index;
        public final Track track;
        Match(int group,int index,Track track){this.group=group;this.index=index;this.track=track;}
    }

    /** Header-first library search; decode only matching records within the result budget. */
    public static ArrayList<Match> readMatching(InputStream input,String needle,int limit,
                                               java.util.function.BooleanSupplier current)throws IOException{
        ArrayList<Match> result=new ArrayList<>();
        if(limit<=0)return result;
        if(input==null)throw new IOException("No level data");
        requireCurrent(current);
        byte[] data=MrgValidator.readBounded(input,current);
        requireCurrent(current);
        LevelHeader header=MrgValidator.readHeader(data);
        String query=needle==null?"":needle.toLowerCase(java.util.Locale.ROOT);
        Level scratch=new Level();
        for(int group=0;group<GROUPS;group++){
            for(int i=0;i<header.getCount(group);i++){
                requireCurrent(current);
                String name=header.getNames()[group][i];
                if(!query.isEmpty()&&!name.toLowerCase(java.util.Locale.ROOT).contains(query))continue;
                try{
                    result.add(new Match(group,i,decode(data,header,group,i,scratch)));
                }catch(IOException ignored){
                    // An unreadable match must not hide valid tracks in the same pack.
                }
                if(result.size()>=limit){requireCurrent(current);return result;}
            }
        }
        requireCurrent(current);
        return result;
    }

    /** Compatibility entry point for callers owning a mutable Pack. */
    public static void write(Pack pack, OutputStream output)throws IOException{
        validate(pack);
        final Snapshot captured;
        try{captured=snapshot(pack);}
        catch(IllegalArgumentException ex){throw new IOException(ex.getMessage(),ex);}
        write(captured,output);
    }

    public static void write(Snapshot pack,OutputStream output)throws IOException{
        if(pack==null)throw new IOException("Invalid level pack");
        int headerSize=GROUPS*4;
        for(int group=0;group<GROUPS;group++){
            if(group<3&&pack.count(group)==0)throw new IOException("Easy, Medium and Hard must each contain at least one track");
            for(FrozenTrack track:pack.groups[group]){
                validateFrozen(track);
                headerSize+=4+encodeName(track.name).length+1;
            }
        }
        // Preflight exact record lengths before emitting any bytes.
        long total=headerSize;
        int[] recordLengths=new int[pack.totalTracks()];
        int lengthIndex=0;
        for(FrozenTrack[] group:pack.groups)for(FrozenTrack track:group){
            int length=encodedTrackLength(track);
            total+=length;
            if(total>MrgValidator.MAX_BYTES)throw new IOException("Encoded pack exceeds MRG size limit");
            recordLengths[lengthIndex++]=length;
        }

        // Do not close the caller's stream. Encode directly from immutable arrays.
        DataOutputStream out=new DataOutputStream(new BufferedOutputStream(output));
        int pointer=headerSize,recordIndex=0;
        for(FrozenTrack[] group:pack.groups){
            out.writeInt(group.length);
            for(FrozenTrack track:group){
                out.writeInt(pointer);
                out.write(encodeName(track.name));
                out.writeByte(0);
                pointer+=recordLengths[recordIndex++];
            }
        }
        for(FrozenTrack[] group:pack.groups)for(FrozenTrack track:group)encodeTrack(track,out);
        out.flush();
    }

    private static void validateFrozen(FrozenTrack track)throws IOException{
        validateCoordinate(track.startX);validateCoordinate(track.startY);
        validateCoordinate(track.finishX);validateCoordinate(track.finishY);
        if(track.wide!=null)throw new IOException("Track point exceeds raw MRG coordinate range");
        for(int i=1;i<track.count;i++)if(track.x(i)<=track.x(i-1))
            throw new IOException("Track points must have strictly increasing X coordinates");
        if(track.finishIndex<=track.startIndex)throw new IOException("Finish must be after Start");
    }

    public static Pack createDefaultEditablePack() {
        Pack pack = new Pack();
        pack.name = "New levels";
        pack.author = "";
        for (int group = 0; group < 3; group++) {
            pack.groups[group].add(createDefaultTrack(group == 0 ? "New Track" : "New Track " + (group + 1)));
        }
        return pack;
    }

    public static Track createDefaultTrack(String name) {
        Track track = new Track(name);
        track.points.add(new Point(0, 0));
        track.points.add(new Point(20, 4));
        track.points.add(new Point(40, -2));
        track.points.add(new Point(60, 6));
        track.points.add(new Point(90, 0));
        track.startIndex = 0;
        track.finishIndex = track.points.size() - 1;
        track.startX = track.points.get(track.startIndex).x;
        track.finishX = track.points.get(track.finishIndex).x;
        track.startY = 15;
        track.finishY = track.points.get(track.finishIndex).y;
        return track;
    }

    public static void normalizeMarkers(Track track) {
        if (track.points.isEmpty()) {
            track.startIndex = 0;
            track.finishIndex = 0;
            return;
        }

        track.startIndex = findStartIndex(track);
        track.finishIndex = findFinishIndex(track);
        if (track.finishIndex <= track.startIndex) {
            track.finishIndex = track.points.size() - 1;
        }
        track.startX = track.points.get(track.startIndex).x;
        track.finishX = track.points.get(track.finishIndex).x;
    }

    private static int findStartIndex(Track track) {
        for (int i = 0; i < track.points.size(); i++) {
            if (track.points.get(i).x == track.startX) {
                return i;
            }
        }
        for (int i = 0; i < track.points.size(); i++) {
            if (track.points.get(i).x >= track.startX) {
                return i;
            }
        }
        return 0;
    }

    private static int findFinishIndex(Track track) {
        for (int i = track.points.size() - 1; i >= 0; i--) {
            if (track.points.get(i).x <= track.finishX) {
                return i;
            }
        }
        return track.points.size() - 1;
    }

    private static void validate(Pack pack) throws IOException {
        if (pack == null || pack.groups == null || pack.groups.length != GROUPS) {
            throw new IOException("Invalid level pack");
        }
        if (pack.name == null) {
            pack.name = "";
        }
        if (pack.author == null) {
            pack.author = "";
        }

        for (int group = 0; group < GROUPS; group++) {
            if (pack.groups[group] == null) {
                throw new IOException("Invalid track group");
            }
            if (pack.groups[group].size() > MAX_TRACKS) {
                throw new IOException("Too many tracks");
            }
            if (group < 3 && pack.groups[group].isEmpty()) {
                throw new IOException("Easy, Medium and Hard must each contain at least one track");
            }

            for (Track track : pack.groups[group]) {
                if (track == null || track.points == null || track.points.size() < 2) {
                    throw new IOException("Track must contain at least two points");
                }
                if (track.points.size() > MAX_POINTS) {
                    throw new IOException("Track has too many points");
                }
                if (track.name == null || track.name.trim().isEmpty()) {
                    track.name = "Untitled";
                }

                for (int i = 1; i < track.points.size(); i++) {
                    if (track.points.get(i).x <= track.points.get(i - 1).x) {
                        throw new IOException("Track points must have strictly increasing X coordinates");
                    }
                }

                validateCoordinate(track.startX);
                validateCoordinate(track.startY);
                validateCoordinate(track.finishX);
                validateCoordinate(track.finishY);
                for (Point point : track.points) {
                    if (point.x < -32768 || point.x > 32767 || point.y < -32768 || point.y > 32767) {
                        throw new IOException("Track point exceeds raw MRG coordinate range");
                    }
                }

                if (track.startIndex < 0 || track.startIndex >= track.points.size()) {
                    track.startIndex = 0;
                }
                if (track.finishIndex < 0 || track.finishIndex >= track.points.size()) {
                    track.finishIndex = track.points.size() - 1;
                }
                if (track.finishIndex <= track.startIndex) {
                    throw new IOException("Finish must be after Start");
                }
                track.startX = track.points.get(track.startIndex).x;
                track.finishX = track.points.get(track.finishIndex).x;
            }
        }
    }

    private static boolean compactDelta(int dx,int dy) {
        return dx >= -128 && dx <= 127 && dx != -1 && dy >= -128 && dy <= 127;
    }

    private static int encodedTrackLength(FrozenTrack track){
        int length=27;
        for(int i=1;i<track.count;i++)
            length+=compactDelta(track.x(i)-track.x(i-1),track.y(i)-track.y(i-1))?2:9;
        return length;
    }

    private static void encodeTrack(FrozenTrack track,DataOutputStream out)throws IOException{
        out.writeByte(0x33);
        out.writeInt(rawToFixed(track.x(track.startIndex)));
        out.writeInt(rawToFixed(track.startY));
        out.writeInt(rawToFixed(track.x(track.finishIndex)));
        out.writeInt(rawToFixed(track.finishY));
        out.writeShort(track.count);
        out.writeInt(track.x(0));out.writeInt(track.y(0));
        for(int i=1;i<track.count;i++){
            int dx=track.x(i)-track.x(i-1),dy=track.y(i)-track.y(i-1);
            if(compactDelta(dx,dy)){out.writeByte(dx);out.writeByte(dy);}
            else{out.writeByte(0xFF);out.writeInt(track.x(i));out.writeInt(track.y(i));}
        }
    }

    private static byte[] encodeName(String value) {
        String text = value == null ? "" : value.replace('\u0000', ' ').replace('\n', ' ').replace('\r', ' ');
        byte[] bytes = text.getBytes(CP1251);
        if (bytes.length <= 39) {
            return bytes;
        }
        byte[] truncated = new byte[39];
        System.arraycopy(bytes, 0, truncated, 0, 39);
        return truncated;
    }

    private static int fixedToRaw(int fixed) {
        return fixed >> 13;
    }

    private static int rawToFixed(int raw) throws IOException {
        long value = raw * 8192L;
        if (value > Integer.MAX_VALUE || value < Integer.MIN_VALUE) {
            throw new IOException("Coordinate is out of range");
        }
        return (int) value;
    }

    private static void validateCoordinate(int value) throws IOException {
        if (Math.abs((long) value) > COORDINATE_LIMIT) {
            throw new IOException("Coordinate is out of range");
        }
    }
}
