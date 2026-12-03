package org.happysanta.gd;

/** Semantic, immutable visual preset. No gameplay or progression state. */
public final class GamePalette {
    public static final String PREFERENCE = "visual_preset";
    public static final int CLASSIC = 0, DARK = 1, CONTRAST = 2;
    private static final GamePalette LIGHT = new GamePalette(CLASSIC, 0xffffffff, 0xff000000,
            0xff00a000, 0x80ffffff, 0xffc4c4c4, 0xff29aa27, 0xff00ff00, 0xff00aa00,
            0xfff7f7f7, 0xffdddddd, 0xffaaaaaa, 0xff1b6ca8);
    private static final GamePalette NIGHT = new GamePalette(DARK, 0xff202a34, 0xfff1f5f9,
            0xffa3e635, 0xe8202a34, 0xff53616d, 0xffa3e635, 0xff84e09a, 0xff4a9b70,
            0xff273542, 0xff394b59, 0xff62778a, 0xff8acbff);
    private static final GamePalette HIGH = new GamePalette(CONTRAST, 0xff101010, 0xffffffff,
            0xffffe066, 0xf0101010, 0xff777777, 0xffffe066, 0xffffff66, 0xffb3a43e,
            0xff191919, 0xff424242, 0xff858585, 0xff80dfff);
    public final int mode, background, text, accent, menuOverlay, progressTrack, progress,
            terrain, perspective, surface, grid, axis, editorTrack;
    private GamePalette(int mode, int background, int text, int accent, int menuOverlay,
                        int progressTrack, int progress, int terrain, int perspective,
                        int surface, int grid, int axis, int editorTrack) {
        this.mode=mode; this.background=background; this.text=text; this.accent=accent;
        this.menuOverlay=menuOverlay; this.progressTrack=progressTrack; this.progress=progress;
        this.terrain=terrain; this.perspective=perspective; this.surface=surface;
        this.grid=grid; this.axis=axis; this.editorTrack=editorTrack;
    }
    public static GamePalette of(int mode) { return mode == DARK ? NIGHT : mode == CONTRAST ? HIGH : LIGHT; }
    public boolean dark() { return mode != CLASSIC; }
    public int worldColor(int rgb) {
        if (!dark()) return rgb;
        if (rgb == 0xff00ff00) return terrain;
        if (rgb == 0xff00aa00) return perspective;
        if (rgb == 0xff000000) return text;
        // Keep semantic colors while lifting very dark primitive strokes on dark backgrounds.
        int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
        int max=Math.max(r,Math.max(g,b));
        if (max < 100) return 0xff000000 | ((r+120)<<16) | ((g+120)<<8) | (b+120);
        return rgb;
    }
}
