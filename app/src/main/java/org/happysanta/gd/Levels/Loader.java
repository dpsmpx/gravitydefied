package org.happysanta.gd.Levels;

import org.happysanta.gd.Game.GameView;
import org.happysanta.gd.Menu.SimpleMenuElement;
import org.happysanta.gd.Game.Physics;
import org.happysanta.gd.Storage.ReplayIdentity;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

import static org.happysanta.gd.Helpers.logDebug;

public class Loader {

	//public static final int m_bI;
	// public static final int m_forI = 1;
	// public static final int m_intI = 2;
	//public static final int m_doI;
	private static final int IMPOSSIBLE_EXTENSION_POINTS = 5;
	private static final int IMPOSSIBLE_GROUP = 3;
	private static final int IMPOSSIBLE_TRACK = 0;
	private static final int FIRST_SOURCE_GROUP = 0;
	private static final int FIRST_SOURCE_TRACK = 0;
	private static final int LAST_SOURCE_GROUP = 2;

	// public static final int m_ifI = 1;

	public File levelsFile;
	public volatile Level levels;
	public int m_nullI;
	public int m_fI;
	public String names[][];
	public int m_jI;
	public int m_iI;
	public int m_longI;
	public int m_eI;
	public int m_dI;
	public int m_distanceI;

	private volatile boolean perspectiveEnabled = true;
	private volatile boolean shadowsEnabled = true;
	private int pointers[][] = new int[4][];
	private int m_eaI = 0;
	private int m_faI = 0;
	private int m_aI = 0;
	private int m_kI = 0;
	private int m_saaI[][];
	private int m_haI[];
	private int m_vaI[];
	private int m_daI;
	// Serialize selection and pack reads separately from the short physics publication monitor.
	private final Object selectionLock=new Object();
	private long selectionRevision;
	private PreparedTrack currentPrepared;

	/** Reopen the same bundled source for every decode, independent of Activity lifetime. */
	@FunctionalInterface public interface AssetSource {
		InputStream open(String name)throws IOException;
	}
	private final AssetSource assets;

	/** File-only loader for host tools; bundled packs require an explicit source. */
	public Loader(File levelsFile) throws IOException {
		this(levelsFile,name->{throw new IOException("Bundled asset source required");});
	}

	public Loader(File levelsFile,AssetSource assets) throws IOException {
		this.assets=java.util.Objects.requireNonNull(assets);
		this.levelsFile=levelsFile;
		reset();
	}

	private void reset() throws IOException {
		m_saaI = null;
		levels = null;
		m_haI = new int[3];
		m_vaI = new int[3];
		m_nullI = 0;
		m_fI = -1;
		names = new String[4][];
		m_daI = 0;
		m_distanceI = 0;
		for (int j = 0; j < 3; j++) {
			m_haI[j] = (int) ((long) (Physics.bodyRadius(j) + 19660 >> 1) * (long) (Physics.bodyRadius(j) + 19660 >> 1) >> 16);
			m_vaI[j] = (int) ((long) (Physics.bodyRadius(j) - 19660 >> 1) * (long) (Physics.bodyRadius(j) - 19660 >> 1) >> 16);
		}

		// try {
		readLevels();
		// } catch ( _ex) {
		//	_ex.printStackTrace();
		//}
		_ifvV();
	}


	public void setLevelsFile(File file) throws IOException {
		synchronized(selectionLock){
			Loader candidate=new Loader(file,assets);
			if(candidate.levels==null)throw new IOException("Unable to load pack");
			synchronized(this){
				levelsFile=candidate.levelsFile;
				pointers=candidate.pointers;names=candidate.names;
				m_haI=candidate.m_haI;m_vaI=candidate.m_vaI;
				m_nullI=candidate.m_nullI;m_fI=candidate.m_fI;
				m_saaI=candidate.m_saaI;m_daI=candidate.m_daI;
				m_longI=candidate.m_longI;m_distanceI=0;
				m_eaI=m_faI=m_aI=m_kI=0;
				currentPrepared=candidate.currentPrepared;
				selectionRevision++;
				levels=candidate.levels;
			}
		}
	}

	public InputStream getLevelsInputStream(String s) throws IOException {
		if (levelsFile == null)
			return assets.open(s);
		else
			return new FileInputStream(levelsFile);
	}

	private void readLevels() throws IOException {
		//try {
		InputStream in = getLevelsInputStream("levels.mrg");
		LevelHeader header = Reader.readHeader(in);

		pointers = header.getPointers();
		names = header.getNames();
		//} catch (Exception ex) {
		//	logDebug("Levels.Loader: error while reading mrg file");
		//	ex.printStackTrace();
		//}
	}

	public String getLevelName(int j, int k) {
		if (j < names.length && k < names[j].length)
			return names[j][k];
		else
			return "---";
	}

	public void _ifvV() {
		synchronized(selectionLock){
			try{
				_doIII(m_nullI,m_fI+1);
			}catch(InvalidTrackException e){e.printStackTrace();}
		}
	}

	public int _doIII(int group,int track) throws InvalidTrackException {
		synchronized(selectionLock){
			Selection selection=prepareSelection(group,track);
			if(!commitSelection(selection))throw new InvalidTrackException(new IOException("Stale track selection"));
			return selection.track;
		}
	}

	/** Changes on every successful geometry publication or pack replacement. */
	public synchronized long getSelectionRevision(){return selectionRevision;}

	/** Opaque prepared selection, tied to this loader and its publication revision. */
	public static final class Selection {
		private final Loader owner;
		private final long revision;
		private final int group,track;
		private final boolean temporary;
		private final PreparedTrack prepared;
		private Selection(Loader owner,long revision,int group,int track,PreparedTrack prepared,boolean temporary){
			this.owner=owner;this.revision=revision;this.group=group;this.track=track;this.prepared=prepared;this.temporary=temporary;
		}
	}

	public Selection prepareSelection(int group,int track) throws InvalidTrackException {
		synchronized(selectionLock){
			long revision;
			synchronized(this){revision=selectionRevision;}
			if(group<0||group>=names.length||names[group]==null||names[group].length==0||track<0)
				throw new InvalidTrackException(new IOException("Invalid track selection"));
			if(track>=names[group].length)track=0;
			try{
				Level candidate=readTrackAt(group,track);
				if(candidate==null)throw new IOException("Missing track");
				if(group==IMPOSSIBLE_GROUP&&track==IMPOSSIBLE_TRACK&&
					"Impossible".equals(getLevelName(group,track)))addImpossibleBoundaryPlatforms(candidate);
				return new Selection(this,revision,group,track,prepare(candidate),false);
			}catch(IOException e){throw new InvalidTrackException(e);}
		}
	}

	/** Prepare session-only geometry, retaining the current pack/track slot. Caller owns the draft until commit. */
	public Selection prepareTemporary(Level candidate) throws InvalidTrackException {
		synchronized(selectionLock){
			long revision;
			int group,track;
			synchronized(this){revision=selectionRevision;group=m_nullI;track=m_fI;}
			return new Selection(this,revision,group,track,prepare(candidate),true);
		}
	}

	/** Constant-time publication only. No file I/O or selection-lock acquisition. */
	public synchronized boolean commitSelection(Selection selection){
		if(selection==null||selection.owner!=this||selection.revision!=selectionRevision)return false;
		m_nullI=selection.group;m_fI=selection.track;
		publish(selection.prepared);
		return true;
	}

	/** Retain immutable prepared geometry and its slot while a temporary session is active.
	 * Collision window is deliberately reset on restoration, not restored mid-race.
	 */
	public static final class RestorePoint {
		private final Loader owner;
		private final PreparedTrack original;
		private final int group,track;
		private final long temporaryRevision;
		private RestorePoint(Loader owner,PreparedTrack original,int group,int track,long temporaryRevision){
			this.owner=owner;this.original=original;this.group=group;this.track=track;
			this.temporaryRevision=temporaryRevision;
		}
	}

	public synchronized RestorePoint commitTemporary(Selection selection){
		if(currentPrepared==null||currentPrepared.level!=levels||selection==null||!selection.temporary||
			selection.group!=m_nullI||selection.track!=m_fI)return null;
		PreparedTrack original=currentPrepared;
		int group=m_nullI,track=m_fI;
		if(!commitSelection(selection))return null;
		return new RestorePoint(this,original,group,track,selectionRevision);
	}

	/** A stale, foreign or already restored token cannot replace the current track. */
	public synchronized boolean restoreTemporary(RestorePoint point){
		if(point==null||point.owner!=this||point.temporaryRevision!=selectionRevision)return false;
		m_nullI=point.group;m_fI=point.track;
		publish(point.original);
		return true;
	}

	private void addImpossibleBoundaryPlatforms(Level impossible) throws IOException {
		if (impossible == null || impossible.pointsCount < 2)
			return;
		if (names == null || pointers == null || pointers.length < 3)
			return;

		Level firstSource = readTrackAt(FIRST_SOURCE_GROUP, FIRST_SOURCE_TRACK);
		Level lastSource = null;
		if (names[LAST_SOURCE_GROUP] != null && names[LAST_SOURCE_GROUP].length > 0)
			lastSource = readTrackAt(LAST_SOURCE_GROUP, names[LAST_SOURCE_GROUP].length - 1);

		int[][] prefix = buildBoundaryExtension(firstSource, impossible, true);
		int[][] suffix = buildBoundaryExtension(lastSource, impossible, false);

		int prefixCount = prefix == null ? 0 : prefix.length;
		int suffixCount = suffix == null ? 0 : suffix.length;
		if (prefixCount == 0) {
			addFallbackStartPlatform(impossible);
			prefix = null;
			prefixCount = 0;
		}
		if (suffixCount == 0) {
			addFallbackFinishPlatform(impossible);
			suffix = null;
			suffixCount = 0;
		}

		int[][] patched = new int[prefixCount + impossible.pointsCount + suffixCount][2];
		int out = 0;
		if (prefixCount > 0) {
			System.arraycopy(prefix, 0, patched, out, prefixCount);
			out += prefixCount;
		}
		System.arraycopy(impossible.points, 0, patched, out, impossible.pointsCount);
		out += impossible.pointsCount;
		if (suffixCount > 0)
			System.arraycopy(suffix, 0, patched, out, suffixCount);

		impossible.points = patched;
		impossible.pointsCount = patched.length;
	}

	private int[][] buildBoundaryExtension(Level source, Level target, boolean start) {
		if (source == null || source.points == null || source.pointsCount < 2
				|| target.points == null || target.pointsCount < 2)
			return null;

		int markerIndex = findPointAtX(source, start ? source.startX : source.finishX, start);
		if (start) {
			if (markerIndex <= 0 || target.points[0][0] != target.startX)
				return null;
			int from = Math.max(0, markerIndex - IMPOSSIBLE_EXTENSION_POINTS);
			int count = markerIndex - from;
			if (count <= 0)
				return null;

			int dx = target.points[0][0] - source.points[markerIndex][0];
			int dy = target.points[0][1] - source.points[markerIndex][1];
			int[][] extension = new int[count][2];
			for (int i = 0; i < count; i++) {
				int sourceIndex = from + i;
				extension[i][0] = source.points[sourceIndex][0] + dx;
				extension[i][1] = source.points[sourceIndex][1] + dy;
			}
			return extension;
		}

		if (markerIndex < 0 || markerIndex >= source.pointsCount - 1
				|| target.points[target.pointsCount - 1][0] != target.finishX)
			return null;
		int from = markerIndex + 1;
		int to = Math.min(source.pointsCount - 1, markerIndex + IMPOSSIBLE_EXTENSION_POINTS);
		int count = to - from + 1;
		if (count <= 0)
			return null;

		int dx = target.points[target.pointsCount - 1][0] - source.points[markerIndex][0];
		int dy = target.points[target.pointsCount - 1][1] - source.points[markerIndex][1];
		int[][] extension = new int[count][2];
		for (int i = 0; i < count; i++) {
			int sourceIndex = from + i;
			extension[i][0] = source.points[sourceIndex][0] + dx;
			extension[i][1] = source.points[sourceIndex][1] + dy;
		}
		return extension;
	}

	private int findPointAtX(Level level, int x, boolean fromStart) {
		if (level == null || level.points == null)
			return -1;
		if (fromStart) {
			for (int i = 0; i < level.pointsCount; i++) {
				if (level.points[i][0] == x)
					return i;
			}
		} else {
			for (int i = level.pointsCount - 1; i >= 0; i--) {
				if (level.points[i][0] == x)
					return i;
			}
		}
		return -1;
	}

    /** Read a separate geometry snapshot without touching the live physics or collision state. */
    public Level readReplayTrack(int group, int track) throws IOException {
        synchronized(selectionLock){
        Level result = readTrackAt(group, track);
        if (result == null || result.pointsCount < 2) throw new IOException("Invalid track");
        if (group == IMPOSSIBLE_GROUP && track == IMPOSSIBLE_TRACK
                && "Impossible".equals(getLevelName(group, track))) addImpossibleBoundaryPlatforms(result);
        boolean start = false, finish = false;
        int n = result.pointsCount;
        for (int i = 0; i < n; i++) {
            if (!start && result.points[i][0] >= result.startX) {
                result.m_gotoI = result.points[i][0] == result.startX ? i : i + 1;
                start = true;
            }
            if (!finish && result.points[i][0] >= result.finishX) {
                result.m_forI = i;
                finish = true;
            }
        }
        if (!start) result.m_gotoI = 1;
        if (!finish) result.m_forI = n - 1;
        if (result.m_gotoI >= n || result.m_forI >= n) throw new IOException("Invalid track markers");
        return result;
        }
    }

	private Level readTrackAt(int group, int track) throws IOException {
		if (group < 0 || group >= pointers.length || pointers[group] == null
				|| track < 0 || track >= pointers[group].length)
			return null;

		try(DataInputStream dis=new DataInputStream(getLevelsInputStream("levels.mrg"))){
		int remaining = pointers[group][track];
		while (remaining > 0) {
			int skipped = dis.skipBytes(remaining);
			if (skipped <= 0)
				throw new IOException("Unable to seek level track");
			remaining -= skipped;
		}

		Level result = new Level();
		result.readTrackData(dis);
		return result;
		}
	}

	private void addFallbackStartPlatform(Level level) {
		if (level == null || level.pointsCount < 1)
			return;
		int baseX = level.points[0][0];
		int baseY = level.points[0][1];
		int[][] patched = new int[level.pointsCount + 3][2];
		patched[0][0] = baseX - (24 << 13);
		patched[0][1] = baseY;
		patched[1][0] = baseX - (12 << 13);
		patched[1][1] = baseY;
		patched[2][0] = baseX - (6 << 13);
		patched[2][1] = baseY;
		System.arraycopy(level.points, 0, patched, 3, level.pointsCount);
		level.points = patched;
		level.pointsCount = patched.length;
	}

	private void addFallbackFinishPlatform(Level level) {
		if (level == null || level.pointsCount < 1)
			return;
		int baseX = level.points[level.pointsCount - 1][0];
		int baseY = level.points[level.pointsCount - 1][1];
		int[][] patched = new int[level.pointsCount + 3][2];
		System.arraycopy(level.points, 0, patched, 0, level.pointsCount);
		patched[level.pointsCount][0] = baseX + (6 << 13);
		patched[level.pointsCount][1] = baseY;
		patched[level.pointsCount + 1][0] = baseX + (12 << 13);
		patched[level.pointsCount + 1][1] = baseY;
		patched[level.pointsCount + 2][0] = baseX + (24 << 13);
		patched[level.pointsCount + 2][1] = baseY;
		level.points = patched;
		level.pointsCount = patched.length;
	}

	public void _ifIV(int j) {
		m_jI = levels.startX << 1;
		m_iI = levels.startY << 1;
	}

	public int _dovI() {
		return levels.points[levels.m_forI][0] << 1;
	}

	public int _intvI() {
		return levels.points[levels.m_gotoI][0] << 1;
	}

	public int _newvI() {
		return levels.startX << 1;
	}

	public int _avI() {
		return levels.startY << 1;
	}

	public int _aII(int j) {
		return levels._doII(j >> 1);
	}

	private static final class PreparedTrack {
		final Level level;
		final int[][] normals;
		final int maxX,startMarker,finishMarker;
		final byte[] replayGeometry;
		PreparedTrack(Level level,int[][] normals,int maxX,int startMarker,int finishMarker,byte[] replayGeometry){
			this.level=level;this.normals=normals;this.maxX=maxX;
			this.startMarker=startMarker;this.finishMarker=finishMarker;this.replayGeometry=replayGeometry;
		}
	}

	public void load(Level l1) throws InvalidTrackException {
		synchronized(selectionLock){
			PreparedTrack prepared=prepare(l1);
			synchronized(this){publish(prepared);}
		}
	}

	private static PreparedTrack prepare(Level l1) throws InvalidTrackException {
		try {
			if(l1==null||l1.points==null||l1.pointsCount<2||l1.pointsCount>l1.points.length)
				throw new IOException("Invalid track geometry");
			int j=l1.pointsCount;
			int[][] normals=new int[Math.max(100,j)][2];
			int maxX=Integer.MIN_VALUE,startMarker=-1,finishMarker=-1;
			for(int k=0;k<j;k++){
				int[] point=l1.points[k],next=l1.points[(k+1)%j];
				if(point==null||next==null||point.length<2||next.length<2||
					(k+1<j&&next[0]<=point[0]))throw new IOException("Invalid terrain points");
				int dx=next[0]-point[0],dy=next[1]-point[1];
				if(k!=0&&k!=j-1)maxX=Math.max(maxX,point[0]);
				int nx=-dy,ny=dx,norm=Physics._doIII(nx,ny);
				if(norm==0)throw new IOException("Zero terrain normal");
				normals[k][0]=(int)(((long)nx<<32)/(long)norm>>16);
				normals[k][1]=(int)(((long)ny<<32)/(long)norm>>16);
				if(startMarker<0&&point[0]>=l1.startX)startMarker=point[0]==l1.startX?k:k+1;
				if(finishMarker<0&&point[0]>=l1.finishX)finishMarker=k;
			}
			if(startMarker<0)startMarker=1;
			if(finishMarker<0)finishMarker=j-1;
			if(startMarker>=j||finishMarker>=j)throw new IOException("Invalid track markers");
			byte[] replayGeometry=ReplayIdentity.hashGeometry(l1.startX,l1.startY,l1.finishX,l1.finishY,
				startMarker,finishMarker,l1.points,j);
			return new PreparedTrack(l1,normals,maxX,startMarker,finishMarker,replayGeometry);
		}catch(IOException|ArithmeticException e){throw new InvalidTrackException(e);}
	}

	/** Caller holds this monitor; selection lock is always acquired first. */
	private void publish(PreparedTrack prepared){
		Level l1=prepared.level;
		l1.m_gotoI=prepared.startMarker;l1.m_forI=prepared.finishMarker;
		l1.setPreparedReplayGeometry(prepared.replayGeometry);
		m_saaI=prepared.normals;m_daI=m_saaI.length;m_longI=prepared.maxX;m_distanceI=0;
		m_eaI=m_faI=m_aI=m_kI=0;
		currentPrepared=prepared;
		selectionRevision++;
		levels=l1;
	}

	public void _ifIIV(int j, int k) {
		levels._ifIIV(j, k);
	}

	public int getPerspectiveMidpointOffsetY(int x1, int y1, int x2, int y2, int cameraX, int cameraY) {
		if (!perspectiveEnabled || levels == null)
			return 0;
		int offset1 = levels.getPerspectiveMidpointOffsetY(x1 >> 1, y1 >> 1, cameraX >> 1, cameraY >> 1);
		int offset2 = levels.getPerspectiveMidpointOffsetY(x2 >> 1, y2 >> 1, cameraX >> 1, cameraY >> 1);
		return (offset1 + offset2) / 2;
	}

	public void _aiIV(GameView j, int k, int i1) {
		if (j != null) {
			j.setColor(0, 170, 0);
			k >>= 1;
			i1 >>= 1;
			levels._aiIV(j, k, i1);
		}
	}

	public void _aiV(GameView j) {
		j.setColor(0, 255, 0);
		levels._aiV(j);
	}

	public void _aIIV(int j, int k, int i1) {
		levels._aIIV(j + 0x18000 >> 1, k - 0x18000 >> 1, i1 >> 1);
		k >>= 1;
		j >>= 1;
		m_faI = m_faI >= levels.pointsCount - 1 ? levels.pointsCount - 1 : m_faI;
		m_eaI = m_eaI >= 0 ? m_eaI : 0;
		if (k > m_kI)
			while (m_faI < levels.pointsCount - 1 && k > levels.points[++m_faI][0]) ;
		else if (j < m_aI) {
			while (m_eaI > 0 && j < levels.points[--m_eaI][0]) ;
		} else {
			while (m_eaI < levels.pointsCount - 1 && j > levels.points[++m_eaI][0]) ;
			if (m_eaI > 0)
				m_eaI--;
			while (m_faI > 0 && k < levels.points[--m_faI][0]) ;
			m_faI = m_faI + 1 >= levels.pointsCount - 1 ? levels.pointsCount - 1 : m_faI + 1;
		}
		m_aI = levels.points[m_eaI][0];
		m_kI = levels.points[m_faI][0];
	}

    /**
     * Read-only wheel proximity using the same outer collision radius as the solver.
     * Binary search the monotonic track; never mutate the collision search window.
     */
    public boolean isWheelNearSurface(int physicsX, int physicsY, int bodyType) {
        Level track = levels;
        if (track == null || track.pointsCount < 2) return false;
        double x = physicsX / 2.0, y = physicsY / 2.0;
        double radiusSquared = m_haI[bodyType] * 65536.0;
        double radius = Math.sqrt(radiusSquared);
        int lo = 0, hi = track.pointsCount;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (track.points[mid][0] < x - radius) lo = mid + 1;
            else hi = mid;
        }
        for (int i = Math.max(0, lo - 1); i + 1 < track.pointsCount; i++) {
            int[] a = track.points[i], b = track.points[i + 1];
            if (a[0] > x + radius) break;
            double dx = (double)b[0] - a[0], dy = (double)b[1] - a[1];
            double lengthSquared = dx * dx + dy * dy;
            double t = lengthSquared > 0
                    ? Math.max(0, Math.min(1, ((x-a[0])*dx + (y-a[1])*dy) / lengthSquared)) : 0;
            double ex = x - a[0] - t*dx, ey = y - a[1] - t*dy;
            if (ex*ex + ey*ey <= radiusSquared) return true;
        }
        return false;
    }

	public int _anvI(SimpleMenuElement n1, int j) {
		int k3 = 0;
		byte byte1 = 2;
		int l3 = n1.x >> 1;
		int i4 = n1.y >> 1;
		int j4 = 0;
		m_distanceI = 0;
		int k4 = 0;
		for (int l4 = m_eaI; l4 < m_faI; l4++) {
			int k = levels.points[l4][0];
			int i1 = levels.points[l4][1];
			int j1 = levels.points[l4 + 1][0];
			int k1;
			int _tmp = (k1 = levels.points[l4 + 1][1]) < i1 ? i1 : k1;
			if (l3 - m_haI[j] > j1 || l3 + m_haI[j] < k)
				continue;
			int l1 = k - j1;
			int i2 = i1 - k1;
			int j2 = (int) ((long) l1 * (long) l1 >> 16) + (int) ((long) i2 * (long) i2 >> 16);
			int k2 = (int) ((long) (l3 - k) * (long) (-l1) >> 16) + (int) ((long) (i4 - i1) * (long) (-i2) >> 16);
			int l2;
			if ((j2 >= 0 ? j2 : -j2) >= 3)
				l2 = (int) (((long) k2 << 32) / (long) j2 >> 16);
			else
				l2 = (k2 <= 0 ? -1 : 1) * (j2 <= 0 ? -1 : 1) * 0x7fffffff;
			if (l2 < 0)
				l2 = 0;
			if (l2 > 0x10000)
				l2 = 0x10000;
			int i3 = k + (int) ((long) l2 * (long) (-l1) >> 16);
			int j3 = i1 + (int) ((long) l2 * (long) (-i2) >> 16);
			l1 = l3 - i3;
			i2 = i4 - j3;
			byte byte0;
			long l5;
			if ((l5 = ((long) l1 * (long) l1 >> 16) + ((long) i2 * (long) i2 >> 16)) < (long) m_haI[j]) {
				if (l5 >= (long) m_vaI[j])
					byte0 = 1;
				else
					byte0 = 0;
			} else {
				byte0 = 2;
			}
			if (byte0 == 0) {
				m_eI = m_saaI[l4][0];
				m_dI = m_saaI[l4][1];
				m_distanceI = (int) Math.sqrt((double) l5 * 65536.0D);
				return 0;
			}
			if (byte0 != 1 || (int) ((long) m_saaI[l4][0] * (long) n1.m_eI >> 16) + (int) ((long) m_saaI[l4][1] * (long) n1.m_dI >> 16) >= 0)
				continue;
			k3++;
			byte1 = 1;
			if (k3 == 1) {
				j4 = m_saaI[l4][0];
				k4 = m_saaI[l4][1];
			} else {
				j4 += m_saaI[l4][0];
				k4 += m_saaI[l4][1];
			}
		}

		if (byte1 == 1) {
			if ((int) ((long) j4 * (long) n1.m_eI >> 16) + (int) ((long) k4 * (long) n1.m_dI >> 16) >= 0)
				return 2;
			m_eI = j4;
			m_dI = k4;
		}
		return byte1;
	}

	// Training checkpoints: collision search window, not the immutable track geometry.
	public int[] captureCollisionState() {
		return new int[]{m_eaI, m_faI, m_aI, m_kI, m_eI, m_dI, m_distanceI};
	}

	public void restoreCollisionState(int[] state) {
		m_eaI = state[0];
		m_faI = state[1];
		m_aI = state[2];
		m_kI = state[3];
		m_eI = state[4];
		m_dI = state[5];
		m_distanceI = state[6];
	}

	public boolean isShadowsEnabled() {
		return shadowsEnabled;
	}

	public boolean isPerspectiveEnabled() {
		return perspectiveEnabled;
	}

	public void setPerspectiveEnabled(boolean enabled) {
		perspectiveEnabled = enabled;
	}

	public void setShadowsEnabled(boolean enabled) {
		shadowsEnabled = enabled;
	}

}
