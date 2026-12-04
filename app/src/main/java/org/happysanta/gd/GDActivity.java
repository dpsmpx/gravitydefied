package org.happysanta.gd;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.view.*;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.InputType;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.provider.OpenableColumns;
import org.happysanta.gd.API.*;
import org.happysanta.gd.Game.*;
import org.happysanta.gd.Levels.Loader;
import org.happysanta.gd.Menu.ReplayViewerDialog;
import org.happysanta.gd.Menu.Views.MenuHelmetView;
import org.happysanta.gd.Menu.Views.HelmetSelection;
import org.happysanta.gd.Menu.Views.MenuImageView;
import org.happysanta.gd.Menu.Views.MenuLinearLayout;
import org.happysanta.gd.Menu.Views.MenuTextView;
import org.happysanta.gd.Menu.Views.MenuTitleLinearLayout;
import org.happysanta.gd.Menu.Views.ObservableScrollView;
import org.happysanta.gd.Storage.ReplayIdentity;
import org.happysanta.gd.Storage.ReplayCodec;
import org.happysanta.gd.Storage.PlayerStatistics;
import org.happysanta.gd.Storage.TrackCatalogStore;
import org.happysanta.gd.Storage.SpeedrunRecords;
import org.happysanta.gd.Game.SpeedrunSession;
import org.happysanta.gd.Game.RaceTelemetry;
import org.happysanta.gd.Storage.LevelsManager;
import org.happysanta.gd.Storage.Replay;
import org.happysanta.gd.Storage.ReplayRecorder;
import org.happysanta.gd.Storage.ReplayStore;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import static org.happysanta.gd.Helpers.logDebug;

public class GDActivity extends Activity implements Runnable {

	public static volatile GDActivity shared = null;
	private final HelmetSelection<MenuHelmetView> helmetSelection=new HelmetSelection<>();
	public HelmetSelection<MenuHelmetView> getHelmetSelection(){return helmetSelection;}
	private volatile GamePalette palette = GamePalette.of(GamePalette.CLASSIC);
	private static final String[] BUTTON_RESOURCES={"btn_br","btn_br","btn_b","btn_br","btn_br","btn_b","btn_r","btn_r","btn_n"};
	public GamePalette palette() { return palette; }
	public static final int MENU_TITLE_LAYOUT_TOP_PADDING = 25;
	public static final int MENU_TITLE_LAYOUT_BOTTOM_PADDING = 13;
	public static final int MENU_TITLE_LAYOUT_X_PADDING = 30;
	public static final int MENU_TITLE_FONT_SIZE = 30;
	public static final int GAME_MENU_BUTTON_LAYOUT_WIDTH = 40;
	public static final int GAME_MENU_BUTTON_LAYOUT_HEIGHT = 56;

	private static final long IMAGES_DELAY = 1000L;
	private static final long IMAGES_DELAY_DEBUG = 100L;

	public int m_longI = 0;

	private boolean wasPaused = false;
	private boolean wasStarted = false;
	private volatile boolean wasDestroyed = false;
	private final java.util.concurrent.atomic.AtomicBoolean destroyRequested=new java.util.concurrent.atomic.AtomicBoolean();
	private boolean restartingStarted = false;
	public volatile boolean alive = false;
	public volatile boolean m_cZ = true;
	private volatile boolean menuShown = false;
	public boolean fullResetting = false;
	public boolean exiting = false;

	public GameView gameView = null;
	// public MenuView menuView = null;
	public Loader levelLoader;
	public Physics physEngine;
	public org.happysanta.gd.Menu.Menu menu;
	public boolean m_caseZ;
	public int m_nullI;
	public long m_forJ;
	// public long seconds;
	private final RaceClock raceClock=new RaceClock();
	public long m_byteJ;
	public boolean inited = false;
	public boolean m_ifZ;
	private Thread thread;
	private MenuImageView menuBtn;
	public MenuTitleLinearLayout titleLayout;
	public ObservableScrollView scrollView;
	private FrameLayout frame;
	private MenuLinearLayout menuLayout;
	private KeyboardController keyboardController;
	private TiltInput tiltInput;
	private boolean tiltForeground;
	public boolean hasTiltSensor(){if(tiltInput==null)tiltInput=new TiltInput(this);return tiltInput.available();}
	boolean canUseTilt(){return tiltForeground&&alive&&inited&&!menuShown&&!m_cZ&&hasWindowFocus()&&keyboardController!=null&&Settings.isTiltEnabled();}
	void publishTilt(int mask){if(keyboardController!=null)keyboardController.tilt(mask);}
	private void syncTilt(){if(canUseTilt()){if(hasTiltSensor())tiltInput.start();}else if(tiltInput!=null)tiltInput.stop();}
	private android.hardware.input.InputManager hardwareInputManager;
	private final android.hardware.input.InputManager.InputDeviceListener hardwareDevices = new android.hardware.input.InputManager.InputDeviceListener() {
		@Override public void onInputDeviceAdded(int id) {refreshConnectedControllers();}
		@Override public void onInputDeviceChanged(int id) { if (keyboardController != null) keyboardController.releaseHardwareDevice(id); refreshConnectedControllers(); }
		@Override public void onInputDeviceRemoved(int id) { if (keyboardController != null) keyboardController.releaseHardwareDevice(id); refreshConnectedControllers(); }
	};
	public String connectedControllers(){
		StringBuilder list=new StringBuilder();
		for(int id:android.view.InputDevice.getDeviceIds()){
			android.view.InputDevice device=android.view.InputDevice.getDevice(id);
			if(device==null||device.isVirtual())continue;
			int sources=device.getSources();
			boolean pad=(sources&android.view.InputDevice.SOURCE_GAMEPAD)==android.view.InputDevice.SOURCE_GAMEPAD||
					(sources&android.view.InputDevice.SOURCE_JOYSTICK)==android.view.InputDevice.SOURCE_JOYSTICK;
			boolean keys=(sources&android.view.InputDevice.SOURCE_KEYBOARD)==android.view.InputDevice.SOURCE_KEYBOARD&&
					device.getKeyboardType()==android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC;
			if(!pad&&!keys)continue;
			if(list.length()>0)list.append('\n');
			list.append(device.getName()).append(" — ").append(getString(pad?R.string.controller_gamepad:R.string.controller_keyboard));
			if(device.getVendorId()!=0||device.getProductId()!=0)
				list.append(String.format(java.util.Locale.ROOT," [%04X:%04X]",device.getVendorId(),device.getProductId()));
		}
		return list.length()==0?getString(R.string.controllers_none):list.toString();
	}
	private void refreshConnectedControllers(){
		if(menu!=null&&ownsLiveUi())menu.refreshConnectedControllers();
	}
	private boolean isNormalAndroid = true;
	private boolean buttonCoordsCalculated = false;
	public TextView menuTitleTextView;
	private boolean menuReady = false;
	private ArrayList<Command> commands = new ArrayList<Command>();
	private MenuLinearLayout keyboardLayout;
	private MenuTextView portedTextView;
	private int buttonHeight = 60;
	private boolean touchLayoutReady;
	private int keyboardReservePx, cameraOffsetPx;
	private boolean nameEntryKeyboard;
	private int safeLeft,safeTop,safeRight,safeBottom;
	/** Refresh input/presentation without restarting the race or Activity. */
	public void refreshInputPresentation(){
		runOnUiThread(()->{
			if(!canPublishUi()||!touchLayoutReady)return;
			applyTouchLayout();
			updateKeyboardVisibility();
		});
	}
	public void applyGameOrientation(){
		int requested;
		switch(Settings.getGameOrientation()){
			case DisplayLayout.LANDSCAPE: requested=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;break;
			case DisplayLayout.REVERSE_PORTRAIT: requested=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT;break;
			case DisplayLayout.REVERSE_LANDSCAPE: requested=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;break;
			case DisplayLayout.AUTO: requested=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR;break;
			default: requested=android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
		}
		if(getRequestedOrientation()!=requested)setRequestedOrientation(requested);
	}
	@Override public void onConfigurationChanged(android.content.res.Configuration config){
		super.onConfigurationChanged(config);
		if(keyboardController!=null)keyboardController.releaseAll();
		if(tiltInput!=null)tiltInput.stop();
		if(frame!=null){frame.requestApplyInsets();refreshInputPresentation();}
		syncTilt();
	}
	public LevelsManager levelsManager;
	private final ReplayRecorder replayRecorder = new ReplayRecorder();
	private final FinishTransition finishTransition=new FinishTransition();
	private final SlowFrameProbe physicsProbe=new SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final SlowFrameProbe finishOutcomeProbe=new SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final SlowFrameProbe crashOutcomeProbe=new SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final SlowFrameProbe abandonOutcomeProbe=new SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final SlowFrameProbe attemptStartProbe=new SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final Object ghostReadOwner=new Object(),libraryReadOwner=new Object();
	private final java.util.concurrent.atomic.AtomicLong ghostGeneration=new java.util.concurrent.atomic.AtomicLong(),libraryGeneration=new java.util.concurrent.atomic.AtomicLong();
	private ReplayIdentity activeReplayIdentity;
	private PlayerStatistics playerStatistics;
	private TrackCatalogStore trackCatalogStore;
	private org.happysanta.gd.Storage.ModeStatistics modeStatistics;
	private final TrainingAttempt trainingAttempt=new TrainingAttempt();
	private boolean statisticsAttemptActive;
	private RaceTelemetry raceTelemetry;
	private String statisticsTrackKey;
	private boolean statisticsDifficultTrack;
	private volatile boolean trainingMode;
	private volatile org.happysanta.gd.Game.ArcadeRules arcadeRules;
	private volatile int attemptSimulationMultiplier=2;
	public int getAttemptSimulationMultiplier(){return attemptSimulationMultiplier;}
	private Physics.Checkpoint arcadeRecent,arcadeOlder;
	private long arcadeCaptureAt;
	private int arcadeRecoveries;
	public boolean isArcadeMode(){return arcadeRules!=null;}
	public int getArcadeSpeed(){return org.happysanta.gd.Game.ArcadeRules.multiplier(arcadeRules)*50;}
	public int getArcadeRecoveries(){return arcadeRecoveries;}
	public void startArcade(org.happysanta.gd.Game.ArcadeRules rules){
		leaveSpeedrun();setTrainingMode(true);arcadeRules=rules;arcadeRecoveries=0;clearArcadeSnapshots();
	}
	private void clearArcadeSnapshots(){arcadeRecent=null;arcadeOlder=null;arcadeCaptureAt=0;}
	private void sampleArcadeRecovery(){
		org.happysanta.gd.Game.ArcadeRules rules=arcadeRules;
		if(rules==null||!rules.recovery||!raceClock.isStarted()||m_byteJ!=0)return;
		long now=android.os.SystemClock.elapsedRealtime();
		if(now-arcadeCaptureAt<1500)return;
		arcadeCaptureAt=now;
		Physics.Checkpoint checkpoint=physEngine.captureCheckpoint();
		if(checkpoint!=null){arcadeOlder=arcadeRecent;arcadeRecent=checkpoint;}
	}
	private boolean recoverArcade(){
		org.happysanta.gd.Game.ArcadeRules rules=arcadeRules;
		if(rules==null||!rules.recovery)return false;
		Physics.Checkpoint candidate=arcadeOlder!=null?arcadeOlder:arcadeRecent;
		clearArcadeSnapshots();arcadeCaptureAt=android.os.SystemClock.elapsedRealtime();
		if(!physEngine.restoreCheckpoint(candidate))return false;
		arcadeRecoveries++;m_byteJ=0L;raceClock.unfreeze();
		gameView._casevV();gameView.showInfoMessage(getString(R.string.arcade_recovered),1200);
		return true;
	}
	private volatile boolean editorTest;
	public boolean isEditorTest(){return editorTest;}
	public void setEditorTest(boolean enabled){setTrainingMode(enabled);editorTest=enabled;}
	private volatile SpeedrunSession speedrun;
	public boolean isSpeedrunTransitionPending(){
		SpeedrunSession session=speedrun;
		return session!=null&&session.pendingTrackIndex()>=0;
	}
	private final org.happysanta.gd.Game.SpeedrunPrefetch speedrunPrefetch=new org.happysanta.gd.Game.SpeedrunPrefetch();
	private final SlowFrameProbe speedrunLoadProbe=new SlowFrameProbe(30_000_000L,2_000_000_000L);
	private boolean speedrunCrashCounted;

	public SpeedrunSession getSpeedrun() { return speedrun; }
	public boolean isSpeedrunMode() { return speedrun != null; }
	public static long speedrunNow() { return android.os.SystemClock.elapsedRealtime(); }
	public long getSpeedrunBest(String key) { return new SpeedrunRecords(this).best(key); }

	public synchronized void startSpeedrun(SpeedrunSession session) {
		if(session==null)throw new IllegalArgumentException("Missing session");
		leaveSpeedrun();
		setTrainingMode(false);
		endStatisticsAttempt(PlayerStatistics.Outcome.ABANDONED);
		speedrun = session;
		modeStatistics.startSpeedrun();
	}

	public synchronized void leaveSpeedrun() {
		speedrunPrefetch.cancel();
		SpeedrunSession session = speedrun;
		if (session != null){
			session.abort(speedrunNow());
			modeStatistics.endSpeedrun(session);
		}
		speedrun = null;
	}

	private void showSpeedrunResult(SpeedrunSession session){
		if(session==null||speedrun!=session||!alive)return;
		speedrunPrefetch.cancel();
		modeStatistics.endSpeedrun(session);
		if(session.isFinished())new SpeedrunRecords(this).save(session);
		menu.showMenu(4);
		if(menu.canStartTrack())restart(true);
	}
	private volatile Physics.Checkpoint trainingCheckpoint;
	private volatile int trainingRequest;
	private static final int CAPTURE_CHECKPOINT = 1;
	private static final int RETRY_CHECKPOINT = 2;

	public boolean isTrainingMode() { return trainingMode; }
	public boolean hasTrainingCheckpoint() { return trainingCheckpoint != null; }

	public synchronized void setTrainingMode(boolean enabled) {
		if (enabled != trainingMode) endStatisticsAttempt(PlayerStatistics.Outcome.ABANDONED);
		trainingMode = enabled;
		if(!enabled){arcadeRules=null;clearArcadeSnapshots();arcadeRecoveries=0;}
		trainingCheckpoint = null;
		trainingRequest = 0;
	}

	public void requestTrainingCheckpoint(boolean retry) {
		if (trainingMode) trainingRequest = retry ? RETRY_CHECKPOINT : CAPTURE_CHECKPOINT;
	}

	private void processTrainingRequest() {
		int request = trainingRequest;
		trainingRequest = 0;
		if (!trainingMode) return;
		if (request == CAPTURE_CHECKPOINT) {
			Physics.Checkpoint checkpoint = raceClock.isStarted() && m_byteJ == 0L
					? physEngine.captureCheckpoint() : null;
			if (checkpoint != null) {
				trainingCheckpoint = checkpoint;
				if(!editorTest&&!isArcadeMode()&&!isSpeedrunMode())modeStatistics.checkpoint(false);
				gameView.showInfoMessage(getString(R.string.checkpoint_saved), 1500);
			} else {
				gameView.showInfoMessage(getString(R.string.checkpoint_unavailable), 1500);
			}
		} else if (request == RETRY_CHECKPOINT) {
			if (!restoreTrainingCheckpoint()) restart(true);
		}
	}

	private boolean restoreTrainingCheckpoint() {
		if (!trainingMode || !physEngine.restoreCheckpoint(trainingCheckpoint)) return false;
		endStatisticsAttempt(PlayerStatistics.Outcome.ABANDONED);
		replayRecorder.cancel();
		gameView._casevV();
		raceClock.restartAt(speedrunNow(),menuShown);
		m_forJ = System.currentTimeMillis(); // legacy menu bookkeeping, not race timing
		m_byteJ = 0L;
		finishTransition.cancel();
		if(!editorTest&&!isArcadeMode()&&!isSpeedrunMode()){
			modeStatistics.checkpoint(true);
			startStatisticsAttempt();
		}
		gameView.showInfoMessage(getString(R.string.checkpoint_restored), 1500);
		return true;
	}

	private void restartAfterCrash() {
		if (!restoreTrainingCheckpoint()) restart(true);
	}

	public PlayerStatistics.Snapshot getPlayerStatistics() {
		return playerStatistics.snapshot();
	}

	/** Read-only snapshots for an explicitly captured pack and selection; caller runs off UI. */
	public PlayerStatistics.Snapshot getTrackStatistics(Loader loader,long packId,int group,int track){
		try{
			org.happysanta.gd.Levels.Level selected=loader.readReplayTrack(group,track);
			String key=PlayerStatistics.geometryKey(packId,group,selected.getSourceGeometry());
			return key==null?null:playerStatistics.snapshot(key);
		}catch(Exception e){return null;}
	}
	public PlayerStatistics.Snapshot getLegacyTrackStatistics(long packId,int group,int track){
		return playerStatistics.snapshot(PlayerStatistics.trackKey(packId,group,track));
	}

	public org.happysanta.gd.Storage.ModeStatistics.Snapshot getModeStatistics(){return modeStatistics.snapshot();}

	private synchronized void startStatisticsAttempt() {
		long begin=System.nanoTime();
		if(trainingAttempt.begin(trainingMode,isArcadeMode(),editorTest,isSpeedrunMode()))modeStatistics.startTraining();
		if (!trainingMode && !isSpeedrunMode() && !statisticsAttemptActive) {
			statisticsAttemptActive = true;
			long packId=levelsManager.getCurrentId();
			synchronized(levelLoader){
				org.happysanta.gd.Levels.Level track=levelLoader.levels;
				int group=levelLoader.m_nullI;
				statisticsTrackKey=PlayerStatistics.geometryKey(packId,group,track.getSourceGeometry());
				statisticsDifficultTrack=group>=2;
				activeReplayIdentity=preparedReplayIdentity(track,packId,group,levelLoader.m_fI,physEngine.getLeague());
			}
			raceTelemetry = new RaceTelemetry();
			notifyAchievements(playerStatistics.startAttempt(statisticsTrackKey));
			if(!editorTest&&!isArcadeMode())trackCatalogStore.markPlayedKey(statisticsTrackKey);
		}
		long end=System.nanoTime();
		if(attemptStartProbe.shouldReport(end,end-begin))
			android.util.Log.w("GDPerf","attempt start ms="+((end-begin)/1_000_000L));
	}

	private synchronized void sampleStatistics(long stepNs) {
		if (statisticsAttemptActive && raceTelemetry != null)
			physEngine.sampleTelemetry(raceTelemetry, stepNs);
	}

	private synchronized void endStatisticsAttempt(PlayerStatistics.Outcome outcome) {
		if(trainingAttempt.end())modeStatistics.endTraining(outcome,Math.max(0,getRaceElapsedMillis()));
		if (statisticsAttemptActive) {
			statisticsAttemptActive = false;
			long begin=System.nanoTime();
			long elapsed = getRaceElapsedMillis();
			storeAttemptReplay(outcome, elapsed);
			long replayEnd=System.nanoTime();
			notifyAchievements(playerStatistics.endAttempt(outcome, elapsed, statisticsTrackKey,
					raceTelemetry == null ? null : raceTelemetry.snapshot(), statisticsDifficultTrack));
			raceTelemetry = null;
			statisticsTrackKey = null;
			long end=System.nanoTime();
			SlowFrameProbe outcomeProbe=outcome==PlayerStatistics.Outcome.FINISH?finishOutcomeProbe:
					outcome==PlayerStatistics.Outcome.CRASH?crashOutcomeProbe:abandonOutcomeProbe;
			if(outcomeProbe.shouldReport(end,end-begin))
				android.util.Log.w("GDPerf","outcome "+outcome+" ms="+((end-begin)/1_000_000L)
					+" replay ms="+((replayEnd-begin)/1_000_000L)+" statistics ms="+((end-replayEnd)/1_000_000L));
		}
	}

	private void notifyAchievements(long newly){
		if(newly==0)return;
		runOnUiThread(()->{
			if(!alive||isFinishing()||isDestroyed())return;
			AchievementGoal first=null;int count=0;
			for(AchievementGoal goal:AchievementGoal.values())if((newly&goal.bit())!=0){
				if(first==null)first=goal;
				count++;
			}
			if(first==null)return;
			String name=getString(AchievementLabels.label(first));
			String message=count==1?getString(R.string.achievement_unlocked,name):
				getString(R.string.achievement_unlocked_multiple,count,name);
			android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_LONG).show();
		});
	}

	public void abandonStatisticsAttempt() {
		endStatisticsAttempt(PlayerStatistics.Outcome.ABANDONED);
	}

	@Override
	protected void attachBaseContext(Context newBase) {
		super.attachBaseContext(LanguageManager.wrap(newBase));
	}

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		palette = GamePalette.of(getSharedPreferences("GDSettings", Context.MODE_PRIVATE).getInt(GamePalette.PREFERENCE, 0));
		if (palette.dark()) setTheme(R.style.AppThemeDark);
		super.onCreate(savedInstanceState);
		if(savedInstanceState!=null){
			pendingMrgExport=savedInstanceState.getLong(STATE_MRG_EXPORT,0);
			pendingMrgDraft=savedInstanceState.getString(STATE_MRG_DRAFT);
			if(pendingMrgExport==-1&&pendingMrgDraft==null)pendingMrgExport=0;
		}

		shared = this;
		applyGameOrientation();
		playerStatistics = new PlayerStatistics(this);
		trackCatalogStore = new TrackCatalogStore(this);
		modeStatistics=new org.happysanta.gd.Storage.ModeStatistics(this);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
					OnBackInvokedDispatcher.PRIORITY_DEFAULT,
					new OnBackInvokedCallback() {
						@Override
						public void onBackInvoked() {
							handleBackPressed();
						}
					}
			);
		}

		if (Helpers.isSDK10OrLower()) {
			isNormalAndroid = false;
		}

		final GDActivity self = this;
		Request request = API.getNotifications(Global.INSTALLED_FROM_APK, new ResponseHandler() {
			@Override
			public void onResponse(final Response apiResponse) {
				try {
					final NotificationsResponse response = new NotificationsResponse(apiResponse);
					if (!response.isEmpty()) {
						final Runnable onOk = new Runnable() {
							@Override
							public void run() {
								if (response.hasURL()) {
									String url = response.getURL();
									try {
										Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
										startActivity(browserIntent);
									} catch (Exception e) {
										e.printStackTrace();
									}
								}
							}
						};

						if (response.hasTwoButtons()) {
							AlertDialog.Builder alert = new AlertDialog.Builder(self)
									.setTitle(response.getTitle())
									.setMessage(response.getMessage())
									.setPositiveButton(response.getOKButton(), new DialogInterface.OnClickListener() {
										@Override
										public void onClick(DialogInterface dialog, int which) {
											onOk.run();
										}
									})
									.setNegativeButton(response.getCancelButton(), new DialogInterface.OnClickListener() {
										@Override
										public void onClick(DialogInterface dialog, int which) {
										}
									})
									.setOnCancelListener(new DialogInterface.OnCancelListener() {
										@Override
										public void onCancel(DialogInterface dialog) {

										}
									});
							alert.show();
						} else {
							AlertDialog alertDialog = new AlertDialog.Builder(self)
									.setTitle(response.getTitle())
									.setMessage(response.getMessage())
									.setPositiveButton(response.getOKButton(), new DialogInterface.OnClickListener() {
										@Override
										public void onClick(DialogInterface dialog, int which) {
											onOk.run();
										}
									})
									.setOnCancelListener(new DialogInterface.OnCancelListener() {
										@Override
										public void onCancel(DialogInterface dialog) {
										}
									})
									.create();
							alertDialog.show();
						}
					}
				} catch (Exception e) {
					// e.printStackTrace();
				}
			}

			@Override
			public void onError(APIException error) {

			}
		});

		if (true) {
			gameView = new GameView(this);

			getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);

			scrollView = new ObservableScrollView(this);
			scrollView.setBackgroundColor(0x00ffffff);
			scrollView.setFillViewport(true);
			scrollView.setOnScrollListener(new ObservableScrollView.OnScrollListener() {
				@Override
				public void onScroll(ObservableScrollView scrollView, int x, int y, int oldx, int oldy) {
					if (isMenuShown() && menu != null && menu.currentMenu != null) {
						int h = scrollView.getChildAt(0).getHeight() - scrollView.getHeight();
						double p = 100.0 * y / h;
						if (p > 100f)
							p = 100f;

						menu.currentMenu.onScroll(p);
					}
				}
			});
			scrollView.setVisibility(View.GONE);

			frame = new FrameLayout(this);
			frame.setBackgroundColor(palette.background);

			titleLayout = new MenuTitleLinearLayout(this);
			titleLayout.setBackgroundColor(0x00ffffff);
			titleLayout.setGravity(Gravity.TOP);
			titleLayout.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
			titleLayout.setPadding(Helpers.getDp(MENU_TITLE_LAYOUT_X_PADDING), Helpers.getDp(MENU_TITLE_LAYOUT_TOP_PADDING), Helpers.getDp(MENU_TITLE_LAYOUT_X_PADDING), Helpers.getDp(MENU_TITLE_LAYOUT_BOTTOM_PADDING));

			menuTitleTextView = new TextView(this);
			menuTitleTextView.setText(getString(R.string.main));
			menuTitleTextView.setTextColor(palette.text);
			menuTitleTextView.setTypeface(Global.robotoCondensedTypeface);
			menuTitleTextView.setTextSize(MENU_TITLE_FONT_SIZE);
			menuTitleTextView.setLineSpacing(0f, 1.1f);
			menuTitleTextView.setLayoutParams(new ViewGroup.LayoutParams(
					ViewGroup.LayoutParams.MATCH_PARENT,
					ViewGroup.LayoutParams.WRAP_CONTENT
			));
			menuTitleTextView.setVisibility(android.view.View.GONE);

			titleLayout.addView(menuTitleTextView);

			scrollView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT, 1));

			// Keyboard
			if (getString(R.string.screen_type).equals("tablet")) {
				buttonHeight = 85;
			} else if (Global.density < 1.5) {
				buttonHeight = 55;
			}

			keyboardLayout = new MenuLinearLayout(this, true);
			keyboardLayout.setOrientation(LinearLayout.VERTICAL);

			keyboardController = new KeyboardController(this);

			for (int i = 0; i < 3; i++) {
				LinearLayout row = new LinearLayout(this);
				row.setPadding(Helpers.getDp(KeyboardController.PADDING), i == 0 ? Helpers.getDp(KeyboardController.PADDING) : 0, Helpers.getDp(KeyboardController.PADDING), 0);
				row.setOrientation(LinearLayout.HORIZONTAL);
				row.setBackgroundColor(palette.dark() ? palette.surface : 0xc6ffffff);
				for (int j = 0; j < 3; j++) {
					LinearLayout btn = new LinearLayout(this);
					TextView btnText = new TextView(this);
					btnText.setText(String.valueOf(i * 3 + j + 1));
					btnText.setTextColor(palette.text);
					btnText.setTextSize(17);
					if (palette.dark()) btn.setBackground(ThemeViews.key(palette));
					else btn.setBackgroundResource(getResources().getIdentifier(BUTTON_RESOURCES[i * 3 + j], "drawable", getPackageName()));
					btn.addView(btnText, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
					btn.setGravity(Gravity.CENTER);
					btn.setWeightSum(1);

					row.addView(btn, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, Helpers.getDp(buttonHeight), 1));

					keyboardController.addButton(btn, j, i);
				}

				keyboardLayout.addView(row);
			}

			keyboardLayout.setGravity(Gravity.BOTTOM);
			keyboardLayout.setPadding(0, 0, 0, Helpers.getDp(KeyboardController.PADDING));
			keyboardLayout.setOnTouchListener(keyboardController);
			keyboardLayout.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

			hideKeyboardLayout();

			menuBtn = new MenuImageView(this);
			menuBtn.setImageResource(R.drawable.ic_menu);
			if (palette.dark()) menuBtn.setColorFilter(palette.text);
			menuBtn.setScaleType(ImageView.ScaleType.CENTER);
			menuBtn.setLayoutParams(new FrameLayout.LayoutParams(Helpers.getDp(GAME_MENU_BUTTON_LAYOUT_WIDTH), Helpers.getDp(GAME_MENU_BUTTON_LAYOUT_HEIGHT), Gravity.RIGHT | Gravity.TOP));
			menuBtn.setOnClickListener(new android.view.View.OnClickListener() {
				@Override
				public void onClick(android.view.View v) {
					gameView.showMenu();
				}
			});
			menuBtn.setVisibility(android.view.View.GONE);

			menuLayout = new MenuLinearLayout(this);
			menuLayout.setOrientation(LinearLayout.VERTICAL);
			menuLayout.setLayoutParams(new LinearLayout.LayoutParams(
					LinearLayout.LayoutParams.MATCH_PARENT,
					LinearLayout.LayoutParams.MATCH_PARENT
			));

			portedTextView = new MenuTextView(this);
			portedTextView.setTypeface(Global.robotoCondensedTypeface);
			portedTextView.setTextSize(15);
			portedTextView.setLineSpacing(0f, 1.2f);
			portedTextView.setText(Html.fromHtml(getString(R.string.ported_text)));
			portedTextView.setGravity(Gravity.CENTER);
			portedTextView.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
			portedTextView.setPadding(0, 0, 0, Helpers.getDp(10));

			menuLayout.addView(titleLayout);
			menuLayout.addView(scrollView);

			frame.addView(menuLayout);
			frame.addView(keyboardLayout);
			frame.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
				if (touchLayoutReady && (r - l != or - ol || b - t != ob - ot)) refreshInputPresentation();
			});
			touchLayoutReady = true;
			frame.addView(menuBtn);
			frame.addView(portedTextView);

			gameView.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, 1));
			frame.addView(gameView, 0);

			frame.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
				@Override
				public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
					int left=insets.getSystemWindowInsetLeft(),top=insets.getSystemWindowInsetTop(),
							right=insets.getSystemWindowInsetRight(),bottom=insets.getSystemWindowInsetBottom();
					if(android.os.Build.VERSION.SDK_INT>=28&&insets.getDisplayCutout()!=null){
						android.view.DisplayCutout cutout=insets.getDisplayCutout();
						left=Math.max(left,cutout.getSafeInsetLeft());top=Math.max(top,cutout.getSafeInsetTop());
						right=Math.max(right,cutout.getSafeInsetRight());bottom=Math.max(bottom,cutout.getSafeInsetBottom());
					}
					boolean changed=left!=safeLeft||top!=safeTop||right!=safeRight||bottom!=safeBottom;
					if(changed){
						safeLeft=left;safeTop=top;safeRight=right;safeBottom=bottom;
						frame.setPadding(left,top,right,bottom);
					}
					titleLayout.setPadding(Helpers.getDp(MENU_TITLE_LAYOUT_X_PADDING),
							Helpers.getDp(MENU_TITLE_LAYOUT_TOP_PADDING),Helpers.getDp(MENU_TITLE_LAYOUT_X_PADDING),
							Helpers.getDp(MENU_TITLE_LAYOUT_BOTTOM_PADDING));
					keyboardLayout.setPadding(0,0,0,Helpers.getDp(KeyboardController.PADDING));
					if(changed)refreshInputPresentation();
					return insets;
				}
			});

			setContentView(frame);
			frame.requestApplyInsets();

			gameView._doIV(1); // flag for 1st image, as I understand..
			thread = null;
			m_caseZ = false;
			m_nullI = 2;
			m_forJ = 0;
			m_byteJ = 0;
			inited = false;
			m_ifZ = false;
			wasDestroyed = false;
			restartingStarted = false;

			frame.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
				@Override
				public boolean onPreDraw() {
					frame.getViewTreeObserver().removeOnPreDrawListener(this);
					// setButtonsLayoutHeight();
					doStart();
					return true;
				}
			});



		/* gameView.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
			@Override
			public boolean onPreDraw() {
				gameView.getViewTreeObserver().removeOnPreDrawListener(this);
				doStart();
				return true;
			}
		}); */

			/* alive = true;
			m_cZ = false;

			Thread.currentThread().setName("main_thread");

			if (thread == null) {
				thread = new Thread(this);
				thread.setName("game_thread");
			} */

			/*synchronized (thread) {
				thread.start();
				try {
					thread.wait();
				} catch (Throwable e) {
					e.printStackTrace();
				}
			}

			for (int i = 1; i <= 4; i++) {
				menu.load(i);
			}

			wasStarted = true;*/
		}
	}

	protected void doStart() {
		if(destroyRequested.get()||isFinishing()||isDestroyed())return;
		alive = true;
		m_cZ = false;

		Thread.currentThread().setName("main_thread");

		if (thread == null) {
			thread = new Thread(this);
			thread.setName("game_thread");
			thread.start();
		}

		wasStarted = true;
	}

	// protected boolean viewDone = false;

	@Override
	public void run() {
		if(!alive)return;
		Helpers.logDebug("!!! run()");
		if (!inited) {
			Helpers.logDebug("run(): initing");
			try {
				// Game view
				/* gameView = new GameView(shared);
				gameView.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, 1));
				frame.addView(gameView, 0); */

				/* gameView._doIV(1);
				thread = null;
				m_caseZ = false;
				m_nullI = 2;
				m_forJ = 0L;
				seconds = 0L;
				m_byteJ = 0L;
				inited = false;
				m_ifZ = false; */

				long imageDelay = Global.DEBUG ? IMAGES_DELAY_DEBUG : IMAGES_DELAY; // delay of first image
				Thread.yield();

				/*gameView.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
					@Override
					public boolean onPreDraw() {
						gameView.getViewTreeObserver().removeOnPreDrawListener(this);
						viewDone = true;
						logDebug("gameView is ready");
						//doStart();
						return true;
					}
				});

				logDebug("before while..");
				while (!viewDone) {
					// Thread.sleep(1);
				}
				logDebug("after while..");*/

				// do we really need this?!
				/*while (gameView == null || gameView.getParent() == null) {
					try {
						Thread.sleep(100);
					} catch (Exception x) {}
				}*/

				levelsManager = new LevelsManager(this);
				if(!alive||shared!=this)return;
				// Finish an interrupted confirmed reset before creating any live loader or menu.
				if(Settings.isFullResetPending()){
					try{
						levelsManager.completeFullReset();
						levelsManager.reload();
						// The game worker may wait for UI; the UI never waits for this worker.
						java.util.concurrent.CountDownLatch applied=new java.util.concurrent.CountDownLatch(1);
						java.util.concurrent.atomic.AtomicBoolean presentationReady=new java.util.concurrent.atomic.AtomicBoolean();
						runOnUiThread(()->{
							try{
								if(alive&&!isFinishing()&&!isDestroyed()){
									applyLivePresentation(true);
									presentationReady.set(true);
								}
							}catch(RuntimeException failure){logDebug("Reset presentation failed: "+failure);}
							finally{applied.countDown();}
						});
						if(!applied.await(5,java.util.concurrent.TimeUnit.SECONDS)||!alive||!presentationReady.get())
							throw new IOException("Reset presentation unavailable");
					}catch(Exception failure){
						logDebug("Interrupted reset recovery failed: "+failure);
						fullResetting=true;
						runOnUiThread(()->{
							if(!alive||isFinishing()||isDestroyed())return;
							new AlertDialog.Builder(this).setMessage(R.string.reset_startup_failed).setCancelable(false)
								.setPositiveButton(R.string.exit,(dialog,which)->{exiting=true;destroyApp(false);}).show();
						});
						return;
					}
				}
				try {
					levelLoader = new Loader(levelsManager.getCurrentLevelsFile(),getApplicationContext().getAssets()::open);
				} catch (IOException e) {
					e.printStackTrace();
					// logDebug("Reset level id now");
					levelsManager.resetId();
					levelsManager.reload();

					levelLoader = new Loader(levelsManager.getCurrentLevelsFile(),getApplicationContext().getAssets()::open);
				}

				if(!alive||shared!=this)return;
				physEngine = new Physics(levelLoader);
				gameView.setPhysicsEngine(physEngine);

				// logDebug(levelsManager.getLevelsStat());
				sendStats();

				/* synchronized (Thread.currentThread()) {
					Thread.currentThread().notify();
				} */
				if(!alive||shared!=this)return;
				menu = new org.happysanta.gd.Menu.Menu(this);
				// menu = null;
				// menu.hideKeyboard();
				for (int i = 1; i <= 4; i++) {
					if(!alive||shared!=this)return;
					menu.load(i);
				}

				// menu = new Menu();
				// menu.hideKeyboard();

				/*menu.load(1);
				menu.load(2);
				menu.load(3);

				Runnable createMenuRunnable = new Runnable() {
					@Override
					public void run() {
						menu.load(4);
						synchronized (this) {
							notify();
						}
					}
				};

				synchronized (createMenuRunnable) {
					// logDebug("before runOnUiThread()");
					runOnUiThread(createMenuRunnable);
					try {
						// logDebug("before wait()");
						createMenuRunnable.wait();
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}*/

				portedTextView.setVisibility(View.VISIBLE);

				gameView.setMenu(menu);
				gameView._doIIV(-50, 150);
				setMode(1);

				// Show first image
				Helpers.logDebug("show first image");
				long l2;
				for (; alive&&imageDelay > 0L; imageDelay -= l2)
					l2 = _avJ();

				// Show second image
				if(!alive||shared!=this)return;
				portedTextView.setVisibility(View.GONE);
				Helpers.logDebug("show second image");
				imageDelay = Global.DEBUG ? IMAGES_DELAY_DEBUG : IMAGES_DELAY;
				gameView._doIV(2);
				long l3;
				for (long l4 = imageDelay; alive&&l4 > 0L; l4 -= l3)
					l3 = _avJ();

				while (alive&&m_longI < 10)
					_avJ();
				if(!alive||shared!=this)return;

				gameView._doIV(0);
				Helpers.logDebug("images DONE");
				inited = true;

			} catch (Exception _ex) {
				_ex.printStackTrace();
				// Log.w("GDTR", _ex);
				throw new RuntimeException(_ex);
			}
		}

		// logDebug("inited, continue");
		if(!alive||shared!=this)return;

		restart(false);
		// logDebug("showMenu() now");

		/*if (menu != null) */
		menu.showMenu(0);
		if (/*menu != null && */menu.canStartTrack())
			restart(true);
		final long PHYSICS_CYCLE_NANOS = 30_000_000L;
		final long PHYSICS_STEP_NANOS = PHYSICS_CYCLE_NANOS / m_nullI;
		long lastPhysicsNanos = System.nanoTime();
		long physicsAccumulatorNanos = 0L;
		SpeedrunSession transitioning=null;
		Loader transitionLoader=null;
		long transitionRevision=0L,transitionBegin=0L;
		int transitionIndex=-1;

		// try {
		Helpers.logDebug("start main loop");
		while (alive) {
			if(finishTransition.active()){
				FinishTransition.Action action=finishTransition.poll(System.nanoTime(),menuShown||m_cZ);
				if(action==FinishTransition.Action.ANIMATE){
					for(int j=0;j<m_nullI&&alive&&!menuShown;j++){
						if(physEngine._dovI()==5){
							action=finishTransition.poll(System.nanoTime(),true);break;
						}
					}
					physEngine._charvV();
					gameView.postInvalidateOnAnimation();
				}
				if(action==FinishTransition.Action.RESULT&&alive){
					menu.setLastTrackTime(finishTransition.resultCs());
					menu.showMenu(trainingMode ? 3 : 2);
					if(menu.canStartTrack())restart(true);else processTrainingRequest();
				}
				// Time spent presenting results must never be fed back into the integrator.
				lastPhysicsNanos=System.nanoTime();physicsAccumulatorNanos=0;
				if(action==FinishTransition.Action.WAIT)java.util.concurrent.locks.LockSupport.parkNanos(1_000_000L);
				continue;
			}
			if (physEngine._bytevI() != menu._jvI()) {
				int j = gameView._intII(menu._jvI());
				physEngine._doIV(j);
				menu._intIV(j);
			}

			if (menuShown) {
				menu.showMenu(1);
				if (menu.canStartTrack())
					restart(true);
				else processTrainingRequest();
				lastPhysicsNanos=System.nanoTime();physicsAccumulatorNanos=0;
			}

			if(transitioning!=null){
				// A pause menu may have restarted or abandoned the old session.
				if(speedrun!=transitioning){
					transitioning=null;transitionLoader=null;
				}else{
					if(!menuShown&&!m_cZ&&alive){
						try{
							if(levelLoader!=transitionLoader)throw new IllegalStateException("Speedrun loader changed");
							Loader.Selection next=speedrunPrefetch.poll(transitionLoader,transitioning,
								transitionIndex,transitionRevision);
							if(next!=null){
								if(alive&&speedrun==transitioning&&levelLoader==transitionLoader){
									if(transitioning.pendingTrackIndex()!=transitionIndex||!transitionLoader.commitSelection(next))
										throw new IllegalStateException("Stale speedrun track");
									restart(true);
									if(!transitioning.markTrackReady(transitionIndex))
										throw new IllegalStateException("Stale speedrun route index");
								}
								reportSpeedrunTransition(transitionBegin);
								transitioning=null;transitionLoader=null;
							}
						}catch(Exception e){
							if(alive&&speedrun==transitioning){
								transitioning.abort(speedrunNow());
								logDebug("Speedrun track load failed: "+e);
								showSpeedrunResult(transitioning);
							}
								transitioning=null;transitionLoader=null;
						}
					}
					// Never integrate the completed track again or catch up during loading.
					lastPhysicsNanos=System.nanoTime();physicsAccumulatorNanos=0L;
					if(transitioning!=null)java.util.concurrent.locks.LockSupport.parkNanos(2_000_000L);
					continue;
				}
			}

			long nowPhysicsNanos = System.nanoTime();
			long elapsedNanos = nowPhysicsNanos - lastPhysicsNanos;
			lastPhysicsNanos = nowPhysicsNanos;
			if (elapsedNanos < 0L)
				elapsedNanos = 0L;
			else if (elapsedNanos > PHYSICS_CYCLE_NANOS)
				elapsedNanos = PHYSICS_CYCLE_NANOS;
			int simulationSpeed=org.happysanta.gd.Game.ArcadeRules.multiplier(arcadeRules,attemptSimulationMultiplier);
			physicsAccumulatorNanos += elapsedNanos * simulationSpeed;

			int physicsSteps = 0;
			while (physicsAccumulatorNanos >= PHYSICS_STEP_NANOS && physicsSteps < m_nullI * simulationSpeed && alive && !menuShown && !m_cZ) {
				physicsAccumulatorNanos -= PHYSICS_STEP_NANOS;
				physicsSteps++;

				if (m_forJ == 0L)
					m_forJ = System.currentTimeMillis();
				SpeedrunSession stepSession=speedrun;
				if(stepSession!=null&&!stepSession.beginPhysicsStep()){
					physicsAccumulatorNanos=0L;break;
				}
				long stepBegin=System.nanoTime();
				int k = physEngine._dovI();
				long stepEnd=System.nanoTime();
				if(physicsProbe.shouldReport(stepEnd,stepEnd-stepBegin))
					android.util.Log.w("GDPerf","physics step ms="+((stepEnd-stepBegin)/1_000_000L));
				long stepTime=speedrunNow();
				long crossing=stepTime;
				boolean countCrash=stepSession!=null&&!speedrunCrashCounted&&(k==5||k==3&&m_byteJ==0L);
				SpeedrunSession.StepOutcome stepOutcome=stepSession==null?SpeedrunSession.StepOutcome.NONE:
					stepSession.completePhysicsStep(k,countCrash,crossing);
				if(countCrash)speedrunCrashCounted=true;
				if(stepSession!=speedrun){physicsAccumulatorNanos=0L;break;}

				if (k != 4 && raceClock.startIfIdle(stepTime)) {
					if (!trainingMode && !isSpeedrunMode()) replayRecorder.start();
					startStatisticsAttempt();
				}

				if (k == 0 || k == 1 || k == 2) sampleStatistics(PHYSICS_STEP_NANOS);
				if(k==0)sampleArcadeRecovery();
				if((k==3||k==5)&&recoverArcade()){
					physicsAccumulatorNanos=0L;break;
				}

				if(k==1||k==2||k==5)raceClock.freeze(stepTime);
				if (raceClock.isStarted() && replayRecorder.isRecording())
					replayRecorder.record(physEngine, getRaceElapsedMillis());

				if (k == 3 && m_byteJ == 0L) {
					boolean failed=stepOutcome==SpeedrunSession.StepOutcome.TERMINAL_CRASH;
					endStatisticsAttempt(PlayerStatistics.Outcome.CRASH);
					if(failed){
						raceClock.freeze(stepTime);showSpeedrunResult(stepSession);
						physicsAccumulatorNanos=0;lastPhysicsNanos=System.nanoTime();break;
					}
					m_byteJ = android.os.SystemClock.elapsedRealtime() + 3000L;
					gameView.showInfoMessage(getString(R.string.crashed), 3000);
				}
				if (stepOutcome!=SpeedrunSession.StepOutcome.CROSSING && m_byteJ != 0L && m_byteJ <= android.os.SystemClock.elapsedRealtime()) {
					restartAfterCrash();
					physicsAccumulatorNanos = 0L;
					lastPhysicsNanos=System.nanoTime();
					break;
				}
				if (k == 5) {
					boolean failed=stepOutcome==SpeedrunSession.StepOutcome.TERMINAL_CRASH;
					endStatisticsAttempt(PlayerStatistics.Outcome.CRASH);
					if(failed){
						showSpeedrunResult(stepSession);physicsAccumulatorNanos=0;
						lastPhysicsNanos=System.nanoTime();break;
					}
					// Fatal collision: retry immediately, rather than sleeping on the game thread.
					restartAfterCrash();
					gameView.showInfoMessage(getString(R.string.crashed), 1000);
					physicsAccumulatorNanos = 0L;
					lastPhysicsNanos=System.nanoTime();
					break;
				} else if (k == 4) {
					endStatisticsAttempt(PlayerStatistics.Outcome.ABANDONED);
					m_forJ = 0;
					raceClock.reset(menuShown);
					replayRecorder.cancel();
				} else if (k == 1 || k == 2) {
					// The crossing clock is already frozen before the last replay frame.
					long completedTimeCs = Math.max(0,getRaceElapsedMillis()) / 10L;
					endStatisticsAttempt(PlayerStatistics.Outcome.FINISH);
					SpeedrunSession session = stepSession;
					if (session != null) {
						if (stepOutcome!=SpeedrunSession.StepOutcome.CROSSING) {
							session.abort(speedrunNow());
						} else if (!session.isFinished()) {
							try {
								transitionBegin=System.nanoTime();
								transitionLoader=levelLoader;
								transitionIndex=session.pendingTrackIndex();
								transitionRevision=speedrunPrefetch.beginTransition(transitionLoader,session,transitionIndex);
								transitioning=session;
								gameView.postInvalidateOnAnimation();
								physicsAccumulatorNanos=0L;lastPhysicsNanos=System.nanoTime();break;
							} catch (Exception e) {
								if(!alive||speedrun!=session){physicsAccumulatorNanos=0L;lastPhysicsNanos=System.nanoTime();break;}
								session.abort(speedrunNow());
								logDebug("Speedrun track load failed: " + e);
							}
						}
						showSpeedrunResult(session);
						physicsAccumulatorNanos = 0L;
						lastPhysicsNanos=System.nanoTime();
						break;
					}
					finishTransition.begin(System.nanoTime(),completedTimeCs);
					gameView.showInfoMessage(getString(physEngine.m_NZ?R.string.finished1:R.string.wheelie),1000);
					physicsAccumulatorNanos=0L;
					break;
				}

				m_ifZ = k != 4;
			}

			if (!alive) {
				Helpers.logDebug("!alive (3)");
				break;
			}

			physEngine._charvV();
		}

		// } catch (Exception e) {
		//	e.printStackTrace();
		//}

		endStatisticsAttempt(PlayerStatistics.Outcome.ABANDONED);
		leaveSpeedrun();
		Helpers.logDebug("game thread finished, destroyApp(false) next");

		// finish();
		destroyApp(false);
		// return;
	}

	@Override
	protected void onResume() {
		Helpers.logDebug("@@@ [GDActivity \"+hashCode()+\"] onResume()");
		super.onResume();
		tiltForeground=true;
		hardwareInputManager = (android.hardware.input.InputManager) getSystemService(Context.INPUT_SERVICE);
		if (hardwareInputManager != null) hardwareInputManager.registerInputDeviceListener(hardwareDevices, new android.os.Handler(getMainLooper()));
		refreshConnectedControllers();
		Helpers.logDebug("[GDActivity \"+hashCode()+\"] onResume(), inited = " + inited);
		if (wasPaused && wasStarted) {
			// logDebug("onResume(): wasPaused && wasResumed");
			// start();
			m_cZ = false;
			if(menu!=null)menu.wakeLoop();
			wasPaused = false;

			// Menu.HelmetRotation.start();
		}
		syncTilt();
	}

	@Override
	public boolean dispatchKeyEvent(KeyEvent event) {
		if (inited && keyboardController != null && gameView != null && hasWindowFocus()) {
			int code=event.getKeyCode(),source=event.getSource();
			boolean pad=KeyEvent.isGamepadButton(code)||(source&android.view.InputDevice.SOURCE_GAMEPAD)==android.view.InputDevice.SOURCE_GAMEPAD||
					(source&android.view.InputDevice.SOURCE_JOYSTICK)==android.view.InputDevice.SOURCE_JOYSTICK;
			android.view.InputDevice input=event.getDevice();
			if(input!=null&&(input.getSources()&android.view.InputDevice.SOURCE_GAMEPAD)==android.view.InputDevice.SOURCE_GAMEPAD)
				pad|=code==KeyEvent.KEYCODE_DPAD_UP||code==KeyEvent.KEYCODE_DPAD_DOWN||code==KeyEvent.KEYCODE_DPAD_LEFT||code==KeyEvent.KEYCODE_DPAD_RIGHT||code==KeyEvent.KEYCODE_DPAD_CENTER;
			if(pad&&(event.getAction()==KeyEvent.ACTION_DOWN||event.getAction()==KeyEvent.ACTION_UP)){
				boolean down=event.getAction()==KeyEvent.ACTION_DOWN&&!event.isCanceled();
				if(code==KeyEvent.KEYCODE_BUTTON_START||code==KeyEvent.KEYCODE_BUTTON_SELECT||
						(menuShown&&code==KeyEvent.KEYCODE_BUTTON_B)){
					if(down&&event.getRepeatCount()==0)handleBackPressed();
					if(!down)keyboardController.gamepadKey(event.getDeviceId(),code,-1,false);
					return true;
				}
				int padKey=HardwareKeyMap.gamepadKey(code,menuShown);
				if(padKey>=0||KeyEvent.isGamepadButton(code)){
					if(!down||event.getRepeatCount()==0)keyboardController.gamepadKey(event.getDeviceId(),code,padKey,down);
					return true;
				}
			}
			int key = HardwareKeyMap.logicalKey(event.getKeyCode());
			if (key >= 0 && (event.getAction() == KeyEvent.ACTION_DOWN || event.getAction() == KeyEvent.ACTION_UP)) {
				if (event.getAction() == KeyEvent.ACTION_UP || event.isCanceled())
					keyboardController.hardwareKey(event.getDeviceId(), event.getKeyCode(), key, false);
				else if (event.getRepeatCount() == 0)
					keyboardController.hardwareKey(event.getDeviceId(), event.getKeyCode(), key, true);
				return true;
			}
			if (event.getKeyCode() == KeyEvent.KEYCODE_BUTTON_START && !menuShown
					&& event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
				gameView.showMenu();
				return true;
			}
		}
		return super.dispatchKeyEvent(event);
	}

	private static float axis(android.view.MotionEvent e,int axis){
		android.view.InputDevice d=e.getDevice();
		return d!=null&&d.getMotionRange(axis,e.getSource())!=null?e.getAxisValue(axis):0;
	}
	private static float flat(android.view.MotionEvent e,int axis){
		android.view.InputDevice d=e.getDevice();
		android.view.InputDevice.MotionRange range=d==null?null:d.getMotionRange(axis,e.getSource());
		return range==null?0:range.getFlat();
	}
	private static float trigger(android.view.MotionEvent e,int axis){
		android.view.InputDevice d=e.getDevice();
		android.view.InputDevice.MotionRange range=d==null?null:d.getMotionRange(axis,e.getSource());
		return range==null?0:GamepadAxes.trigger(e.getAxisValue(axis),range.getMin(),range.getMax());
	}
	@Override
	public boolean dispatchGenericMotionEvent(android.view.MotionEvent event){
		if(event.getActionMasked()==android.view.MotionEvent.ACTION_MOVE&&
				(event.getSource()&android.view.InputDevice.SOURCE_JOYSTICK)==android.view.InputDevice.SOURCE_JOYSTICK&&
				keyboardController!=null&&inited&&!m_cZ&&hasWindowFocus()){
			int device=event.getDeviceId();
			// Some controllers expose right stick as Z/RZ, others as RX/RY.
			android.view.InputDevice d=event.getDevice();
			if(d==null)return super.dispatchGenericMotionEvent(event);
			int rx=d.getMotionRange(android.view.MotionEvent.AXIS_RX,event.getSource())!=null?
					android.view.MotionEvent.AXIS_RX:android.view.MotionEvent.AXIS_Z;
			keyboardController.gamepadMotion(device,
				axis(event,android.view.MotionEvent.AXIS_X),axis(event,android.view.MotionEvent.AXIS_Y),
				flat(event,android.view.MotionEvent.AXIS_X),flat(event,android.view.MotionEvent.AXIS_Y),
				axis(event,rx),flat(event,rx),
				axis(event,android.view.MotionEvent.AXIS_HAT_X),axis(event,android.view.MotionEvent.AXIS_HAT_Y),
				Math.max(trigger(event,android.view.MotionEvent.AXIS_LTRIGGER),trigger(event,android.view.MotionEvent.AXIS_BRAKE)),
				Math.max(trigger(event,android.view.MotionEvent.AXIS_RTRIGGER),trigger(event,android.view.MotionEvent.AXIS_GAS)));
			return true;
		}
		return super.dispatchGenericMotionEvent(event);
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (!hasFocus && keyboardController != null) keyboardController.releaseAll();
		syncTilt();
	}

	@Override
	protected void onPause() {
		tiltForeground=false;
		if(tiltInput!=null)tiltInput.stop();
		super.onPause();
		if (hardwareInputManager != null) {
			hardwareInputManager.unregisterInputDeviceListener(hardwareDevices);
			hardwareInputManager = null;
		}
		if (keyboardController != null) keyboardController.releaseAll();

		Helpers.logDebug("@@@ [GDActivity " + hashCode() + "] onPause()");

		wasPaused = true;
		m_cZ = true;
		if(menu!=null){menu.cancelTrackStart();menu.wakeLoop();}
		Helpers.logDebug("inited : " + inited);
		if (!menuShown && inited)
			gameToMenu();

		// menu.helmetRotationStop();
		// Menu.HelmetRotation.stop();
		// if (menu != null)
		// 	menu.saveAll();
		// levelsManager.updateLevelSettings();
	}

	@Override
	protected void onDestroy() {
		tiltForeground=false;
		if(tiltInput!=null)tiltInput.stop();
		super.onDestroy();
		Helpers.logDebug("@@@ [GDActivity " + hashCode() + "] onDestroy()");
		destroyApp(false);
	}

	@Override
	protected void onStop() {
		super.onStop();
		Helpers.logDebug("@@@ [GDActivity " + hashCode() + "] onStop()");
	}

	@Override
	protected void onStart() {
		super.onStart();
		Helpers.logDebug("@@@ [GDActivity " + hashCode() + "] onStart()");
	}

	@Override
	protected void onRestart() {
		super.onRestart();
		Helpers.logDebug("@@@ [GDActivity " + hashCode() + "] onRestart()");
	}

	private void handleBackPressed() {
		if (gameView != null && menu != null && inited) {
			if (menuShown)
				menu.back();
			else
				gameView.showMenu();
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onBackPressed() {
		handleBackPressed();
	}

	@Override
	public boolean onCreateOptionsMenu(android.view.Menu menu) {
		menu.clear();
		int id = 1;
		for (Command cmd : commands) {
			MenuItem item = menu.add(0, id, 0, cmd.title);
			id++;
		}
		return true;
	}

	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		gameView.commandAction(commands.get(item.getItemId() - 1));
		return true;
	}

	public void setMode(int j) {
		physEngine._byteIV(j);
	}

	public boolean isMenuShown() {
		return menuShown;
	}

	// @UiThread
	public void setMenu(final LinearLayout layout) {
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if(!canPublishUi()||menu==null||menu.getCurrentMenu()==null||menu.getCurrentMenu().getLayout()!=layout)return;
				if(layout.getParent()==scrollView)return;
				scrollView.removeAllViews();
				if (layout.getParent() != null) {
					((ViewManager) layout.getParent()).removeView(layout);
				}
				scrollView.addView(layout);
			}
		});
	}

	private void reportSpeedrunTransition(long begin){
		long end=System.nanoTime();
		if(speedrunLoadProbe.shouldReport(end,end-begin))
			android.util.Log.w("GDPerf","speedrun next transition ms="+((end-begin)/1_000_000L));
	}

	/** Only called by the menu publication path while its worker is quiescent.
	 * Reuse the Activity, render view, game thread and persistent stores. */
	public void installLivePack(Loader candidate,int league){
		abandonStatisticsAttempt();
		finishTransition.cancel();
		leaveSpeedrun();
		setTrainingMode(false);
		ghostGeneration.incrementAndGet();libraryGeneration.incrementAndGet();
		ReplayStore.cancelReads(ghostReadOwner);ReplayStore.cancelReads(libraryReadOwner);
		gameView.setGhosts(null);
		int sprites=physEngine._bytevI();
		Physics next=new Physics(candidate);
		levelLoader=candidate;
		physEngine=next;
		gameView.setPhysicsEngine(next);
		setMode(1);
		physEngine.setLeague(league);
		physEngine._doIV(sprites);
		restart(false);
		physEngine._charvV();
	}

	public void restart(boolean flag) {
		// logDebug("[GDActivity] restart()");
		if (!alive) {
			return;
		}

		endStatisticsAttempt(PlayerStatistics.Outcome.ABANDONED);
		finishTransition.cancel();
		trainingCheckpoint = null;
		trainingRequest = 0;
		clearArcadeSnapshots();
		arcadeRecoveries=0;
		speedrunCrashCounted = false;
		replayRecorder.cancel();
		SpeedrunSession currentRun=speedrun;
		attemptSimulationMultiplier=currentRun==null?Settings.simulationMultiplier():currentRun.simulationMultiplier;
		loadBestReplay();

		physEngine._doZV(true);
		// logDebug("[GDActivity] restart(): 1");
		m_forJ = 0;
		// seconds = 0;
		raceClock.reset(menuShown);
		m_byteJ = 0;
		if (flag)
			gameView.showInfoMessage(editorTest ? getString(R.string.editor_test) : isArcadeMode() ? levelLoader.levels.levelName : levelLoader.getLevelName(levelLoader.m_nullI, levelLoader.m_fI), 3000);
		// logDebug("[GDActivity] restart(): 2");
		gameView._casevV();
		// logDebug("[GDActivity] restart(): 3");
		speedrunPrefetch.schedule(levelLoader,speedrun);
	}

    private ReplayIdentity currentReplayIdentity() {
        if(levelLoader==null||levelsManager==null)return null;
        long packId=levelsManager.getCurrentId();
        synchronized(levelLoader){
            return preparedReplayIdentity(levelLoader.levels,packId,levelLoader.m_nullI,levelLoader.m_fI,physEngine.getLeague());
        }
    }

    private ReplayIdentity preparedReplayIdentity(org.happysanta.gd.Levels.Level track,long packId,int group,int index,int league){
        if(track==null)return null;
        try{
            byte[] geometry=track.getReplayGeometry();
            if(geometry==null)return null;
            return new ReplayIdentity(packId,group,index,league,geometry,ReplayIdentity.rulesForMultiplier(attemptSimulationMultiplier));
        }catch(RuntimeException e){
            logDebug("Replay identity unavailable: "+e);
            return null;
        }
    }

    private void loadBestReplay() {
        final long generation=ghostGeneration.incrementAndGet();
        ReplayStore.cancelReads(ghostReadOwner);
        final GameView view=gameView;
        if(view==null)return;
        view.setGhosts(null);
        final int mode=Settings.getGhostMode();
        if(trainingMode||isSpeedrunMode()||mode==0)return;
        final org.happysanta.gd.Levels.Level ghostTrack=levelLoader.levels;
        ReplayIdentity identity=currentReplayIdentity();
        if(identity==null||levelLoader.levels!=ghostTrack)return;
        boolean queued=ReplayStore.loadGhostsAsync(identity,mode,
                ghostReadOwner,ghosts->runOnUiThread(()->{
                    if(alive&&!isFinishing()&&!isDestroyed()&&generation==ghostGeneration.get()
                            &&gameView==view&&levelLoader.levels==ghostTrack&&!trainingMode&&!isSpeedrunMode()&&Settings.getGhostMode()==mode)
                        view.setGhosts(ghosts,ghostTrack);
                }));
        if(!queued)logDebug("Replay load skipped: I/O queue full");
    }

    private void storeAttemptReplay(PlayerStatistics.Outcome outcome, long elapsed) {
        ReplayIdentity identity = activeReplayIdentity;
        activeReplayIdentity = null;
        if (identity == null || elapsed < 10 || trainingMode || isSpeedrunMode()) {
            replayRecorder.cancel();
            return;
        }
        Replay replay = replayRecorder.finish(identity.packId, identity.group, identity.track, elapsed / 10);
        if (replay == null) return;
        try {
            if(!ReplayStore.enqueueAttempt(identity, replay, outcome == PlayerStatistics.Outcome.FINISH
                    ? ReplayCodec.Outcome.FINISH : outcome == PlayerStatistics.Outcome.CRASH
                    ? ReplayCodec.Outcome.CRASH : ReplayCodec.Outcome.ABANDONED))
                logDebug("Replay save skipped: bounded I/O queue full");
        } catch (Exception e) { logDebug("Replay save failed: " + e); }
    }

	public long getRaceElapsedMillis() {
		return raceClock.elapsed(speedrunNow());
	}

	/** Publication guard for callbacks owned by this Activity. */
	public boolean ownsLiveUi(){return shared==this&&alive&&!destroyRequested.get()&&!isFinishing()&&!isDestroyed();}
	/** Also permits initial UI construction before the game worker starts. */
	public boolean canPublishUi(){return shared==this&&!destroyRequested.get()&&!isFinishing()&&!isDestroyed();}

	public void destroyApp(final boolean restart) {
		if(!destroyRequested.compareAndSet(false,true))return;
		wasDestroyed = true;
		alive = false;
		speedrunPrefetch.close();
		if(menu!=null)menu.wakeLoop();
		ghostGeneration.incrementAndGet();libraryGeneration.incrementAndGet();
		ReplayStore.cancelReads(ghostReadOwner);
		ReplayStore.cancelReads(libraryReadOwner);

		runOnUiThread(()->{
			if(tiltInput!=null)tiltInput.stop();
			if(keyboardController!=null)keyboardController.releaseAll();
			final boolean saveProgress=inited&&!fullResetting;
			inited=false;
			m_caseZ=true;
			menuShown=false;
			if(menu!=null)menu.stopWorkers();
			final Thread gameThread=thread;
			// Never wait for the game thread or the database on Android's main thread.
			new Thread(()->{
				awaitGameThread(gameThread);
				destroyResources(saveProgress);
				runOnUiThread(()->{
					if(menu!=null)menu.destroy();
					if(exiting||restart)finish();
					if(restart&&shared==this)doRestartApp();
				});
			},"GDShutdown").start();
		});
	}

	private static void awaitGameThread(Thread gameThread){
		if(gameThread==null||gameThread==Thread.currentThread())return;
		boolean interrupted=false;
		while(gameThread.isAlive()){
			try{gameThread.join();}
			catch(InterruptedException e){interrupted=true;}
		}
		if(interrupted)Thread.currentThread().interrupt();
	}

	/** After the game worker stops, use this Activity's own objects, not static Helpers. */
	private void destroyResources(boolean saveProgress) {
		final org.happysanta.gd.Menu.Menu oldMenu=menu;
		final LevelsManager manager=levelsManager;
		try{
			if(oldMenu!=null){
				oldMenu.stopWorkers();
				oldMenu.awaitReadShutdown();
				// A recreated Activity owns new progress; do not overwrite it with old selectors.
				if(saveProgress&&shared==this&&!fullResetting)oldMenu.saveShutdownProgress(this,manager);
			}
		}catch(RuntimeException e){logDebug("Shutdown progress failed");}
		finally{
			try{if(manager!=null)manager.closeDataSource();}
			catch(RuntimeException e){logDebug("Shutdown database close failed");}
			try{if(gameView!=null)gameView.destroy();}
			catch(RuntimeException e){logDebug("Shutdown view cleanup failed");}
		}
	}

	/** Refresh only presentation on the UI thread, never the Activity or game resources. */
	public void applyLivePresentation(boolean languageChanged){
		if(languageChanged)LanguageManager.applyTo(this,Settings.getLanguage());
		palette=GamePalette.of(Settings.getVisualPreset());
		setTheme(palette.dark()?R.style.AppThemeDark:R.style.AppTheme);
		frame.setBackgroundColor(palette.background);
		menuTitleTextView.setTextColor(palette.text);
		portedTextView.setText(Html.fromHtml(getString(R.string.ported_text)));
		portedTextView.setTextColor(palette.text);
		if(palette.dark())menuBtn.setColorFilter(palette.text);
		else menuBtn.clearColorFilter();
		if(Build.VERSION.SDK_INT>=21){
			int bar=palette.dark()?palette.background:0xff000000;
			getWindow().setStatusBarColor(bar);
			getWindow().setNavigationBarColor(bar);
		}
		for(int i=0;i<keyboardLayout.getChildCount();i++){
			LinearLayout row=(LinearLayout)keyboardLayout.getChildAt(i);
			for(int j=0;j<row.getChildCount();j++){
				LinearLayout btn=(LinearLayout)row.getChildAt(j);
				((TextView)btn.getChildAt(0)).setTextColor(palette.text);
				if(palette.dark())btn.setBackground(ThemeViews.key(palette));
				else btn.setBackgroundResource(getResources().getIdentifier(BUTTON_RESOURCES[i*3+j],"drawable",getPackageName()));
			}
		}
		applyGameOrientation();
		refreshInputPresentation();
		gameView.refreshPresentationPalette();
	}

	/** Apply customization only during gameplay; preserve menu keyboard geometry. */
	private void applyTouchLayout() {
		if(!touchLayoutReady)return;
		TouchLayoutProfile p = menuShown ? TouchLayoutProfile.CLASSIC : Settings.getTouchLayout();
		int availableWidth=Math.max(0,frame.getWidth()-safeLeft-safeRight);
		int availableHeight=Math.max(0,frame.getHeight()-safeTop-safeBottom);
		int padding=Helpers.getDp(KeyboardController.PADDING);
		int rowHeight=DisplayLayout.rowHeight(Helpers.getDp(p.rowHeight(buttonHeight)),availableHeight,padding);
		int lift=Math.min(Helpers.getDp(p.lift),Math.max(0,Math.round(availableHeight*.45f)-rowHeight*3-padding));
		keyboardReservePx=DisplayLayout.keyboardReserve(availableHeight,rowHeight,padding,lift);
		keyboardController.releaseAll();
		keyboardLayout.setAlpha(p.alpha());
		FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) keyboardLayout.getLayoutParams();
		lp.width = p.width == 100 || availableWidth == 0 ? ViewGroup.LayoutParams.MATCH_PARENT : p.layoutWidth(availableWidth);
		lp.bottomMargin = lift;
		lp.gravity = Gravity.BOTTOM | (p.alignment == TouchLayoutProfile.LEFT ? Gravity.LEFT : p.alignment == TouchLayoutProfile.RIGHT ? Gravity.RIGHT : Gravity.CENTER_HORIZONTAL);
		keyboardLayout.setLayoutParams(lp);
		for (int i = 0; i < keyboardLayout.getChildCount(); i++) {
			LinearLayout row = (LinearLayout) keyboardLayout.getChildAt(i);
			row.setBackgroundColor(p.spacing == 0 && p.visibleMask == TouchLayoutProfile.ALL_VISIBLE ? (palette.dark() ? palette.surface : 0xc6ffffff) : 0x00000000);
			for (int j = 0; j < row.getChildCount(); j++) {
				View button = row.getChildAt(j);
				LinearLayout.LayoutParams bp = (LinearLayout.LayoutParams) button.getLayoutParams();
				int spacingPx = Helpers.getDp(p.spacing);
				int before = spacingPx / 2, after = spacingPx - before;
				bp.height = Math.max(1, rowHeight - spacingPx);
				bp.setMargins(before, before, after, after);
				button.setVisibility(p.visible(i * 3 + j) ? View.VISIBLE : View.INVISIBLE);
				button.setLayoutParams(bp);
			}
		}
	}

	/** Camera offset is zero for hidden controls, menus or an expanded scene. */
	public int getButtonsLayoutHeight(){
		float density=Global.DISABLE_SCALING?1:Global.density;
		return Math.round(cameraOffsetPx*2f/Math.max(0.01f,density));
	}
	public void setNameEntryKeyboard(boolean active){
		runOnUiThread(()->{if(nameEntryKeyboard==active)return;nameEntryKeyboard=active;refreshInputPresentation();});
	}
	private void updateKeyboardVisibility(){
		if(!touchLayoutReady)return;
		boolean hidden=Settings.isTouchKeyboardHidden();
		boolean expanded=Settings.isGameViewExpanded();
		boolean visible=inited&&DisplayLayout.keyboardVisible(hidden,menuShown,Settings.isKeyboardInMenuEnabled(),nameEntryKeyboard);
		keyboardLayout.setVisibility(visible?View.VISIBLE:View.GONE);
		cameraOffsetPx=DisplayLayout.cameraOffset(keyboardReservePx,visible,menuShown,expanded);
		LinearLayout.LayoutParams scroll=(LinearLayout.LayoutParams)scrollView.getLayoutParams();
		int margin=menuShown&&visible?keyboardReservePx:0;
		if(scroll.bottomMargin!=margin){scroll.setMargins(0,0,0,margin);scrollView.setLayoutParams(scroll);}
		int height=Math.max(0,frame.getHeight()-safeTop-safeBottom);
		int desired=DisplayLayout.gameHeight(height,keyboardReservePx,menuShown||!inited,hidden,expanded);
		FrameLayout.LayoutParams game=(FrameLayout.LayoutParams)gameView.getLayoutParams();
		int layoutHeight=desired>0&&desired!=height?desired:ViewGroup.LayoutParams.MATCH_PARENT;
		if(game.height!=layoutHeight||game.gravity!=Gravity.CENTER){
			game.height=layoutHeight;game.gravity=Gravity.CENTER;gameView.setLayoutParams(game);
		}
		gameView.postInvalidateOnAnimation();
	}
	// Initial construction intentionally hides the keypad before gameplay starts.
	public void hideKeyboardLayout(){
		runOnUiThread(()->{
			if(keyboardLayout==null)return;
			if(!touchLayoutReady){keyboardLayout.setVisibility(View.GONE);return;}
			refreshInputPresentation();
		});
	}
	public void showKeyboardLayout(){refreshInputPresentation();}

	public void openMrgFilePicker() {
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		intent.setType("*/*");
		intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
		startActivityForResult(intent, REQUEST_IMPORT_MRG);
	}

    private static final int REQUEST_REPLAY_IMPORT = 2002, REQUEST_REPLAY_EXPORT = 2003;
    private ReplayIdentity pendingReplayIdentity;
    private ReplayStore.Slot pendingReplaySlot;

    private boolean replayLibraryLive(org.happysanta.gd.Menu.Menu ownerMenu,
                                      org.happysanta.gd.Menu.MenuScreen screen, Loader loader,
                                      LevelsManager manager, long revision, long generation,
                                      long navigation, int group, int track, int league) {
        return ownsLiveUi() && isMenuShown() && menu == ownerMenu && ownerMenu.getCurrentMenu() == screen
                && levelLoader == loader && levelsManager == manager
                && loader.getSelectionRevision() == revision && libraryGeneration.get() == generation
                && ownerMenu.isReplayLibraryContext(screen,navigation,group,track,league);
    }

    public void showReplayLibrary(int group, int track, int league) {
        if (!ownsLiveUi() || !isMenuShown() || menu == null || levelLoader == null || levelsManager == null) return;
        final org.happysanta.gd.Menu.Menu ownerMenu = menu;
        final org.happysanta.gd.Menu.MenuScreen screen = ownerMenu.getCurrentMenu();
        final long navigation = ownerMenu.replayNavigationGeneration();
        if (!ownerMenu.isReplayLibraryContext(screen,navigation,group,track,league)) return;
        final Loader loader = levelLoader;
        final LevelsManager manager = levelsManager;
        final long revision = loader.getSelectionRevision(), packId = manager.getCurrentId();
        final long opening = libraryGeneration.incrementAndGet();
        ReplayStore.cancelReads(libraryReadOwner);
        boolean accepted = ownerMenu.submitReplayLibraryRead(navigation, () -> {
            if (!replayLibraryLive(ownerMenu,screen,loader,manager,revision,opening,navigation,group,track,league)) return;
            try {
                org.happysanta.gd.Levels.Level geometry = loader.readReplayTrack(group, track);
                ReplayIdentity identity = new ReplayIdentity(packId, group, track, league,
                        ReplayIdentity.hashGeometry(geometry.startX, geometry.startY, geometry.finishX, geometry.finishY,
                                geometry.m_gotoI, geometry.m_forI, geometry.points, geometry.pointsCount),ReplayIdentity.rulesForMultiplier(Settings.simulationMultiplier()));
                runOnUiThread(() -> {
                    if (!replayLibraryLive(ownerMenu,screen,loader,manager,revision,opening,navigation,group,track,league)
                            || manager.getCurrentId()!=packId) return;
                    showPreparedReplayLibrary(ownerMenu,screen,loader,manager,revision,opening,navigation,geometry,identity);
                });
            } catch (Exception e) {
                logDebug("Replay library preparation failed");
                runOnUiThread(() -> {
                    if (replayLibraryLive(ownerMenu,screen,loader,manager,revision,opening,navigation,group,track,league))
                        showReplayResult(false);
                });
            }
        });
        if (accepted) android.widget.Toast.makeText(this,R.string.please_wait,android.widget.Toast.LENGTH_SHORT).show();
        else if (replayLibraryLive(ownerMenu,screen,loader,manager,revision,opening,navigation,group,track,league))
            showReplayResult(false);
    }

    private void showPreparedReplayLibrary(org.happysanta.gd.Menu.Menu ownerMenu,
                                           org.happysanta.gd.Menu.MenuScreen screen, Loader loader,
                                           LevelsManager manager, long revision, long opening, long navigation,
                                           org.happysanta.gd.Levels.Level geometry, ReplayIdentity identity) {
        final int group=identity.group, track=identity.track, league=identity.league;
        if (!replayLibraryLive(ownerMenu,screen,loader,manager,revision,opening,navigation,group,track,league)) return;
        String[] options = {getString(R.string.ghost_best), getString(R.string.ghost_last),
                getString(R.string.ghost_imported), getString(R.string.replay_import)};
        new AlertDialog.Builder(this).setTitle(R.string.replay_library)
                .setItems(options, (d, index) -> {
                    if (!replayLibraryLive(ownerMenu,screen,loader,manager,revision,opening,navigation,group,track,league)) return;
                    if (index == 3) {
                        launchReplayPicker(identity, null);
                        return;
                    }
                    ReplayStore.Slot slot = ReplayStore.Slot.values()[index];
                    final long generation=libraryGeneration.incrementAndGet();
                    boolean queued=ReplayStore.loadAsync(identity,slot,libraryReadOwner,saved->runOnUiThread(()->{
                        if (!replayLibraryLive(ownerMenu,screen,loader,manager,revision,generation,navigation,group,track,league)
                                || manager.getCurrentId()!=identity.packId) return;
                        if(saved==null){
                            new AlertDialog.Builder(this).setMessage(R.string.replay_unavailable)
                                    .setPositiveButton(android.R.string.ok,null).show();
                            return;
                        }
                        String[] actions={getString(R.string.replay_view),getString(R.string.replay_export)};
                        new AlertDialog.Builder(this).setTitle(options[index]).setItems(actions,(dd,action)->{
                            if (!replayLibraryLive(ownerMenu,screen,loader,manager,revision,generation,navigation,group,track,league)
                                    || manager.getCurrentId()!=identity.packId) return;
                            if(action==0)ReplayViewerDialog.show(this,geometry,saved);
                            else launchReplayPicker(identity,slot);
                        }).setNegativeButton(R.string.back,null).show();
                    }));
                    if(!queued)showReplayResult(false);
                }).setNegativeButton(R.string.back, null).show();
    }

    private void launchReplayPicker(ReplayIdentity identity, ReplayStore.Slot slot) {
        if (!ownsLiveUi() || pendingReplayIdentity != null) return;
        pendingReplayIdentity = identity;
        pendingReplaySlot = slot;
        try {
            Intent intent = new Intent(slot == null ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(slot == null ? "*/*" : "application/octet-stream");
            if (slot != null) intent.putExtra(Intent.EXTRA_TITLE, "gravity-defied-" + identity.group + "-" + identity.track + ".rpl");
            startActivityForResult(intent, slot == null ? REQUEST_REPLAY_IMPORT : REQUEST_REPLAY_EXPORT);
        } catch (RuntimeException e) {
            pendingReplayIdentity = null;
            pendingReplaySlot = null;
            showReplayResult(false);
        }
    }

    private void showReplayResult(boolean success) {
        if (ownsLiveUi())
            new AlertDialog.Builder(this).setMessage(success ? R.string.replay_success : R.string.replay_failed)
                    .setPositiveButton(android.R.string.ok, null).show();
    }

    private void handleReplayPicker(int request, int resultCode, Intent data) {
        ReplayIdentity identity = pendingReplayIdentity;
        ReplayStore.Slot slot = pendingReplaySlot;
        pendingReplayIdentity = null;
        pendingReplaySlot = null;
        if (!ownsLiveUi() || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (identity == null || (request == REQUEST_REPLAY_EXPORT && slot == null)) {
            showReplayResult(false); return;
        }
        Uri uri = data.getData();
        new Thread(() -> {
            boolean ok = false;
            try {
                if (request == REQUEST_REPLAY_IMPORT) {
                    try (java.io.InputStream input = getContentResolver().openInputStream(uri)) {
                        if (input == null) throw new IOException("No input stream");
                        ReplayStore.importReplay(identity, input);
                    }
                } else {
                    try (java.io.OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                        if (output == null) throw new IOException("No output stream");
                        ReplayStore.exportReplay(identity, slot, output);
                    }
                }
                ok = true;
            } catch (Exception e) { logDebug("Replay transfer: " + e); }
            final boolean success = ok;
            runOnUiThread(() -> showReplayResult(success));
        }, "ReplayTransfer").start();
    }

	private static final int REQUEST_IMPORT_MRG = 2001, REQUEST_EXPORT_MRG = 2004;
	private long pendingMrgExport;
	private static final String STATE_MRG_EXPORT="pending_mrg_export", STATE_MRG_DRAFT="pending_mrg_draft";
	private String pendingMrgDraft;

	@Override
	protected void onSaveInstanceState(Bundle state){
		super.onSaveInstanceState(state);
		state.putLong(STATE_MRG_EXPORT,pendingMrgExport);
		state.putString(STATE_MRG_DRAFT,pendingMrgDraft);
	}

	public void openMrgExportPicker(long id,String name){
		runOnUiThread(()->{
			if(!ownsLiveUi()||pendingMrgExport!=0||id<=0)return;
			pendingMrgExport=id;launchMrgExportPicker(name);
		});
	}
	/** Copy on the UI owner only after export admission; worker sees a detached model. */
	public void openMrgDraftExportPicker(org.happysanta.gd.Levels.LevelPackEditor.Pack draft){
		runOnUiThread(()->{
			if(!ownsLiveUi()||pendingMrgExport!=0||draft==null)return;
			pendingMrgExport=-1;
			final org.happysanta.gd.Levels.LevelPackEditor.Snapshot snapshot;
			try{snapshot=org.happysanta.gd.Levels.LevelPackEditor.snapshot(draft);}
			catch(RuntimeException e){pendingMrgExport=0;showMrgExportResult(false);return;}
			ProgressDialog progress=ProgressDialog.show(this,getString(R.string.editor_export_draft),getString(R.string.editor_export_preparing),true,false);
			new Thread(()->{
				java.io.File staged=null;
				try{
					staged=org.happysanta.gd.Levels.MrgExportFiles.stage(getCacheDir(),
						out->org.happysanta.gd.Levels.LevelPackEditor.write(snapshot,out));
				}catch(Exception e){logDebug("Draft MRG export: "+e);}
				final java.io.File file=staged;
				runOnUiThread(()->{
					if(!ownsLiveUi()){
						if(file!=null)file.delete();return;
					}
					progress.dismiss();
					if(file==null){pendingMrgExport=0;showMrgExportResult(false);return;}
					pendingMrgDraft=file.getName();launchMrgExportPicker(snapshot.name);
				});
			},"PrepareMrgDraft").start();
		});
	}
	private void launchMrgExportPicker(String name){
		try{
			Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
			intent.addCategory(Intent.CATEGORY_OPENABLE);
			intent.setType("application/octet-stream");
			intent.putExtra(Intent.EXTRA_TITLE,org.happysanta.gd.Levels.MrgExportFiles.filename(name));
			startActivityForResult(intent,REQUEST_EXPORT_MRG);
		}catch(RuntimeException e){
			removeDraftSnapshot(pendingMrgDraft);pendingMrgDraft=null;pendingMrgExport=0;showMrgExportResult(false);
		}
	}
	private void removeDraftSnapshot(String token){
		if(token==null)return;
		try{org.happysanta.gd.Levels.MrgExportFiles.resolve(getCacheDir(),token).delete();}
		catch(IOException ignored){}
	}
	private void showMrgExportResult(boolean success){
		if(ownsLiveUi())new AlertDialog.Builder(this)
				.setMessage(success?R.string.mrg_export_success:R.string.mrg_export_failed)
				.setPositiveButton(android.R.string.ok,null).show();
	}
	private void handleMrgExport(int resultCode,Intent data){
		final long id=pendingMrgExport;final String token=pendingMrgDraft;
		pendingMrgExport=0;pendingMrgDraft=null;
		if(resultCode!=RESULT_OK||data==null||data.getData()==null){removeDraftSnapshot(token);return;}
		if(id==0||id< -1||id==-1&&token==null||id>0&&levelsManager==null){
			removeDraftSnapshot(token);showMrgExportResult(false);return;
		}
		final Uri uri=data.getData();
		final LevelsManager manager=levelsManager;
		if(!ownsLiveUi()){removeDraftSnapshot(token);return;}
		new Thread(()->{
			boolean ok=false;
			try{
				if(!ownsLiveUi())return;
				byte[] bytes;
				try(java.io.InputStream in=id==-1?new java.io.FileInputStream(org.happysanta.gd.Levels.MrgExportFiles.resolve(getCacheDir(),token)):manager.openPackBytes(id)){
					bytes=org.happysanta.gd.Levels.MrgValidator.readBounded(in);
				}
				if(!ownsLiveUi())return;
				try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
					if(out==null)throw new IOException("No output stream");
					out.write(bytes);out.flush();
				}
				ok=true;
			}catch(Exception e){logDebug("MRG export: "+e);}
			finally{removeDraftSnapshot(token);}
			final boolean result=ok;runOnUiThread(()->showMrgExportResult(result));
		},"MrgExport").start();
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if(requestCode==REQUEST_EXPORT_MRG){handleMrgExport(resultCode,data);return;}
		if (requestCode == REQUEST_REPLAY_IMPORT || requestCode == REQUEST_REPLAY_EXPORT) {
			handleReplayPicker(requestCode, resultCode, data);
			return;
		}
		if (requestCode != REQUEST_IMPORT_MRG || resultCode != RESULT_OK || data == null) {
			return;
		}

		Uri uri = data.getData();
		if (uri == null || levelsManager == null) {
			return;
		}

		final String suggestedName = getDocumentDisplayName(uri);
		final EditText input = new EditText(this);
		input.setInputType(InputType.TYPE_CLASS_TEXT);
		input.setText(suggestedName.replaceFirst("(?i)\\.mrg$", ""));
		input.selectAll();

		AlertDialog.Builder alert = new AlertDialog.Builder(this)
				.setTitle(getString(R.string.enter_levels_name_title))
				.setMessage(getString(R.string.enter_levels_name))
				.setView(input)
				.setPositiveButton(getString(R.string.ok), new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int whichButton) {
						String name = input.getText().toString().trim();
						if (name.isEmpty()) {
							name = suggestedName;
						}
						final String installName = name;
						levelsManager.installAsync(uri, installName, "", 0, new DoubleCallback() {
							@Override
							public void onDone(Object... objects) {
								levelsManager.showSuccessfullyInstalledDialog();
							}

							@Override
							public void onFail() {
							}
						});
					}
				})
				.setNegativeButton(getString(R.string.cancel), null);
		alert.show();
	}

	private String getDocumentDisplayName(Uri uri) {
		try (Cursor cursor = getContentResolver().query(
				uri,
				new String[]{OpenableColumns.DISPLAY_NAME},
				null,
				null,
				null)) {
			if (cursor != null && cursor.moveToFirst()) {
				int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
				if (index >= 0) {
					String name = cursor.getString(index);
					if (name != null && !name.isEmpty()) {
						return name;
					}
				}
			}
		} catch (Exception ignored) {
		}
		String path = uri.getLastPathSegment();
		return path == null || path.isEmpty() ? getString(R.string.imported_levels) : path;
	}

	public void addCommand(Command cmd) {
		if (!commands.contains(cmd))
			commands.add(cmd);
		if (isNormalAndroid)
			invalidateOptionsMenu();
	}

	public void removeCommand(Command cmd) {
		commands.remove(cmd);
		if (isNormalAndroid)
			invalidateOptionsMenu();
	}

	public void gameToMenu() {
		Helpers.logDebug("gameToMenu()");

		if (gameView == null) {
			Helpers.logDebug("gameToMenu(): gameView == null");
			return;
		}

		SpeedrunSession session = speedrun;
		if (session != null) session.pause(speedrunNow());
		raceClock.pause(speedrunNow());

		gameView.removeMenuCommand();
		menuShown = true;
		if(menu!=null)menu.wakeLoop();
		// menu.helmetRotationStart();
		// Menu.HelmetRotation.start();
		if (menu != null)
			menu.addCommands();

		// hideKeyboardLayout();
		if (!Settings.isKeyboardInMenuEnabled())
			hideKeyboardLayout();
		else
			showKeyboardLayout();

		gameToMenuUpdateUi();
	}

	// @UiThread
	protected void gameToMenuUpdateUi() {
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if(!ownsLiveUi()||!menuShown)return;
				if(tiltInput!=null)tiltInput.stop();
				if (keyboardController != null) keyboardLayout.post(keyboardController::releaseAll);
				menuBtn.setVisibility(android.view.View.GONE);
				menuTitleTextView.setVisibility(android.view.View.VISIBLE);
				scrollView.setVisibility(android.view.View.VISIBLE);
			}
		});
	}

	public void menuToGame() {
		if(menu!=null&&menu.isPackSwitchInFlight())return;
		libraryGeneration.incrementAndGet();ReplayStore.cancelReads(libraryReadOwner);
		Helpers.logDebug("menuToGame()");

		raceClock.resume(speedrunNow());

		if (menu != null) menu.removeCommands();
		SpeedrunSession session = speedrun;
		if (session != null) session.resume(speedrunNow());
		menuShown = false;
		if(menu!=null)menu.wakeLoop();
		// menu.helmetRotationStop();
		// Menu.HelmetRotation.stop();
		if (gameView != null) gameView.addMenuCommand();
		setNameEntryKeyboard(false);
		showKeyboardLayout();
		// menu.showKeyboard();

		menuToGameUpdateUi();

		keyboardController.clearLogBuffer();
	}

	// @UiThread
	protected void menuToGameUpdateUi() {
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if(!ownsLiveUi()||menuShown)return;
				if (keyboardController != null) keyboardLayout.post(()->{if(!ownsLiveUi()||menuShown)return;keyboardController.releaseAll();if(tiltInput!=null)tiltInput.stop();syncTilt();});
				menuBtn.setVisibility(android.view.View.VISIBLE);
				menuTitleTextView.setVisibility(android.view.View.GONE);
				scrollView.setVisibility(android.view.View.GONE);

				menuTitleTextView.setText("");
				menu.menuDisabled = true;
				// menu.currentMenu = null;
			}
		});
	}

	public void scrollTextMenuUp() {
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if(!ownsLiveUi()||!menuShown)return;
				int y = scrollView.getScrollY();
				scrollView.scrollTo(0, y - Helpers.getDp(20));
			}
		});
	}

	public void scrollTextMenuDown() {
		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if(!ownsLiveUi()||!menuShown)return;
				int y = scrollView.getScrollY();
				scrollView.scrollTo(0, y + Helpers.getDp(20));
			}
		});
	}

	public void scrollToView(final View view) {
		final ObservableScrollView scrollView = this.scrollView;

		runOnUiThread(new Runnable() {
			@Override
			public void run() {
				if(!canPublishUi()||view==null||scrollView==null||!view.isAttachedToWindow())return;
				android.view.ViewParent parent=view.getParent();
				while(parent!=null&&parent!=scrollView)parent=parent.getParent();
				if(parent!=scrollView)return;
				Rect scrollBounds = new Rect();
				scrollView.getHitRect(scrollBounds);

				if (!view.getLocalVisibleRect(scrollBounds)
						|| scrollBounds.height() < view.getHeight()) {
					int top = view.getTop(),
							height = view.getHeight(),
							scrollY = scrollView.getScrollY(),
							scrollHeight = scrollView.getHeight(),
							y = top;

					/*logDebug("top = " + top);
					logDebug("height = " + height);
					logDebug("scrollY = " + scrollY);
					logDebug("scrollHeight = " + scrollHeight);*/

					if (top < scrollY) {
						// scroll to y
					} else if (top + height > scrollY + scrollHeight) {
						y = top + height - scrollHeight;
						if (y < 0)
							y = 0;
					}

					// logDebug("View is not visible, scroll to y = " + y);
					scrollView.scrollTo(0, y);
				} else {
					// logDebug("View is visible");
				}
			}
		});
	}

	private long _avJ() {
		m_longI++;
		long l = System.currentTimeMillis();
		if (m_longI < 1 || m_longI > 10) { // maybe < 1 not needed?
			m_longI--;
			try {
				Thread.sleep(100L);
			} catch (InterruptedException _ex) {
			}
		}
		return System.currentTimeMillis() - l;
	}

	public void restartApp() {
		if (!restartingStarted) {
			destroyApp(true);
			restartingStarted = true;
		}
	}

	private void doRestartApp() {
		Intent restartIntent = new Intent(this, GDActivity.class);
		restartIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
		startActivity(restartIntent);
	}

	private void sendStats() {
		long lastTs = Settings.getLastSendStats();
		Helpers.logDebug("sendStats: lastTs = " + lastTs);
		if (lastTs == 0) {
			Helpers.logDebug("sendStats: set it to current ts and return");
			Settings.setLastSendStats(Helpers.getTimestamp());
			return;
		}

		// if (Helpers.getTimestamp() < lastTs + 3600 * 8) {
		if (Helpers.getTimestamp() < lastTs + 10) {
			Helpers.logDebug("sendStats: just return");
			return;
		}

		final GDActivity self = this;
		Thread statsThread = new Thread() {
			@Override
			public void run() {
				try {
					HashMap<String, Double> stats = levelsManager.getLevelsStat();

					JSONObject statsJSON = new JSONObject(stats);
					String id = android.provider.Settings.Secure.getString(
							getContentResolver(),
							android.provider.Settings.Secure.ANDROID_ID
					);
					if (id == null) {
						id = "unknown";
					}
					int useCheats = org.happysanta.gd.Menu.Menu.isNameCheat(Settings.getName()) ? 1 : 0;

					API.sendStats(statsJSON.toString(), id, useCheats, new ResponseHandler() {
						@Override
						public void onResponse(Response response) {
							Helpers.logDebug("send stats OK");
							Settings.setLastSendStats(Helpers.getTimestamp());
						}

						@Override
						public void onError(APIException error) {
							Helpers.logDebug("send stats error: " + error.getMessage());
							// logDebug(error);
							// error.printStackTrace();
						}
					});
				} catch (Exception e) {
					Helpers.logDebug("send stats exception: " + e.getMessage());
					// e.printStackTrace();
				}
			}
		};
		statsThread.start();
	}

	public void sendKeyboardLogs() {
		runOnUiThread(() -> {
			if (!ownsLiveUi() || keyboardController == null) return;
			final ProgressDialog progressDialog = ProgressDialog.show(this, getString(R.string.please_wait), getString(R.string.please_wait), true);
			API.sendKeyboardLogs(keyboardController.getLog(), new ResponseHandler() {
				@Override
				public void onResponse(Response response) {
					finishKeyboardLogs(progressDialog, true);
				}

				@Override
				public void onError(APIException error) {
					finishKeyboardLogs(progressDialog, false);
				}
			});
		});
	}

	private void finishKeyboardLogs(ProgressDialog progressDialog, boolean success) {
		runOnUiThread(() -> {
			if (!ownsLiveUi()) return;
			progressDialog.dismiss();
			if (success) keyboardController.clearLogBuffer();
			Helpers.showAlert(this, null, getString(success ? R.string.ok : R.string.error),
					success ? "Done" : "Unable to send logs. Maybe log is empty?", null);
		});
	}


	private class ButtonCoords {

		public int x = 0;
		public int y = 0;
		public int w = 0;
		public int h = 0;

		public ButtonCoords() {
		}

		public boolean in(float x, float y) {
			if (x < this.x || x > this.x + this.w || y < this.y || y > this.y + this.h) {
				return false;
			}
			return true;
		}

	}

}