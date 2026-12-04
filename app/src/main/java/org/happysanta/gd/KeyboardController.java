package org.happysanta.gd;

import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import org.happysanta.gd.Game.GameView;
import java.util.HashMap;
import java.util.Map;

import static org.happysanta.gd.Helpers.getDp;

public class KeyboardController implements View.OnTouchListener {
    public static final int PADDING = 15;
    private final GDActivity gd;
    private final LinearLayout[] btns = new LinearLayout[9];
    private final TouchKeyState state;
    private final InputKeyMixer mixer;
    private final Map<Integer,StickDirections> sticks=new HashMap<>();
    private final Map<Integer,GamepadAxes> gamepadAxes=new HashMap<>();
    private final InputKeyMixer gamepad;
    private int padMask;
    private boolean clearingPad;
    private final StringBuffer logBuffer = new StringBuffer();

    KeyboardController(GDActivity gd) {
        this.gd = gd;
        mixer = new InputKeyMixer((key, pressed) -> {
            LinearLayout button = btns[key];
            if (button != null) button.setPressed(pressed);
            GameView game = gd.gameView;
            if (game != null) {
                if (pressed) game.keyPressed(key + 49);
                else game.keyReleased(key + 49);
            }
        });
        state = new TouchKeyState(mixer::touch);
        gamepad=new InputKeyMixer((key,pressed)->{
            if(pressed)padMask|=1<<key;else padMask&=~(1<<key);
            GameView game=gd.gameView;
            if(game==null)return;
            if(gd.isMenuShown()){
                game.setGamepadMask(0);
                if(pressed&&!clearingPad)game.gamepadMenuKey(key+49);
            }else game.setGamepadMask(clearingPad?0:padMask);
        });
    }

    @Override public boolean onTouch(View v, MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                state.clear();
                // fall through
            case MotionEvent.ACTION_POINTER_DOWN:
                state.down(event.getPointerId(index), hit(v, event, index));
                press(v);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                // Release the recorded key, not the coordinates of the up event.
                state.up(event.getPointerId(index));
                if (action == MotionEvent.ACTION_UP) state.clear();
                break;
            case MotionEvent.ACTION_CANCEL:
                state.clear();
                break;
            case MotionEvent.ACTION_MOVE:
                if (!gd.isMenuShown()) {
                    Map<Integer, Integer> next = new HashMap<>();
                    boolean moved = false;
                    for (int i = 0; i < event.getPointerCount(); i++) {
                        int pointer = event.getPointerId(i), old = state.keyOf(pointer);
                        if (old >= 0) {
                            int key = hit(v, event, i);
                            next.put(pointer, key);
                            moved |= old != key;
                        }
                    }
                    state.replace(next);
                    if (moved) press(v);
                }
                break;
            default:
                break;
        }
        return true;
    }

    private static int hit(View v, MotionEvent event, int index) {
        return TouchKeyState.hit(Math.round(event.getX(index)), Math.round(event.getY(index)),
                v.getWidth(), v.getHeight(), getDp(PADDING), v.getPaddingBottom());
    }

    /** Must be called on the UI thread when a gesture or screen ends. */
    public void releaseAll() { state.clear(); sticks.clear(); mixer.clearHardware(); mixer.tilt(0); clearingPad=true;gamepadAxes.clear();gamepad.clearHardware();padMask=0;clearingPad=false;if(gd.gameView!=null)gd.gameView.setGamepadMask(0); }
    public void tilt(int mask){mixer.tilt(mask);}
    public void hardwareKey(int device, int code, int key, boolean pressed) { mixer.hardware(device, code, key, pressed); }
    public void releaseHardwareDevice(int device) { sticks.remove(device);mixer.releaseDevice(device);gamepadAxes.remove(device);gamepad.releaseDevice(device); }
    public void gamepadKey(int device,int code,int key,boolean pressed){gamepad.hardware(device,code,key,pressed);}
    public void gamepadMotion(int device,float x,float y,float fx,float fy,float rx,float frx,float hx,float hy,float brake,float gas){
        GamepadAxes axes=gamepadAxes.get(device);
        if(axes==null){axes=new GamepadAxes();gamepadAxes.put(device,axes);}
        gamepad.axes(device,axes.sample(x,y,fx,fy,rx,frx,hx,hy,brake,gas,Settings.isAnalogStickEnabled(),gd.isMenuShown()));
    }
    public void stick(int device,float x,float y,float flatX,float flatY){
        StickDirections directions=sticks.get(device);
        if(directions==null){directions=new StickDirections();sticks.put(device,directions);}
        mixer.axes(device,directions.sample(x,y,flatX,flatY));
    }
    public void releaseStick(int device){sticks.remove(device);mixer.axes(device,0);}
    private static void press(View v) {
        if (Settings.isVibrateOnTouchEnabled())
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
    }
    public void addButton(LinearLayout btn, int x, int y) { btns[y * 3 + x] = btn; }
    public void clearLogBuffer() { logBuffer.setLength(0); }
    public String getLog() { return logBuffer.toString(); }
}
