package org.happysanta.gd.Game;

import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** UI-owned, reusable M:SS:CC display. The race clock remains unchanged. */
public final class HudTimerText {
    private final char[] chars=new char[32];
    private final char zero;
    private int start=chars.length;
    private long previous=-1;
    public HudTimerText(){this(DecimalFormatSymbols.getInstance().getZeroDigit());}
    public HudTimerText(Locale locale){this(DecimalFormatSymbols.getInstance(locale).getZeroDigit());}
    private HudTimerText(char zero){this.zero=zero;}
    public void set(long cs){
        cs=Math.max(0,cs);
        if(cs==previous)return;
        previous=cs;
        int i=chars.length;
        long hundredths=cs%100,seconds=(cs/100)%60,minutes=cs/6000;
        chars[--i]=(char)(zero+hundredths%10);
        chars[--i]=(char)(zero+hundredths/10);
        chars[--i]=':';
        chars[--i]=(char)(zero+seconds%10);
        chars[--i]=(char)(zero+seconds/10);
        chars[--i]=':';
        do{chars[--i]=(char)(zero+minutes%10);minutes/=10;}while(minutes>0);
        start=i;
    }
    public char[] buffer(){return chars;}
    public int start(){return start;}
    public int length(){return chars.length-start;}
}
