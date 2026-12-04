package org.happysanta.gd.Levels;

import org.happysanta.gd.Game.GameView;

import java.io.DataInputStream;

import static org.happysanta.gd.Helpers.logDebug;

public class Level {

	public int startX;
	public int startY;
	public int finishX;
	public int m_gotoI;
	public int m_forI;
	public int finishY;
	public int pointsCount;
	public int m_intI;
	public int points[][];
	public String levelName;
	private String sourceGeometry;
	// Only set by Loader after preparing the final, post-extension geometry.
	private volatile byte[] replayGeometry;
	public String getSourceGeometry(){return sourceGeometry;}
	public byte[] getReplayGeometry(){
		byte[] value=replayGeometry;
		return value==null?null:value.clone();
	}
	void setPreparedReplayGeometry(byte[] value){replayGeometry=value;}
	private int m_aI;
	private int m_dI;
	private int m_eI;
	private int m_bI;
	private int m_gI;
	private int m_rI;

	public Level() {
		m_aI = 0;
		m_dI = 0;
		m_eI = 0;
		m_bI = 0;
		m_gI = 0;
		m_gotoI = 0;
		m_forI = 0;
		points = (int[][]) null;
		levelName = "levelname";
		m_rI = 0;
		clear();
	}

	public void clear() {
		sourceGeometry=null;
		replayGeometry=null;
		startX = 0;
		startY = 0;
		finishX = 0xc80000;
		pointsCount = 0;
		m_intI = 0;
	}

	public int _doII(int j) {
		int k = j - points[m_gotoI][0];
		int i1;
		if (((i1 = points[m_forI][0] - points[m_gotoI][0]) >= 0 ? i1 : -i1) < 3 || k > i1)
			return 0x10000;
		else
			return (int) (((long) k << 32) / (long) i1 >> 16);
	}

	public void _ifIIV(int j, int k) {
		m_aI = (j << 16) >> 3;
		m_dI = (k << 16) >> 3;
	}

	public void _aIIV(int j, int k) {
		m_eI = j >> 1;
		m_bI = k >> 1;
	}

	public void _aIIV(int j, int k, int i1) {
		m_eI = j;
		m_bI = k;
		m_gI = i1;
	}

	/** Rendering-only footprint from the same pose used for the bike. */
	public void drawPerspectiveShadow(GameView view,int left,int right,int height,int eyeX,int eyeY){
		drawPerspectiveShadow(view,left,right,height,eyeX,eyeY,view.isTrackShadowsEnabled());
	}
	public void drawPerspectiveShadow(GameView view,int left,int right,int height,int eyeX,int eyeY,boolean shadows){
		if(points==null||pointsCount<2||!shadows)return;
		int from=Math.max(Math.min(left,right),points[0][0]);
		int to=Math.min(Math.max(left,right),points[pointsCount-1][0]);
		if(from>=to)return;
		int a=PerspectiveProjection.segment(points,pointsCount,from),b=PerspectiveProjection.segment(points,pointsCount,to);
		if(a<0||b<0)return;
		long terrain=(PerspectiveProjection.surfaceY(points,a,from)+PerspectiveProjection.surfaceY(points,b,to))/2;
		long distance=Math.max(0L,(long)height-terrain);
		distance=Math.min(distance,0x1000000L);
		m_rI=(int)((3L*m_rI+distance)/4);
		if(m_rI>0x88000)return;
		int shade=(int)(25L*m_rI>>16);
		view.setColor(shade,shade,shade);
		PerspectiveProjection.shadow(points,pointsCount,from,to,m_aI,m_dI,eyeX,eyeY,view::_aIIIV);
	}

	public int getPerspectiveMidpointOffsetY(int x,int y,int cameraX,int cameraY){
		return PerspectiveProjection.bikeOffsetY(x,y,cameraX,cameraY);
	}

	public synchronized void _aiIV(GameView view,int eyeX,int eyeY){
		if(points==null||pointsCount<2)return;
		int first=PerspectiveProjection.firstVisibleSegment(points,pointsCount,m_aI);
		if(first<0)return;
		view.setColor(0,170,0);
		int x=points[first][0],y=points[first][1];
		int bx=PerspectiveProjection.backX(x,y,eyeX,eyeY),by=PerspectiveProjection.backY(x,y,eyeX,eyeY);
		for(int i=first;i<pointsCount;i++){
			x=points[i][0];y=points[i][1];
			view._aIIIV(PerspectiveProjection.screen(x),PerspectiveProjection.screen(y),bx,by);
			if(i==m_gotoI){view.drawStartFlag(bx,by);view.setColor(0,170,0);}
			if(i==m_forI){view.drawFinishFlag(bx,by);view.setColor(0,170,0);}
			if(i==pointsCount-1||x>m_dI)break;
			int nx=points[i+1][0],ny=points[i+1][1];
			int nbx=PerspectiveProjection.backX(nx,ny,eyeX,eyeY),nby=PerspectiveProjection.backY(nx,ny,eyeX,eyeY);
			view._aIIIV(bx,by,nbx,nby);bx=nbx;by=nby;
		}
	}

	public synchronized void _aiV(GameView view) {
		int k=PerspectiveProjection.firstVisibleSegment(points,pointsCount,m_aI);
		if(k<0)return;
		do {
			if (k >= pointsCount - 1)
				break;
			view._aIIIV((points[k][0] << 3) >> 16, (points[k][1] << 3) >> 16, (points[k + 1][0] << 3) >> 16, (points[k + 1][1] << 3) >> 16);
			if (m_gotoI == k) {
				view.drawStartFlag((points[m_gotoI][0] << 3) >> 16, (points[m_gotoI][1] << 3) >> 16);
				view.setColor(0, 255, 0);
			}
			if (m_forI == k) {
				view.drawFinishFlag((points[m_forI][0] << 3) >> 16, (points[m_forI][1] << 3) >> 16);
				view.setColor(0, 255, 0);
			}
			if (points[k][0] > m_dI)
				break;
			k++;
		} while (true);
	}

	public void unpackInt(int x, int y) {
		addPoint((x << 16) >> 3, (y << 16) >> 3);
	}

	/** Preserve existing row objects; allocate only the newly added capacity. */
	private void reservePoints(int capacity) {
		int oldCapacity=points==null?0:points.length;
		if(capacity<=oldCapacity)return;
		int[][] expanded=new int[capacity][];
		if(oldCapacity>0)System.arraycopy(points,0,expanded,0,oldCapacity);
		for(int i=oldCapacity;i<capacity;i++)expanded[i]=new int[2];
		points=expanded;
	}

	public void addPoint(int x, int y) {
		// Filter non-increasing X exactly as before, but without unnecessary growth.
		if(pointsCount!=0&&points[pointsCount-1][0]>=x)return;
		if(points==null||points.length<=pointsCount){
			int oldCapacity=points==null?0:points.length;
			reservePoints(Math.max(pointsCount+1,Math.max(100,oldCapacity+oldCapacity/2)));
		}
		points[pointsCount][0]=x;
		points[pointsCount][1]=y;
		pointsCount++;
		replayGeometry=null;
	}

	public synchronized void readTrackData(DataInputStream in) throws java.io.IOException {
		readTrackData(in,true);
	}

	/** Editor-only scratch decoding does not need a gameplay identity hash. */
	synchronized void readTrackData(DataInputStream in,boolean hashGeometry) throws java.io.IOException {
			clear();
			if (in.readByte() == 50) {
				byte bytes[] = new byte[20];
				in.readFully(bytes);
			}
			m_forI = 0;
			m_gotoI = 0;
			startX = in.readInt();
			startY = in.readInt();
			finishX = in.readInt();
			finishY = in.readInt();
			short pointsCount = in.readShort();
			if(pointsCount<2)throw new java.io.IOException("Invalid track point count");
			// A validated signed-short count is a bounded upper limit. Allocate once
			// instead of rebuilding the row table every 30 accepted points.
			reservePoints(pointsCount);
			int firstPointX = in.readInt();
			int firstPointY = in.readInt();
			int k1 = firstPointX;
			int l1 = firstPointY;
			boolean valid=pointsCount>=2&&k1>=-32768&&k1<=32767&&l1>=-32768&&l1<=32767;
			unpackInt(k1, l1);
			for (int i = 1; i < pointsCount; i++) {
				int x;
				int y;
				byte byte0;
				if ((byte0 = in.readByte()) == -1) {
					k1 = l1 = 0;
					x = in.readInt();
					y = in.readInt();
				} else {
					x = byte0;
					y = in.readByte();
				}
				k1 += x;
				l1 += y;
				valid=valid&&k1>=-32768&&k1<=32767&&l1>=-32768&&l1<=32767;
				unpackInt(k1, l1);
			}

			if(!valid||this.pointsCount<2)throw new java.io.IOException("Invalid track coordinates");
			if(hashGeometry)sourceGeometry=MrgValidator.loadedGeometryHash(startX,startY,finishX,finishY,points,this.pointsCount);

			/*logDebug("Points: ");
			for (int[] point: points) {
				logDebug("(" + ((point[0] >> 16) << 3) + ", " + ((point[1] >> 16) << 3) + ")");
			}*/
	}
}
