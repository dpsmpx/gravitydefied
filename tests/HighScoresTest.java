import org.happysanta.gd.Storage.HighScores;

public final class HighScoresTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError("High score regression");}
    public static void main(String[] args){
        HighScores s=new HighScores();
        check(s.saveHighScore(0,"abc",300));
        check(s.saveHighScore(0,"def",200));
        check(s.saveHighScore(0,"ghi",100));
        check(!s.saveHighScore(0,"zzz",400));
        check(!s.saveHighScore(0,"zzz",300));
        check(s.getTime(0,0)==100&&s.getTime(0,1)==200&&s.getTime(0,2)==300);
        check(s.getName(0,0).equals("GHI")&&s.getName(0,2).equals("ABC"));
        check(s.saveHighScore(0,"new",150));
        check(s.getTime(0,0)==100&&s.getTime(0,1)==150&&s.getTime(0,2)==200);
        check(s.getName(0,1).equals("NEW")&&s.getName(0,2).equals("DEF"));
        check(s.saveHighScore(1,"a",500)&&s.getName(1,0).equals("AAA"));
        check(s.getTime(0,0)==100&&s.getTime(1,0)==500);
        System.out.println("HighScoresTest PASS");
    }
}
