package org.happysanta.gd;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import org.happysanta.gd.API.API;

import static org.happysanta.gd.Helpers.getGDActivity;

public class Settings {

	private static final String LANGUAGE = "language";
	private static final String LANGUAGE_DEFAULT = LanguageManager.ENGLISH;

	private static final String LEVEL_ID = "level_id";
	private static final int LEVEL_ID_DEFAULT = 0;

	private static final String PERSPECTIVE_ENABLED = "perspective_enabled";
	private static final boolean PERSPECTIVE_ENABLED_DEFAULT = true;

	private static final String SHADOWS_ENABLED = "shadows_enabled";
	private static final boolean SHADOWS_ENABLED_DEFAULT = true;

	private static final String DRIVER_SPRITE_ENABLED = "driver_sprite_enabled";
	private static final boolean DRIVER_SPRITE_ENABLED_DEFAULT = true;

	private static final String BIKE_SPRITE_ENABLED = "bike_sprite_enabled";
	private static final boolean BIKE_SPRITE_ENABLED_DEFAULT = true;

	private static final String INPUT_OPTION = "input_option";
	private static final int INPUT_OPTION_DEFAULT = 0;

	private static final String LOOK_AHEAD_ENABLED = "look_ahead_enabled";
	private static final boolean LOOK_AHEAD_ENABLED_DEFAULT = true;

	private static final String VIBRATE_ENABLED = "vibrate_enabled";
	private static final boolean VIBRATE_ENABLED_DEFAULT = true;

	private static final String KEYBOARD_IN_MENU_ENABLED = "keyboard_enabled";
	private static final boolean KEYBOARD_IN_MENU_ENABLED_DEFAULT = true;

	private static final String LAST_SEND_STATS = "last_send_stats";
	private static final long LAST_SEND_STATS_DEFAULT = 0;

	private static final String NAME = "name";
	public static final String NAME_DEFAULT = "AAA";
	public static final byte[] NAME_CHARS_DEFALUT = new byte[]{65, 65, 65};

	private static final String LEVELS_SORT = "level_sort"; // in download list
	private static final int LEVELS_SORT_DEFAULT = 0;

	private static SharedPreferences preferences;

	static {
		preferences = getGDActivity().getSharedPreferences("GDSettings", Context.MODE_PRIVATE);
	}

	// Durable intent: an interrupted destructive reset is retried before gameplay on startup.
	private static final String RESET_PENDING="full_reset_pending_v1";
	public static boolean isFullResetPending(){return preferences.getBoolean(RESET_PENDING,false);}
	public static void setFullResetPending(boolean pending)throws java.io.IOException{
		if(!preferences.edit().putBoolean(RESET_PENDING,pending).commit())
			throw new java.io.IOException("Unable to persist reset intent");
	}

	/** All default values and the completion marker share one durable preference write.
	 * Do not clear the entire preference file: pack selection and unrelated data survive. */
	public static void finishFullReset()throws java.io.IOException{
		boolean committed=preferences.edit()
			.putString(LANGUAGE,LANGUAGE_DEFAULT)
			.putBoolean(PERSPECTIVE_ENABLED,PERSPECTIVE_ENABLED_DEFAULT)
			.putBoolean(SHADOWS_ENABLED,SHADOWS_ENABLED_DEFAULT)
			.putBoolean(DRIVER_SPRITE_ENABLED,DRIVER_SPRITE_ENABLED_DEFAULT)
			.putBoolean(BIKE_SPRITE_ENABLED,BIKE_SPRITE_ENABLED_DEFAULT)
			.putBoolean(LOOK_AHEAD_ENABLED,LOOK_AHEAD_ENABLED_DEFAULT)
			.putInt("camera_viewport",0)
			.putInt(GamePalette.PREFERENCE,0)
			.putBoolean(VIBRATE_ENABLED,VIBRATE_ENABLED_DEFAULT)
			.putBoolean(KEYBOARD_IN_MENU_ENABLED,KEYBOARD_IN_MENU_ENABLED_DEFAULT)
			.putInt(INPUT_OPTION,INPUT_OPTION_DEFAULT)
			.putBoolean("analog_stick",true)
			.putBoolean("double_simulation",true)
			.putInt("game_orientation",DisplayLayout.PORTRAIT)
			.putBoolean("hide_touch_keyboard",false)
			.putBoolean("expand_game_view",false)
			.putBoolean("tilt_steering",false)
			.putString("touch_layout_v1",TouchLayoutProfile.CLASSIC.encode())
			.putInt("ghost_mode",1)
			.putInt(LEVELS_SORT,LEVELS_SORT_DEFAULT)
			.putString(NAME,NAME_DEFAULT)
			.putBoolean(RESET_PENDING,false)
			.commit();
		if(!committed){
			// A failed commit may already have changed the in-memory preference map.
			// Restore the intent, while keeping the original failure visible to the caller.
			try{setFullResetPending(true);}catch(java.io.IOException ignored){}
			throw new java.io.IOException("Unable to persist reset defaults");
		}
	}

	public static String getLanguage() {
		return preferences.getString(LANGUAGE, LANGUAGE_DEFAULT);
	}

	public static void setLanguage(String language) {
		setString(LANGUAGE, LanguageManager.RUSSIAN.equals(language) ? LanguageManager.RUSSIAN : LANGUAGE_DEFAULT);
	}

	public static long getLevelId() {
		return preferences.getLong(LEVEL_ID, LEVEL_ID_DEFAULT);
	}

	public static void setLevelId(long levelId) {
		setLong(LEVEL_ID, levelId);
	}

	public static boolean isPerspectiveEnabled() {
		return preferences.getBoolean(PERSPECTIVE_ENABLED, PERSPECTIVE_ENABLED_DEFAULT);
	}

	public static void setPerspectiveEnabled(boolean enabled) {
		setBoolean(PERSPECTIVE_ENABLED, enabled);
	}

	public static boolean isShadowsEnabled() {
		return preferences.getBoolean(SHADOWS_ENABLED, SHADOWS_ENABLED_DEFAULT);
	}

	public static void setShadowsEnabled(boolean enabled) {
		setBoolean(SHADOWS_ENABLED, enabled);
	}

	public static boolean isDriverSpriteEnabled() {
		return preferences.getBoolean(DRIVER_SPRITE_ENABLED, DRIVER_SPRITE_ENABLED_DEFAULT);
	}

	public static void setDriverSpriteEnabled(boolean enabled) {
		setBoolean(DRIVER_SPRITE_ENABLED, enabled);
	}

	public static boolean isBikeSpriteEnabled() {
		return preferences.getBoolean(BIKE_SPRITE_ENABLED, BIKE_SPRITE_ENABLED_DEFAULT);
	}

	public static void setBikeSpriteEnabled(boolean enabled) {
		setBoolean(BIKE_SPRITE_ENABLED, enabled);
	}

	public static int getVisualPreset() { return GamePalette.of(preferences.getInt(GamePalette.PREFERENCE, 0)).mode; }
	public static void setVisualPreset(int mode) { setInt(GamePalette.PREFERENCE, GamePalette.of(mode).mode); }

	public static int getCameraViewport() {
		return org.happysanta.gd.Game.CameraViewport.normalize(preferences.getInt("camera_viewport", 0));
	}

	public static void setCameraViewport(int mode) {
		setInt("camera_viewport", org.happysanta.gd.Game.CameraViewport.normalize(mode));
	}

	public static boolean isLookAheadEnabled() {
		return preferences.getBoolean(LOOK_AHEAD_ENABLED, LOOK_AHEAD_ENABLED_DEFAULT);
	}

	public static void setLookAheadEnabled(boolean enabled) {
		setBoolean(LOOK_AHEAD_ENABLED, enabled);
	}

	public static int getGameOrientation(){return DisplayLayout.orientation(preferences.getInt("game_orientation",DisplayLayout.PORTRAIT));}
	public static void setGameOrientation(int value){setInt("game_orientation",DisplayLayout.orientation(value));}
	public static boolean isTouchKeyboardHidden(){return preferences.getBoolean("hide_touch_keyboard",false);}
	public static void setTouchKeyboardHidden(boolean hidden){setBoolean("hide_touch_keyboard",hidden);}
	public static boolean isGameViewExpanded(){return preferences.getBoolean("expand_game_view",false);}
	public static void setGameViewExpanded(boolean expanded){setBoolean("expand_game_view",expanded);}
	public static boolean isKeyboardInMenuEnabled() {
		return preferences.getBoolean(KEYBOARD_IN_MENU_ENABLED, KEYBOARD_IN_MENU_ENABLED_DEFAULT);
	}

	public static void setKeyboardInMenuEnabled(boolean enabled) {
		setBoolean(KEYBOARD_IN_MENU_ENABLED, enabled);
	}

	public static boolean isVibrateOnTouchEnabled() {
		return preferences.getBoolean(VIBRATE_ENABLED, VIBRATE_ENABLED_DEFAULT);
	}

	public static void setVibrateOnTouchEnabled(boolean enabled) {
		setBoolean(VIBRATE_ENABLED, enabled);
	}

	public static int getGhostMode() {
		int mode = preferences.getInt("ghost_mode", 1);
		return mode >= 0 && mode <= 4 ? mode : 1;
	}

	public static void setGhostMode(int mode) { setInt("ghost_mode", Math.max(0, Math.min(4, mode))); }

	public static TouchLayoutProfile getTouchLayout() {
		return TouchLayoutProfile.decode(preferences.getString("touch_layout_v1", null));
	}

	public static void setTouchLayout(TouchLayoutProfile profile) {
		setString("touch_layout_v1", profile.encode());
	}

	public static boolean isDoubleSimulationEnabled(){return preferences.getBoolean("double_simulation",true);}
	public static void setDoubleSimulationEnabled(boolean enabled){setBoolean("double_simulation",enabled);}
	public static int simulationMultiplier(){return isDoubleSimulationEnabled()?2:1;}
	public static boolean isAnalogStickEnabled(){return preferences.getBoolean("analog_stick",true);}
	public static void setAnalogStickEnabled(boolean enabled){setBoolean("analog_stick",enabled);}
	public static boolean isTiltEnabled(){return preferences.getBoolean("tilt_steering",false);}
	public static void setTiltEnabled(boolean enabled){setBoolean("tilt_steering",enabled);}

	public static int getInputOption() {
		return preferences.getInt(INPUT_OPTION, INPUT_OPTION_DEFAULT);
	}

	public static void setInputOption(int value) {
		setInt(INPUT_OPTION, value);
	}

	public static long getLastSendStats() {
		return preferences.getLong(LAST_SEND_STATS, LAST_SEND_STATS_DEFAULT);
	}

	public static void setLastSendStats(long value) {
		setLong(LAST_SEND_STATS, value);
	}

	public static API.LevelsSortType getLevelsSort() {
		return API.getSortTypeById(preferences.getInt(LEVELS_SORT, LEVELS_SORT_DEFAULT));
	}

	public static void setLevelsSort(API.LevelsSortType type) {
		setInt(LEVELS_SORT, API.getIdBySortType(type));
	}

	public static void setLevelsSort(int type) {
		setInt(LEVELS_SORT, type);
	}

	public static byte[] getName() {
		String name = preferences.getString(NAME, NAME_DEFAULT);
		if (name.length() < 3) {
			name = NAME_DEFAULT;
		}
		return new byte[]{
				(byte) name.charAt(0),
				(byte) name.charAt(1),
				(byte) name.charAt(2)
		};
	}

	public static void setName(byte[] chars) {
		if (chars.length < 3) {
			setString(NAME, NAME_DEFAULT);
		} else {
			String name = "";
			for (int i = 0; i < 3; i++) {
				name += String.valueOf((char) chars[i]);
			}
			setString(NAME, name);
		}
	}

	private static void setLong(String key, long value) {
		SharedPreferences.Editor editor = preferences.edit();
		editor.putLong(key, value);
		editorApply(editor);
	}

	private static void setInt(String key, int value) {
		SharedPreferences.Editor editor = preferences.edit();
		editor.putInt(key, value);
		editorApply(editor);
	}

	private static void setBoolean(String key, boolean value) {
		SharedPreferences.Editor editor = preferences.edit();
		editor.putBoolean(key, value);
		editorApply(editor);
	}

	private static void setString(String key, String value) {
		if(value.equals(preferences.getString(key,null)))return;
		SharedPreferences.Editor editor = preferences.edit();
		editor.putString(key, value);
		editorApply(editor);
	}

	private static void editorApply(SharedPreferences.Editor editor) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.GINGERBREAD)
			editor.apply();
		else
			editor.commit();
	}

}
