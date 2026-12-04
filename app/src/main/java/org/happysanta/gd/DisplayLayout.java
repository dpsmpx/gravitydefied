package org.happysanta.gd;

/** Pure layout policy in pixels; independent of Android lifecycle and density. */
public final class DisplayLayout {
    public static final int PORTRAIT=0, LANDSCAPE=1, REVERSE_PORTRAIT=2, REVERSE_LANDSCAPE=3, AUTO=4;
    private DisplayLayout(){}
    public static int orientation(int mode){return mode>=PORTRAIT&&mode<=AUTO?mode:PORTRAIT;}
    public static boolean keyboardVisible(boolean hidden,boolean menu,boolean menuKeyboard,boolean nameEntry){
        return !hidden&&(!menu||menuKeyboard||nameEntry);
    }
    /** Keep at least 55% of the usable window clear, even on short landscape screens. */
    public static int rowHeight(int requested,int available,int padding){
        int cap=available<=0?Integer.MAX_VALUE:Math.max(1,(Math.max(0,Math.round(available*.45f)-Math.max(0,padding)))/3);
        return Math.max(1,Math.min(requested,cap));
    }
    public static int keyboardReserve(int height,int rowHeight,int padding,int lift){
        if(height<=0)return 0;
        long desired=3L*Math.max(0,rowHeight)+Math.max(0,padding)+Math.max(0,lift);
        return (int)Math.min(Math.round(height*.45f),desired);
    }
    /** The compact hidden-keyboard mode preserves the playable height, but centers it. */
    public static int gameHeight(int height,int reserve,boolean menu,boolean hidden,boolean expanded){
        if(height<=0)return 0;
        return menu||!hidden||expanded?height:Math.max(1,height-Math.max(0,Math.min(height-1,reserve)));
    }
    public static int cameraOffset(int reserve,boolean visible,boolean menu,boolean expanded){
        return visible&&!menu&&!expanded?Math.max(0,reserve)/2:0;
    }
}
