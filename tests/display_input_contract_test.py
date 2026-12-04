from pathlib import Path
import xml.etree.ElementTree as ET
root=Path("app/src/main/java/org/happysanta/gd")
activity=(root/"GDActivity.java").read_text()
menu=(root/"Menu/Menu.java").read_text()
settings=(root/"Settings.java").read_text()
manifest=ET.parse("app/src/main/AndroidManifest.xml").find("./application/activity")
ns="{http://schemas.android.com/apk/res/android}"
assert manifest.get(ns+"screenOrientation")=="unspecified"
assert {"orientation","screenSize"}.issubset(set(manifest.get(ns+"configChanges").split("|")))
orientation=activity.split("public void applyGameOrientation()",1)[1].split("@Override public void onConfigurationChanged",1)[0]
for mode in ("PORTRAIT","LANDSCAPE","REVERSE_PORTRAIT","REVERSE_LANDSCAPE","FULL_SENSOR"):
    assert "SCREEN_ORIENTATION_"+mode in orientation
assert "setRequestedOrientation(requested)" in orientation
config=activity.split("@Override public void onConfigurationChanged",1)[1].split("public LevelsManager",1)[0]
assert "keyboardController.releaseAll()" in config and "refreshInputPresentation()" in config and "syncTilt()" in config
assert "recreate(" not in config and "restartApp(" not in config
visibility=activity.split("private void updateKeyboardVisibility()",1)[1].split("public void hideKeyboardLayout()",1)[0]
assert "visible?View.VISIBLE:View.GONE" in visibility and "DisplayLayout.keyboardVisible(hidden" in visibility
assert "DisplayLayout.cameraOffset" in visibility and "DisplayLayout.gameHeight" in visibility
assert "game.gravity=Gravity.CENTER" in visibility
assert "scroll.bottomMargin!=margin" in visibility
assert "cameraOffsetPx*2f" in activity
assert "DisplayLayout.rowHeight(" in activity and "getDisplayCutout()" in activity
assert "inputSettingsMenu.addItem(hideTouchKeyboardItem);" in menu
assert menu.index("inputSettingsMenu.addItem(hideTouchKeyboardItem);")<menu.index("inputSettingsMenu.addItem(expandGameViewItem);")
for item in ("inputOptionItem","analogStickOptionItem","tiltOptionItem","touchLayoutAction","vibrateOnTouchOptionItem","keyboardInMenuOptionItem"):
    assert "inputSettingsMenu.addItem("+item+");" in menu
    assert "optionsMenu.addItem("+item+");" not in menu
assert "onInputDeviceAdded(int id) {refreshConnectedControllers();}" in activity
for event in ("onInputDeviceChanged","onInputDeviceRemoved"):
    line=next(l for l in activity.splitlines() if event+"(int id)" in l)
    assert "refreshConnectedControllers()" in line and "releaseHardwareDevice(id)" in line
assert "device.isVirtual()" in activity and "device.getVendorId()" in activity and "device.getProductId()" in activity
assert "currentMenu!=inputSettingsMenu" in menu
assert "TextUtils.htmlEncode(activityOwner.connectedControllers())" in menu
assert "Settings.isTouchKeyboardHidden()?android.view.View.VISIBLE:android.view.View.GONE" in (root/"Menu/NameInputMenuScreen.java").read_text()
for key in ("game_orientation","hide_touch_keyboard","expand_game_view"):
    assert key in settings.split("public static void finishFullReset()",1)[1].split("public static String getLanguage()",1)[0]
for locale in ("values","values-ru"):
    strings=ET.parse("app/src/main/res/"+locale+"/strings.xml").getroot()
    for key in ("input_settings","game_orientation","orientation_auto","hide_touch_keyboard","expand_game_view","display_input_hint","controllers_title","controllers_none","controller_gamepad","controller_keyboard"):
        assert len(strings.findall("./string[@name='"+key+"']"))==1
print("Display/input settings and lifecycle contracts PASS")
