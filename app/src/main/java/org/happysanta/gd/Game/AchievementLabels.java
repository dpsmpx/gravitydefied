package org.happysanta.gd.Game;

import org.happysanta.gd.R;

/** Android resource mapping for the pure achievement definitions. */
public final class AchievementLabels {
    private AchievementLabels(){}
    public static int label(AchievementGoal goal){
        switch(goal){
            case FIRST:return R.string.achievement_first;
            case FINISHES:return R.string.achievement_finishes;
            case ATTEMPTS:return R.string.achievement_attempts;
            case UNIQUE:return R.string.achievement_unique;
            case HARD:return R.string.achievement_hard;
            case JUMP:return R.string.achievement_jump;
            case WHEELIE:return R.string.achievement_wheelie;
            case FLIP:return R.string.achievement_flip;
            case STREAK3:return R.string.achievement_streak3;
            case STREAK10:return R.string.achievement_streak10;
            case FINISHES250:return R.string.achievement_finishes250;
            case UNIQUE50:return R.string.achievement_unique50;
            case JUMP100:return R.string.achievement_jump100;
            case FLIP25:return R.string.achievement_flip25;
            case AIR60:return R.string.achievement_air60;
            case WHEELIE60:return R.string.achievement_wheelie60;
            default:throw new IllegalArgumentException("Unknown achievement");
        }
    }
}
