package org.happysanta.gd;

import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.Drawable;

/** Android view adapters for semantic palette roles. */
public final class ThemeViews {
    private ThemeViews() {}
    public static ColorStateList menuText(GamePalette p) {
        return new ColorStateList(new int[][]{{android.R.attr.state_pressed},{android.R.attr.state_focused},
                {android.R.attr.state_selected},{}}, new int[]{p.accent,p.accent,p.accent,p.text});
    }
    public static Drawable key(GamePalette p) {
        StateListDrawable state = new StateListDrawable();
        state.addState(new int[]{android.R.attr.state_pressed}, shape(p.axis, p.accent));
        state.addState(new int[]{}, shape(p.surface, p.axis));
        return state;
    }
    private static GradientDrawable shape(int fill,int outline) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(1,outline);
        return d;
    }
}
