package org.happysanta.gd;

/** Pure, bounded tilt-to-lean conversion. One instance per active gameplay subscription. */
public final class TiltSteering {
    private static final int STABLE_SAMPLES=8;
    private static final float PRESS=.22f, RELEASE=.13f;
    private int count, direction;
    private float baseline, filtered;
    private boolean armed, initialized;

    public void reset() {
        count=direction=0; baseline=filtered=0; armed=initialized=false;
    }
    /** Horizontal is right-positive in screen coordinates, in metres per second squared. */
    public int sample(float horizontal,float y,float z,int keyset) {
        double magnitude=Math.sqrt((double)horizontal*horizontal+(double)y*y+(double)z*z);
        if(Double.isNaN(magnitude)||Double.isInfinite(magnitude)||magnitude<7||magnitude>12.5) {
            reset(); return 0;
        }
        float value=(float)(horizontal/magnitude);
        if(!armed) {
            // Require a comfortable, stable starting pose; never emit keys while calibrating.
            if(Math.abs(value)>.65f){reset();return 0;}
            if(!initialized||Math.abs(value-baseline)>.045f) {
                baseline=value;count=1;initialized=true;
            } else {
                baseline+=(value-baseline)/(++count);
            }
            if(count>=STABLE_SAMPLES){armed=true;filtered=baseline;}
            return 0;
        }
        filtered+=.25f*(value-filtered);
        float offset=filtered-baseline;
        if(offset>=PRESS)direction=1;
        else if(offset<=-PRESS)direction=-1;
        else if(direction==1&&offset<=RELEASE||direction==-1&&offset>=-RELEASE)direction=0;
        // GameView numeric keys: classic 4/6, other two layouts 5/6.
        if(keyset<0||keyset>2)return 0;
        return direction<0?1<<(keyset==0?3:4):direction>0?1<<5:0;
    }
}
