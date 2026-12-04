package org.happysanta.gd.Menu;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Html;
import android.text.InputType;
import android.widget.EditText;
import org.happysanta.gd.Command;
import org.happysanta.gd.GDActivity;
import org.happysanta.gd.Game.GameView;
import org.happysanta.gd.Game.SpeedrunSession;
import org.happysanta.gd.Game.AchievementGoal;
import org.happysanta.gd.Game.AchievementLabels;
import org.happysanta.gd.Storage.SpeedrunRecords;
import org.happysanta.gd.Global;
import org.happysanta.gd.LanguageManager;
import org.happysanta.gd.Levels.InvalidTrackException;
import org.happysanta.gd.Levels.Loader;
import org.happysanta.gd.R;
import org.happysanta.gd.Settings;
import org.happysanta.gd.Storage.HighScores;
import org.happysanta.gd.Storage.PlayerStatistics;
import org.happysanta.gd.Storage.Level;
import org.happysanta.gd.Storage.LevelsManager;

import java.io.File;
import java.nio.charset.StandardCharsets;

import org.happysanta.gd.Helpers;

import static org.happysanta.gd.Helpers.*;
import static org.happysanta.gd.Helpers.logDebug;

public class Menu
		implements MenuHandler {

	// private final static int SETTINGS_LENGTH = 21;
	// private final static boolean ENABLE_MANAGER = true;

	public volatile MenuScreen currentMenu;
	public Level level;
	private HighScores currentScores;
	public int selectedLeague = 0;
	public boolean m_blZ = false;
	public boolean menuDisabled = false;
	// byte[] unlockedTracks = new byte[3];
	// byte leaguesUnlockedCount = 0;
	// byte levelsUnlockedCount = 0;
	int[] selectedTrack = {
			0, 0, 0, 0
	};
	String[][] trackNames;
	String[] leagues = new String[3];
	String[] fullLeaguesList = new String[4];
	// private byte[] settings;
	// private SaveManager saveManager;
	private Command okCommand;
	private Command backCommand;
	private MenuScreen mainMenu;
	private MenuScreen statisticsMenu, achievementsMenu, trackStatisticsMenu,modeStatisticsMenu;
	private MenuScreen trainingPauseMenu, trainingResultMenu;
	private MenuScreen editorTestPause,editorTestResult,editorReturn;
	private MenuScreen arcadePause,arcadeResult;
	private ActionMenuElement arcadeStart,arcadeRandomStart;
	private volatile Loader.RestorePoint arcadeOriginal;
	private int arcadeOriginalLeague;
	private long arcadeSeed;
	private int arcadeDifficulty;
	private volatile boolean arcadeRestoreFailed;
	private TextMenuElement arcadePauseInfo,arcadeResultInfo;
	private final MenuLoopSignal menuLoop=new MenuLoopSignal();
	private final MenuReadWorker menuReads=new MenuReadWorker();
	private final java.util.concurrent.atomic.AtomicLong trackStartGeneration=new java.util.concurrent.atomic.AtomicLong();
	private final java.util.concurrent.atomic.AtomicLong trackStatsGeneration=new java.util.concurrent.atomic.AtomicLong();
	private long invalidateMenuReads(){
		long generation=trackStatsGeneration.incrementAndGet();
		menuReads.invalidate(generation);
		return generation;
	}
	/** Replay geometry shares the bounded, lifecycle-owned menu read worker. */
	public long replayNavigationGeneration(){return trackStatsGeneration.get();}
	public boolean isReplayLibraryContext(MenuScreen screen,long navigation,int group,int track,int league){
		return activityOwner.ownsLiveUi()&&activityOwner.menu==this&&activityOwner.isMenuShown()
				&&!isPackSwitchInFlight()&&screen==playMenu&&currentMenu==screen
				&&trackStatsGeneration.get()==navigation
				&&getSelectedLevel()==group&&getSelectedTrack()==track&&leagueSelector.getSelectedOption()==league;
	}
	public boolean submitReplayLibraryRead(long navigation,Runnable read){
		return menuReads.submit(navigation,read);
	}
	boolean submitEditorRead(long navigation,Runnable read){
		return menuReads.submit(navigation,read);
	}
	public void cancelTrackStart(){trackStartGeneration.incrementAndGet();}
	public void wakeLoop(){menuLoop.signal();}
	private volatile Loader.RestorePoint editorOriginal;
	private int editorOriginalLeague;
	private volatile boolean editorRestoreFailed;
	private TextMenuElement editorTestTime;
	private ActionMenuElement trainingStart, trainingSave, trainingRetry, trainingRestart, trainingResultRetry, trainingResultRestart;
	private TextMenuElement trainingResultTime;
	private MenuScreen speedrunPauseMenu, speedrunResultMenu,speedrunChooseMenu;
	private ActionMenuElement speedrunStart, speedrunContinue, speedrunAbort;
	private TextMenuElement speedrunPauseInfo, speedrunResultInfo;
	private MenuScreen playMenu;
	private MenuScreen optionsMenu;
	private MenuScreen aboutScreen;
	private MenuScreen helpMenu;
	private MenuScreen eraseScreen;
	private MenuScreen resetScreen;
	private MenuScreen finishedMenu;
	private MenuScreen ingameScreen;
	private SimpleMenuElementNew gameMenuItem;
	// private SimpleMenuElementNew optionsMenuItem;
	// private SimpleMenuElementNew helpMenuItem;
	private OptionsMenuElement levelSelector;
	private MenuScreen levelSelectorCurrentMenu;
	private OptionsMenuElement trackSelector;
	private MenuScreen trackSelectorCurrentMenu;
	private OptionsMenuElement leagueSelector;
	private MenuScreen leagueSelectorCurrentMenu;
	private MenuScreen highScoreMenu;
	// Browsing snapshot only; never reused by the finish/write path.
	private HighScores browsingScores;
	private String browsingScoreName;
	private boolean browsingScoreFailed;
	private SimpleMenuElementNew highscoreItem;
	private ActionMenuElement startItem, trackBrowserAction, ghostModeAction, replayLibraryAction, touchLayoutAction;
	private OptionsMenuElement perspectiveOptionItem;
	private OptionsMenuElement shadowsOptionItem;
	private OptionsMenuElement driverSpriteOptionItem;
	private OptionsMenuElement bikeSpriteOptionItem;
	private OptionsMenuElement inputOptionItem,analogStickOptionItem,tiltOptionItem;
	private OptionsMenuElement lookAheadOptionItem, cameraViewportOptionItem;
	private ActionMenuElement visualPresetAction;
	private OptionsMenuElement keyboardInMenuOptionItem;
	private OptionsMenuElement languageOptionItem;
	private OptionsMenuElement vibrateOnTouchOptionItem;
	private SimpleMenuElementNew clearHighscoreOptionItem;
	private SimpleMenuElementNew fullResetItem;
	// private ActionMenuElement yesAction;
	// private ActionMenuElement noAction;
	private SimpleMenuElementNew aboutMenuItem;
	private MenuScreen objectiveHelpScreen;
	private SimpleMenuElementNew objectiveHelpItem;
	private MenuScreen keysHelpScreen;
	private SimpleMenuElementNew keysHelpItem;
	private MenuScreen unlockingHelpScreen;
	private SimpleMenuElementNew unlockingHelpItem;
	private MenuScreen highscoreHelpScreen;
	private SimpleMenuElementNew highscoreHelpItem;
	private MenuScreen optionsHelpScreen;
	private SimpleMenuElementNew optionsHelpItem;
	private NameInputMenuScreen nameScreen;
	private ActionMenuElement continueAction;
	// private ActionMenuElement goToMainAction;
	// private ActionMenuElement exitMenuItem;
	private ActionMenuElement ingameRestartAction;
	private ActionMenuElement finishedRestartAction;
	private ActionMenuElement nextAction;
	// private ActionMenuElement okAction;
	private ActionMenuElement nameAction;
	private ActionMenuElement finishConfirmAction;
	private long lastTrackTime;
	private int m_ajI;
	private int m_atI;
	private String finishedTime;
	private byte[] nameChars;
	// private RecordStore recordStore;
	// private int m_afI = -1;
	private boolean settingsLoadedOK;
	private int levelIndex = 0;
	private int track = 0;
	private boolean leagueCompleted = false;
	private volatile boolean m_SZ = false;
	private String[] difficultyLevels = null; /* {
			"Easy", "Medium", "Hard"
	}; */
	// private long finishTime = 0L;
	/*private byte perspectiveOptionEnabled = 0;
	private byte shadowsOptionEnabled = 0;
	private byte driverSpriteOptionEnabled = 0;
	private byte bikerSpriteOptionEnabled = 0;
	private byte inputOptionValue = 0;
	private byte lookAheadOptionEnabled = 0;
	private byte keyboardInMenuEnabled = 1;
	private byte vibrateOnTouchEnabled = 1;*/
	// private byte selectedTrackIndex = 0;
	// private byte selectedLevel = 0;
	// private byte selectedLeague = 0;
	// private byte m_aTB = 0;
	// private byte m_arB = 0;
	private String[] onOffStrings = null;
	private String[] keysetStrings = null;
	// private EmptyLineMenuElement emptyLine;
	// private EmptyLineMenuElement emptyLineBeforeAction;
	// private AlertDialog alertDialog = null;
	private Paint bgPaint;
	private boolean rebuildingPresentation;
	private volatile boolean packSwitchInFlight,packRecoveryRequired,scoreClearInFlight,finishReadInFlight,finishProgressInFlight,editorSaveInFlight;
	private boolean installingPackPresentation;
	public MenuScreen managerScreen;
	public InstalledLevelsMenuScreen managerInstalledScreen;
	public DownloadLevelsMenuScreen managerDownloadScreen;
	public MapEditorController mapEditorController;
	// private MenuScreen managerDownloadOptionsScreen;
	private SimpleMenuElementNew managerMenuItem;
	public MenuScreen levelScreen;
	volatile Object levelDetailToken;
	// private SimpleMenuElement managerInstalledItem;
	// private SimpleMenuElement managerDownloadItem;
	// private HelmetRotationTask helmetRotationTask;
	// private Timer helmetRotationTimer;
	// public int helmetAngle;

	private final GDActivity activityOwner;
	private GDActivity getGDActivity(){return activityOwner;}
	private GameView getGDView(){return activityOwner.gameView;}
	private Loader getLevelLoader(){return activityOwner.levelLoader;}
	private LevelsManager getLevelsManager(){return activityOwner.levelsManager;}
	private String getString(int resource){return activityOwner.getString(resource);}
	private void showAlert(String title,String message,Runnable listener){
		Helpers.showAlert(activityOwner,()->activityOwner.menu==this,title,message,listener);
	}
	private void showConfirm(String title,String message,Runnable onOk,Runnable onCancel){
		Helpers.showConfirm(activityOwner,()->activityOwner.menu==this,title,message,onOk,onCancel);
	}
	private String[] getStringArray(int resource){return activityOwner.getResources().getStringArray(resource);}

	public Menu(GDActivity owner) {
		activityOwner=java.util.Objects.requireNonNull(owner);
		// Background color (instead of raster.png)
		bgPaint = new Paint();
		bgPaint.setColor(getGDActivity().palette().menuOverlay);
	}

	public void load(int step) {
		if(!activityOwner.ownsLiveUi())return;
		GDActivity activity = getGDActivity();
		Loader loader = getLevelLoader();
		LevelsManager levelsManager = getLevelsManager();

		level = levelsManager.getCurrentLevel();

		switch (step) {
			case 1:
				nameChars = new byte[]{
						65, 65, 65 // A A A
				};
				onOffStrings = getStringArray(R.array.on_off);
				keysetStrings = getStringArray(R.array.keyset);
				difficultyLevels = getStringArray(R.array.difficulty);

				// saveManager = new SaveManager();
				lastTrackTime = -1L;
				m_ajI = -1;
				m_atI = -1;
				finishedTime = null;
				// settingsLoadedOK = false;
				/*settings = new byte[SETTINGS_LENGTH];
				for (int l = 0; l < SETTINGS_LENGTH; l++)
					settings[l] = -127;*/

				settingsLoadedOK = true;
				/*try {
					recordStore = RecordStore.openRecordStore(*//*(Loader.levelsFile != null ? Loader.levelsFile.getName().hashCode() : "") + *//*
							getLevelsManager().getCurrentId() + "_" + "GDTRStates", true);
					settingsLoadedOK = true;
					return;
				} catch (Exception _ex) {
					settingsLoadedOK = false;
				}*/

				break;

			case 2:
				// m_afI = -1;
				/*RecordEnumeration enumeration;
				try {
					enumeration = recordStore.enumerateRecords(null, null, false);
				} catch (*//*RecordStoreNotOpen*//*Exception _ex) {
					return;
				}
				if (enumeration.numRecords() > 0) {
					byte[] abyte0;
					try {
						abyte0 = enumeration.nextRecord();
						enumeration.reset();
						m_afI = enumeration.nextRecordId();
					} catch (Exception _ex) {
						return;
					}
					if (abyte0.length <= SETTINGS_LENGTH)
						System.arraycopy(abyte0, 0, settings, 0, abyte0.length);
					enumeration.destroy();
				}*/

				/*byte[] chars;
				if ((chars = readNameChars(16, (byte) -1)) != null && chars[0] != -1) {
					for (int i = 0; i < 3; i++)
						nameChars[i] = chars[i];

				}*/

				nameChars = Settings.getName();
				// if (nameChars[0] == 82 && nameChars[1] == 75 && nameChars[2] == 69) {
				if (isNameCheat(nameChars)) {
					// Unlock everything for cheat
					level.setUnlockedLeagues(3);
					level.setUnlockedLevels(3);
					level.setUnlocked(
							loader.names[0].length - 1,
							loader.names[1].length - 1,
							loader.names[2].length - 1,
							loader.names[3].length - 1
					);
					// logDebug(level);
					// leaguesUnlockedCount = 3;
					// levelsUnlockedCount = 2;
					/*unlockedTracks[0] = (byte) (loader.names[0].length - 1);
					unlockedTracks[1] = (byte) (loader.names[1].length - 1);
					unlockedTracks[2] = (byte) (loader.names[2].length - 1);*/
				} else if (level.isSettingsClear()) {
					level.setUnlockedLeagues(0);
					level.setUnlockedLevels(1);
					level.setUnlocked(0, 0, -1);
					// leaguesUnlockedCount = 0;
					// levelsUnlockedCount = 1;
					/*unlockedTracks[0] = 0;
					unlockedTracks[1] = 0;
					unlockedTracks[2] = -1;*/
				}
				break;

			case 3:
				// Load settings
				/*perspectiveOptionEnabled = readSetting(0, perspectiveOptionEnabled);
				shadowsOptionEnabled = readSetting(1, shadowsOptionEnabled);
				driverSpriteOptionEnabled = readSetting(2, driverSpriteOptionEnabled);
				bikerSpriteOptionEnabled = readSetting(3, bikerSpriteOptionEnabled);
				lookAheadOptionEnabled = readSetting(4, lookAheadOptionEnabled);

				keyboardInMenuEnabled = readSetting(13, keyboardInMenuEnabled);
				inputOptionValue = readSetting(14, inputOptionValue);*/
				// m_arB = readSetting(15, m_arB); // nonsense

				/*vibrateOnTouchEnabled = readSetting(19, keyboardInMenuEnabled);

				selectedLevel = readSetting(10, selectedLevel);
				selectedTrackIndex = readSetting(11, selectedTrackIndex);
				selectedLeague = readSetting(12, selectedLeague);*/

				// byte levelsSort = readSetting(20, (byte)0);

				DownloadLevelsMenuScreen.sort = Settings.getLevelsSort();


				levelIndex = level.getSelectedLevel();
				track = level.getSelectedTrack();

				if (nameChars[0] != 82 || nameChars[1] != 75 || nameChars[2] != 69) {
					//level.setUnlockedLeagues();
					/*leaguesUnlockedCount = readSetting(5, leaguesUnlockedCount);
					levelsUnlockedCount = readSetting(6, levelsUnlockedCount);
					for (int i = 0; i < 3; i++)
						unlockedTracks[i] = readSetting(7 + i, unlockedTracks[i]);*/
				}

				try {
					selectedTrack[level.getSelectedLevel()] = level.getSelectedTrack();
				} catch (ArrayIndexOutOfBoundsException _ex) {
					level.setSelectedLevel(0);
					level.setSelectedTrack(0);
					selectedTrack[level.getSelectedLevel()] = level.getSelectedTrack();
				}
				getLevelLoader().setPerspectiveEnabled(Settings.isPerspectiveEnabled());
				getLevelLoader().setShadowsEnabled(Settings.isShadowsEnabled());
				activity.physEngine._ifZV(Settings.isLookAheadEnabled());
				getGDView().setInputOption(Settings.getInputOption());
				// getGDView()._aZV(m_aTB == 0);
				getGDView()._aZV(true);
				String[] leaguesList = getStringArray(R.array.leagues);
				fullLeaguesList = getStringArray(R.array.leagues_full);
				trackNames = getLevelLoader().names;

				if (level.getUnlockedLeagues() < 3) {
					leagues = leaguesList;
				} else {
					leagues = fullLeaguesList;
				}

				selectedLeague = level.getSelectedLeague();

				break;

			case 4:
				retirePackLists();
				final int presentationGroup=rebuildingPresentation?levelSelector.getSelectedOption():level.getSelectedLevel();
				mainMenu = new MenuScreen(activityOwner,getString(R.string.main),null);
				statisticsMenu = new MenuScreen(getString(R.string.player_statistics), mainMenu);
				achievementsMenu = new MenuScreen(getString(R.string.achievements), statisticsMenu);
				modeStatisticsMenu=new MenuScreen(getString(R.string.stats_modes),statisticsMenu);
				playMenu = new MenuScreen(getString(R.string.play), mainMenu);
				trackStatisticsMenu = new MenuScreen(getString(R.string.track_statistics), playMenu);
				managerScreen = new MenuScreen(getString(R.string.mods), mainMenu);
				mapEditorController = new MapEditorController(mainMenu);
				optionsMenu = new MenuScreen(getString(R.string.options), mainMenu);
				aboutScreen = new MenuScreen(getString(R.string.about) + " v" + getAppVersion(), mainMenu);
				helpMenu = new MenuScreen(getString(R.string.help), mainMenu);

				continueAction = new ActionMenuElement(activityOwner,getString(R.string._continue), ActionMenuElement.CONTINUE, this);
				nextAction = new ActionMenuElement(activityOwner,getString(R.string.track) + ": " + getLevelLoader().getLevelName(0, 1), ActionMenuElement.NEXT, this);
				ingameRestartAction = new ActionMenuElement(activityOwner,getString(R.string.restart) + ": " + getLevelLoader().getLevelName(0, 0), ActionMenuElement.RESTART, this);
				finishedRestartAction = new ActionMenuElement(activityOwner,getString(R.string.restart) + ": " + getLevelLoader().getLevelName(0, 0), ActionMenuElement.RESTART, this);

				/*nextAction = new ActionMenuElement(activityOwner,getString(R.string.track) + ": DEFAULT", ActionMenuElement.NEXT, this);
				ingameRestartAction = new ActionMenuElement(activityOwner,getString(R.string.restart) + ": DEFAULT", ActionMenuElement.RESTART, this);
				finishedRestartAction = new ActionMenuElement(activityOwner,getString(R.string.restart) + ": DEFAULT", ActionMenuElement.RESTART, this);*/

				highScoreMenu = new MenuScreen(getString(R.string.highscores), playMenu);
				finishedMenu = new MenuScreen(getString(R.string.finished), playMenu);
				ingameScreen = new MenuScreen(getString(R.string.ingame), playMenu);
				trainingPauseMenu = new MenuScreen(getString(R.string.training_mode), playMenu);
				trainingResultMenu = new MenuScreen(getString(R.string.training_finished), playMenu);
				editorTestPause = new MenuScreen(getString(R.string.editor_test), mainMenu);
				editorTestResult = new MenuScreen(getString(R.string.editor_test), mainMenu);
				arcadePause=new MenuScreen(getString(R.string.arcade_mode),playMenu);
				arcadeResult=new MenuScreen(getString(R.string.arcade_mode),playMenu);
				speedrunChooseMenu=new MenuScreen(getString(R.string.speedrun_mode),playMenu);
				speedrunPauseMenu = new MenuScreen(getString(R.string.speedrun_mode), playMenu);
				speedrunResultMenu = new MenuScreen(getString(R.string.speedrun_result), playMenu);
				nameScreen = new NameInputMenuScreen(getString(R.string.enter_name), finishedMenu, nameChars);
				eraseScreen = new MenuScreen(getString(R.string.confirm_clear), optionsMenu);
				resetScreen = new MenuScreen(getString(R.string.confirm_reset), eraseScreen);

				gameMenuItem = new SimpleMenuElementNew(getString(R.string.play_menu), playMenu, this);
				managerMenuItem = new SimpleMenuElementNew(getString(R.string.mods), managerScreen, this);
				aboutMenuItem = new SimpleMenuElementNew(getString(R.string.about), aboutScreen, this);

				mainMenu.addItem(gameMenuItem);
				mainMenu.addItem(new SimpleMenuElementNew(getString(R.string.player_statistics), statisticsMenu, this));
				//if (ENABLE_MANAGER)
				mainMenu.addItem(new SimpleMenuElementNew(getString(R.string.mods), managerScreen, this));
				mainMenu.addItem(new SimpleMenuElementNew(getString(R.string.map_editor), mapEditorController.home, this));
				mainMenu.addItem(new SimpleMenuElementNew(getString(R.string.options), optionsMenu, this));
				mainMenu.addItem(new SimpleMenuElementNew(getString(R.string.help), helpMenu, this));
				mainMenu.addItem(aboutMenuItem);
				if (Global.DEBUG) {
					// mainMenu.addItem(createAction(ActionMenuElement.RESTART_WITH_NEW_LEVEL));
					mainMenu.addItem(createAction(ActionMenuElement.SEND_LOGS));
				}
				mainMenu.addItem(createAction(ActionMenuElement.EXIT));

				levelSelector = new OptionsMenuElement(activityOwner,getString(R.string.level), presentationGroup, this, difficultyLevels, false, playMenu);
				trackSelector = new OptionsMenuElement(activityOwner,getString(R.string.track), selectedTrack[presentationGroup], this, trackNames[presentationGroup], false, playMenu);
				leagueSelector = new OptionsMenuElement(activityOwner,getString(R.string.league), selectedLeague, this, leagues, false, playMenu);
				try {
					trackSelector.setUnlockedCount(level.getUnlocked(presentationGroup));
				} catch (ArrayIndexOutOfBoundsException _ex) {
					trackSelector.setUnlockedCount(0);
				}
				levelSelector.setUnlockedCount(level.getUnlockedLevels());
				leagueSelector.setUnlockedCount(level.getUnlockedLeagues());
				highscoreItem = new SimpleMenuElementNew(getString(R.string.highscores), highScoreMenu, this);
				highScoreMenu.addItem(createAction(ActionMenuElement.BACK));
				startItem = new ActionMenuElement(activityOwner,getString(R.string.start) + ">", this);
				playMenu.addItem(startItem);
				trainingStart = new ActionMenuElement(activityOwner,getString(R.string.training_mode) + ">", this);
				playMenu.addItem(trainingStart);
				speedrunStart = new ActionMenuElement(activityOwner,getString(R.string.speedrun_mode) + ">", this);
				playMenu.addItem(speedrunStart);
				speedrunChooseMenu.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.speedrun_group),()->requestSpeedrun(false,false)));
				speedrunChooseMenu.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.speedrun_group_no_crash),()->requestSpeedrun(false,true)));
				speedrunChooseMenu.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.speedrun_pack),()->requestSpeedrun(true,false)));
				speedrunChooseMenu.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.speedrun_pack_no_crash),()->requestSpeedrun(true,true)));
				speedrunChooseMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.speedrun_category_notice)));
				speedrunChooseMenu.addItem(createAction(ActionMenuElement.BACK));
				arcadeStart=new ActionMenuElement(activityOwner,getString(R.string.arcade_mode)+">",this);
				playMenu.addItem(arcadeStart);
				arcadeRandomStart=new ActionMenuElement(activityOwner,getString(R.string.arcade_random)+">",this);
				playMenu.addItem(arcadeRandomStart);
				playMenu.addItem(new SimpleMenuElementNew(getString(R.string.track_statistics), trackStatisticsMenu, this));
				playMenu.addItem(levelSelector);
				playMenu.addItem(trackSelector);
				trackBrowserAction = new ActionMenuElement(activityOwner,getString(R.string.catalog_title) + ">", this);
				playMenu.addItem(trackBrowserAction);
				playMenu.addItem(leagueSelector);
				ghostModeAction = new ActionMenuElement(activityOwner,ghostModeLabel(), this);
				playMenu.addItem(ghostModeAction);
				replayLibraryAction = new ActionMenuElement(activityOwner,getString(R.string.replay_library) + ">", this);
				playMenu.addItem(replayLibraryAction);
				playMenu.addItem(highscoreItem);
				playMenu.addItem(createAction(ActionMenuElement.GO_TO_MAIN));
				// if (hasPointer)
				// 	softwareJoystickOptionItem = new ActionMenuElement(activityOwner,"Software Joystick", m_aTB, this, onOffStrings, true, activity, optionsMenu, false);
				perspectiveOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.perspective), Settings.isPerspectiveEnabled() ? 0 : 1, this, onOffStrings, true, optionsMenu);
				shadowsOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.shadows), Settings.isShadowsEnabled() ? 0 : 1, this, onOffStrings, true, optionsMenu);
				driverSpriteOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.driver_sprite), Settings.isDriverSpriteEnabled() ? 0 : 1, this, onOffStrings, true, optionsMenu);
				bikeSpriteOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.bike_sprite), Settings.isBikeSpriteEnabled() ? 0 : 1, this, onOffStrings, true, optionsMenu);
				inputOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.input), Settings.getInputOption(), this, keysetStrings, false, optionsMenu);
				lookAheadOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.look_ahead), Settings.isLookAheadEnabled() ? 0 : 1, this, onOffStrings, true, optionsMenu);
				cameraViewportOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.camera_viewport), Settings.getCameraViewport(), this, getStringArray(R.array.camera_viewports), false, optionsMenu);
				vibrateOnTouchOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.vibrate_on_touch), Settings.isVibrateOnTouchEnabled() ? 0 : 1, this, onOffStrings, true, optionsMenu);
				keyboardInMenuOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.keyboard_in_menu), Settings.isKeyboardInMenuEnabled() ? 0 : 1, this, onOffStrings, true, optionsMenu);
				languageOptionItem = new OptionsMenuElement(activityOwner,getString(R.string.language), LanguageManager.RUSSIAN.equals(Settings.getLanguage()) ? 1 : 0, this, getStringArray(R.array.languages), false, optionsMenu);
				clearHighscoreOptionItem = new SimpleMenuElementNew(getString(R.string.clear_highscore), eraseScreen, this);

				// if (hasPointer)
				//	optionsMenu.addItem(softwareJoystickOptionItem);
				optionsMenu.addItem(perspectiveOptionItem);
				optionsMenu.addItem(shadowsOptionItem);
				optionsMenu.addItem(driverSpriteOptionItem);
				optionsMenu.addItem(bikeSpriteOptionItem);
				optionsMenu.addItem(inputOptionItem);
				analogStickOptionItem=new OptionsMenuElement(activityOwner,getString(R.string.analog_stick),Settings.isAnalogStickEnabled()?0:1,this,onOffStrings,true,optionsMenu);
				optionsMenu.addItem(analogStickOptionItem);
				tiltOptionItem=new OptionsMenuElement(activityOwner,getString(R.string.tilt_steering),Settings.isTiltEnabled()?0:1,this,onOffStrings,true,optionsMenu);
				optionsMenu.addItem(tiltOptionItem);
				touchLayoutAction = new ActionMenuElement(activityOwner,getString(R.string.touch_layout) + ">", this);
				optionsMenu.addItem(touchLayoutAction);
				optionsMenu.addItem(cameraViewportOptionItem);
				visualPresetAction = new ActionMenuElement(activityOwner,getString(R.string.visual_preset) + ">", this);
				optionsMenu.addItem(visualPresetAction);
				optionsMenu.addItem(lookAheadOptionItem);
				optionsMenu.addItem(vibrateOnTouchOptionItem);
				optionsMenu.addItem(keyboardInMenuOptionItem);
				optionsMenu.addItem(languageOptionItem);
				optionsMenu.addItem(clearHighscoreOptionItem);
				optionsMenu.addItem(createAction(ActionMenuElement.BACK));

				// noAction = new ActionMenuElement(activityOwner,getString(R.string.no), 0, this, null, false, mainMenu, true);
				// yesAction = new ActionMenuElement(activityOwner,getString(R.string.yes), 0, this, null, false, mainMenu, true);
				fullResetItem = new SimpleMenuElementNew(getString(R.string.full_reset), resetScreen, this);
				eraseScreen.addItem(new TextMenuElement(activityOwner,getString(R.string.erase_text1)));
				eraseScreen.addItem(new TextMenuElement(activityOwner,getString(R.string.erase_text2)));
				eraseScreen.addItem(createEmptyLine(true));
				eraseScreen.addItem(createAction(ActionMenuElement.NO));
				eraseScreen.addItem(createAction(ActionMenuElement.YES));
				eraseScreen.addItem(fullResetItem);
				resetScreen.addItem(new TextMenuElement(activityOwner,getString(R.string.reset_text1)));
				resetScreen.addItem(new TextMenuElement(activityOwner,getString(R.string.reset_text2)));
				resetScreen.addItem(createEmptyLine(true));
				resetScreen.addItem(createAction(ActionMenuElement.NO));
				resetScreen.addItem(createAction(ActionMenuElement.YES));

				objectiveHelpScreen = new MenuScreen(getString(R.string.objective), helpMenu);
				objectiveHelpScreen.setIsTextScreen(true);
				objectiveHelpItem = new SimpleMenuElementNew(getString(R.string.objective), objectiveHelpScreen, this);
				objectiveHelpScreen.addItem(new TextMenuElement(activityOwner,Html.fromHtml(getString(R.string.objective_text))));
				objectiveHelpScreen.addItem(createAction(ActionMenuElement.BACK));

				keysHelpScreen = new MenuScreen(getString(R.string.keys), helpMenu);
				keysHelpScreen.setIsTextScreen(true);
				keysHelpItem = new SimpleMenuElementNew(getString(R.string.keys), keysHelpScreen, this);
				keysHelpScreen.addItem(new TextMenuElement(activityOwner,Html.fromHtml(getString(R.string.keyset_text))));
				keysHelpScreen.addItem(new ActionMenuElement(activityOwner,getString(R.string.back), ActionMenuElement.BACK, this));

				unlockingHelpScreen = new MenuScreen(getString(R.string.unlocking), helpMenu);
				unlockingHelpScreen.setIsTextScreen(true);
				unlockingHelpItem = new SimpleMenuElementNew(getString(R.string.unlocking), unlockingHelpScreen, this);
				unlockingHelpScreen.addItem(new TextMenuElement(activityOwner,Html.fromHtml(getString(R.string.unlocking_text))));
				unlockingHelpScreen.addItem(createAction(ActionMenuElement.BACK));

				highscoreHelpScreen = new MenuScreen(getString(R.string.highscores), helpMenu);
				highscoreHelpScreen.setIsTextScreen(true);
				highscoreHelpItem = new SimpleMenuElementNew(getString(R.string.highscores), highscoreHelpScreen, this);
				highscoreHelpScreen.addItem(new TextMenuElement(activityOwner,Html.fromHtml(getString(R.string.highscore_text))));
				highscoreHelpScreen.addItem(createAction(ActionMenuElement.BACK));

				optionsHelpScreen = new MenuScreen(getString(R.string.options), helpMenu);
				optionsHelpScreen.setIsTextScreen(true);
				optionsHelpItem = new SimpleMenuElementNew(getString(R.string.options), optionsHelpScreen, this);
				optionsHelpScreen.addItem(new TextMenuElement(activityOwner,Html.fromHtml(getString(R.string.options_text))));
				optionsHelpScreen.addItem(createAction(ActionMenuElement.BACK));

				helpMenu.addItem(objectiveHelpItem);
				helpMenu.addItem(keysHelpItem);
				helpMenu.addItem(unlockingHelpItem);
				helpMenu.addItem(highscoreHelpItem);
				helpMenu.addItem(optionsHelpItem);
				helpMenu.addItem(createAction(ActionMenuElement.BACK));

				aboutScreen.setIsTextScreen(true);
				aboutScreen.addItem(new TextMenuElement(activityOwner,Html.fromHtml(getString(R.string.about_text))));
				aboutScreen.addItem(createAction(ActionMenuElement.BACK));

				ingameScreen.addItem(continueAction);
				ingameScreen.addItem(ingameRestartAction);
				ingameScreen.addItem(new SimpleMenuElementNew(getString(R.string.options), optionsMenu, this));
				ingameScreen.addItem(new SimpleMenuElementNew(getString(R.string.help), helpMenu, this));
				ingameScreen.addItem(createAction(ActionMenuElement.PLAY_MENU));
				trainingSave = new ActionMenuElement(activityOwner,getString(R.string.checkpoint_save), this);
				trainingRetry = new ActionMenuElement(activityOwner,getString(R.string.checkpoint_retry), this);
				trainingRestart = new ActionMenuElement(activityOwner,getString(R.string.training_restart), this);
				trainingPauseMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.training_notice)));
				trainingPauseMenu.addItem(new ActionMenuElement(activityOwner,getString(R.string._continue), ActionMenuElement.CONTINUE, this));
				trainingPauseMenu.addItem(trainingSave);
				trainingPauseMenu.addItem(trainingRetry);
				trainingPauseMenu.addItem(trainingRestart);
				trainingPauseMenu.addItem(createAction(ActionMenuElement.PLAY_MENU));
				trainingResultTime = new TextMenuElement(activityOwner,"");
				trainingResultRetry = new ActionMenuElement(activityOwner,getString(R.string.checkpoint_retry), this);
				trainingResultRestart = new ActionMenuElement(activityOwner,getString(R.string.training_restart), this);
				trainingResultMenu.addItem(trainingResultTime);
				trainingResultMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.training_notice)));
				trainingResultMenu.addItem(trainingResultRetry);
				trainingResultMenu.addItem(trainingResultRestart);
				trainingResultMenu.addItem(createAction(ActionMenuElement.PLAY_MENU));
				editorTestTime=new TextMenuElement(activityOwner,"");
				editorTestPause.addItem(new TextMenuElement(activityOwner,getString(R.string.editor_test_notice)));
				editorTestPause.addItem(new EditorActionMenuElement(activityOwner,getString(R.string._continue), () -> {if(!editorRestoreFailed)getGDActivity().menuToGame();}));
				editorTestPause.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.restart), this::restartEditorTest));
				editorTestPause.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.editor_return), this::requestEditorReturn));
				editorTestResult.addItem(editorTestTime);
				editorTestResult.addItem(new TextMenuElement(activityOwner,getString(R.string.editor_test_notice)));
				editorTestResult.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.restart), this::restartEditorTest));
				editorTestResult.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.editor_return), this::requestEditorReturn));
				arcadePauseInfo=new TextMenuElement(activityOwner,"");
				arcadeResultInfo=new TextMenuElement(activityOwner,"");
				arcadePause.addItem(arcadePauseInfo);
				arcadePause.addItem(new TextMenuElement(activityOwner,getString(R.string.arcade_notice)));
				arcadePause.addItem(new EditorActionMenuElement(activityOwner,getString(R.string._continue),()->{if(!arcadeRestoreFailed)getGDActivity().menuToGame();}));
				arcadePause.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.restart),this::restartArcade));
				arcadePause.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.back),()->setCurrentMenu(playMenu,false)));
				arcadeResult.addItem(arcadeResultInfo);
				arcadeResult.addItem(new TextMenuElement(activityOwner,getString(R.string.arcade_notice)));
				arcadeResult.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.restart),this::restartArcade));
				arcadeResult.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.back),()->setCurrentMenu(playMenu,false)));
				speedrunPauseInfo = new TextMenuElement(activityOwner,"");
				speedrunResultInfo = new TextMenuElement(activityOwner,"");
				speedrunContinue = new ActionMenuElement(activityOwner,getString(R.string._continue), this);
				speedrunAbort = new ActionMenuElement(activityOwner,getString(R.string.speedrun_abort), this);
				speedrunPauseMenu.addItem(speedrunPauseInfo);
				speedrunPauseMenu.addItem(speedrunContinue);
				speedrunPauseMenu.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.speedrun_restart),this::requestSpeedrunRestart));
				speedrunPauseMenu.addItem(speedrunAbort);
				speedrunResultMenu.addItem(speedrunResultInfo);
				speedrunResultMenu.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.speedrun_splits),this::showSpeedrunSplits));
				speedrunResultMenu.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.speedrun_restart),this::requestSpeedrunRestart));
				speedrunResultMenu.addItem(createAction(ActionMenuElement.PLAY_MENU));
				nameAction = new ActionMenuElement(activityOwner,getString(R.string.name) + " - " + new String(nameChars), 0, this);
				okCommand = new Command(getString(R.string.ok), 4, 1);
				backCommand = new Command(getString(R.string.back), 2, 1);
				if(!rebuildingPresentation&&!installingPackPresentation)setCurrentMenu(mainMenu, false);

				// LevelsManager
				managerInstalledScreen = new InstalledLevelsMenuScreen(getString(R.string.installed_mods), managerScreen);
				managerDownloadScreen = new DownloadLevelsMenuScreen(getString(R.string.download_mods), managerScreen);
				// managerDownloadOptionsScreen = new MenuScreen(getString(R.string.download_options), managerDownloadScreen);

				/*managerInstalledScreen.setIsLevelsList(true);
				managerDownloadScreen.setIsLevelsList(true);*/

				// LevelsManager
				managerScreen.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.download_mods), this::openModCatalog));
				managerScreen.addItem(new SimpleMenuElementNew(getString(R.string.installed_mods), managerInstalledScreen, this));
				managerScreen.addItem(new EditorActionMenuElement(activityOwner,getString(R.string.pack_archive_list),()->ArchivedPacksDialog.open(getGDActivity())));
				managerScreen.addItem(createEmptyLine(true));
				// managerScreen.addItem(new ActionMenuElement(activityOwner,getString(R.string.install_mrg), this));
				managerScreen.addItem(new ActionMenuElement(activityOwner,getString(R.string.install_mrg), ActionMenuElement.SELECT_FILE, this));

				// LevelsManager installed
				// managerInstalledScreen.addItem(new TextMenuElement(activityOwner,getString(R.string.installed_levels_text)));

				// Level screen
				levelDetailToken=null;
				levelScreen = new MenuScreen(activityOwner,"",null);
				break;
		}
	}

	/*public void reloadLevels() {
		Loader loader = getLevelLoader();
		trackNames = loader.names;
		setUnlockedLevels();
	}*/

	protected ActionMenuElement createAction(int action) {
		int r;
		switch (action) {
			case ActionMenuElement.BACK:
				r = R.string.back;
				break;

			case ActionMenuElement.NO:
				r = R.string.no;
				break;

			case ActionMenuElement.YES:
				r = R.string.yes;
				break;

			case ActionMenuElement.EXIT:
				r = R.string.exit;
				break;

			case ActionMenuElement.OK:
				r = R.string.ok;
				break;

			case ActionMenuElement.PLAY_MENU:
				r = R.string.play_menu;
				break;

			case ActionMenuElement.GO_TO_MAIN:
				r = R.string.go_to_main;
				break;

			case ActionMenuElement.RESTART:
				r = R.string.restart;
				break;

			case ActionMenuElement.NEXT:
				r = R.string.next;
				break;

			case ActionMenuElement.CONTINUE:
				r = R.string._continue;
				break;

			case ActionMenuElement.LOAD:
				r = R.string.load_this_game;
				break;

			case ActionMenuElement.INSTALL:
				r = R.string.install_kb;
				break;

			case ActionMenuElement.DELETE:
				r = R.string.delete;
				break;

			case ActionMenuElement.RESTART_WITH_NEW_LEVEL:
				r = R.string.restart_with_new_level;
				break;

			case ActionMenuElement.SEND_LOGS:
				r = R.string.send_logs;
				break;

			default:
				return null;
		}

		return new ActionMenuElement(activityOwner,getString(r), action, this);
	}

	public EmptyLineMenuElement createEmptyLine(boolean beforeAction) {
		return new EmptyLineMenuElement(beforeAction ? 10 : 20);
	}

	public int getSelectedLevel() {
		return levelSelector.getSelectedOption();
	}

	public int getSelectedTrack() {
		return trackSelector.getSelectedOption();
	}

	// not sure about this name
	public boolean canStartTrack() {
		if (m_SZ) {
			m_SZ = false;
			return true;
		} else {
			return false;
		}
	}

	/** The game thread captures the finished race; all result view construction is on UI. */
	private void beginClassicFinish(GDActivity gd){
		final LevelsManager manager=gd.levelsManager;
		final Level expected=level;
		final long packId=expected.getId(),time=lastTrackTime;
		final int group=levelIndex,index=track,league=leagueSelector.getSelectedOption();
		gd.runOnUiThread(()->{
			if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||
					gd.levelsManager!=manager||!gd.isMenuShown()||!finishReadInFlight)return;
			finishedMenu.clear();
			finishedMenu.addItem(new TextMenuElement(activityOwner,finishedTime));
			finishedMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.please_wait)));
			setCurrentMenuInternal(finishedMenu,false,true);
			requestClassicFinishScores(gd,manager,expected,packId,group,index,league,time);
		});
	}

	private boolean currentFinishRead(GDActivity gd,LevelsManager manager){
		return gd.alive&&!gd.isFinishing()&&!gd.isDestroyed()&&gd.menu==this&&
				gd.levelsManager==manager&&gd.isMenuShown()&&currentMenu==finishedMenu&&finishReadInFlight;
	}

	/** Keep this mandatory read on the game mailbox, separate from replaceable browsing reads. */
	private void requestClassicFinishScores(GDActivity gd,LevelsManager manager,Level expected,
			long packId,int group,int index,int league,long time){
		if(!currentFinishRead(gd,manager))return;
		menuLoop.submitRequired(()->{
			if(!currentFinishRead(gd,manager))return;
			HighScores loaded=null;
			long begin=System.nanoTime();
			try{
				if(expected==manager.getCurrentLevel())
					loaded=manager.getHighScoresForPack(packId,group,index);
			}catch(RuntimeException e){logDebug("Finish score read failed");}
			finally{reportFinishStage(scoreReadProbe,"score read",begin);}
			final HighScores scores=loaded;
			gd.runOnUiThread(()->{
				if(!currentFinishRead(gd,manager))return;
				if(scores==null||expected!=manager.getCurrentLevel()||scores.getLevelId()!=packId||
						scores.getLevel()!=group||scores.getTrack()!=index){
					new AlertDialog.Builder(gd).setTitle(R.string.error).setMessage(R.string.finish_read_failed)
						.setCancelable(false)
						.setPositiveButton(R.string.ok,(d,w)->{if(gd.ownsLiveUi()&&currentFinishRead(gd,manager))requestClassicFinishScores(gd,manager,expected,packId,group,index,league,time);})
						.setNegativeButton(R.string.exit,(d,w)->{if(currentFinishRead(gd,manager)&&gd.ownsLiveUi()){gd.exiting=true;gd.destroyApp(false);}}).show();
					return;
				}
				currentScores=scores;
				int place=scores.getPlace(league,time);
				if(place>=0&&place<=2){
					finishedMenu.clear();
					HighScoreTextMenuElement placeText=new HighScoreTextMenuElement(activityOwner,"");
					placeText.setText(getStringArray(R.array.finished_places)[place]);
					placeText.setMedal(true,place);
					finishedMenu.addItem(placeText);
					finishedMenu.addItem(new TextMenuElement(activityOwner,finishedTime));
					finishConfirmAction=createAction(ActionMenuElement.OK);
					finishedMenu.addItem(finishConfirmAction);
					finishedMenu.addItem(nameAction);
					finishedMenu.highlightElement();
					finishReadInFlight=false;wakeLoop();
				}else{
					// Transfer the gate without admitting a race start between read and commit.
					finishProgressInFlight=true;
					finishReadInFlight=false;
					saveCompletedTrack(null,league);
				}
			});
		});
	}

	/** Only the exact confirmation action for this finish may accept a score. */
	private void requestFinishScore(GDActivity gd,ActionMenuElement confirmed){
		gd.runOnUiThread(()->{
			if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||
					!gd.isMenuShown()||currentMenu!=finishedMenu||isPackSwitchInFlight()||
					confirmed!=finishConfirmAction||currentScores==null)return;
			final LevelsManager manager=gd.levelsManager;
			final HighScores displayed=currentScores;
			final int league=leagueSelector.getSelectedOption();
			final long time=lastTrackTime;
			if(displayed.getLevelId()!=manager.getCurrentId()||displayed.getLevel()!=levelIndex||
					displayed.getTrack()!=track||displayed.getPlace(league,time)>=3)return;
			final String name=new String(nameChars,StandardCharsets.UTF_8);
			finishConfirmAction=null;
			saveCompletedTrack(name,league);
		});
	}

	/** Apply the legacy unlock calculation once, then atomically persist score and progress.
	 * Do not publish success or allow teardown to save the uncommitted live selectors.
	 */
	private void saveCompletedTrack(String scoreName,int scoreLeague) {
		finishProgressInFlight=true;
		cancelTrackStart();invalidateMenuReads();
		leagueCompleted = false;
		final HighScores displayed=currentScores;
		final long scoreTime=lastTrackTime;
		final java.util.ArrayList<MenuElement> resultItems=new java.util.ArrayList<>();
		finishedMenu.clear();
		finishedMenu.addItem(new TextMenuElement(activityOwner,finishedTime));
		finishedMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.please_wait)));

		byte byte0 = -1;
		// logDebug("trackSelector.getUnlockedCount() = " + trackSelector.getUnlockedCount());
		// logDebug("trackSelector.getSelectedOption() = " + trackSelector.getSelectedOption());

		// {
		// int unlockedTracks = trackSelector.getUnlockedCount();
		// int selectedTrack = trackSelector.getSelectedOption();
		// int selectedLevel = levelSelector.getSelectedOption();
		// int unlockedInLevel = level.getUnlocked(selectedLevel);

		// logDebug("unlockedTracks (trackSelector) = " + trackSelector.getUnlockedCount());
		// logDebug("selectedTrack (trackSelector) = " + selectedTrack);
		// logDebug("selectedLevel (levelSelector) = " + levelSelector.getSelectedOption());
		// logDebug("unlockedInLevel (level.getUnlocked()) = " + level.getUnlocked(levelSelector.getSelectedOption()));

		if (trackSelector.getUnlockedCount() >= trackSelector.getSelectedOption()) {
			trackSelector.setUnlockedCount(
					trackSelector.getSelectedOption() + 1 >= level.getUnlocked(levelSelector.getSelectedOption())
							? trackSelector.getSelectedOption() + 1
							: level.getUnlocked(levelSelector.getSelectedOption())
			);
			level.setUnlocked(levelSelector.getSelectedOption(),
					trackSelector.getUnlockedCount() >= level.getUnlocked(levelSelector.getSelectedOption())
							? trackSelector.getUnlockedCount()
							: level.getUnlocked(levelSelector.getSelectedOption())
			);
		}
		// }

		// Completed league
		if (trackSelector.getSelectedOption() == trackSelector.getOptionCount()) {
			leagueCompleted = true;
			switch (levelSelector.getSelectedOption()) {
				default:
					break;

				case 0:
					if (level.getUnlockedLeagues() < 1) {
						byte0 = 1;
						level.setUnlockedLeagues(1);
						// leaguesUnlockedCount = 1;
						leagueSelector.setUnlockedCount(level.getUnlockedLeagues());
					}
					break;

				case 1:
					if (level.getUnlockedLeagues() < 2) {
						byte0 = 2;
						level.setUnlockedLeagues(2);
						// leaguesUnlockedCount = 2;
						leagueSelector.setUnlockedCount(level.getUnlockedLeagues());
					}
					break;

				case 2:
					if (level.getUnlockedLeagues() < 3) {
						byte0 = 3;
						level.setUnlockedLeagues(3);
						leagueSelector.setOptions(fullLeaguesList);
						leagues = fullLeaguesList;
						leagueSelector.setUnlockedCount(level.getUnlockedLeagues());
					}
					break;
			}

			levelSelector.setUnlockedCount(levelSelector.getUnlockedCount() + 1);

			int newUnlocked = level.getUnlocked(levelSelector.getSelectedOption()) + 1,
					tracksCount = level.getCount(levelSelector.getSelectedOption());

			if (newUnlocked > tracksCount)
				newUnlocked = tracksCount;

			level.setUnlocked(levelSelector.getSelectedOption(), newUnlocked);
			if (level.getUnlocked(levelSelector.getUnlockedCount()) == -1) {
				level.setUnlocked(levelSelector.getUnlockedCount(), 0);
			}
			// if (unlockedTracks[levelSelector.getUnlockedCount()] == -1)
			//	unlockedTracks[levelSelector.getUnlockedCount()] = 0;
		} else {
			trackSelector.setSelectedOption(trackSelector.getSelectedOption()+1);
			selectedTrack[levelSelector.getSelectedOption()]=trackSelector.getSelectedOption();
		}

		// int completedCount = _bbII(levelSelector.getSelectedOption());
		int completedCount = level.getUnlocked(levelSelector.getSelectedOption()); // TODO test
		resultItems.add(new TextMenuElement(activityOwner,Html.fromHtml(String.format(getString(R.string.tracks_completed_tpl),
				completedCount, trackNames[levelSelector.getSelectedOption()].length, difficultyLevels[levelSelector.getSelectedOption()]))));

		if (!leagueCompleted) {
			ingameRestartAction.setText(getString(R.string.restart) + ": " + getLevelLoader().getLevelName(levelSelector.getSelectedOption(), trackSelector.getSelectedOption()));
			nextAction.setText(getString(R.string.next) + ": " + getLevelLoader().getLevelName(levelIndex, track + 1));

		} else {
			// League completed
			if (levelSelector.getSelectedOption() < levelSelector.getOptionCount()) {
				levelSelector.setSelectedOption(levelSelector.getSelectedOption() + 1);
				trackSelector.setSelectedOption(0);
				trackSelector.setUnlockedCount(level.getUnlocked(levelSelector.getSelectedOption()));
			}

			if (byte0 != -1) {
				resultItems.add(new TextMenuElement(activityOwner,getString(R.string.congratulations) + leagues[byte0]));
				if (byte0 == 3)
					resultItems.add(new TextMenuElement(activityOwner,getString(R.string.enjoy)));
			} else {
				boolean flag = true;
				for (int i1 = 0; i1 < 3; i1++)
					if (level.getUnlocked(i1) != getLevelLoader().names[i1].length - 1)
						flag = false;

				if (!flag)
					resultItems.add(new TextMenuElement(activityOwner,getString(R.string.level_completed_text)));
			}
		}

		if (!leagueCompleted)
			resultItems.add(nextAction);

		finishedRestartAction.setText(getString(R.string.restart) + ": " + getLevelLoader().getLevelName(levelIndex, track));
		resultItems.add(finishedRestartAction);
		resultItems.add(createAction(ActionMenuElement.PLAY_MENU));

		// Only the pending state is visible until the transaction commits.
		setCurrentMenuInternal(finishedMenu,false,true);
		final GDActivity gd=getGDActivity();
		final LevelsManager manager=gd.levelsManager;
		final Level expected=level;
		final Level snapshot=captureFinishProgress();
		final byte[] playerName=nameChars.clone();
		final int unlockedLeague=byte0;
		gd.runOnUiThread(()->persistClassicFinish(gd,manager,expected,snapshot,displayed,scoreLeague,scoreName,scoreTime,playerName,unlockedLeague,resultItems));
	}

	/** The result's progress is captured once; only the private snapshot goes to storage. */
	private synchronized Level captureFinishProgress(){
		level.setUnlockedLeagues(leagueSelector.getUnlockedCount());
		level.setUnlockedLevels(levelSelector.getUnlockedCount());
		level.setSelectedLevel(levelSelector.getSelectedOption());
		level.setSelectedTrack(trackSelector.getSelectedOption());
		level.setSelectedLeague(leagueSelector.getSelectedOption());
		Level snapshot=new Level();
		snapshot.setId(level.getId());
		snapshot.setUnlocked(level.getUnlockedEasy(),level.getUnlockedMedium(),level.getUnlockedHard(),level.getUnlockedEndless());
		snapshot.setUnlockedLeagues(level.getUnlockedLeagues());
		snapshot.setUnlockedLevels(level.getUnlockedLevels());
		snapshot.setSelectedLevel(level.getSelectedLevel());
		snapshot.setSelectedTrack(level.getSelectedTrack());
		snapshot.setSelectedLeague(level.getSelectedLeague());
		return snapshot;
	}
	private void persistClassicFinish(GDActivity gd,LevelsManager manager,Level expected,Level snapshot,
			HighScores displayed,int scoreLeague,String scoreName,long scoreTime,
			byte[] playerName,int unlockedLeague,java.util.List<MenuElement> resultItems){
		if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||gd.levelsManager!=manager||
				!finishProgressInFlight||currentMenu!=finishedMenu)return;
		final ProgressDialog progress=ProgressDialog.show(gd,getString(R.string.finished),
				getString(R.string.please_wait),true,false);
		menuLoop.submitRequired(()->{
			HighScores saved=null;
			long begin=System.nanoTime();
			try{
				if(gd.alive&&gd.menu==this&&gd.levelsManager==manager&&currentMenu==finishedMenu&&finishProgressInFlight)
					saved=manager.persistClassicFinish(expected,snapshot,displayed,scoreLeague,scoreName,scoreTime);
			}catch(RuntimeException e){logDebug("Classic finish transaction failed");}
			finally{reportFinishStage(scoreName==null?progressWriteProbe:scoreWriteProbe,
					scoreName==null?"progress write":"score write",begin);}
			final HighScores result=saved;
			// Preferences are not part of SQLite. Their failure must never retry an already committed score.
			if(result!=null){
				try{Settings.setName(playerName);}
				catch(RuntimeException e){logDebug("Finish name preference failed");}
			}
			gd.runOnUiThread(()->{
				if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||gd.levelsManager!=manager)return;
				progress.dismiss();
				if(currentMenu!=finishedMenu||!finishProgressInFlight)return;
				if(result==null){
					new AlertDialog.Builder(gd).setTitle(R.string.error).setMessage(R.string.finish_transaction_failed)
						.setCancelable(false)
						.setPositiveButton(R.string.ok,(d,w)->{if(gd.ownsLiveUi()&&gd.menu==this&&gd.levelsManager==manager&&currentMenu==finishedMenu&&finishProgressInFlight)persistClassicFinish(gd,manager,expected,snapshot,displayed,scoreLeague,scoreName,scoreTime,playerName,unlockedLeague,resultItems);})
						.setNegativeButton(R.string.exit,(d,w)->{if(gd.ownsLiveUi()&&gd.menu==this&&gd.levelsManager==manager&&currentMenu==finishedMenu&&finishProgressInFlight){gd.exiting=true;gd.destroyApp(false);}}).show();
					return;
				}
				currentScores=result;
				finishedMenu.clear();
				finishedMenu.addItem(new TextMenuElement(activityOwner,Html.fromHtml("<b>" + getString(R.string.time) + "</b>: " + finishedTime)));
				String[] scores=result.getScores(scoreLeague);
				for(int k=0;k<scores.length;k++)
					if(scores[k]!=null)finishedMenu.addItem(new TextMenuElement(activityOwner,""+(k+1)+". "+scores[k]));
				for(MenuElement item:resultItems)finishedMenu.addItem(item);
				finishedMenu.highlightElement();
				finishProgressInFlight=false;wakeLoop();
				if(unlockedLeague!=-1)showAlert(getString(R.string.league_unlocked),
						getString(R.string.league_unlocked_text)+leagues[unlockedLeague],null);
			});
		});
	}

	//public void _hvV() {
	//	getGDActivity().m_di.postInvalidate();
	//}

	/* public int getGameViewScaledHeight() {
		return getGDView().getScaledHeight();
	}

	public int getGameViewScaledWidth() {
		return getGDView().getScaledWidth();
	} */

	private void restartArcade(){
		final GDActivity gd=getGDActivity();
		final Loader loader=getLevelLoader();
		final MenuScreen screen=currentMenu;
		final long generation=trackStartGeneration.incrementAndGet();
		menuLoop.submit(()->gd.runOnUiThread(()->{
			if(validModeStart(gd,loader,screen,generation)&&gd.isArcadeMode()&&!arcadeRestoreFailed){
				m_SZ=true;gd.menuToGame();
			}
		}));
	}
	private String arcadeSummary(){
		GDActivity gd=getGDActivity();
		String summary=gd.getString(R.string.arcade_summary,gd.getArcadeSpeed(),gd.getArcadeRecoveries());
		return arcadeOriginal==null?summary:summary+"\n"+gd.getString(R.string.arcade_seed,arcadeSeed)+"\n"+gd.getResources().getStringArray(R.array.arcade_difficulties)[arcadeDifficulty];
	}
	private void chooseArcade(boolean randomTrack){
		GDActivity gd=getGDActivity();
		final int group=levelSelector.getSelectedOption(),track=trackSelector.getSelectedOption(),league=leagueSelector.getSelectedOption();
		if((!randomTrack&&(group>levelSelector.getUnlockedCount()||track>trackSelector.getUnlockedCount()))||league>leagueSelector.getUnlockedCount()){
			showAlert(getString(R.string.app_name),getString(R.string.complete_to_unlock),null);return;
		}
		final Loader loader=getLevelLoader();
		final long generation=trackStartGeneration.incrementAndGet();
		gd.runOnUiThread(()->{
			if(!validTrackStart(gd,loader,playMenu,generation,group,track,league))return;
			final int[] choice={1};
			new android.app.AlertDialog.Builder(gd).setTitle(R.string.arcade_mode)
				 .setSingleChoiceItems(R.array.arcade_rules,choice[0],(dialog,index)->choice[0]=index)
				.setNegativeButton(android.R.string.cancel,null)
				.setPositiveButton(android.R.string.ok,(dialog,which)->{
					org.happysanta.gd.Game.ArcadeRules rules=org.happysanta.gd.Game.ArcadeRules.fromChoice(choice[0]);
					if(!validTrackStart(gd,loader,playMenu,generation,group,track,league))return;
					if(randomTrack){chooseRandomArcade(rules,league,loader,generation,group,track);return;}
					menuLoop.submit(()->{
						if(!validTrackStart(gd,loader,playMenu,generation,group,track,league))return;
						try{
							Loader.Selection prepared=loader.prepareSelection(group,track);
							gd.runOnUiThread(()->{
								if(!validTrackStart(gd,loader,playMenu,generation,group,track,league)||!loader.commitSelection(prepared))return;
								gd.startArcade(rules);
								gd.physEngine._avV();gd.physEngine.setLeague(league);
								m_SZ=true;gd.menuToGame();
							});
						}catch(InvalidTrackException e){
							gd.runOnUiThread(()->{
								if(validTrackStart(gd,loader,playMenu,generation,group,track,league))
									showAlert(getString(R.string.oops),getString(R.string.e_level_damaged),null);
							});
						}
					});
				}).show();
		});
	}

	/** All settings are drafts until the user confirms a valid signed 64-bit seed. */
	private void chooseRandomArcade(org.happysanta.gd.Game.ArcadeRules rules,int league,Loader loader,long generation,int group,int track){
		GDActivity gd=getGDActivity();
		if(!validTrackStart(gd,loader,playMenu,generation,group,track,league))return;
		android.widget.LinearLayout layout=new android.widget.LinearLayout(gd);
		layout.setOrientation(android.widget.LinearLayout.VERTICAL);
		int pad=Math.round(20*gd.getResources().getDisplayMetrics().density);
		layout.setPadding(pad,pad/2,pad,pad/2);
		android.widget.TextView seedLabel=new android.widget.TextView(gd);
		seedLabel.setText(R.string.arcade_seed_input);layout.addView(seedLabel);
		android.widget.EditText seed=new android.widget.EditText(gd);
		seed.setSingleLine(true);
		seed.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
		seed.setText(Long.toString(new java.util.Random().nextLong()));layout.addView(seed);
		android.widget.Button shuffle=new android.widget.Button(gd);
		shuffle.setText(R.string.arcade_shuffle_seed);
		shuffle.setOnClickListener(v->seed.setText(Long.toString(new java.util.Random().nextLong())));
		layout.addView(shuffle);
		android.widget.TextView difficultyLabel=new android.widget.TextView(gd);
		difficultyLabel.setText(R.string.arcade_difficulty);layout.addView(difficultyLabel);
		android.widget.Spinner difficulty=new android.widget.Spinner(gd);
		android.widget.ArrayAdapter<String> adapter=new android.widget.ArrayAdapter<>(gd,android.R.layout.simple_spinner_item,
				gd.getResources().getStringArray(R.array.arcade_difficulties));
		adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
		difficulty.setAdapter(adapter);difficulty.setSelection(1);layout.addView(difficulty);
		android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(gd).setTitle(R.string.arcade_random)
				.setView(layout).setNegativeButton(android.R.string.cancel,null)
				.setPositiveButton(android.R.string.ok,null).create();
		dialog.setOnShowListener(ignored->dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
			final long value;
			try{value=Long.parseLong(seed.getText().toString().trim());}
			catch(NumberFormatException e){seed.setError(gd.getString(R.string.arcade_seed_invalid));return;}
			final int profile=difficulty.getSelectedItemPosition();
			if(!validTrackStart(gd,loader,playMenu,generation,group,track,league)){dialog.dismiss();return;}
			menuLoop.submit(()->{
				if(validTrackStart(gd,loader,playMenu,generation,group,track,league))
					startRandomArcade(rules,league,value,profile,loader,generation,group,track);
			});
			dialog.dismiss();
		}));
		dialog.show();
	}

	/** Generated geometry lives only inside the isolated arcade session. */
	private void startRandomArcade(org.happysanta.gd.Game.ArcadeRules rules,int league,long seed,int difficulty,Loader loader,long generation,int group,int track){
		GDActivity gd=getGDActivity();
		if(arcadeOriginal!=null||loader.levels==null)return;
		final int profile=org.happysanta.gd.Levels.EditorGeometry.normalizeDifficulty(difficulty);
		try{
			int[] xy=org.happysanta.gd.Levels.EditorGeometry.generate(seed,profile);
			int count=xy.length/2,start=4,finish=count-5;
			if(!org.happysanta.gd.Levels.EditorGeometry.markers(xy,start,finish,xy[start*2+1]+15,xy[finish*2+1]))
				throw new IllegalStateException("Invalid generated track");
			org.happysanta.gd.Levels.Level temp=new org.happysanta.gd.Levels.Level();
			temp.levelName=gd.getString(R.string.arcade_random);
			temp.startX=xy[start*2]*8192;temp.startY=(xy[start*2+1]+15)*8192;
			temp.finishX=xy[finish*2]*8192;temp.finishY=xy[finish*2+1]*8192;
			temp.pointsCount=count;temp.points=new int[count][2];
			for(int i=0;i<count;i++){temp.points[i][0]=xy[i*2]*8192;temp.points[i][1]=xy[i*2+1]*8192;}
			Loader.Selection prepared=loader.prepareTemporary(temp);
			gd.runOnUiThread(()->{
				if(!validTrackStart(gd,loader,playMenu,generation,group,track,league)||arcadeOriginal!=null)return;
				int originalLeague=gd.physEngine.getLeague();
				Loader.RestorePoint original=loader.commitTemporary(prepared);
				if(original==null)return;
				arcadeOriginalLeague=originalLeague;arcadeSeed=seed;arcadeDifficulty=profile;
				arcadeRestoreFailed=false;arcadeOriginal=original;
				gd.startArcade(rules);
				gd.physEngine._avV();gd.physEngine.setLeague(league);
				m_SZ=true;gd.menuToGame();
			});
		}catch(Exception e){
			gd.runOnUiThread(()->{
				if(validTrackStart(gd,loader,playMenu,generation,group,track,league))
					showAlert(getString(R.string.oops),getString(R.string.e_level_damaged),null);
			});
		}
	}
	private void restoreRandomArcade(MenuScreen target){
		GDActivity gd=getGDActivity();
		if(arcadeOriginal==null)return;
		long begin=System.nanoTime();
		try{
			if(!getLevelLoader().restoreTemporary(arcadeOriginal))throw new IllegalStateException("Stale temporary session");
			gd.physEngine.setLeague(arcadeOriginalLeague);
			gd.restart(false);gd.physEngine._casevV();
			arcadeOriginal=null;arcadeRestoreFailed=false;m_SZ=false;
			gd.setTrainingMode(false);
			setCurrentMenu(target,false);
		}catch(Exception e){
			// Fail closed: the generated geometry must never become a normal race.
			arcadeRestoreFailed=true;
			setCurrentMenu(arcadePause,false);
			gd.runOnUiThread(()->{
				if(gd.alive&&!gd.isFinishing()&&!gd.isDestroyed())
					showAlert(getString(R.string.error),getString(R.string.editor_restore_failed),null);
			});
		}finally{reportFinishStage(arcadeRestoreProbe,"arcade restore",begin);}
	}

	public void requestEditorTest(org.happysanta.gd.Levels.LevelPackEditor.Track track,MenuScreen returnScreen) {
		final GDActivity gd=getGDActivity();
		final Loader loader=getLevelLoader();
		final long generation=trackStartGeneration.incrementAndGet();
		// Controller supplies a private copy of the validated draft, not the live editor model.
		menuLoop.submit(()->{
			if(!validModeStart(gd,loader,returnScreen,generation)||gd.isEditorTest()||editorOriginal!=null)return;
			try{
				org.happysanta.gd.Levels.Level temp=new org.happysanta.gd.Levels.Level();
				temp.levelName=track.name;
				temp.startX=track.points.get(track.startIndex).x*8192;
				temp.finishX=track.points.get(track.finishIndex).x*8192;
				temp.startY=track.startY*8192;temp.finishY=track.finishY*8192;
				temp.points=new int[track.points.size()][2];temp.pointsCount=track.points.size();
				for(int i=0;i<track.points.size();i++){
					temp.points[i][0]=track.points.get(i).x*8192;temp.points[i][1]=track.points.get(i).y*8192;
				}
				Loader.Selection prepared=loader.prepareTemporary(temp);
				gd.runOnUiThread(()->{
					if(!validModeStart(gd,loader,returnScreen,generation)||gd.isEditorTest()||editorOriginal!=null)return;
					int originalLeague=gd.physEngine.getLeague();
					Loader.RestorePoint original=loader.commitTemporary(prepared);
					if(original==null)return;
					editorOriginalLeague=originalLeague;editorReturn=returnScreen;
					editorRestoreFailed=false;editorOriginal=original;
					gd.setEditorTest(true);
					gd.physEngine._avV();gd.physEngine.setLeague(originalLeague);
					m_SZ=true;gd.menuToGame();
				});
			}catch(Exception e){
				gd.runOnUiThread(()->{
					if(validModeStart(gd,loader,returnScreen,generation))
						showAlert(getString(R.string.error),getString(R.string.editor_validation_failed),null);
				});
			}
		});
	}
	private void restartEditorTest(){
		final GDActivity gd=getGDActivity();
		final Loader loader=getLevelLoader();
		final MenuScreen screen=currentMenu;
		final long generation=trackStartGeneration.incrementAndGet();
		menuLoop.submit(()->gd.runOnUiThread(()->{
			if(validModeStart(gd,loader,screen,generation)&&gd.isEditorTest()&&!editorRestoreFailed){
				m_SZ=true;gd.menuToGame();
			}
		}));
	}
	private void requestEditorReturn(){menuLoop.submit(this::restoreEditorOriginal);}
	private void restoreEditorOriginal(){
		GDActivity gd=getGDActivity();
		if(editorOriginal==null)return;
		long begin=System.nanoTime();
		try{
			if(!getLevelLoader().restoreTemporary(editorOriginal))throw new IllegalStateException("Stale temporary session");
			gd.physEngine.setLeague(editorOriginalLeague);
			gd.restart(false);
			gd.physEngine._casevV();
			gd.setEditorTest(false);
			editorOriginal=null;m_SZ=false;
			if(editorReturn!=null)setCurrentMenu(editorReturn,false);
		}catch(Exception e){
			// Fail closed: never let a temporary track enter normal progression.
			editorRestoreFailed=true;
			setCurrentMenu(editorTestPause,false);
			gd.runOnUiThread(()->{
				if(gd.alive&&!gd.isFinishing()&&!gd.isDestroyed())
					showAlert(getString(R.string.error),getString(R.string.editor_restore_failed),null);
			});
		}finally{reportFinishStage(editorRestoreProbe,"editor restore",begin);}
	}

	private final org.happysanta.gd.Game.SlowFrameProbe arcadeRestoreProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe editorRestoreProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe[] menuProbes={
		new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L),
		new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L),
		new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L),
		new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L),
		new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L)
	};
	private final org.happysanta.gd.Game.SlowFrameProbe scoreReadProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe scoreWriteProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe scoreClearProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe progressWriteProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe packPrepareProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe packPublishProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe languagePublishProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe palettePublishProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe resetPrepareProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private final org.happysanta.gd.Game.SlowFrameProbe resetPublishProbe=new org.happysanta.gd.Game.SlowFrameProbe(30_000_000L,2_000_000_000L);
	private static void reportFinishStage(org.happysanta.gd.Game.SlowFrameProbe probe,String stage,long begin){
		long end=System.nanoTime();
		if(probe.shouldReport(end,end-begin))
			android.util.Log.w("GDPerf",stage+" ms="+((end-begin)/1_000_000L));
	}
	public void showMenu(int k) {
		long prepareBegin=System.nanoTime();
		logDebug("[Menu] showMenu()");
		// k = 2;

		GDActivity gd = getGDActivity();
		GameView view = getGDView();
		Loader loader = getLevelLoader();

		m_blZ = false;
		menuDisabled = false;
		switch (k) {
			case 0: // Just started
				setCurrentMenu(mainMenu, false);
				gd.physEngine._casevV();
				m_SZ = true;
				break;

			case 1: // Ingame
				if(gd.isEditorTest()){m_SZ=false;setCurrentMenu(editorTestPause,false);break;}
				if(gd.isArcadeMode()){m_SZ=false;arcadePauseInfo.setText(arcadeSummary());setCurrentMenu(arcadePause,false);break;}
				SpeedrunSession pausedRun=gd.getSpeedrun();
				if(pausedRun!=null){
					m_SZ=false;
					pausedRun.pause(GDActivity.speedrunNow());
					speedrunPauseInfo.setText(speedrunSummary(pausedRun, false));
					setCurrentMenu(speedrunPauseMenu, false);
					break;
				}
				levelIndex = levelSelector.getSelectedOption();
				track = trackSelector.getSelectedOption();
				ingameRestartAction.setText(getString(R.string.restart) + ": " + loader.getLevelName(levelIndex, track));
				m_SZ = false;
				ingameScreen.resetHighlighted();
				setCurrentMenu(gd.isTrainingMode() ? trainingPauseMenu : ingameScreen, false);
				break;

			case 2: // Finished
				// Freeze the completed race before exposing any menu actions.
				finishReadInFlight=true;
				finishConfirmAction=null;
				currentScores=null;
				levelIndex=levelSelector.getSelectedOption();
				track=trackSelector.getSelectedOption();
				finishedTime=getDurationString(lastTrackTime);
				break;

			case 3: // Training finish: no score or unlock writes.
				if(gd.isEditorTest()){editorTestTime.setText(getString(R.string.time)+": "+getDurationString(lastTrackTime));setCurrentMenu(editorTestResult,false);break;}
				if(gd.isArcadeMode()){arcadeResultInfo.setText(arcadeSummary()+"\n"+getString(R.string.time)+": "+getDurationString(lastTrackTime));setCurrentMenu(arcadeResult,false);break;}
				levelIndex = levelSelector.getSelectedOption();
				track = trackSelector.getSelectedOption();
				trainingResultTime.setText(getString(R.string.time) + ": " + getDurationString(lastTrackTime));
				setCurrentMenu(trainingResultMenu, false);
				break;

			case 4:
				speedrunResultInfo.setText(speedrunSummary(gd.getSpeedrun(), true));
				setCurrentMenu(speedrunResultMenu, false);
				break;

			default:
				setCurrentMenu(mainMenu, false);
				break;
		}

		long l1 = System.currentTimeMillis();
		view.drawTimer = false;
		long nextTick=System.nanoTime();
		gd.physEngine._charvV();
		gd.gameToMenu();
		if(k==2)beginClassicFinish(gd);
		long prepareEnd=System.nanoTime();
		if(k>=0&&k<menuProbes.length&&menuProbes[k].shouldReport(prepareEnd,prepareEnd-prepareBegin))
			android.util.Log.w("GDPerf","menu prepare type="+k+" ms="+((prepareEnd-prepareBegin)/1_000_000L));

		while(true){
			long observed=menuLoop.version();
			if(!gd.isMenuShown()||!gd.alive||currentMenu==null)break;
			if(gd.m_cZ){
				menuLoop.awaitChange(observed,250_000_000L);
				nextTick=System.nanoTime();
				continue;
			}
			Runnable pending=menuLoop.take(!isPackSwitchInFlight());
			if(pending!=null){
				pending.run();
				// Recheck lifecycle and screen before touching physics.
				continue;
			}
			if(isPackSwitchInFlight()){menuLoop.awaitChange(observed,250_000_000L);nextTick=System.nanoTime();continue;}
			if(gd.physEngine!=null&&gd.physEngine._gotovZ()){
				long now=System.nanoTime();
				long remaining=nextTick-now;
				if(remaining>0){
					menuLoop.awaitChange(observed,remaining);
					continue;
				}
				nextTick=now+50_000_000L;
				if(!gd.isMenuShown()||!gd.alive||gd.m_cZ||currentMenu==null)continue;
				int result=gd.physEngine._dovI();
				if(result!=0&&result!=4){
					try{gd.physEngine._doZV(true);}catch(NullPointerException ignored){}
				}
				gd.physEngine._charvV();
			}else{
				menuLoop.awaitChange(observed,250_000_000L);
				nextTick=System.nanoTime();
			}
		}
		menuLoop.clear();

		logDebug("[Menu.showMenu] out loop");

		gd.m_forJ += System.currentTimeMillis() - l1;
		if (view != null)
			view.drawTimer = true;

		if (currentMenu == null && gd != null) {
			logDebug("[Menu.showMenu] currentMenu == null, set alive = false");
			gd.exiting = true;
			gd.alive = false;
		}
	}

	public synchronized void draw(Canvas g1) {
		if (currentMenu != null && !m_blZ) {
			getGDView().drawGame(g1);
			drawBackgroundColor(g1);
			// currentMenu.draw(g1);
		}
	}

	private void drawBackgroundColor(Canvas g1) {
		g1.drawRect(0, 0, getGDView().getScaledWidth(), getGDView().getScaledHeight(), bgPaint);
	}

	public void _tryIV(int k) {
		// logDebug("_tryIV k = " + k);
		if (getGDView().getGameAction(k) != 8)
			keyPressed(k);
	}

	public void keyPressed(int k) {
		if (currentMenu != null && !menuDisabled&&!isPackSwitchInFlight())
			switch (getGDView().getGameAction(k)) {
				case MenuScreen.KEY_UP: // up
					currentMenu.performAction(MenuScreen.KEY_UP);
					return;

				case MenuScreen.KEY_DOWN: // down
					currentMenu.performAction(MenuScreen.KEY_DOWN);
					return;

				case MenuScreen.KEY_FIRE: // fire
					currentMenu.performAction(MenuScreen.KEY_FIRE);
					return;

				case MenuScreen.KEY_RIGHT: // right
					currentMenu.performAction(MenuScreen.KEY_RIGHT);
					if (currentMenu == highScoreMenu) {
						selectedLeague++;
						if (selectedLeague > leagueSelector.getUnlockedCount())
							selectedLeague = leagueSelector.getUnlockedCount();
						showHighScoreMenu(selectedLeague);
						return;
					}
					break;

				case MenuScreen.KEY_LEFT: // left
					currentMenu.performAction(MenuScreen.KEY_LEFT);
					if (currentMenu != highScoreMenu)
						break;
					selectedLeague--;
					if (selectedLeague < 0)
						selectedLeague = 0;
					showHighScoreMenu(selectedLeague);
					break;
			}
	}

	public void onCommand(Command command) {
		if (command == okCommand) {
			ok();
		} else if (command == backCommand && currentMenu != null) {
			back();
		}
	}

	public void back() {
		if(isPackSwitchInFlight())return;
		cancelTrackStart();
		if(currentMenu==editorTestPause){if(editorRestoreFailed)requestEditorReturn();else getGDActivity().menuToGame();return;}
		if(currentMenu==editorTestResult){requestEditorReturn();return;}
		if(currentMenu==arcadePause){if(arcadeRestoreFailed)setCurrentMenu(playMenu,false);else getGDActivity().menuToGame();return;}
		if(currentMenu==arcadeResult){setCurrentMenu(playMenu,false);return;}
		if (currentMenu == ingameScreen || currentMenu == trainingPauseMenu || currentMenu == speedrunPauseMenu) {
			getGDActivity().menuToGame();
			return;
		}
		if (currentMenu != null)
			setCurrentMenu(currentMenu.getNavTarget(), true);
	}

	public void ok() {
		if(isPackSwitchInFlight())return;
		if (currentMenu != null) {
			currentMenu.performAction(1);
			return;
		}
	}

	public MenuScreen getCurrentMenu() {
		return currentMenu;
	}

	public void setCurrentMenu(MenuScreen newMenu, boolean flag) {
		setCurrentMenuInternal(newMenu,flag,false);
	}
	private void setCurrentMenuInternal(MenuScreen newMenu,boolean flag,boolean finishPublication){
		if(!activityOwner.ownsLiveUi()||activityOwner.menu!=this)return;
		if(isPackSwitchInFlight()&&!installingPackPresentation&&!(finishPublication&&(finishReadInFlight||finishProgressInFlight)&&newMenu==finishedMenu))return;
		if(arcadeOriginal!=null&&(newMenu==playMenu||newMenu==mainMenu)){
			menuLoop.submit(()->restoreRandomArcade(newMenu));return;
		}
		menuDisabled = false;
		GDActivity gd = getGDActivity();
		GameView view = getGDView();

		if (!Settings.isKeyboardInMenuEnabled()) {
			if (newMenu == nameScreen) {
				gd.showKeyboardLayout();
			} else {
				gd.hideKeyboardLayout();
			}
		}

		view.removeCommand(backCommand);
		if (newMenu != mainMenu && newMenu != finishedMenu && newMenu != null)
			view.addCommand(backCommand);

		if (isSummaryScreen(newMenu)||newMenu==trackStatisticsMenu&&newMenu!=null) {
			renderReadStatus(newMenu,R.string.please_wait);
		} else if (newMenu == highScoreMenu) {
			selectedLeague = leagueSelector.getSelectedOption();
			browsingScores=null;
			browsingScoreFailed=false;
			browsingScoreName=getLevelLoader().getLevelName(getSelectedLevel(),getSelectedTrack());
			renderHighScoreMenu(selectedLeague);
		} else if (newMenu == finishedMenu) {
			// logDebug("it's finished!!!");
			nameChars = nameScreen.getChars();
			nameAction.setText(getString(R.string.name) + " - " + new String(nameChars));
		} else if (newMenu == playMenu) {
			trackSelector.setOptions(getLevelLoader().names[levelSelector.getSelectedOption()], false);
			if (currentMenu == trackSelectorCurrentMenu) {
				selectedTrack[levelSelector.getSelectedOption()] = trackSelector.getSelectedOption();
			}
			trackSelector.setUnlockedCount(level.getUnlocked(levelSelector.getSelectedOption()));
			trackSelector.setSelectedOption(selectedTrack[levelSelector.getSelectedOption()]);
		}
		if (newMenu == mainMenu || newMenu == playMenu) {
			gd.abandonStatisticsAttempt();
			if (gd.isTrainingMode()) gd.setTrainingMode(false);
			if (gd.isSpeedrunMode()) gd.leaveSpeedrun();
			if (gd.physEngine != null) gd.physEngine._casevV();
		}

		if(currentMenu!=null){
			if(currentMenu==levelScreen&&currentMenu.getNavTarget() instanceof LevelsMenuScreen&&newMenu!=currentMenu.getNavTarget())
				currentMenu.getNavTarget().onHide(newMenu);
			currentMenu.onHide(newMenu);
		}

		trackStartGeneration.incrementAndGet();
		final long statsGeneration=invalidateMenuReads();
		if(newMenu!=highScoreMenu){browsingScores=null;browsingScoreName=null;browsingScoreFailed=false;}
		if(newMenu!=levelScreen)levelDetailToken=null;
		currentMenu = newMenu;
		wakeLoop();
		if (currentMenu != null) {
			gd.setMenu(currentMenu.getLayout());
			currentMenu.onShow();
			if(newMenu==trackStatisticsMenu)requestTrackStatistics(statsGeneration);
			else if(newMenu==highScoreMenu)requestHighScores(statsGeneration);
			else if(isSummaryScreen(newMenu))requestSummary(newMenu,statsGeneration);

			// getGDActivity().setMenu(currentMenu.getTable());
			// if (!isOnOffToggle) currentMenu.scrollUp();
		}

		// getGDActivity().physEngine._casevV();
		m_blZ = false;

		// */
	}

	private boolean currentHighScores(GDActivity gd,Loader loader,long packId,long revision,long generation,int group,int track){
		return gd.ownsLiveUi()&&gd.menu==this&&gd.isMenuShown()&&
			currentMenu==highScoreMenu&&trackStatsGeneration.get()==generation&&
			getLevelLoader()==loader&&getLevelsManager().getCurrentId()==packId&&
			loader.getSelectionRevision()==revision&&getSelectedLevel()==group&&getSelectedTrack()==track;
	}
	private void requestHighScores(long generation){
		final GDActivity gd=getGDActivity();
		final Loader loader=getLevelLoader();
		final long packId=getLevelsManager().getCurrentId(),revision=loader.getSelectionRevision();
		final int group=getSelectedLevel(),track=getSelectedTrack();
		menuReads.submit(generation,()->{
			if(!currentHighScores(gd,loader,packId,revision,generation,group,track))return;
			HighScores loaded;
			try{loaded=gd.levelsManager.getHighScoresForPack(packId,group,track);}
			catch(RuntimeException e){logDebug("High score read failed: "+e);loaded=null;}
			final HighScores result=loaded;
			gd.runOnUiThread(()->{
				if(!currentHighScores(gd,loader,packId,revision,generation,group,track))return;
				browsingScores=result;
				browsingScoreFailed=result==null;
				renderHighScoreMenu(selectedLeague);
			});
		});
	}
	public void showHighScoreMenu(int league) {
		if(currentMenu==highScoreMenu)renderHighScoreMenu(league);
	}
	private void renderHighScoreMenu(int league){
		highScoreMenu.clear();
		highScoreMenu.setTitle(getString(R.string.highscores) + ": " + browsingScoreName);

		HighScoreTextMenuElement subtitle = new HighScoreTextMenuElement(activityOwner,Html.fromHtml(getString(R.string.league) + ": " + leagueSelector.getOptions()[league]));
		subtitle.setIsSubtitle(true);

		highScoreMenu.addItem(subtitle);

		if(browsingScores==null){
			highScoreMenu.addItem(new TextMenuElement(activityOwner,getString(browsingScoreFailed?R.string.error:R.string.please_wait)));
			highScoreMenu.addItem(createAction(ActionMenuElement.BACK));
			highScoreMenu.highlightElement();
			return;
		}
		String[] scores = browsingScores.getScores(league);

		for (int place = 0; place < scores.length; place++) {
			if (scores[place] == null)
				continue;

			HighScoreTextMenuElement h1 = new HighScoreTextMenuElement(activityOwner,"" + (place + 1) + ". " + scores[place]);
			if (place == 0)
				h1.setMedal(true, 0);
			else if (place == 1)
				h1.setMedal(true, 1);
			else if (place == 2)
				h1.setMedal(true, 2);

			h1.setLayoutPadding(true);
			highScoreMenu.addItem(h1);
		}

		// saveManager.closeRecordStore();
		if (scores[0] == null)
			highScoreMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.no_highscores)));

		highScoreMenu.addItem(createAction(ActionMenuElement.BACK));
		highScoreMenu.highlightElement();

		// System.gc();
	}

	private void retirePackLists(){
		if(managerInstalledScreen!=null)managerInstalledScreen.retire();
		if(managerDownloadScreen!=null)managerDownloadScreen.retire();
	}

	/** Nonblocking stop request; no view or database work. Safe even during startup. */
	public void stopWorkers(){
		trackStartGeneration.incrementAndGet();
		invalidateMenuReads();
		menuReads.close();
		menuLoop.close();
	}
	public void awaitReadShutdown(){menuReads.awaitClosed();}

	public synchronized void destroy() {
		stopWorkers();
		retirePackLists();
		currentMenu = null;
		browsingScores=null;
	}

	/** Called only after the old game thread has terminated. No global Activity lookup. */
	public void saveShutdownProgress(GDActivity owner,LevelsManager manager){
		if(GDActivity.shared!=owner||manager==null||editorSaveInFlight||packSwitchInFlight||packRecoveryRequired||
				finishReadInFlight||finishProgressInFlight||owner.isEditorTest()||owner.isArcadeMode()||
				level==null||level!=manager.getCurrentLevel()||leagueSelector==null||levelSelector==null||
				trackSelector==null||nameChars==null)return;
		final Level expected=level;
		final Level snapshot=captureFinishProgress();
		final byte[] playerName=nameChars.clone();
		long begin=System.nanoTime();
		try{
			if(GDActivity.shared!=owner)return;
			manager.persistShutdownProgress(expected,snapshot);
			if(GDActivity.shared==owner)Settings.setName(playerName);
		}finally{reportFinishStage(progressWriteProbe,"progress write",begin);}
	}

	public synchronized void saveAll() {
		if(editorSaveInFlight||packSwitchInFlight||packRecoveryRequired||finishProgressInFlight||getGDActivity().isEditorTest()||getGDActivity().isArcadeMode())return;
		try{saveProgressOrThrow();}
		catch(Exception e){logDebug("saveAll exception: "+e);}
	}
	private synchronized void saveProgressOrThrow(){
		LevelsManager manager=getLevelsManager();
		// An editor overwrite replaces the stored Level object; never write stale selectors back.
		if(level==null||level!=manager.getCurrentLevel())return;
		Settings.setName(nameChars);
		level.setUnlockedLeagues(leagueSelector.getUnlockedCount());
		level.setUnlockedLevels(levelSelector.getUnlockedCount());
		level.setSelectedLevel(levelSelector.getSelectedOption());
		level.setSelectedTrack(trackSelector.getSelectedOption());
		level.setSelectedLeague(leagueSelector.getSelectedOption());
		long progressBegin=System.nanoTime();
		try{manager.updateLevelSettings();}
		finally{reportFinishStage(progressWriteProbe,"progress write",progressBegin);}
	}

	public boolean isPackSwitchInFlight(){return packSwitchInFlight||packRecoveryRequired||scoreClearInFlight||finishReadInFlight||finishProgressInFlight||editorSaveInFlight;}
	/** Save a private draft snapshot on the mandatory menu worker. Keep the game and
	 * other pack operations gated until an active overwrite is reloaded. */
	void requestEditorSave(MapEditorController editor,Helpers.UiGuard guard,
			org.happysanta.gd.Levels.LevelPackEditor.Pack draft,long target,boolean thenLoad){
		final GDActivity gd=activityOwner;
		gd.runOnUiThread(()->{
			if(!gd.ownsLiveUi()||gd.menu!=this||mapEditorController!=editor||!gd.isMenuShown()
					||isPackSwitchInFlight()||rebuildingPresentation||!guard.isValid()||draft==null)return;
			final LevelsManager manager=gd.levelsManager;
			final long activeId=manager.getCurrentId();
			final boolean overwriteActive=target>0&&target==activeId;
			editorSaveInFlight=true;
			cancelTrackStart();invalidateMenuReads();
			// A private model copy is necessary before crossing threads. It must not be
			// obtained from the live draft on the storage worker.
			final org.happysanta.gd.Levels.LevelPackEditor.Pack snapshot;
			try{snapshot=draft.copy();}
			catch(RuntimeException ex){editorSaveInFlight=false;wakeLoop();showAlert(getString(R.string.error),getString(R.string.editor_reload_failed),null);return;}
			final ProgressDialog progress=ProgressDialog.show(gd,getString(R.string.map_editor),getString(R.string.please_wait),true,false);
			boolean accepted=menuLoop.submitRequired(()->{
				long saved=0;
				Exception failure=null;
				try{
					if(!gd.ownsLiveUi()||gd.menu!=this||gd.levelsManager!=manager)return;
					saved=manager.saveEditedPack(target,snapshot);
				}catch(Exception ex){failure=ex;}
				finally{
					final long savedId=saved;
					final Exception error=failure;
					gd.runOnUiThread(()->{
						if(!gd.ownsLiveUi()||gd.menu!=this||gd.levelsManager!=manager){
							editorSaveInFlight=false;wakeLoop();return;
						}
						progress.dismiss();
						// Even a failed active overwrite may have replaced its file before
						// the metadata write failed. Do not resume against an old loader.
						if(overwriteActive)packRecoveryRequired=true;
						editorSaveInFlight=false;
						if(savedId>0&&mapEditorController==editor)editor.onPackSaved(draft,savedId);
						if(overwriteActive||savedId>0&&thenLoad){
							final long reloadId=overwriteActive?activeId:savedId;
							manager.switchPackAsync(gd,reloadId,null,success->{
								if(!success||error!=null||savedId<=0)showAlert(getString(R.string.error),getString(R.string.editor_reload_failed),null);
								else if(!thenLoad)showAlert(getString(R.string.editor_saved),getString(R.string.editor_saved_text),null);
							});
						}else if(savedId<=0||error!=null){
							showAlert(getString(R.string.error),error==null?getString(R.string.editor_reload_failed):editor.message(error),null);
						}else if(mapEditorController==editor){
							editor.showSavedPack(draft);
						}
						wakeLoop();
					});
				}
			});
			if(!accepted){editorSaveInFlight=false;progress.dismiss();wakeLoop();showAlert(getString(R.string.error),getString(R.string.editor_reload_failed),null);}
		});
	}

	/** Confirmed transition: menu worker prepares, UI publishes, game worker waits.
	 * No Activity recreation and no UI wait on a worker Future. */
	public void requestPackSwitch(GDActivity gd,long id,org.happysanta.gd.Game.TrackCatalog.Entry entry,
			java.util.function.Consumer<Boolean> completion){
		requestPackTransition(gd,id,entry,false,completion);
	}
	private void requestPackTransition(GDActivity gd,long id,org.happysanta.gd.Game.TrackCatalog.Entry entry,
			boolean reset,java.util.function.Consumer<Boolean> completion){
		final LevelsManager manager=gd.levelsManager;
		if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||!gd.isMenuShown()||
				currentMenu==null||editorSaveInFlight||packSwitchInFlight||scoreClearInFlight||finishReadInFlight||finishProgressInFlight||rebuildingPresentation||gd.isEditorTest()||
				gd.isArcadeMode()||gd.isTrainingMode()||gd.isSpeedrunMode()){
			completion.accept(false);return;
		}
		packSwitchInFlight=true;
		if(reset){packRecoveryRequired=true;gd.fullResetting=true;}
		cancelTrackStart();invalidateMenuReads();
		final ProgressDialog progress=ProgressDialog.show(gd,getString(reset?R.string.full_reset:R.string.mods),getString(R.string.please_wait),true,false);
		menuLoop.submitRequired(()->{
			long prepareBegin=System.nanoTime();
			LevelsManager.PreparedPack prepared=null;
			try{
				if(gd.alive&&gd.menu==this&&gd.levelsManager==manager){
					if(reset){
						gd.abandonStatisticsAttempt();
						prepared=manager.prepareResetPack();
					}else{
						if(id!=manager.getCurrentId()&&!packRecoveryRequired)saveProgressOrThrow();
						prepared=manager.prepareLivePack(id,entry);
					}
				}
			}catch(Exception ex){logDebug("Pack preparation failed: "+ex);}
			finally{reportFinishStage(reset?resetPrepareProbe:packPrepareProbe,reset?"reset prepare":"pack prepare",prepareBegin);}
			final LevelsManager.PreparedPack candidate=prepared;
			gd.runOnUiThread(()->{
				if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||gd.levelsManager!=manager){
					packSwitchInFlight=false;wakeLoop();return;
				}
				long publishBegin=System.nanoTime();
				boolean success=false,activated=false;
				try{
					if(candidate!=null&&manager.activatePreparedPack(candidate)){
						activated=true;
						installingPackPresentation=true;
						MapEditorController previousEditor=mapEditorController;
						removeCommands();
						if(reset){
							gd.applyLivePresentation(true);
							bgPaint.setColor(gd.palette().menuOverlay);
						}
						gd.installLivePack(candidate.loader,candidate.level.getSelectedLeague());
						java.util.Arrays.fill(selectedTrack,0);
						m_SZ=false;
						currentScores=null;browsingScores=null;
						levelSelectorCurrentMenu=null;trackSelectorCurrentMenu=null;leagueSelectorCurrentMenu=null;
						for(int step=1;step<=4;step++)load(step);
						// A full reset discards the old in-memory draft, as the old restart did.
						if(!reset)mapEditorController.retainDraftFrom(previousEditor);
						if(reset)gd.physEngine._doIV(_jvI());
						setCurrentMenu(reset?mainMenu:playMenu,false);
						if(reset){
							if(Settings.isKeyboardInMenuEnabled())gd.showKeyboardLayout();
							else gd.hideKeyboardLayout();
						}
						addCommands();gd.invalidateOptionsMenu();
						gd.gameView.postInvalidateOnAnimation();
						success=true;
						if(reset)gd.fullResetting=false;
					}
				}catch(RuntimeException ex){logDebug("Pack publication failed: "+ex);}
				finally{
					packRecoveryRequired=!success&&(packRecoveryRequired||activated||level!=manager.getCurrentLevel());
					installingPackPresentation=false;
					packSwitchInFlight=false;
					progress.dismiss();wakeLoop();
					reportFinishStage(reset?resetPublishProbe:packPublishProbe,reset?"reset publish":"pack publish",publishBegin);
				}
				// If an active editor overwrite was saved but could not be reloaded,
				// old selectors must not be used to start a race against the new file.
				if(packRecoveryRequired){
					new AlertDialog.Builder(gd).setMessage(reset?R.string.reset_failed:R.string.editor_reload_failed)
						.setCancelable(false)
						.setPositiveButton(R.string.ok,(d,w)->{if(gd.ownsLiveUi()&&gd.menu==this&&gd.levelsManager==manager&&packRecoveryRequired&&!packSwitchInFlight)requestPackTransition(gd,manager.getCurrentId(),null,reset,completion);})
						.setNegativeButton(R.string.exit,(d,w)->{if(gd.ownsLiveUi()&&gd.menu==this&&gd.levelsManager==manager&&packRecoveryRequired&&!packSwitchInFlight){gd.exiting=true;gd.destroyApp(false);}}).show();
					return;
				}
				completion.accept(success);
			});
		});
	}

	/** Only ordinary settings screens can rebuild their presentation. The game loop,
	 * physics, race clock, loader, replay state and statistics stay attached to this Menu. */
	private boolean canRefreshPresentation(GDActivity gd){
		return gd.ownsLiveUi()&&gd.menu==this&&gd.isMenuShown()&&
			gd.menu==this&&currentMenu==optionsMenu&&!rebuildingPresentation&&!isPackSwitchInFlight()&&
			!gd.isEditorTest()&&!gd.isArcadeMode()&&!gd.isSpeedrunMode()&&!gd.isTrainingMode();
	}
	private void rebuildPresentation(GDActivity gd,boolean languageChanged){
		if(!canRefreshPresentation(gd))return;
		long publishBegin=System.nanoTime();
		boolean fromPause=optionsMenu.getNavTarget()==ingameScreen;
		int group=levelSelector.getSelectedOption(),selected=trackSelector.getSelectedOption();
		int groupUnlocked=levelSelector.getUnlockedCount(),trackUnlocked=trackSelector.getUnlockedCount();
		int leagueUnlocked=leagueSelector.getUnlockedCount();
		selectedLeague=leagueSelector.getSelectedOption();
		selectedTrack[group]=selected;
		MapEditorController previousEditor=mapEditorController;
		cancelTrackStart();
		invalidateMenuReads();
		removeCommands();
		rebuildingPresentation=true;
		try{
			gd.applyLivePresentation(languageChanged);
			bgPaint.setColor(gd.palette().menuOverlay);
			onOffStrings=getStringArray(R.array.on_off);
			keysetStrings=getStringArray(R.array.keyset);
			difficultyLevels=getStringArray(R.array.difficulty);
			fullLeaguesList=getStringArray(R.array.leagues_full);
			leagues=leagueUnlocked<3?getStringArray(R.array.leagues):fullLeaguesList;
			load(4);
			mapEditorController.retainDraftFrom(previousEditor);
			levelSelector.setUnlockedCount(groupUnlocked);
			trackSelector.setUnlockedCount(trackUnlocked);
			leagueSelector.setUnlockedCount(leagueUnlocked);
			levelSelectorCurrentMenu=null;trackSelectorCurrentMenu=null;leagueSelectorCurrentMenu=null;
			if(fromPause){
				optionsMenu.setNavTarget(ingameScreen);
				ingameRestartAction.setText(getString(R.string.restart)+": "+getLevelLoader().getLevelName(levelIndex,track));
			}
			setCurrentMenu(optionsMenu,false);
			addCommands();
			gd.invalidateOptionsMenu();
			gd.gameView.postInvalidateOnAnimation();
		}finally{
			rebuildingPresentation=false;
			reportFinishStage(languageChanged?languagePublishProbe:palettePublishProbe,languageChanged?"language publish":"palette publish",publishBegin);
		}
	}

	public void handleAction(MenuElement item) {
		if(isPackSwitchInFlight())return;
		cancelTrackStart();
		final GDActivity gd = getGDActivity();

		if (currentMenu == null) {
			return;
		}

		if (item == visualPresetAction) {
			gd.runOnUiThread(() -> {
				if (currentMenu != optionsMenu || gd.isFinishing()) return;
				final int[] selected = {Settings.getVisualPreset()};
				new android.app.AlertDialog.Builder(gd).setTitle(R.string.visual_preset)
						.setSingleChoiceItems(R.array.visual_presets, selected[0], (dialog, index) -> selected[0] = index)
						.setNegativeButton(android.R.string.cancel, null)
						.setPositiveButton(R.string.visual_apply, (dialog, which) -> {
							if (selected[0] == Settings.getVisualPreset()||!canRefreshPresentation(gd)) return;
							Settings.setVisualPreset(selected[0]);
							rebuildPresentation(gd,false);
						}).show();
			});
			return;
		}
		if (item == touchLayoutAction) {
			gd.runOnUiThread(() -> { if (currentMenu == optionsMenu && !gd.isFinishing()) new TouchLayoutDialog(gd).show(); });
			return;
		}
		if (item == replayLibraryAction) {
			final int group = getSelectedLevel(), track = getSelectedTrack(), league = leagueSelector.getSelectedOption();
			final long navigation=replayNavigationGeneration();
			final MenuScreen screen=currentMenu;
			gd.runOnUiThread(() -> {
				if(isReplayLibraryContext(screen,navigation,group,track,league))
					gd.showReplayLibrary(group,track,league);
			});
			return;
		}
		if (item == ghostModeAction) {
			Settings.setGhostMode((Settings.getGhostMode() + 1) % 5);
			ghostModeAction.setText(ghostModeLabel());
			return;
		}
		if (item == trackBrowserAction) {
			gd.runOnUiThread(() -> {
				if (currentMenu != playMenu || gd.isFinishing()) return;
				TrackBrowserDialog.open(gd, getLevelsManager().getCurrentId(), getLevelLoader().names,
						difficultyLevels, levelSelector.getUnlockedCount(), level.getUnlockedAll().clone(),
						this::selectCatalogTrack);
			});
			return;
		}
		if (item == speedrunContinue) {
			gd.menuToGame();
			return;
		}
		if (item == speedrunAbort) {
			gd.leaveSpeedrun();
			setCurrentMenu(playMenu, false);
			return;
		}
		if(item==arcadeStart||item==arcadeRandomStart){chooseArcade(item==arcadeRandomStart);return;}
		if(item==speedrunStart){setCurrentMenu(speedrunChooseMenu,false);return;}
		if (item == trainingSave || item == trainingRetry || item == trainingResultRetry) {
			if (!gd.isTrainingMode()) return;
			boolean retry = item != trainingSave;
			if (retry && !gd.hasTrainingCheckpoint()) {
				showAlert(getString(R.string.training_mode), getString(R.string.checkpoint_unavailable), null);
				return;
			}
			gd.requestTrainingCheckpoint(retry);
			gd.menuToGame();
			return;
		}
		if (item == trainingRestart || item == trainingResultRestart) {
			if (!gd.isTrainingMode()) return;
			m_SZ = true;
			gd.menuToGame();
			return;
		}
		if (item instanceof ActionMenuElement && currentMenu == trainingPauseMenu &&
				((ActionMenuElement) item).getActionValue() == ActionMenuElement.CONTINUE) {
			gd.menuToGame();
			return;
		}
		if(item==trainingStart||item==startItem){
			if(levelSelector.getSelectedOption()>levelSelector.getUnlockedCount()||
				trackSelector.getSelectedOption()>trackSelector.getUnlockedCount()||
				leagueSelector.getSelectedOption()>leagueSelector.getUnlockedCount()){
				showAlert(getString(R.string.app_name),getString(R.string.complete_to_unlock),null);
				return;
			}
			requestTrackStart(item==trainingStart,false);
			return;
		}

		if (item == languageOptionItem) {
			if(languageOptionItem._charvZ()){
				setCurrentMenu(languageOptionItem.getCurrentMenu(),false);
				return;
			}
			final String language=languageOptionItem.getSelectedOption()==1?LanguageManager.RUSSIAN:LanguageManager.ENGLISH;
			gd.runOnUiThread(()->{
				if(!canRefreshPresentation(gd)||language.equals(Settings.getLanguage()))return;
				Settings.setLanguage(language);
				rebuildPresentation(gd,true);
			});
			return;
		}

		if (item == vibrateOnTouchOptionItem) {
			Settings.setVibrateOnTouchEnabled(((OptionsMenuElement) item).getSelectedOption() == 0);
		}
		if (item == keyboardInMenuOptionItem) {
			boolean enabled = ((OptionsMenuElement) item).getSelectedOption() == 0;
			Settings.setKeyboardInMenuEnabled(enabled);
			if (enabled) gd.showKeyboardLayout();
			else gd.hideKeyboardLayout();
		}
		if (item == perspectiveOptionItem) {
			getLevelLoader().setPerspectiveEnabled(perspectiveOptionItem.getSelectedOption() == 0);
			Settings.setPerspectiveEnabled(perspectiveOptionItem.getSelectedOption() == 0);
			return;
		}
		if (item == shadowsOptionItem) {
			getLevelLoader().setShadowsEnabled(shadowsOptionItem.getSelectedOption() == 0);
			Settings.setShadowsEnabled(shadowsOptionItem.getSelectedOption() == 0);
			return;
		}
		if (item == driverSpriteOptionItem) {
			if (driverSpriteOptionItem._charvZ()) {
				driverSpriteOptionItem.setSelectedOption(driverSpriteOptionItem.getSelectedOption() + 1);
			}
			Settings.setDriverSpriteEnabled(driverSpriteOptionItem.getSelectedOption() == 0);
		} else if (item == bikeSpriteOptionItem) {
			if (bikeSpriteOptionItem._charvZ()) {
				bikeSpriteOptionItem.setSelectedOption(bikeSpriteOptionItem.getSelectedOption() + 1);
			}
			Settings.setBikeSpriteEnabled(bikeSpriteOptionItem.getSelectedOption() == 0);
		} else {
			if (item == inputOptionItem) {
				if (inputOptionItem._charvZ())
					inputOptionItem.setSelectedOption(inputOptionItem.getSelectedOption() + 1);
				getGDView().setInputOption(inputOptionItem.getSelectedOption());
				Settings.setInputOption(inputOptionItem.getSelectedOption());
				return;
			}
			if(item==tiltOptionItem){
				Settings.setTiltEnabled(tiltOptionItem.getSelectedOption()==0);
				if(Settings.isTiltEnabled()){
					gd.runOnUiThread(()->{
						if(gd.isFinishing()||gd.isDestroyed())return;
						if(!gd.hasTiltSensor()){
							Settings.setTiltEnabled(false);tiltOptionItem.setSelectedOption(1);
							showAlert(getString(R.string.tilt_steering),getString(R.string.tilt_unavailable),null);
						}else showAlert(getString(R.string.tilt_steering),getString(R.string.tilt_hint),null);
					});
				}
				return;
			}
			if(item==analogStickOptionItem){
				Settings.setAnalogStickEnabled(analogStickOptionItem.getSelectedOption()==0);
				return;
			}
			if (item == cameraViewportOptionItem) {
				if (cameraViewportOptionItem._charvZ()) cameraViewportOptionItem.setSelectedOption(cameraViewportOptionItem.getSelectedOption() + 1);
				Settings.setCameraViewport(cameraViewportOptionItem.getSelectedOption());
				return;
			}
			if (item == lookAheadOptionItem) {
				gd.physEngine._ifZV(lookAheadOptionItem.getSelectedOption() == 0);
				Settings.setLookAheadEnabled(lookAheadOptionItem.getSelectedOption() == 0);
				return;
			}
			if (item instanceof ActionMenuElement) {
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.RESTART_WITH_NEW_LEVEL) {
					LevelsManager manager = gd.levelsManager;
					long nextId = manager.getCurrentId() == 1 ? 2 : 1;
					gd.levelsManager.load(manager.getLeveL(nextId));
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.SEND_LOGS) {
					gd.sendKeyboardLogs();
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.SELECT_FILE) {
					installFromFileBrowse();
					return;
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.YES) {
					if (currentMenu == eraseScreen) {
						requestClearHighScores(gd);
						return;
					} else if (currentMenu == resetScreen) {
						showAlert(getString(R.string.reset), getString(R.string.reset_text), new Runnable() {
							@Override
							public void run() {
								resetAll();
							}
						});
					}
					setCurrentMenu(currentMenu.getNavTarget(), false);
					return;
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.NO) {
					setCurrentMenu(currentMenu.getNavTarget(), false);
					return;
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.BACK) {
					setCurrentMenu(currentMenu.getNavTarget(), true);
					return;
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.PLAY_MENU) {
					levelSelector.setSelectedOption(levelIndex);
					trackSelector.setUnlockedCount(level.getUnlocked(levelIndex));
					trackSelector.setSelectedOption(track);
					setCurrentMenu(currentMenu.getNavTarget(), false);
					return;
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.GO_TO_MAIN) {
					setCurrentMenu(mainMenu, false);
					return;
				}
				if (((ActionMenuElement) item).getActionValue() == ActionMenuElement.EXIT) {
					getGDActivity().exiting = true;
					if (currentMenu != null) {
						setCurrentMenu(currentMenu.getNavTarget(), false);
					} else {
						setCurrentMenu(null, false);
					}
					return;
				}
			}

			if (item == ingameRestartAction || item == finishedRestartAction) {
				if (leagueSelector.getSelectedOption() <= leagueSelector.getUnlockedCount()) {
					levelSelector.setSelectedOption(levelIndex);
					trackSelector.setUnlockedCount(level.getUnlocked(levelIndex));
					trackSelector.setSelectedOption(track);
					gd.physEngine.setLeague(leagueSelector.getSelectedOption());
					m_SZ = true;
					gd.menuToGame();
					return;
				}
			} else {
				if(item==nextAction){
					requestTrackStart(false,true);
					return;
				}
				if (item == continueAction) {
					// _hvV();
					gd.menuToGame();
					return;
				}
				if (item == nameAction) {
					nameScreen.resetCursorPosition();
					setCurrentMenu(nameScreen, false);
					return;
				}
				if (item instanceof ActionMenuElement && ((ActionMenuElement) item).getActionValue() == ActionMenuElement.OK) {
					requestFinishScore(gd,(ActionMenuElement)item);
					return;
				}
				if (item == trackSelector) {
					if (trackSelector._charvZ()) {
						trackSelector.setUnlockedCount(level.getUnlocked(levelSelector.getSelectedOption()));
						trackSelectorCurrentMenu = trackSelector.getCurrentMenu();
						setCurrentMenu(trackSelectorCurrentMenu, false);
						// trackSelectorCurrentMenu._doIV(trackSelector.getSelectedOption());
					}
					selectedTrack[levelSelector.getSelectedOption()] = trackSelector.getSelectedOption();
					return;
				}
				if (item == levelSelector) {
					if (levelSelector._charvZ()) {
						levelSelectorCurrentMenu = levelSelector.getCurrentMenu();
						setCurrentMenu(levelSelectorCurrentMenu, false);
					}
					trackSelector.setOptions(getLevelLoader().names[levelSelector.getSelectedOption()], false);
					trackSelector.setUnlockedCount(level.getUnlocked(levelSelector.getSelectedOption()));
					trackSelector.setSelectedOption(selectedTrack[levelSelector.getSelectedOption()]);
					// trackSelector.update();
					// logDebug("update tracks ");
					return;
				}
				if (item == leagueSelector && leagueSelector._charvZ()) {
					leagueSelectorCurrentMenu = leagueSelector.getCurrentMenu();
					// leagueSelector.update();
					leagueSelector.setScreen(currentMenu);
					setCurrentMenu(leagueSelectorCurrentMenu, false);
					// leagueSelectorCurrentMenu._doIV(leagueSelector.getSelectedOption());
				}
			}
		}
	}

	private boolean validModeStart(GDActivity gd,Loader loader,MenuScreen screen,long generation){
		return gd.alive&&!gd.m_cZ&&gd.isMenuShown()&&!gd.isFinishing()&&!gd.isDestroyed()&&
			gd.menu==this&&!isPackSwitchInFlight()&&currentMenu==screen&&trackStartGeneration.get()==generation&&getLevelLoader()==loader;
	}

	private boolean validTrackStart(GDActivity gd,Loader loader,MenuScreen screen,long generation,int group,int index,int league){
		return validModeStart(gd,loader,screen,generation)&&
			levelSelector.getSelectedOption()==group&&trackSelector.getSelectedOption()==index&&
			leagueSelector.getSelectedOption()==league;
	}

	/** Decode on the game thread; publish and transition on UI only if the request remains current. */
	private void requestTrackStart(boolean training,boolean next){
		final GDActivity gd=getGDActivity();
		final MenuScreen screen=currentMenu;
		if(screen!=(next?finishedMenu:playMenu))return;
		final Loader loader=getLevelLoader();
		final int group=levelSelector.getSelectedOption(),index=trackSelector.getSelectedOption(),league=leagueSelector.getSelectedOption();
		final long generation=trackStartGeneration.incrementAndGet();
		menuLoop.submit(()->{
			if(!validTrackStart(gd,loader,screen,generation,group,index,league))return;
			final Loader.Selection prepared;
			try{prepared=loader.prepareSelection(group,index);}
			catch(InvalidTrackException e){
				gd.runOnUiThread(()->{
					if(!validTrackStart(gd,loader,screen,generation,group,index,league))return;
					if(training)showAlert(getString(R.string.oops),getString(R.string.e_level_damaged),null);
					else showDamagedTrack(gd,loader,screen,generation,group,index,league);
				});
				return;
			}
			gd.runOnUiThread(()->{
				if(!validTrackStart(gd,loader,screen,generation,group,index,league))return;
				if(!loader.commitSelection(prepared))return;
				if(!next){gd.setTrainingMode(training);gd.physEngine._avV();}
				gd.physEngine.setLeague(league);
				m_SZ=true;
				gd.menuToGame();
			});
		});
	}

	private void showDamagedTrack(GDActivity gd,Loader loader,MenuScreen screen,long generation,int group,int index,int league){
			showConfirm(getString(R.string.oops), getString(R.string.e_level_damaged), new Runnable() {
				@Override
				public void run() {
					if(!validTrackStart(gd,loader,screen,generation,group,index,league))return;
					if (trackSelector.getSelectedOption() + 1 < level.getCount(levelSelector.getSelectedOption())) {
						trackSelector.setUnlockedCount(trackSelector.getSelectedOption() + 1);
						level.setUnlocked(levelSelector.getSelectedOption(), trackSelector.getUnlockedCount());
					} else {
						switch (levelSelector.getSelectedOption()) {
							case 0:
								if (level.getUnlockedLeagues() < 1) {
									level.setUnlockedLeagues(1);
									leagueSelector.setUnlockedCount(level.getUnlockedLeagues());
								}
								break;

							case 1:
								if (level.getUnlockedLeagues() < 2) {
									level.setUnlockedLeagues(2);
									leagueSelector.setUnlockedCount(level.getUnlockedLeagues());
								}
								break;

							case 2:
								if (level.getUnlockedLeagues() < 3) {
									level.setUnlockedLeagues(3);
									leagueSelector.setOptions(fullLeaguesList);
									leagues = fullLeaguesList;
									leagueSelector.setUnlockedCount(level.getUnlockedLeagues());
								}
								break;
						}

						int newUnlocked = level.getUnlocked(levelSelector.getSelectedOption()) + 1,
								tracksCount = level.getCount(levelSelector.getSelectedOption());

						if (newUnlocked > tracksCount)
							newUnlocked = tracksCount;

						levelSelector.setUnlockedCount(levelSelector.getUnlockedCount() + 1);
						level.setUnlocked(levelSelector.getSelectedOption(), newUnlocked);
					}
				}
			}, null);
	}

	public int _jvI() {
		int k = 0;
		if (driverSpriteOptionItem.getSelectedOption() == 0)
			k |= 2;
		if (bikeSpriteOptionItem.getSelectedOption() == 0)
			k |= 1;
		return k;
	}

	public void _intIV(int k) {
		bikeSpriteOptionItem.setSelectedOption(1);
		driverSpriteOptionItem.setSelectedOption(1);
		if ((k & 1) > 0)
			bikeSpriteOptionItem.setSelectedOption(0);
		if ((k & 2) > 0)
			driverSpriteOptionItem.setSelectedOption(0);
	}

	/*public int _ovI() {
		return levelSelector.getSelectedOption();
	}

	public int _nvI() {
		return trackSelector.getSelectedOption();
	}

	public int _lvI() {
		return leagueSelector.getSelectedOption();
	}*/

	public void setLastTrackTime(long l) {
		lastTrackTime = l;
	}

	/*private byte[] readNameChars(int pos, byte defaultValue) {
		switch (pos) {
			case 16: // '\020'
				byte[] abyte0 = new byte[3];
				for (int l = 0; l < 3; l++)
					abyte0[l] = settings[16 + l];

				if (abyte0[0] == -127)
					abyte0[0] = defaultValue;
				return abyte0;
		}
		return null;
	}

	private byte readSetting(int index, byte defaultValue) {
		if (settings[index] == -127)
			return defaultValue;
		else
			return settings[index];
	}

	private void saveNameChars(int pos, byte[] chars) {
		if (settingsLoadedOK && pos == 16) {
			for (int l = 0; l < 3; l++)
				settings[16 + l] = chars[l];

		}
	}*/

	private boolean validSpeedrunStart(GDActivity gd,Loader loader,MenuScreen screen,long generation,SpeedrunSession previous){
		return validModeStart(gd,loader,screen,generation)&&gd.getSpeedrun()==previous;
	}
	private void requestSpeedrun(boolean whole,boolean noCrash){
		final GDActivity gd=getGDActivity();
		final Loader loader=getLevelLoader();
		if(currentMenu!=speedrunChooseMenu||gd.getSpeedrun()!=null)return;
		final long generation=trackStartGeneration.incrementAndGet();
		final int group=levelSelector.getSelectedOption(),league=leagueSelector.getSelectedOption();
		final int unlocked=levelSelector.getUnlockedCount();
		if(league>leagueSelector.getUnlockedCount()||!whole&&group>unlocked){
			showAlert(getString(R.string.app_name),getString(R.string.complete_to_unlock),null);return;
		}
		menuLoop.submit(()->{
			if(!validSpeedrunStart(gd,loader,speedrunChooseMenu,generation,null))return;
			final long revision=loader.getSelectionRevision();
			String[][] names=loader.names;
			int[] counts=new int[names.length];
			for(int g=0;g<counts.length;g++)counts[g]=names[g]==null?0:names[g].length;
			SpeedrunSession.Route route;
			try{route=SpeedrunSession.Route.create(counts,group,whole,unlocked);}
			catch(IllegalArgumentException e){
				gd.runOnUiThread(()->{
					if(validSpeedrunStart(gd,loader,speedrunChooseMenu,generation,null))
						showAlert(getString(R.string.speedrun_mode),getString(R.string.complete_to_unlock),null);
				});
				return;
			}
			startSpeedrunRoute(gd,loader,speedrunChooseMenu,generation,null,revision,route,league,noCrash,null);
		});
	}
	private void requestSpeedrunRestart(){
		final GDActivity gd=getGDActivity();
		final Loader loader=getLevelLoader();
		final SpeedrunSession previous=gd.getSpeedrun();
		final MenuScreen screen=currentMenu;
		if(previous==null||(screen!=speedrunPauseMenu&&screen!=speedrunResultMenu))return;
		final long generation=trackStartGeneration.incrementAndGet();
		gd.runOnUiThread(()->{
			if(!validSpeedrunStart(gd,loader,screen,generation,previous))return;
			new AlertDialog.Builder(gd).setMessage(R.string.speedrun_restart_confirm)
				.setNegativeButton(android.R.string.cancel,null)
				.setPositiveButton(android.R.string.ok,(d,w)->{
					if(!validSpeedrunStart(gd,loader,screen,generation,previous))return;
					menuLoop.submit(()->{
						if(!validSpeedrunStart(gd,loader,screen,generation,previous))return;
						startSpeedrunRoute(gd,loader,screen,generation,previous,loader.getSelectionRevision(),
							previous.route,previous.league,previous.noCrash,previous.recordKey);
					});
				}).show();
		});
	}
	/** Prepare route identity, reference and geometry without touching the old session. */
	private void startSpeedrunRoute(GDActivity gd,Loader loader,MenuScreen screen,long generation,
			SpeedrunSession previous,long revision,SpeedrunSession.Route route,int league,boolean noCrash,String expectedKey){
		if(!validSpeedrunStart(gd,loader,screen,generation,previous))return;
		try{
			if(loader.getSelectionRevision()!=revision)return;
			String key=SpeedrunRecords.categoryKey(loader,route,league,noCrash);
			if(expectedKey!=null&&!expectedKey.equals(key))throw new java.io.IOException("Speedrun pack changed");
			SpeedrunRecords.Best reference=new SpeedrunRecords(gd).reference(key,route.count());
			Loader.Selection prepared=loader.prepareSelection(route.groupAt(0),route.trackAt(0));
			if(loader.getSelectionRevision()!=revision)return;
			SpeedrunSession session=new SpeedrunSession(route,league,noCrash,key,reference.millis,reference.splits);
			gd.runOnUiThread(()->{
				if(!validSpeedrunStart(gd,loader,screen,generation,previous)||!loader.commitSelection(prepared))return;
				gd.startSpeedrun(session);
				gd.physEngine._avV();gd.physEngine.setLeague(league);m_SZ=true;gd.menuToGame();
			});
		}catch(Exception e){
			gd.runOnUiThread(()->{
				if(validSpeedrunStart(gd,loader,screen,generation,previous)&&loader.getSelectionRevision()==revision)
					showAlert(getString(R.string.oops),getString(R.string.e_level_damaged),null);
			});
		}
	}
	private int speedrunCategory(SpeedrunSession s){
		return s.route.wholePack?(s.noCrash?R.string.speedrun_pack_no_crash:R.string.speedrun_pack):
			(s.noCrash?R.string.speedrun_group_no_crash:R.string.speedrun_group);
	}
	private String speedrunSummary(SpeedrunSession session, boolean result) {
		if (session == null) return "";
		StringBuilder text = new StringBuilder();
		if (result) text.append(getString(session.isFinished() ? R.string.speedrun_completed : R.string.speedrun_failed)).append("<br>");
		text.append(getString(speedrunCategory(session))).append("<br>");
		if(session.noCrash&&session.isAborted()&&session.crashes()>0)
			text.append(getString(R.string.speedrun_crash_failed)).append("<br>");
		text.append(getString(R.string.speedrun_notice)).append("<br>");
		if(!result&&getGDActivity().isSpeedrunTransitionPending())
			text.append(getString(R.string.speedrun_loading_next)).append("<br>");
		text.append(getString(R.string.speedrun_progress)).append(": ").append(session.completed()).append("/").append(session.trackCount).append("<br>");
		text.append(getString(R.string.time)).append(": ").append(formatStatisticsTime(session.elapsed(GDActivity.speedrunNow()))).append("<br>");
		text.append(getString(R.string.stats_crashes)).append(": ").append(session.crashes()).append("<br>");
		long best = result?getGDActivity().getSpeedrunBest(session.recordKey):session.referenceBest;
		text.append(getString(R.string.stats_best_time)).append(": ").append(best > 0 ? formatStatisticsTime(best) : "—");
		Long delta=session.latestSplitDelta();
		if(delta!=null){
			text.append("<br>").append(getString(R.string.speedrun_split_delta)).append(": ")
				.append(formatSplitDelta(delta));
		}
		return text.toString();
	}

	private static String formatSplitDelta(long delta) {
		return (delta>0?"+":delta<0?"-":"")+formatStatisticsTime(Math.abs(delta));
	}
	private void showSpeedrunSplits() {
		final GDActivity gd=getGDActivity();
		final SpeedrunSession session=gd.getSpeedrun();
		if(session==null||!session.isFinished()&&!session.isAborted())return;
		gd.runOnUiThread(()->{
			if(gd.isFinishing()||gd.isDestroyed()||gd.getSpeedrun()!=session||currentMenu!=speedrunResultMenu)return;
			final int[] page={0};
			final int pages=session.splitPageCount();
			AlertDialog dialog=new AlertDialog.Builder(gd)
				.setTitle(R.string.speedrun_splits).setMessage(" ")
				.setNegativeButton(android.R.string.cancel,null)
				.setNeutralButton(R.string.speedrun_splits_previous,null)
				.setPositiveButton(R.string.speedrun_splits_next,null).create();
			Runnable render=()->{
				SpeedrunSession.SplitRow[] rows=session.splitPage(page[0]);
				StringBuilder body=new StringBuilder();
				if(rows.length==0)body.append(gd.getString(R.string.speedrun_splits_empty));
				for(SpeedrunSession.SplitRow row:rows){
					if(body.length()>0)body.append("\n\n");
					body.append(gd.getString(R.string.speedrun_split_row,row.index+1,row.group+1,row.track+1))
						.append("\n").append(gd.getString(R.string.time)).append(": ").append(formatStatisticsTime(row.duration))
						.append(" · ").append(gd.getString(R.string.speedrun_cumulative)).append(": ").append(formatStatisticsTime(row.cumulative));
					if(row.delta!=null)body.append("\nΔ ").append(formatSplitDelta(row.delta));
				}
				dialog.setTitle(gd.getString(R.string.speedrun_splits_page,page[0]+1,pages));
				dialog.setMessage(body.toString());
				dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setEnabled(page[0]>0);
				dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(page[0]+1<pages);
			};
			dialog.setOnShowListener(d->{
				dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setOnClickListener(v->{if(page[0]>0){page[0]--;render.run();}});
				dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{if(page[0]+1<pages){page[0]++;render.run();}});
				render.run();
			});
			dialog.show();
		});
	}

	private boolean isSummaryScreen(MenuScreen screen){
		return screen!=null&&(screen==statisticsMenu||screen==modeStatisticsMenu||screen==achievementsMenu);
	}
	private boolean currentSummary(GDActivity gd,MenuScreen screen,long generation){
		return gd.ownsLiveUi()&&gd.menu==this&&gd.isMenuShown()&&
			currentMenu==screen&&trackStatsGeneration.get()==generation;
	}
	private void renderReadStatus(MenuScreen screen,int message){
		screen.clear();
		screen.addItem(new TextMenuElement(activityOwner,getString(message)));
		// Subscreens stay reachable even if the global statistics store cannot be read.
		if(screen==statisticsMenu){
			screen.addItem(new SimpleMenuElementNew(getString(R.string.stats_modes),modeStatisticsMenu,this));
			screen.addItem(new SimpleMenuElementNew(getString(R.string.achievements),achievementsMenu,this));
		}
		screen.addItem(createAction(ActionMenuElement.BACK));
		screen.highlightElement();
	}
	private void requestSummary(MenuScreen screen,long generation){
		final GDActivity gd=getGDActivity();
		menuReads.submit(generation,()->{
			if(!currentSummary(gd,screen,generation))return;
			PlayerStatistics.Snapshot player=null;
			org.happysanta.gd.Storage.ModeStatistics.Snapshot modes=null;
			try{
				if(screen==modeStatisticsMenu)modes=gd.getModeStatistics();
				else player=gd.getPlayerStatistics();
			}catch(RuntimeException e){logDebug("Statistics read failed: "+e);}
			final PlayerStatistics.Snapshot playerResult=player;
			final org.happysanta.gd.Storage.ModeStatistics.Snapshot modeResult=modes;
			gd.runOnUiThread(()->{
				if(!currentSummary(gd,screen,generation))return;
				if(screen==modeStatisticsMenu&&modeResult!=null)renderModeStatistics(modeResult);
				else if(screen==statisticsMenu&&playerResult!=null)renderStatistics(playerResult);
				else if(screen==achievementsMenu&&playerResult!=null)renderAchievements(playerResult);
				else{renderReadStatus(screen,R.string.error);return;}
				screen.highlightElement();
			});
		});
	}
	private void renderStatistics(PlayerStatistics.Snapshot stats) {
		statisticsMenu.clear();
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_attempts) + ": " + stats.attempts));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_crashes) + ": " + stats.crashes));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_finishes) + ": " + stats.finishes));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_abandoned) + ": " + stats.abandoned));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_race_time) + ": " + formatStatisticsTime(stats.raceMillis)));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_best_time) + ": " +
				(stats.bestMillis > 0 ? formatStatisticsTime(stats.bestMillis) : "—")));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_unique_lower_bound) + ": " + stats.uniqueTracks));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_legacy_unique) + ": " + stats.legacyUniqueTracks));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_geometry_unique) + ": " + stats.geometryUniqueTracks));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_distance) + ": " + formatUnits(stats.distanceMilli)));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_speed) + ": " + formatUnits(stats.maxSpeedMilli)));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_longest_jump) + ": " + formatUnits(stats.longestJumpMilli)));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_air_time) + ": " + formatStatisticsTime(stats.airMillis)));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_wheelie_time) + ": " + formatStatisticsTime(stats.wheelieMillis)));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_jumps) + ": " + stats.jumps));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_wheelies) + ": " + stats.wheelies));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_flips) + ": " + stats.flips));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_front_landings) + ": " + stats.frontLandings));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_rear_landings) + ": " + stats.rearLandings));
		statisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_telemetry_note)));
		statisticsMenu.addItem(new SimpleMenuElementNew(getString(R.string.stats_modes),modeStatisticsMenu,this));
		statisticsMenu.addItem(new SimpleMenuElementNew(getString(R.string.achievements), achievementsMenu, this));
		statisticsMenu.addItem(createAction(ActionMenuElement.BACK));
	}

	private void renderModeStatistics(org.happysanta.gd.Storage.ModeStatistics.Snapshot s){
		modeStatisticsMenu.clear();
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_modes_note)));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.training_mode)));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_attempts)+": "+s.trainingAttempts));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_finishes)+": "+s.trainingFinishes));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_crashes)+": "+s.trainingCrashes));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_abandoned)+": "+s.trainingAbandoned));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_race_time)+": "+formatStatisticsTime(s.trainingMillis)));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_checkpoints)+": "+s.checkpoints));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_checkpoint_restores)+": "+s.restores));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_speedrun_sessions)));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_attempts)+": "+s.speedrunStarted));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_finishes)+": "+s.speedrunFinished));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_abandoned)+": "+s.speedrunAborted));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_speedrun_tracks)+": "+s.speedrunTracks));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_crashes)+": "+s.speedrunCrashes));
		modeStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_race_time)+": "+formatStatisticsTime(s.speedrunMillis)));
		modeStatisticsMenu.addItem(createAction(ActionMenuElement.BACK));
	}

	private String ghostModeLabel() {
		int mode = Settings.getGhostMode();
		return getString(R.string.ghost_mode) + ": " + getString(mode == 0 ? R.string.off :
				mode == 4 ? R.string.ghost_all : mode == 3 ? R.string.ghost_imported : mode == 2 ? R.string.ghost_last : R.string.ghost_best);
	}

	private void selectCatalogTrack(long packId, org.happysanta.gd.Game.TrackCatalog.Entry entry,
			java.util.function.Consumer<Boolean> completion) {
		cancelTrackStart();
		GDActivity gd=getGDActivity();
		if (currentMenu != playMenu||!gd.alive||gd.isFinishing()||gd.isDestroyed()){
			completion.accept(false);return;
		}
		if(getLevelsManager().getCurrentId()!=packId){
			getLevelsManager().switchPackAsync(gd,packId,entry,completion);
			return;
		}
		String[][] names = getLevelLoader().names;
		int group = entry.group, track = entry.track;
		if (group < 0 || group >= names.length || group >= selectedTrack.length
				|| group > levelSelector.getUnlockedCount() || names[group] == null
				|| track < 0 || track >= names[group].length || track > level.getUnlocked(group)
				|| !entry.name.equals(names[group][track])){
			completion.accept(false);return;
		}
		levelSelector.setSelectedOption(group);
		trackSelector.setOptions(names[group], false);
		trackSelector.setUnlockedCount(level.getUnlocked(group));
		trackSelector.setSelectedOption(track);
		selectedTrack[group] = track;
		completion.accept(true);
	}

	private boolean currentTrackStats(GDActivity gd,Loader loader,long packId,long revision,long generation,int group,int track){
		return gd.ownsLiveUi()&&gd.menu==this&&gd.isMenuShown()&&
			currentMenu==trackStatisticsMenu&&trackStatsGeneration.get()==generation&&
			getLevelLoader()==loader&&getLevelsManager().getCurrentId()==packId&&
			loader.getSelectionRevision()==revision&&getSelectedLevel()==group&&getSelectedTrack()==track;
	}
	private void requestTrackStatistics(long generation){
		final GDActivity gd=getGDActivity();
		final Loader loader=getLevelLoader();
		final long packId=getLevelsManager().getCurrentId(),revision=loader.getSelectionRevision();
		final int group=getSelectedLevel(),track=getSelectedTrack();
		final String name=loader.getLevelName(group,track);
		// Read-only request survives an Activity pause when the same screen remains open.
		menuReads.submit(generation,()->{
			if(!currentTrackStats(gd,loader,packId,revision,generation,group,track))return;
			PlayerStatistics.Snapshot stats=gd.getTrackStatistics(loader,packId,group,track);
			PlayerStatistics.Snapshot legacyResult=null;
			try{legacyResult=gd.getLegacyTrackStatistics(packId,group,track);}
			catch(RuntimeException e){logDebug("Legacy statistics read failed: "+e);}
			final PlayerStatistics.Snapshot legacy=legacyResult;
			gd.runOnUiThread(()->{
				if(!currentTrackStats(gd,loader,packId,revision,generation,group,track))return;
				renderTrackStatistics(name,stats,legacy);
			});
		});
	}
	private void renderTrackStatistics(String name,PlayerStatistics.Snapshot stats,PlayerStatistics.Snapshot legacy) {
		trackStatisticsMenu.clear();
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,name));
		if(stats==null)trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.e_level_damaged)));
		else{
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_attempts) + ": " + stats.attempts));
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_crashes) + ": " + stats.crashes));
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_finishes) + ": " + stats.finishes));
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_abandoned) + ": " + stats.abandoned));
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_race_time) + ": " + formatStatisticsTime(stats.raceMillis)));
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_best_time) + ": " +
				(stats.bestMillis > 0 ? formatStatisticsTime(stats.bestMillis) : "—")));
		}
		if(legacy==null){
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_legacy_warning)));
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.error)));
		}else if(legacy.attempts>0||legacy.finishes>0||legacy.crashes>0||legacy.abandoned>0){
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_legacy_warning)));
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_attempts)+": "+legacy.attempts));
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_crashes)+": "+legacy.crashes));
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_finishes)+": "+legacy.finishes));
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_abandoned)+": "+legacy.abandoned));
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_race_time)+": "+formatStatisticsTime(legacy.raceMillis)));
			trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_best_time)+": "+(legacy.bestMillis>0?formatStatisticsTime(legacy.bestMillis):"—")));
		}
		trackStatisticsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.stats_telemetry_note)));
		trackStatisticsMenu.addItem(createAction(ActionMenuElement.BACK));
	}

	private void renderAchievements(PlayerStatistics.Snapshot s) {
		achievementsMenu.clear();
		achievementsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.achievement_note)));
		achievementsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.achievement_current_streak)+": "+s.currentStreak));
		achievementsMenu.addItem(new TextMenuElement(activityOwner,getString(R.string.achievement_best_streak)+": "+s.bestStreak));
		for(AchievementGoal goal:AchievementGoal.values())
			addAchievement(AchievementLabels.label(goal),goal.displayProgress(s),goal.displayTarget());
		achievementsMenu.addItem(createAction(ActionMenuElement.BACK));
	}

	private void addAchievement(int label, long value, long target) {
		achievementsMenu.addItem(new TextMenuElement(activityOwner,(value >= target ? "✓ " : "○ ") +
				getString(label) + " — " + Math.min(value, target) + "/" + target));
	}

	private static String formatUnits(long milli) {
		return String.format(java.util.Locale.ROOT, "%.2f", milli / 1000.0);
	}

	private static String formatStatisticsTime(long millis) {
		long seconds = millis / 1000L;
		return String.format(java.util.Locale.ROOT, "%d:%02d:%02d.%02d",
				seconds / 3600L, (seconds / 60L) % 60L, seconds % 60L, (millis / 10L) % 100L);
	}

	private String getDurationString(long l) {
		m_ajI = (int) (l / 100L);
		m_atI = (int) (l % 100L);
		String s;
		if (m_ajI / 60 < 10)
			s = " 0" + m_ajI / 60;
		else
			s = " " + m_ajI / 60;
		if (m_ajI % 60 < 10)
			s = s + ":0" + m_ajI % 60;
		else
			s = s + ":" + m_ajI % 60;
		if (m_atI < 10)
			s = s + ".0" + m_atI;
		else
			s = s + "." + m_atI;
		return s;
	}

	/*private void setSetting(int k, byte byte0) {
		if (settingsLoadedOK)
			settings[k] = byte0;
	}*/

	/** Confirmed, pack-scoped write. Never put a destructive operation on the read mailbox. */
	private void requestClearHighScores(GDActivity gd){
		gd.runOnUiThread(()->{
			if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||
					!gd.isMenuShown()||currentMenu!=eraseScreen||isPackSwitchInFlight())return;
			final LevelsManager manager=gd.levelsManager;
			final long packId=manager.getCurrentId();
			if(packId<=0){showAlert(getString(R.string.error),getString(R.string.confirm_clear),null);return;}
			final MenuScreen confirmed=eraseScreen,target=confirmed.getNavTarget();
			final ProgressDialog progress=ProgressDialog.show(gd,getString(R.string.confirm_clear),
					getString(R.string.please_wait),true,false);
			scoreClearInFlight=true;
			cancelTrackStart();invalidateMenuReads();
			menuLoop.submitRequired(()->{
				boolean success=false;
				long begin=System.nanoTime();
				try{
					if(gd.alive&&gd.menu==this&&gd.levelsManager==manager&&currentMenu==confirmed){
						manager.clearHighScoresForPack(packId);
						success=true;
					}
				}catch(RuntimeException e){logDebug("High score clear failed");}
				finally{reportFinishStage(scoreClearProbe,"score clear",begin);}
				final boolean cleared=success;
				gd.runOnUiThread(()->{
					scoreClearInFlight=false;wakeLoop();
					if(!gd.alive||gd.isFinishing()||gd.isDestroyed()||gd.menu!=this||gd.levelsManager!=manager)return;
					progress.dismiss();
					if(currentMenu!=confirmed)return;
					if(cleared){
						setCurrentMenu(target,false);
						showAlert(getString(R.string.cleared),getString(R.string.cleared_text),null);
					}else showAlert(getString(R.string.error),getString(R.string.confirm_clear),null);
				});
			});
		});
	}

	private void resetAll() {
		GDActivity gd=getGDActivity();
		gd.runOnUiThread(()->requestPackTransition(gd,getLevelsManager().getCurrentId(),null,true,success->{
			if(!success)showAlert(getString(R.string.error),getString(R.string.reset_failed),null);
		}));
	}

	public void removeCommands() {
		getGDView().removeCommand(okCommand);
		getGDView().removeCommand(backCommand);
	}

	public void addCommands() {
		if (currentMenu != mainMenu && currentMenu != finishedMenu && currentMenu != null)
			getGDView().addCommand(backCommand);
		getGDView().addCommand(okCommand);
	}

	/*private int _bbII(int k) {
		String[] as = RecordStore.listRecordStores();
		if (saveManager == null || as == null)
			return 0;
		int l = 0;
		for (int i1 = 0; i1 < as.length; i1++)
			if (as[i1].startsWith("" + k))
				l++;

		return l;
	}*/

	/*public boolean isKeyboardEnabled() {
		return keyboardInMenuEnabled == 0;
	}*/

	// public boolean isVibrateOnTouchEnabled() {
	//	return vibrateOnTouchEnabled == 0;
	//}

	/*public void hideKeyboard(boolean firstRun) {
		if (!Settings.isKeyboardInMenuEnabled()) {
			getGDActivity().hideKeyboardLayout();
			// MenuScreen.setSize(getGDView().getScaledWidth(), getGDView().getScaledHeight());
		} else if (firstRun) {
			getGDActivity().showKeyboardLayout();
		}*//*else {
			// MenuScreen.setSize(getGDView().getScaledWidth(), getGDView().getScaledHeight() - getGDActivity().getButtonsLayoutHeight());
		}*//*
	}

	public void showKeyboard() {
		getGDActivity().showKeyboardLayout();
		// MenuScreen.setSize(getGDView().getScaledWidth(), getGDView().getScaledHeight() - getGDActivity().getButtonsLayoutHeight());
	}*/

	public void openModCatalog(){
		MrgCatalogDialog.open(getGDActivity(),()->setCurrentMenu(managerDownloadScreen,false));
	}

	public void installFromFileBrowse() {
		getGDActivity().openMrgFilePicker();
	}

	public static boolean isNameCheat(byte[] chars) {
		return chars[0] == 82 && chars[1] == 75 && chars[2] == 69;
	}

}
