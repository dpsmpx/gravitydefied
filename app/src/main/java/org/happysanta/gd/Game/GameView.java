package org.happysanta.gd.Game;

import android.graphics.*;
import android.view.View;
import org.happysanta.gd.Command;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Global;
import org.happysanta.gd.R;
import org.happysanta.gd.Settings;
import org.happysanta.gd.Menu.Menu;
import org.happysanta.gd.Storage.Replay;
import org.happysanta.gd.Menu.MenuScreen;
import org.happysanta.gd.Menu.SimpleMenuElement;

import java.io.IOException;
import java.util.Timer;

import static org.happysanta.gd.Helpers.*;

public class GameView extends View {

	private volatile int m_VI = 0;
	private int m_vcI = 0;
	private final int[] startFlagIndexes = {
			2, 0, 1, 0
	};
	private final int[] finishFlagIndexes = {
			4, 3, 5, 3
	};
	public int m_abI;
	public int m_dI;
	public int m_lI;
	public boolean drawTimer;
	public android.graphics.Bitmap m_zaBitmap[];
	public boolean m_KZ;
	public long m_rJ;
	Menu menu;
	int m_uI;
	int m_aiI;
	int m_agI;
	int m_gI;
	private Canvas canvas;
	private CameraViewport worldViewport;
	private float frameKeyboardOffset;
	private final HudTimerText hudTimer=new HudTimerText();
	private final CameraViewport.Cache viewportCache=new CameraViewport.Cache();
	// Canvas drawing is owned by the UI thread; reuse the sprite destination bounds.
	private final RectF bitmapBounds=new RectF();
	private int m_XI;
	private int m_BI;
	private Physics physEngine;
	private static final class TrackGhosts {
		final org.happysanta.gd.Levels.Level track;
		final GhostSet set;
		TrackGhosts(org.happysanta.gd.Levels.Level track,GhostSet set){this.track=track;this.set=set;}
	}
	private volatile TrackGhosts ghosts;
	private GhostSet observedGhosts;
	private final Replay.Pose ghostPose=new Replay.Pose();
	private final GhostProgress.Tracker ghostTracker=new GhostProgress.Tracker();
	private final Paint ghostPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
	private static final int[] GHOST_COLORS={0xff168cff,0xffe98a24,0xffa969e0};
	private static final int[] GHOST_LABELS={R.string.ghost_best_short,R.string.ghost_last_short,R.string.ghost_imported_short};
	private long displayedDelta=GhostProgress.UNKNOWN;
	private String deltaText;
	private int m_TI;
	private int m_QI;
	private final GDActivity activity;
	private Paint infoFont;
	private Paint timerFont;
	private boolean m_ahZ;
	private int m_oI;
	private boolean m_AZ;
	private int m_OI;
	private android.graphics.Bitmap m_MBitmap;
	private Canvas m_dcGraphics;
	private boolean m_ecZ;
	private String infoMessage;
	private int gc;
	private Timer timer;
	private Command menuCommand;
	private Paint paint = new Paint();
	private Object m_ocObject;
	private byte[][] m_DaaB = {
			{0, 0},
			{1, 0},
			{0, -1},
			{0, 0},
			{0, 0},
			{0, 1},
			{-1, 0}
	};
	private byte[][][] m_maaaB = {
			{
					{
							0, 0
					},
					{
							1, -1
					},
					{
							1, 0
					},
					{
							1, 1
					},
					{
							0, -1
					},
					{
							-1, 0
					},
					{
							0, 1
					},
					{
							-1, -1
					},
					{
							-1, 0
					},
					{
							-1, 1
					}
			}, {
			{
					0, 0
			},
			{
					1, 0
			},
			{
					0, 0
			},
			{
					0, 0
			},
			{
					-1, 0
			},
			{
					0, -1
			},
			{
					0, 1
			},
			{
					0, 0
			},
			{
					0, 0
			},
			{
					0, 0
			}
	},
			{
					{
							0, 0
					},
					{
							0, 0
					},
					{
							0, 0
					},
					{
							1, 0
					},
					{
							0, -1
					},
					{
							0, 1
					},
					{
							-1, 0
					},
					{
							0, 0
					},
					{
							0, 0
					},
					{
							0, 0
					}
			}
	};
	private int inputOption;
	private volatile int gamepadMask;
	public synchronized void setGamepadMask(int mask){gamepadMask=mask;if(physEngine!=null)_xavV();}
	public void gamepadMenuKey(int key){if(activity.isMenuShown()&&menu!=null)menu.keyPressed(key);}
	private boolean[] m_aeaZ;
	private boolean[] m_LaZ;
	// private int defaultHeight;
	// private int defaultWidth;

	public GameView(GDActivity micro) {
		super(micro);
		activity=micro;
		// Initialize instance-local animation
		m_vcI = 0;
		m_VI = 0;

		canvas = null;
		physEngine = null;
		menu = null;
		m_TI = 0;
		m_QI = 0;
		infoFont = null;
		m_ahZ = false;
		drawTimer = true;
		m_oI = 1;
		m_uI = 0;
		m_zaBitmap = null;

		m_KZ = false;
		m_AZ = true;
		m_MBitmap = null;
		m_dcGraphics = null;
		m_ecZ = false;
		infoMessage = null;
		gc = 0;
		timer = new Timer();
		m_rJ = -1L;
		m_ocObject = new Object();
		m_aiI = 0;
		m_agI = 0;
		m_gI = -1;
		inputOption = 2;
		m_aeaZ = new boolean[7];
		m_LaZ = new boolean[10];
		// String s;
		// String s1;
		paint.setAntiAlias(true);
		paint.setStrokeWidth(1);

		invalidate();
		m_KZ = false;
		_ifvV();

		infoFont = new Paint();
		infoFont.setTextSize(20);
		infoFont.setAntiAlias(true);
		infoFont.setTypeface(Global.robotoCondensedTypeface);

		timerFont = new Paint();
		timerFont.setTextSize(18);
		timerFont.setColor(micro.palette().text);
		timerFont.setAntiAlias(true);
		timerFont.setTypeface(Global.robotoCondensedTypeface);

		m_XI = 0;
		m_BI = m_dI;
		menuCommand = new Command("Menu", 1, 1);
	}

	public void drawBitmap(Bitmap b, float x, float y) {
		drawBitmap(b, x, y, canvas);
	}

	public int saveCanvas() {
		return canvas.save();
	}

	public void translateCanvas(float x, float y) {
		canvas.translate(x, y);
	}

	public void restoreCanvas(int saveCount) {
		canvas.restoreToCount(saveCount);
	}

	public void drawBitmap(Bitmap b, float x, float y, Canvas g) {
		// minSdk 21: the pre-11 paint branch is unreachable.
		bitmapBounds.set(x,y,x+b.getWidthDp(),y+b.getHeightDp());
		g.drawBitmap(b.bitmap,null,bitmapBounds,null);
	}

	private void advanceFlagAnimation() {
		m_vcI += 655;
		int j = 32768 + ((FPMath.sin(m_vcI) >= 0 ? FPMath.sin(m_vcI) : -FPMath.sin(m_vcI)) >> 1);
		int next=m_VI+(int)(6553L*(long)j>>16);
		m_VI=next>0x38000?0:next;
	}

	/*
	TODO
	суть этого метода в том, что после того, как splash-картинки проигрались, они удаляются из памяти, т.к. они больше нафиг не нужны
	видимо это было критично на старых телефонах
	можно и тут в принципе сделать
	 */
	public void _doIV(int j) {
		m_oI = j;
		if (j == 0) {
			// Bitmap.get(Bitmap.CODEBREW_LOGO) = null;
			// Bitmap.get(Bitmap.GD_LOGO) = null;
		}
	}

	public void _aZV(boolean flag) {
		m_AZ = flag;
		_ifvV();
	}

	public void _ifvV() {
		m_abI = getScaledWidth();
		m_lI = m_dI = getScaledHeight();
		if (m_KZ && m_AZ)
			m_dI -= 80;
		if(physEngine!=null)physEngine._caseIV(Math.max(1,Math.min(m_abI,m_dI)));
		//postInvalidate();
	}

	public android.graphics.Bitmap[] spritesFromBitmap(android.graphics.Bitmap bitmap, int j, int k) {
		int l = bitmap.getWidth() / j;
		int i1 = bitmap.getHeight() / k;
		android.graphics.Bitmap aBitmap[] = new android.graphics.Bitmap[j * k];
		for (int j1 = 0; j1 < j * k; j1++) {
			aBitmap[j1] = android.graphics.Bitmap.createBitmap(l, i1, android.graphics.Bitmap.Config.ARGB_8888);
			new Canvas(aBitmap[j1]).drawBitmap(bitmap, -l * (j1 % j), -i1 * (j1 / j), null);
		}

		return aBitmap;
	}

	public int _intII(int j) {
		synchronized (m_ocObject) {
			try {
				{
					if ((j & 1) != 0) {
						/* try {
							if (Bitmap.get(Bitmap.FENDER) == null) {
								//Bitmap.get(Bitmap.FENDER) = Bitmap.fromAsset("/fender.png");
								//Bitmap.get(Bitmap.FENDER).mulWidth = 1.0f/6.0f;
								//Bitmap.get(Bitmap.FENDER).mulHeight = 1.0f/6.0;
								Bitmap.get(Bitmap.FENDER) = Bitmap.fromDrawable(R.drawable.s_fender);
							}
							if (Bitmap.get(Bitmap.ENGINE) == null) {
								//Bitmap.get(Bitmap.ENGINE) = Bitmap.fromAsset("/engine.png");
								//Bitmap.get(Bitmap.ENGINE).mulHeight = 1.0f/6.0f;
								//Bitmap.get(Bitmap.ENGINE).mulWidth = 1.0f/6.0f;
								Bitmap.get(Bitmap.ENGINE) = Bitmap.fromDrawable(R.drawable.s_engine);
							}
						} catch (Throwable _ex) {
							Bitmap.get(Bitmap.FENDER) = Bitmap.get(Bitmap.ENGINE) = null;
							j &= -2;
						} */
					} else {
						// Bitmap.get(Bitmap.ENGINE) = Bitmap.get(Bitmap.FENDER) = null;
						// System.gc();
					}
					if ((j & 2) != 0) {
						// blueleg
						/*try {
							if (bikerSprites[1] == null)
								bikerSprites[1] = Bitmap.fromDrawable(R.drawable.s_blueleg);
						} catch (Throwable _ex) {
							bikerSprites[1] = null;
							bikerSprites[0] = null;
							bikerSprites[2] = null;
							j &= -3;
							System.out.println("There may be error");
							return 0;
						}*/

						// bluearm
						/*try {
							bikerSprites[0] = Bitmap.fromDrawable(R.drawable.s_bluearm);
						} catch (Throwable _ex) {
							bikerSprites[0] = bikerSprites[1];
						}

						// bluebody
						try {
							bikerSprites[2] = Bitmap.fromDrawable(R.drawable.s_bluebody);
						} catch (Throwable _ex) {
							bikerSprites[2] = bikerSprites[1];
						}*/
					} else {
						// bikerSprites[1] = bikerSprites[2] = bikerSprites[0] = null;
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				System.out.println("There may be error [1]");
			}
		}
		return j;
	}

	public android.graphics.Bitmap[] loadSprites(String s, int j, int k) {
		android.graphics.Bitmap bitmap;
		try {
			bitmap = loadBitmapFromAsset(s);
		} catch (IOException _ex) {
			android.graphics.Bitmap aBitmap[] = new android.graphics.Bitmap[j * k];
			for (int l = 0; l < j * k; l++)
				aBitmap[l] = Bitmap.getEmpty().bitmap;

			return aBitmap;
		}
		return spritesFromBitmap(bitmap, j, k);
	}

	public synchronized void _casevV() {
		physEngine._nullvV();
		_avV();
		if(gamepadMask!=0)_xavV();
		m_aiI = 0;
		m_agI = 0;
	}

	public void setPhysicsEngine(Physics b1) {
		b1.setFlagAnimation(this::advanceFlagAnimation);
		physEngine = b1;
		physEngine._caseIV(m_abI >= m_dI ? m_dI : m_abI);
	}

	public void setGhosts(GhostSet value){
		org.happysanta.gd.Levels.Loader loader=activity.levelLoader;
		setGhosts(value,loader==null?null:loader.levels);
	}
	public boolean isMenuShown(){return activity.isMenuShown();}
	public boolean isTrackShadowsEnabled(){
		org.happysanta.gd.Levels.Loader loader=activity.levelLoader;
		return loader!=null&&loader.isShadowsEnabled();
	}
	public void setGhosts(GhostSet value,org.happysanta.gd.Levels.Level track){ghosts=value==null?null:new TrackGhosts(track,value);}
	public Replay getGhostReplay(){
		TrackGhosts binding=ghosts;
		GhostSet value=binding==null?null:binding.set;
		return value==null||value.referenceSlot<0?null:value.get(value.referenceSlot);
	}
	private Replay.Pose ghostFrame(Replay replay,long elapsed){
		if(replay==null||replay.isEmpty()||elapsed<0||
			elapsed>replay.frames.get(replay.frames.size()-1).timeMs+250L)return null;
		return replay.samplePoseAt(elapsed,ghostPose)?ghostPose:null;
	}
	private void drawGhostOutline(Replay.Pose frame,int color){
		if(frame==null)return;
		int offset=physEngine.renderPerspectiveOffset(
			frame.x[1],frame.y[1],frame.x[2],frame.y[2],physEngine.renderCenterX(),physEngine.renderCenterY()-0x20000);
		ghostPaint.setColor(color);ghostPaint.setAlpha(150);ghostPaint.setStrokeWidth(1.7f);
		ghostPaint.setStyle(Paint.Style.STROKE);
		float radius=Physics.bodyRadius(0)/16384f;
		for(int i=1;i<=2;i++)canvas.drawCircle(offsetX(frame.x[i]/16384f),offsetY(frame.y[i]/16384f)+offset,radius,ghostPaint);
		ghostLine(frame,1,0,offset);ghostLine(frame,0,2,offset);ghostLine(frame,1,3,offset);
		ghostLine(frame,3,4,offset);ghostLine(frame,4,2,offset);ghostLine(frame,3,5,offset);ghostLine(frame,4,5,offset);
		canvas.drawCircle(offsetX(frame.x[5]/16384f),offsetY(frame.y[5]/16384f)+offset,3,ghostPaint);
	}
	private void ghostLine(Replay.Pose f,int a,int b,int shift){
		canvas.drawLine(offsetX(f.x[a]/16384f),offsetY(f.y[a]/16384f)+shift,
			offsetX(f.x[b]/16384f),offsetY(f.y[b]/16384f)+shift,ghostPaint);
	}
	private void drawGhosts(GhostSet value,long elapsed){
		if(value==null)return;
		boolean multi=Settings.getGhostMode()==4;
		for(int slot=0;slot<3;slot++){
			Replay.Pose frame=ghostFrame(value.get(slot),elapsed);
			if(multi)drawGhostOutline(frame,GHOST_COLORS[slot]);
			else drawGhost(frame);
		}
	}
	private void drawGhostDelta(GhostSet value,long elapsed){
		if(value!=observedGhosts){observedGhosts=value;ghostTracker.reset();displayedDelta=GhostProgress.UNKNOWN;deltaText=null;}
		if(value==null||value.referenceSlot<0||elapsed<0){ghostTracker.reset();return;}
		long delta=ghostTracker.observe(value.reference,physEngine.renderCenterX(),elapsed);
		if(delta==GhostProgress.UNKNOWN)return;
		long centiseconds=delta/10;
		if(deltaText==null||displayedDelta!=centiseconds){
			displayedDelta=centiseconds;
			deltaText=activity.getString(GHOST_LABELS[value.referenceSlot])+" "+
				(centiseconds>0?"+":centiseconds<0?"-":"")+
				String.format(java.util.Locale.ROOT,"%.2f",Math.abs(centiseconds)/100.0);
		}
		int previous=timerFont.getColor();
		float size=timerFont.getTextSize();
		timerFont.setTextSize(size*0.8f);
		timerFont.setColor(delta>0?0xffdc5555:delta<0?0xff18a76a:previous);
		float x=Math.max(4,getScaledWidth()-timerFont.measureText(deltaText)-12);
		canvas.drawText(deltaText,x,-infoFont.ascent()+17,timerFont);
		timerFont.setColor(previous);
		timerFont.setTextSize(size);
	}

	private void drawGhost(Replay.Pose frame) {
		if (frame == null || canvas == null || physEngine == null) {
			return;
		}

		int previousAlpha = paint.getAlpha();
		Paint.Style previousStyle = paint.getStyle();
		int previousColor = paint.getColor();
		float previousStrokeWidth = paint.getStrokeWidth();
		int saveCount = canvas.saveLayerAlpha(0, 0, canvas.getWidth(), canvas.getHeight(), 82);

		try{
			physEngine.drawReplayGhost(this,frame.x,frame.y,frame.angle);
		}finally{
			canvas.restoreToCount(saveCount);
			paint.setColor(previousColor);
			paint.setAlpha(previousAlpha);
			paint.setStyle(previousStyle);
			paint.setStrokeWidth(previousStrokeWidth);
		}
	}

	/** UI-only: existing renderer keeps its canvas, sprites and current race. */
	public void refreshPresentationPalette(){
		if(timerFont!=null)timerFont.setColor(activity.palette().text);
		postInvalidateOnAnimation();
	}

	public void setMenu(Menu menu) {
		this.menu = menu;
	}

	/* public Bitmap _aStringBitmap(String s) {
		Bitmap bitmap = null;
		try {
			bitmap = Global.loadBitmapFromAsset(s);
		} catch (IOException _ex) {
		}
		return bitmap;
	} */

	public void _doIIV(int j, int k) {
		m_XI = j;
		m_BI = k;
		physEngine._ifIIV(-j, -j + (worldViewport == null ? m_abI : worldViewport.width));
	}

	public int _charvI() {
		return m_XI;
	}

	private float offsetX(float j) {
		return j + m_XI;
	}

	private float offsetY(float j) {
		float keyboardOffset=worldViewport==null?activity.getButtonsLayoutHeight()/2:frameKeyboardOffset;
		return -j + m_BI - keyboardOffset;
	}

	public void _newvV() {
		paint.setColor(0xFFFFFFFF);
		paint.setStyle(Paint.Style.FILL);
		canvas.drawRect(0, m_dI, m_abI, 80, paint);
		byte byte0 = 35;
		int j = m_abI / 2;
		int k = m_dI + 40;
		// m_CGraphics.setColor(150, 0, 0);
		paint.setColor(0xFF960000);
		int i1;
		paint.setStyle(Paint.Style.STROKE);
		if (m_aiI != 0 || m_agI != 0) {
			i1 = (int) (((long) (int) ((long) m_OI * 0xb40000L >> 16) << 32) / 0x3243fL >> 16) >> 16;
			int l = i1 - i1 % 45;
			l -= 90;
			//m_CGraphics.fillArc(j - byte0, k - byte0, 2 * byte0, 2 * byte0, l - 22, 45);
			canvas.drawArc(j - byte0, k - byte0, 2 * byte0 + j - byte0, 2 * byte0 + k - byte0, l - 22, 45, true, paint);
		}
		//m_CGraphics.setColor(0, 0, 0);
		paint.setColor(0xFF000000);
		canvas.drawArc(j - byte0, k - byte0, 2 * byte0 + j - byte0, 2 * byte0 + k - byte0, 0, 360, true, paint);
		byte0 = 2;
		canvas.drawArc(j - byte0, k - byte0, 2 * byte0 + j - byte0, 2 * byte0 + k - byte0, 0, 360, true, paint);
		paint.setStyle(Paint.Style.FILL);
	}

	public void _aIIIV(int j, int k, int l, int i1) {
		canvas.drawLine(offsetX(j), offsetY(k), offsetX(l), offsetY(i1), paint);
	}

	public void drawLine(int j, int k, int l, int i1) {
		canvas.drawLine(offsetX((j << 2) / (float) 0xFFFF), offsetY((k << 2) / (float) 0xFFFF), offsetX((l << 2) / (float) 0xFFFF), offsetY((i1 << 2) / (float) 0xFFFF), paint);
	}

	public void _aIIIV(int j, int k, int l, int i1, int j1) {
		drawBikerPart(j, k, l, i1, j1, 32768);
	}

	public void drawBikerPart(int j, int k, int l, int i1, int j1, int k1) {
		float l1 = offsetX((int) ((long) l * (long) k1 >> 16) + (int) ((long) j * (long) (0x10000 - k1) >> 16) >> 16);
		float i2 = offsetY((int) ((long) i1 * (long) k1 >> 16) + (int) ((long) k * (long) (0x10000 - k1) >> 16) >> 16);
		int j2 = FPMath._ifIII(l - j, i1 - k);
		float fAngleDeg = (float) (j2 / (float) 0xFFFF / Math.PI * 180) - 180;

		Bitmap bikerSprite = Bitmap.get(Bitmap.BIKER, j1);
		if (bikerSprite != null) {
			float x = l1 - bikerSprite.getWidthDp() / 2;
			float y = i2 - bikerSprite.getHeightDp() / 2;

			canvas.save();
			canvas.rotate(fAngleDeg, x + bikerSprite.getWidthDp() / 2, y + bikerSprite.getHeightDp() / 2);
			drawBitmap(bikerSprite, x, y);
			canvas.restore();
		}
	}

	// �������� �����
	public void _ifIIIV(int j, int k, int l, int i1) {
		l++;
		float j1 = offsetX(j - l);
		float k1 = offsetY(k + l);
		int l1 = l << 1;
		if ((i1 = -(int) (((long) (int) ((long) i1 * 0xb40000L >> 16) << 32) / 0x3243fL >> 16)) < 0)
			i1 += 360;
		paint.setStyle(Paint.Style.STROKE);
		canvas.drawArc(j1, k1, j1 + l1, k1 + l1, -((i1 >> 16) + 170), -90, false, paint);
		paint.setStyle(Paint.Style.FILL);
	}

	// Draws red circle
	public void drawLineWheel(float j, float k, int l) {
		float i1 = l / 2;
		float j1 = offsetX(j - i1);
		float k1 = offsetY(k + i1);

		paint.setStyle(Paint.Style.STROKE);
		canvas.drawArc(j1, k1, j1 + l, k1 + l, 0, 360, true, paint);
		paint.setStyle(Paint.Style.FILL);
	}

	public void _forIIIV(int j, int k, int l, int i1) {
		float j1 = offsetX(j);
		float k1 = offsetY(k);
		canvas.drawRect(j1, k1, j1 + l, k1 + i1, paint);
	}

	public void drawSteering(int j, int k) {
		float x = offsetX(j - Bitmap.get(Bitmap.STEERING).getWidthDp() / 2);
		float y = offsetY(k + Bitmap.get(Bitmap.STEERING).getHeightDp() / 2);

		drawBitmap(Bitmap.get(Bitmap.STEERING), x, y);
	}

	public void drawHelmet(float j, float k, int l) {
		float fAngleDeg = (float) (l / (float) 0xFFFF / Math.PI * 180) - 90 - 10;
		if (fAngleDeg >= 360) fAngleDeg -= 360;
		if (fAngleDeg < 0) fAngleDeg = 360 + fAngleDeg;
		if (Bitmap.get(Bitmap.HELMET) != null) {
			float x = offsetX(j) - Bitmap.get(Bitmap.HELMET).getWidthDp() / 2;
			float y = offsetY(k) - Bitmap.get(Bitmap.HELMET).getHeightDp() / 2;
			canvas.save();
			canvas.rotate(fAngleDeg, x + Bitmap.get(Bitmap.HELMET).getWidthDp() / 2, y + Bitmap.get(Bitmap.HELMET).getHeightDp() / 2);

			drawBitmap(Bitmap.get(Bitmap.HELMET), x, y);
			canvas.restore();
		}
	}

	public void _ifIIIIV(int j, int k, int l, int i1, int j1, int k1) {
	}

	public void drawTimer(long l) {
		hudTimer.set(l);
		canvas.drawText(hudTimer.buffer(),hudTimer.start(),hudTimer.length(),18,-infoFont.ascent()+17,timerFont);
	}

	public synchronized void showInfoMessage(String s, int j) {
		m_ahZ = false;
		gc++;
		infoMessage = s;
		if (timer != null) {
			timer.schedule(new SimpleMenuElement(gc), j);
		}
	}

	public void _tryIV(int j) {
		if (gc == j)
			m_ahZ = true;
	}

	public void drawStartFlag(int j, int k) {
		setColor(0, 0, 0);
		_aIIIV(j, k, j, k + 32);
		drawBitmap(Bitmap.get(Bitmap.FLAGS, startFlagIndexes[m_VI >> 16]), offsetX(j), offsetY(k) - 32);
	}

	public void drawFinishFlag(int j, int k) {
		setColor(0, 0, 0);
		_aIIIV(j, k, j, k + 32);
		drawBitmap(Bitmap.get(Bitmap.FLAGS, finishFlagIndexes[m_VI >> 16]), offsetX(j), offsetY(k) - 32);
	}

	public void drawWheel(float j, float k, int l) {
		int wheel;
		if (l == 1)
			wheel = 0; // small
		else
			wheel = 1; // big

		float x = offsetX(j - Bitmap.get(Bitmap.WHEELS, wheel).getWidthDp() / 2);
		float y = offsetY(k + Bitmap.get(Bitmap.WHEELS, wheel).getHeightDp() / 2);

		drawBitmap(Bitmap.get(Bitmap.WHEELS, wheel), x, y);
	}

	int _aIIII(int j, int k, int l, int i1, boolean flag) {
		for (j += k; j < 0; j += l) ;
		for (; j >= l; j -= l) ;
		if (flag)
			j = l - j;
		int j1;
		if ((j1 = (int) ((long) (int) (((long) j << 32) / (long) l >> 16) * (long) (i1 << 16) >> 16)) >> 16 < i1 - 1)
			return j1 >> 16;
		else
			return i1 - 1;
	}

	public void drawEngine(float j, float k, int l) {
		float fAngleDeg = (float) (l / (float) 0xFFFF / Math.PI * 180) - 180;
		float x = offsetX(j) - Bitmap.get(Bitmap.ENGINE).getWidthDp() / 2;
		float y = offsetY(k) - Bitmap.get(Bitmap.ENGINE).getHeightDp() / 2;
		if (Bitmap.get(Bitmap.ENGINE) != null) {
			canvas.save();
			canvas.rotate(fAngleDeg, x + Bitmap.get(Bitmap.ENGINE).getWidthDp() / 2, y + Bitmap.get(Bitmap.ENGINE).getHeightDp() / 2);
			drawBitmap(Bitmap.get(Bitmap.ENGINE), x, y);
			canvas.restore();
		}
	}

	public void drawFender(float j, float k, int l) {
		float fAngleDeg = (float) (l / (float) 0xFFFF / Math.PI * 180) - 180 + 15;
		if (fAngleDeg >= 360) fAngleDeg -= 360;
		if (Bitmap.get(Bitmap.FENDER) != null) {
			float x = offsetX(j) - Bitmap.get(Bitmap.FENDER).getWidthDp() / 2;
			float y = offsetY(k) - Bitmap.get(Bitmap.FENDER).getHeightDp() / 2;

			canvas.save();
			canvas.rotate(fAngleDeg, x + Bitmap.get(Bitmap.FENDER).getWidthDp() / 2, y + Bitmap.get(Bitmap.FENDER).getHeightDp() / 2);
			drawBitmap(Bitmap.get(Bitmap.FENDER), x, y);
			canvas.restore();
		}
	}

	public void _tryvV() {
		paint.setColor(activity.palette().background);
		canvas.drawRect(0, 0, worldViewport == null ? m_abI : worldViewport.width,
				worldViewport == null ? m_dI : worldViewport.height, paint);
	}

	public void setColor(int r, int g, int b) {
		GDActivity _tmp = activity;
		if (activity.isMenuShown() && !activity.palette().dark()) {
			r += 128;
			g += 128;
			b += 128;
			if (r > 240)
				r = 240;
			if (g > 240)
				g = 240;
			if (b > 240)
				b = 240;
		}
		//m_CGraphics.setColor(j, k, l);
		paint.setColor(activity.palette().worldColor(0xFF000000 | (r << 16) | (g << 8) | b));
	}

	// Draw boot logos and something else
	public void drawGame(Canvas g) {
		final GDActivity gd = activity;
		label0:
		{
			int j;
			synchronized (m_ocObject) {
				if (gd.alive && !gd.m_caseZ)
					break label0;
			}
			return;
		}

		if (m_ecZ)
			canvas = m_dcGraphics;
		else
			canvas = g;
		if (m_oI != 0) {
			if (m_oI == 1) {
				// Draw codebrew
				paint.setColor(0xFFFFFFFF);
				canvas.drawRect(0, 0, getScaledWidth(), getScaledHeight(), paint);
				if (Bitmap.get(Bitmap.CODEBREW_LOGO) != null) {
					drawBitmap(Bitmap.get(Bitmap.CODEBREW_LOGO),
							getScaledWidth() / 2 - Bitmap.get(Bitmap.CODEBREW_LOGO).getWidthDp() / 2,
							(float) (getScaledHeight() / 2 - Bitmap.get(Bitmap.CODEBREW_LOGO).getHeightDp() / 1.6));
				}
			} else {
				// Draw gd
				paint.setColor(0xFFFFFFFF);
				canvas.drawRect(0, 0, getScaledWidth(), getScaledHeight(), paint);
				if (Bitmap.get(Bitmap.GD_LOGO) != null) {
					drawBitmap(Bitmap.get(Bitmap.GD_LOGO),
							getScaledWidth() / 2 - Bitmap.get(Bitmap.GD_LOGO).getWidthDp() / 2,
							(float) (getScaledHeight() / 2 - Bitmap.get(Bitmap.GD_LOGO).getHeightDp() / 1.6));
				}
			}
			int j = (int) (((long) (gd.m_longI << 16) << 32) / 0xa0000L >> 16);
			drawProgress(j, true);
		} else {
			if (m_lI != getScaledHeight() || m_abI != getScaledWidth())
				_ifvV();
			physEngine._voidvV();
			TrackGhosts binding=ghosts;
			GhostSet frameGhosts=binding!=null&&binding.track==physEngine.renderTrack()?binding.set:null;
			long ghostElapsed=gd.getRaceElapsedMillis();
			// Scale the world (terrain, bike and ghost) only. HUD and menu remain at native view scale.
			CameraViewport viewport = viewportCache.get(Settings.getCameraViewport(), m_abI, m_dI);
			int worldSave = canvas.save();
			worldViewport = viewport;
			frameKeyboardOffset=viewport.toWorld(gd.getButtonsLayoutHeight()/2);
			try {
				canvas.scale(viewport.scale, viewport.scale);
				_doIIV(-physEngine._elsevI() + m_TI + viewport.width / 2,
						physEngine._ifvI() + m_QI + viewport.height / 2);
				physEngine._ifiV(this);
				if (!gd.isMenuShown()&&!gd.isTrainingMode()&&!gd.isSpeedrunMode()) drawGhosts(frameGhosts,ghostElapsed);
			} finally {
				worldViewport = null;
				canvas.restoreToCount(worldSave);
			}
			if (drawTimer) {
				long time = Math.max(0,ghostElapsed) / 10;
				SpeedrunSession speedrun = gd.getSpeedrun();
				if (speedrun != null) time = speedrun.elapsed(GDActivity.speedrunNow()) / 10;
				drawTimer(time);
				if (speedrun != null) {
					String label = Math.min(speedrun.completed() + 1, speedrun.trackCount) + "/" + speedrun.trackCount;
					canvas.drawText(label, getScaledWidth() - timerFont.measureText(label) - 12, -infoFont.ascent() + 17, timerFont);
				} else if (gd.isTrainingMode()) {
					String label = gd.isArcadeMode()?gd.getString(R.string.arcade_hud,gd.getArcadeSpeed()):gd.getString(gd.isEditorTest()?R.string.editor_test:R.string.training_mode);
					canvas.drawText(label, getScaledWidth() - timerFont.measureText(label) - 12,
							-infoFont.ascent() + 17, timerFont);
				}else if(!gd.isMenuShown())drawGhostDelta(frameGhosts,ghostElapsed);
			}
			if (drawTimer && gd.isSpeedrunTransitionPending()) {
				String loading=gd.getString(R.string.speedrun_loading_next);
				setColor(0,0,0);
				infoFont.setColor(paint.getColor());
				canvas.drawText(loading,m_abI/2-infoFont.measureText(loading)/2,m_dI/5,infoFont);
			} else if (infoMessage != null) {
				setColor(0, 0, 0);
				infoFont.setColor(paint.getColor());
				/*if (m_dI <= 128)
					canvas.drawText(infoMessage, m_abI / 2 - infoFont.measureText(infoMessage) / 2, 1, infoFont);
				else*/

				canvas.drawText(infoMessage, m_abI / 2 - infoFont.measureText(infoMessage) / 2, m_dI / 5, infoFont);
				if (m_ahZ) {
					m_ahZ = false;
					infoMessage = null;
				}
			}
			int j = physEngine._tryvI();
			drawProgress(j, false);
			if (m_KZ && m_AZ)
				_newvV();
		}
		canvas = null;
		if (m_ecZ)
			g.drawBitmap(m_MBitmap, 0, 0, null);
	}

	public void drawProgress(int j, boolean flag) {
		double progr = j / (double) 0xFFFF;

		paint.setColor(activity.palette().progressTrack);
		canvas.drawRect(0, 0, getScaledWidth(), 3, paint);

		paint.setColor(activity.palette().progress);
		canvas.drawRect(0, 0, Math.round(getScaledWidth() * Math.min(Math.max(progr, 0), 1)), 3, paint);
	}

	private void _ifIIV(int j, int k) {
		if (!activity.isMenuShown()) {
			byte byte0 = 0;
			byte byte1 = 0;
			m_aiI = j;
			m_agI = k;
			int l = j << 16;
			int i1 = k << 16;
			int j1 = m_abI / 2 << 16;
			int k1 = m_dI + 40 << 16;
			if (m_KZ && m_AZ) {
				int l1 = FPMath._ifIII(l - j1, i1 - k1);
				for (l1 += 25735; l1 < 0; l1 += 0x6487e) ;
				for (; l1 > 0x6487e; l1 -= 0x6487e) ;
				m_OI = l1;
				int i2;
				if ((i2 = 51471) >= l1)
					byte0 = -1;
				else if (l1 < (int) ((long) i2 * 0x20000L >> 16)) {
					byte0 = -1;
					byte1 = 1;
				} else if (l1 < (int) ((long) i2 * 0x30000L >> 16))
					byte1 = 1;
				else if (l1 < (int) ((long) i2 * 0x40000L >> 16)) {
					byte0 = 1;
					byte1 = 1;
				} else if (l1 < (int) ((long) i2 * 0x50000L >> 16))
					byte0 = 1;
				else if (l1 < (int) ((long) i2 * 0x60000L >> 16)) {
					byte0 = 1;
					byte1 = -1;
				} else if (l1 < (int) ((long) i2 * 0x70000L >> 16))
					byte1 = -1;
				else if (l1 < (int) ((long) i2 * 0x80000L >> 16)) {
					byte0 = -1;
					byte1 = -1;
				}
				physEngine._aIIV(byte0, byte1);
			}
		}
	}

	public void _pointerPressedIIV(int j, int k) {
		if (!activity.isMenuShown())
			_ifIIV(j, k);
	}

	public void _pointerReleasedIIV(int j, int k) {
		if (!activity.isMenuShown()) {
			m_aiI = 0;
			m_agI = 0;
			physEngine._nullvV();
		}
	}

	public void _pointerDraggedIIV(int j, int k) {
		if (!activity.isMenuShown())
			_ifIIV(j, k);
	}

	public void setInputOption(int option) {
		inputOption = option;
	}

	private void _avV() {
		for (int j = 0; j < 10; j++)
			m_LaZ[j] = false;

		for (int k = 0; k < 7; k++)
			m_aeaZ[k] = false;

	}

	private void _xavV() {
		int j = 0;
		int k = 0;
		int l = inputOption;
		for (int i1 = 0; i1 < 10; i1++)
			if (m_LaZ[i1]) {
				j += m_maaaB[l][i1][0];
				k += m_maaaB[l][i1][1];
			}

		for (int j1 = 0; j1 < 7; j1++)
			if (m_aeaZ[j1]) {
				j += m_DaaB[j1][0];
				k += m_DaaB[j1][1];
			}

		if((gamepadMask&(1<<1))!=0)j++;
		if((gamepadMask&(1<<7))!=0)j--;
		if((gamepadMask&(1<<3))!=0)k--;
		if((gamepadMask&(1<<5))!=0)k++;
		physEngine._aIIV(j, k);
	}

	protected void processKeyPressed(int j) {
		int k = getGameAction(j);
		int l;
		if ((l = j - 48) >= 0 && l < 10)
			m_LaZ[l] = true;
		else if (k >= 0 && k < 7)
			m_aeaZ[k] = true;
		_xavV();
	}

	protected void processKeyReleased(int j) {
		int k = getGameAction(j);
		int l;
		if ((l = j - 48) >= 0 && l < 10)
			m_LaZ[l] = false;
		else if (k >= 0 && k < 7)
			m_aeaZ[k] = false;
		_xavV();
	}

	public void showMenu() {
		if(!activity.ownsLiveUi())return;
		if (menu != null) {
			menu.m_blZ = true;
			activity.gameToMenu();
		}
	}

	/* protected void hideNotify() {
		if (!activity.isMenuShown()) {
			GDActivity.m_cZ = true;
			activity.gameToMenu();
		}
	} */

	/* protected void showNotify() {
		GDActivity.m_cZ = false;
	} */

	protected void keyRepeated(int j) {
		if (activity.isMenuShown() && menu != null)
			menu._tryIV(j);
	}

	public synchronized void keyPressed(int j) {
		if (activity.isMenuShown() && menu != null)
			menu.keyPressed(j);
		processKeyPressed(j);
	}

	public synchronized void keyReleased(int j) {
		processKeyReleased(j);
	}

	private final SlowFrameProbe drawProbe=new SlowFrameProbe(32_000_000L,2_000_000_000L);
	private final SlowFrameProbe gapProbe=new SlowFrameProbe(50_000_000L,2_000_000_000L);
	private final SlowFrameProbe menuDrawProbe=new SlowFrameProbe(32_000_000L,2_000_000_000L);
	private final SlowFrameProbe menuGapProbe=new SlowFrameProbe(50_000_000L,2_000_000_000L);
	private long previousDraw;
	private boolean previousMenuFrame;
	@Override
	public void onDraw(Canvas g) {
		if(activity.isFinishing()||activity.isDestroyed())return;
		long begin=System.nanoTime();
		boolean menuFrame=activity.isMenuShown();
		boolean focused=activity.inited&&!activity.m_cZ&&hasWindowFocus();
		boolean gameplay=focused&&!menuFrame;
		if(focused&&previousDraw!=0&&previousMenuFrame==menuFrame){
			SlowFrameProbe probe=menuFrame?menuGapProbe:gapProbe;
			if(probe.shouldReport(begin,begin-previousDraw))
				android.util.Log.w("GDPerf",(menuFrame?"menu frame gap ms=":"game frame gap ms=")+((begin-previousDraw)/1_000_000L));
		}
		previousDraw=focused?begin:0;
		previousMenuFrame=menuFrame;
		g.save();
		if (!Global.DISABLE_SCALING)
			g.scale(Global.density, Global.density);
		if (activity.isMenuShown() && menu != null) {
			menu.draw(g);
		} else {
			drawGame(g);
		}
		g.restore();
		long end=System.nanoTime();
		if(gameplay&&drawProbe.shouldReport(end,end-begin))
			android.util.Log.w("GDPerf","game draw ms="+((end-begin)/1_000_000L));
		else if(focused&&menuFrame&&menuDrawProbe.shouldReport(end,end-begin))
			android.util.Log.w("GDPerf","menu draw ms="+((end-begin)/1_000_000L));
		postInvalidateOnAnimation();
	}

	public void commandAction(Command command) {
		if(!activity.ownsLiveUi())return;
		if (activity.isMenuShown() && menu != null) {
			menu.onCommand(command);
		} else {
			showMenu();
		}
	}

	public void removeMenuCommand() {
		removeCommand(menuCommand);
	}

	public void addMenuCommand() {
		addCommand(menuCommand);
	}

	public static int getGameAction(int key) {
		// logDebug("getGameAction: key = " + key);
		switch (key) {
			case 50: // 2
				return MenuScreen.KEY_UP; // up
			case 56: // 8
				return MenuScreen.KEY_DOWN; // down
			case 52: // 4
				return MenuScreen.KEY_LEFT; // left
			case 54: // 6
				return MenuScreen.KEY_RIGHT; // right
			case 53: // 5
				return MenuScreen.KEY_FIRE; // fire
		}
		return 0;
	}

	public void addCommand(Command cmd) {
		activity.addCommand(cmd);
	}

	public void removeCommand(Command cmd) {
		activity.removeCommand(cmd);
	}

	public int getScaledWidth() {
		float density = Global.DISABLE_SCALING ? 1 : Global.density;
		return Math.round(getWidth() / density);
	}

	public int getScaledHeight() {
		float density = Global.DISABLE_SCALING ? 1 : Global.density;
		return Math.round(getHeight() / density);
	}

	@Override
	public void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		super.onMeasure(widthMeasureSpec, heightMeasureSpec);

		int width = MeasureSpec.getSize(widthMeasureSpec), height = MeasureSpec.getSize(heightMeasureSpec);
		setMeasuredDimension(width, height);
	}

	public synchronized void destroy() {
		if (timer != null) {
			timer.cancel();
			timer.purge();
			timer = null;
		}
	}

}
