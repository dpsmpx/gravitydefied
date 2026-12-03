import org.happysanta.gd.Game.HudTimerText;
import java.util.*;
public class HudTimerTextTest{
    public static void main(String[] args){
        Random r=new Random(42);
        for(Locale locale:new Locale[]{Locale.US,Locale.forLanguageTag("ru-RU"),Locale.forLanguageTag("ar-EG"),Locale.forLanguageTag("fa-IR")}){
            HudTimerText timer=new HudTimerText(locale);
            char[] buffer=timer.buffer();
            for(int i=0;i<2000;i++){
                long v=i==0?0:i==1?99:i==2?100:i==3?5999:i==4?6000:i==5?Long.MAX_VALUE:r.nextLong()&Long.MAX_VALUE;
                timer.set(v);
                String actual=new String(timer.buffer(),timer.start(),timer.length());
                String expected=String.format(locale,"%d:%02d:%02d",v/6000,(v/100)%60,v%100);
                if(!actual.equals(expected)||buffer!=timer.buffer())throw new AssertionError(actual+" != "+expected);
                timer.set(v);
                if(!actual.equals(new String(timer.buffer(),timer.start(),timer.length())))throw new AssertionError("repeat");
            }
        }
        System.out.println("HudTimerTextTest PASS");
    }
}
