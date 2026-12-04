package org.happysanta.gd;

import android.view.KeyEvent;

/** Map digital controls to the same nine logical keys as the classic touch keypad. */
public final class HardwareKeyMap {
    private HardwareKeyMap() {}
    // Gamepad mapping is independent of the selected numeric touch layout.
    public static int gamepadKey(int code,boolean menu){
        switch(code){
            case KeyEvent.KEYCODE_DPAD_UP: return 1;
            case KeyEvent.KEYCODE_DPAD_DOWN: return 7;
            case KeyEvent.KEYCODE_DPAD_LEFT: return 3;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return 5;
            case KeyEvent.KEYCODE_BUTTON_A: return menu?4:1;
            case KeyEvent.KEYCODE_DPAD_CENTER: return menu?4:1;
            case KeyEvent.KEYCODE_BUTTON_B: return menu?-1:7;
            case KeyEvent.KEYCODE_BUTTON_X: case KeyEvent.KEYCODE_BUTTON_L1: return menu?-1:3;
            case KeyEvent.KEYCODE_BUTTON_Y: case KeyEvent.KEYCODE_BUTTON_R1: return menu?-1:5;
            case KeyEvent.KEYCODE_BUTTON_L2: return menu?-1:7;
            case KeyEvent.KEYCODE_BUTTON_R2: return menu?-1:1;
            default:return -1;
        }
    }
    public static int logicalKey(int code) {
        if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9) return code - KeyEvent.KEYCODE_1;
        if (code >= KeyEvent.KEYCODE_NUMPAD_1 && code <= KeyEvent.KEYCODE_NUMPAD_9)
            return code - KeyEvent.KEYCODE_NUMPAD_1;
        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_W: case KeyEvent.KEYCODE_BUTTON_A: return 1;
            case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_S: case KeyEvent.KEYCODE_BUTTON_B: return 7;
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_A:
            case KeyEvent.KEYCODE_BUTTON_X: case KeyEvent.KEYCODE_BUTTON_L1: return 3;
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_D:
            case KeyEvent.KEYCODE_BUTTON_Y: case KeyEvent.KEYCODE_BUTTON_R1: return 5;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: return 4;
            default: return -1;
        }
    }
}
