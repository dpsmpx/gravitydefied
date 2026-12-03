package org.happysanta.gd.Game;

/** Uniform render-only transform; dimensions are in density-independent view units. */
public final class CameraViewport {
    public static final int ADAPTIVE = 0, FIXED_240 = 1, FIXED_320 = 2, FIXED_400 = 3;
    public final float scale;
    public final int width, height;
    private CameraViewport(float scale, int width, int height) {
        this.scale = scale;
        this.width = width;
        this.height = height;
    }
    public static int normalize(int mode) { return mode >= ADAPTIVE && mode <= FIXED_400 ? mode : ADAPTIVE; }
    public static CameraViewport of(int mode, int width, int height) {
        width = Math.max(0, width);
        height = Math.max(0, height);
        int reference;
        switch (normalize(mode)) {
            case FIXED_240: reference = 240; break;
            case FIXED_320: reference = 320; break;
            case FIXED_400: reference = 400; break;
            default: return new CameraViewport(1f, width, height);
        }
        if (width == 0 || height == 0) return new CameraViewport(1f, width, height);
        float scale = width / (float) reference;
        return new CameraViewport(scale, reference, (int) Math.ceil(height / (double) scale));
    }
    public float toWorld(float viewUnits) { return viewUnits / scale; }
    /** UI-thread cache; immutable transforms remain valid for the duration of a frame. */
    public static final class Cache {
        private int mode,width,height;
        private CameraViewport value;
        public CameraViewport get(int mode,int width,int height){
            mode=normalize(mode);width=Math.max(0,width);height=Math.max(0,height);
            if(value==null||this.mode!=mode||this.width!=width||this.height!=height){
                value=of(mode,width,height);
                this.mode=mode;this.width=width;this.height=height;
            }
            return value;
        }
    }
}
