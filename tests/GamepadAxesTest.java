import org.happysanta.gd.GamepadAxes;
public final class GamepadAxesTest{
 static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){
  GamepadAxes a=new GamepadAxes();
  eq(0,a.sample(1,-1,0,0,0,0,0,0,0,1,true,false));
  eq(0,a.sample(0,0,0,0,0,0,0,0,0,0,true,false));
  eq((1<<5)|(1<<1),a.sample(1,-1,0,0,0,0,0,0,0,0,true,false));
  eq((1<<3)|(1<<7),a.sample(0,0,0,0,-1,0,0,1,1,0,true,false));
  eq((1<<3)|(1<<1),a.sample(1,1,0,0,0,0,-1,-1,1,1,false,true));
  eq(0,a.sample(0,0,0,0,0,0,0,0,0,0,true,false));
  eq((1<<1)|(1<<7),a.sample(0,0,0,0,0,0,0,0,1,1,true,false));
  if(GamepadAxes.trigger(-1,-1,1)!=0||GamepadAxes.trigger(1,-1,1)!=1||GamepadAxes.trigger(Float.NaN,0,1)!=0)throw new AssertionError();
  System.out.println("GamepadAxesTest PASS");
 }
}
